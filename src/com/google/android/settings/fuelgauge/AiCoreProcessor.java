/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge;

import static com.android.settings.fuelgauge.batteryusage.ConvertUtils.utcToLocalTimeForLogging;

import android.app.ondeviceintelligence.InferenceInfo;
import android.app.ondeviceintelligence.OnDeviceIntelligenceManager;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.UserHandle;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.Log;
import android.util.SparseArray;

import com.android.settings.fuelgauge.batteryusage.BatteryDiffData;
import com.android.settings.fuelgauge.batteryusage.BatteryDiffEntry;
import com.android.settings.fuelgauge.batteryusage.BatteryEvent;
import com.android.settings.fuelgauge.batteryusage.BatteryEventType;
import com.android.settings.fuelgauge.batteryusage.BatteryReattribute;
import com.android.settings.fuelgauge.batteryusage.ConvertUtils;
import com.android.settings.fuelgauge.batteryusage.db.BatteryReattributeDao;
import com.android.settings.fuelgauge.batteryusage.db.BatteryReattributeEntity;
import com.android.settings.fuelgauge.batteryusage.db.BatteryStateDatabase;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Reattributes the AICore battery usage to the apps that ran inference. */
final class AiCoreProcessor {
    private static final String TAG = "AiCoreProcessor";
    private static final String AICORE_PACKAGE_NAME = "com.google.android.aicore";
    private static final String AICORE_ATTRIBUTION_AUTHORITY =
            "com.google.android.apps.aicore.attribution.resource_provider";
    private static final String QUERY_ARG_START_TIME_MS = "aicore:query-arg-start-time-ms";
    private static final long TIMESTAMP_OFFSET_MS = Duration.ofHours(3).toMillis();
    private static final SparseArray<String> sPackageNameCache = new SparseArray<>();

    private final Context mContext;
    private final BatteryReattributeDao mBatteryReattributeDao;
    private final boolean mForceHideBatteryReattributeItem;

    enum DataCalculateType {
        TYPE_UNKNOWN,
        TYPE_NO_OVERLAP,
        TYPE_INSIDE_OVERLAP,
        TYPE_OUTSIDE_OVERLAP,
        TYPE_PARTIAL_OVERLAP_LEFT,
        TYPE_PARTIAL_OVERLAP_RIGHT
    }

    AiCoreProcessor(Context context, boolean forceHideBatteryReattributeItem) {
        mContext = context.getApplicationContext();
        mBatteryReattributeDao = BatteryStateDatabase.getInstance(mContext).batteryReattributeDao();
        mForceHideBatteryReattributeItem = forceHideBatteryReattributeItem;
    }

    void collectAndProcessData(
            Map<Long, BatteryDiffData> batteryDiffDataMap,
            List<BatteryEvent> batteryEventList,
            boolean isFromPeriodJob) {
        if (mContext.getUserId() != UserHandle.USER_SYSTEM) {
            Log.i(TAG, "skip AiCoreProcessor for non-system user");
            return;
        }
        collectAndProcessData(
                mBatteryReattributeDao, batteryDiffDataMap, isFromPeriodJob, batteryEventList);
    }

    AiCoreReattributeData collectAndProcessData(
            BatteryReattributeDao batteryReattributeDao,
            Map<Long, BatteryDiffData> batteryDiffDataMap,
            boolean isFromPeriodJob,
            List<BatteryEvent> batteryEventList) {
        if (batteryDiffDataMap.isEmpty()) {
            return null;
        }
        BatteryDiffData latestDiffData =
                batteryDiffDataMap.get(Collections.max(batteryDiffDataMap.keySet()));
        long startTimestamp = latestDiffData.getStartTimestamp();
        long endTimestamp = latestDiffData.getEndTimestamp();
        List<BatteryDiffEntry> appDiffEntryList = latestDiffData.getAppDiffEntryList();
        BatteryDiffEntry aiCoreDiffEntry = findAiCoreBatteryDiffEntry(appDiffEntryList);
        Log.d(
                TAG,
                String.format(
                        "collectAndProcessData(isPeriodJob=%b) within [%s, %s] for %s",
                        isFromPeriodJob,
                        utcToLocalTimeForLogging(startTimestamp),
                        utcToLocalTimeForLogging(endTimestamp),
                        aiCoreDiffEntry));
        AiCoreReattributeData reattributeData = null;
        if (aiCoreDiffEntry != null) {
            reattributeData =
                    collectAndInsertInferenceData(
                            batteryReattributeDao,
                            startTimestamp,
                            endTimestamp,
                            isFromPeriodJob,
                            batteryEventList);
            if (reattributeData != null) {
                reattributeAiCoreData(latestDiffData, aiCoreDiffEntry, reattributeData);
            } else if (mForceHideBatteryReattributeItem) {
                appDiffEntryList.remove(aiCoreDiffEntry);
                BatteryDiffData.processAndSortEntries(appDiffEntryList);
            }
        }
        if (!isFromPeriodJob) {
            recomputeReattributeAiCoreData(
                    batteryReattributeDao,
                    batteryDiffDataMap,
                    latestDiffData,
                    mForceHideBatteryReattributeItem);
        }
        return reattributeData;
    }

    AiCoreReattributeData collectAndInsertInferenceData(
            BatteryReattributeDao batteryReattributeDao,
            long startTimestamp,
            long endTimestamp,
            boolean isFromPeriodJob,
            List<BatteryEvent> batteryEventList) {
        long startTime = System.currentTimeMillis();
        AiCoreReattributeData reattributeData =
                collectInferenceData(startTimestamp, endTimestamp, batteryEventList);
        Log.d(
                TAG,
                String.format(
                        "collectAndInsertInferenceData() in %d/ms",
                        System.currentTimeMillis() - startTime));
        if (reattributeData == null) {
            Log.w(
                    TAG,
                    "collectAndInsertInferenceData() error: "
                            + utcToLocalTimeForLogging(startTimestamp));
            return null;
        }
        if (isFromPeriodJob) {
            batteryReattributeDao.insert(reattributeData.toBatteryReattributeEntity());
        }
        return reattributeData;
    }

    private static void reattributeAiCoreData(
            BatteryDiffData batteryDiffData,
            BatteryDiffEntry aiCoreDiffEntry,
            AiCoreReattributeData reattributeData) {
        if (batteryDiffData == null || aiCoreDiffEntry == null || reattributeData == null) {
            Log.e(
                    TAG,
                    "reattributeAiCoreData: invalid args condition  batteryDiffData: "
                            + batteryDiffData
                            + " aiCoreDiffEntry: "
                            + aiCoreDiffEntry
                            + " reattributeData: "
                            + reattributeData);
            return;
        }
        if (!reattributeData.sameTimestampSlot(batteryDiffData)) {
            Log.e(
                    TAG,
                    "reattributeAiCoreData: different timestamp slot  batteryDiffData: "
                            + batteryDiffData
                            + " aiCoreDiffEntry: "
                            + aiCoreDiffEntry
                            + " reattributeData: "
                            + reattributeData);
            return;
        }
        List<BatteryDiffEntry> appDiffEntryList = batteryDiffData.getAppDiffEntryList();
        appDiffEntryList.remove(aiCoreDiffEntry);
        boolean reattributed = false;
        for (BatteryDiffEntry entry : appDiffEntryList) {
            Float ratio = reattributeData.mUidsReattributeRatio.get((int) entry.mUid);
            if (ratio != null) {
                Log.d(
                        TAG,
                        "reattributeAiCoreData() ratio: "
                                + ratio
                                + "\nfrom: "
                                + aiCoreDiffEntry
                                + "\ninto: "
                                + entry);
                reattributeBatteryDiffEntry(entry, aiCoreDiffEntry, ratio);
                reattributed = true;
            }
        }
        BatteryDiffData.processAndSortEntries(appDiffEntryList);
        if (!reattributed) {
            Log.w(TAG, "failed to reattributeAiCoreData() for " + aiCoreDiffEntry);
        }
    }

    private static void reattributeBatteryDiffEntry(
            BatteryDiffEntry target, BatteryDiffEntry source, float ratio) {
        target.mConsumePower += source.mConsumePower * ratio;
        target.mForegroundUsageConsumePower += source.mForegroundUsageConsumePower * ratio;
        target.mForegroundServiceUsageConsumePower +=
                source.mForegroundServiceUsageConsumePower * ratio;
        target.mBackgroundUsageConsumePower += source.mBackgroundUsageConsumePower * ratio;
        target.mCachedUsageConsumePower += source.mCachedUsageConsumePower * ratio;
    }

    private AiCoreReattributeData collectInferenceData(
            long startTimestamp, long endTimestamp, List<BatteryEvent> batteryEventList) {
        List<AiCoreData> aiCoreDataList =
                collectInferenceData(
                        System.currentTimeMillis() - TIMESTAMP_OFFSET_MS, batteryEventList);
        if (aiCoreDataList == null || aiCoreDataList.isEmpty()) {
            Log.w(
                    TAG,
                    "collectInferenceData() failed for: "
                            + utcToLocalTimeForLogging(startTimestamp));
            return null;
        }
        AiCoreReattributeData reattributeData =
                new AiCoreReattributeData(
                        startTimestamp,
                        endTimestamp,
                        computeUidsReattributeRatio(aiCoreDataList, startTimestamp, endTimestamp));
        Log.d(TAG, "collectInferenceData:\n" + reattributeData);
        return reattributeData;
    }

    List<AiCoreData> collectInferenceData(long startTimeMs, List<BatteryEvent> batteryEventList) {
        List<AiCoreData> aiCoreDataList =
                collectInferenceDataFromService(startTimeMs, batteryEventList);
        if (aiCoreDataList == null || aiCoreDataList.isEmpty()) {
            return collectInferenceDataFromProvider(startTimeMs, batteryEventList);
        }
        return aiCoreDataList;
    }

    private List<AiCoreData> collectInferenceDataFromProvider(
            long startTimeMs, List<BatteryEvent> batteryEventList) {
        if (!isAiCoreContentProviderEnabled()) {
            Log.d(TAG, "isAiCoreContentProviderEnabled = false");
            return null;
        }
        Bundle queryArgs = new Bundle(1);
        if (startTimeMs > 0) {
            queryArgs.putLong(QUERY_ARG_START_TIME_MS, startTimeMs);
        }
        Log.d(TAG, "collect data from: " + utcToLocalTimeForLogging(startTimeMs));
        try (Cursor cursor =
                mContext.getContentResolver()
                        .query(getAiCoreUri(), /* projection= */ null, queryArgs, null)) {
            if (cursor == null || cursor.getCount() == 0) {
                Log.w(TAG, "null cursor from provider: " + queryArgs);
                return null;
            }
            List<AiCoreData> aiCoreDataList = new ArrayList<>(cursor.getCount());
            while (cursor.moveToNext()) {
                AiCoreData aiCoreData = new AiCoreData(mContext, cursor, batteryEventList);
                if (aiCoreData.isValid()) {
                    aiCoreDataList.add(aiCoreData);
                    Log.d(TAG, aiCoreData.toString());
                } else {
                    Log.w(TAG, "invalid AiCoreData:\n" + aiCoreData);
                }
            }
            return aiCoreDataList;
        } catch (Exception e) {
            Log.e(TAG, "failed to run collectInferenceDataFromProvider()", e);
            return null;
        }
    }

    List<AiCoreData> collectInferenceDataFromService(
            long startTimeMs, List<BatteryEvent> batteryEventList) {
        try {
            OnDeviceIntelligenceManager manager =
                    mContext.getSystemService(OnDeviceIntelligenceManager.class);
            if (manager == null) {
                Log.w(TAG, "failed to get OnDeviceIntelligenceManager");
                return null;
            }
            List<InferenceInfo> inferenceInfoList = manager.getLatestInferenceInfo(startTimeMs);
            Log.d(TAG, "inferenceInfoList: " + inferenceInfoList);
            if (inferenceInfoList == null || inferenceInfoList.isEmpty()) {
                return null;
            }
            List<AiCoreData> aiCoreDataList = new ArrayList<>(inferenceInfoList.size());
            for (InferenceInfo inferenceInfo : inferenceInfoList) {
                aiCoreDataList.add(new AiCoreData(mContext, inferenceInfo, batteryEventList));
            }
            return aiCoreDataList;
        } catch (Exception e) {
            Log.e(TAG, "failed to run collectInferenceDataFromService()", e);
            return null;
        }
    }

    static SparseArray<Float> computeUidsReattributeRatio(
            List<AiCoreData> aiCoreDataList, long startTimestamp, long endTimestamp) {
        SparseArray<Float> uidsReattributeRatio = new SparseArray<>();
        float totalInferenceDuration = 0f;
        for (AiCoreData aiCoreData : aiCoreDataList) {
            float inferenceDuration;
            switch (getDataCalculateType(aiCoreData, startTimestamp, endTimestamp)) {
                case TYPE_NO_OVERLAP:
                    continue;
                case TYPE_INSIDE_OVERLAP:
                    inferenceDuration = aiCoreData.mInferenceDurationMs;
                    break;
                case TYPE_OUTSIDE_OVERLAP:
                    inferenceDuration =
                            calculateInferenceDurationInRatio(
                                    aiCoreData, (float) endTimestamp - startTimestamp);
                    break;
                case TYPE_PARTIAL_OVERLAP_LEFT:
                    inferenceDuration =
                            calculateInferenceDurationInRatio(
                                    aiCoreData, (float) aiCoreData.mEndTimeMs - startTimestamp);
                    break;
                case TYPE_PARTIAL_OVERLAP_RIGHT:
                    inferenceDuration =
                            calculateInferenceDurationInRatio(
                                    aiCoreData, (float) endTimestamp - aiCoreData.mStartTimeMs);
                    break;
                default:
                    Log.w(
                            TAG,
                            String.format(
                                    "computeUidsReattributeRatio: error case [%d, %d] for %s",
                                    startTimestamp, endTimestamp, aiCoreData));
                    continue;
            }
            totalInferenceDuration += inferenceDuration;
            addInferenceDataIntoArray(uidsReattributeRatio, aiCoreData.mUid, inferenceDuration);
        }
        for (int i = 0; i < uidsReattributeRatio.size(); i++) {
            int uid = uidsReattributeRatio.keyAt(i);
            uidsReattributeRatio.put(uid, uidsReattributeRatio.get(uid) / totalInferenceDuration);
        }
        return uidsReattributeRatio;
    }

    static void recomputeReattributeAiCoreData(
            BatteryReattributeDao batteryReattributeDao,
            Map<Long, BatteryDiffData> batteryDiffDataMap,
            BatteryDiffData latestDiffData,
            boolean forceHideBatteryReattributeItem) {
        Map<Long, AiCoreReattributeData> reattributeDataMap = null;
        for (BatteryDiffData batteryDiffData : batteryDiffDataMap.values()) {
            if (batteryDiffData == null || batteryDiffData == latestDiffData) {
                continue;
            }
            List<BatteryDiffEntry> appDiffEntryList = batteryDiffData.getAppDiffEntryList();
            BatteryDiffEntry aiCoreDiffEntry = findAiCoreBatteryDiffEntry(appDiffEntryList);
            if (aiCoreDiffEntry == null) {
                continue;
            }
            if (reattributeDataMap == null) {
                reattributeDataMap =
                        getAiCoreReattributeDataMapFromDb(
                                batteryReattributeDao,
                                Collections.min(batteryDiffDataMap.keySet()) - 1);
            }
            AiCoreReattributeData reattributeData =
                    reattributeDataMap.get(batteryDiffData.getStartTimestamp());
            if (reattributeData != null) {
                reattributeAiCoreData(batteryDiffData, aiCoreDiffEntry, reattributeData);
            } else if (forceHideBatteryReattributeItem) {
                appDiffEntryList.remove(aiCoreDiffEntry);
                BatteryDiffData.processAndSortEntries(appDiffEntryList);
            }
        }
    }

    static Map<Long, AiCoreReattributeData> getAiCoreReattributeDataMapFromDb(
            BatteryReattributeDao batteryReattributeDao, long timestamp) {
        long startTime = System.currentTimeMillis();
        List<BatteryReattributeEntity> entities = batteryReattributeDao.getAllAfter(timestamp);
        if (entities == null || entities.isEmpty()) {
            return new ArrayMap<>();
        }
        Map<Long, AiCoreReattributeData> reattributeDataMap = new ArrayMap<>(entities.size());
        for (BatteryReattributeEntity entity : entities) {
            reattributeDataMap.put(entity.timestampStart, new AiCoreReattributeData(entity));
        }
        Log.d(
                TAG,
                String.format(
                        "getAiCoreReattributeDataMapFromDb(%s) size=%d in %d/ms",
                        utcToLocalTimeForLogging(timestamp),
                        reattributeDataMap.size(),
                        System.currentTimeMillis() - startTime));
        return reattributeDataMap;
    }

    private static float calculateInferenceDurationInRatio(AiCoreData aiCoreData, float duration) {
        return ((float) aiCoreData.mInferenceDurationMs
                        / (aiCoreData.mEndTimeMs - aiCoreData.mStartTimeMs))
                * duration;
    }

    private static void addInferenceDataIntoArray(
            SparseArray<Float> uidsInferenceDuration, int uid, float inferenceDuration) {
        uidsInferenceDuration.put(uid, uidsInferenceDuration.get(uid, 0f) + inferenceDuration);
    }

    private boolean isAiCoreContentProviderEnabled() {
        return mContext.getPackageManager()
                        .resolveContentProvider(getAiCoreUri().getAuthority(), /* flags= */ 0)
                != null;
    }

    private static Uri getAiCoreUri() {
        return new Uri.Builder().scheme("content").authority(AICORE_ATTRIBUTION_AUTHORITY).build();
    }

    private static String getPackageNameForUid(Context context, int uid) {
        if (!sPackageNameCache.contains(uid)) {
            String[] packages = context.getPackageManager().getPackagesForUid(uid);
            sPackageNameCache.append(
                    uid, packages == null || packages.length == 0 ? null : packages[0]);
        }
        return sPackageNameCache.get(uid);
    }

    private static DataCalculateType getDataCalculateType(
            AiCoreData aiCoreData, long startTimestamp, long endTimestamp) {
        long start = aiCoreData.mStartTimeMs;
        long end = aiCoreData.mEndTimeMs;
        if (start >= endTimestamp || end <= startTimestamp) {
            return DataCalculateType.TYPE_NO_OVERLAP;
        }
        if (start >= startTimestamp && end <= endTimestamp) {
            return DataCalculateType.TYPE_INSIDE_OVERLAP;
        }
        if (start <= startTimestamp && end >= endTimestamp) {
            return DataCalculateType.TYPE_OUTSIDE_OVERLAP;
        }
        if (start <= startTimestamp && end <= endTimestamp) {
            return DataCalculateType.TYPE_PARTIAL_OVERLAP_LEFT;
        }
        if (start >= startTimestamp && end >= endTimestamp) {
            return DataCalculateType.TYPE_PARTIAL_OVERLAP_RIGHT;
        }
        return DataCalculateType.TYPE_UNKNOWN;
    }

    private static BatteryDiffEntry findAiCoreBatteryDiffEntry(List<BatteryDiffEntry> entries) {
        for (BatteryDiffEntry entry : entries) {
            if (TextUtils.equals(entry.getPackageName(), AICORE_PACKAGE_NAME)
                    && entry.mUserId == 0) {
                return entry;
            }
        }
        return null;
    }

    static final class AiCoreReattributeData {
        final long mSlotTimestampStartMs;
        final long mSlotTimestampEndMs;
        final SparseArray<Float> mUidsReattributeRatio;

        private AiCoreReattributeData(
                long slotTimestampStartMs,
                long slotTimestampEndMs,
                SparseArray<Float> uidsReattributeRatio) {
            mSlotTimestampStartMs = slotTimestampStartMs;
            mSlotTimestampEndMs = slotTimestampEndMs;
            mUidsReattributeRatio = uidsReattributeRatio;
        }

        private AiCoreReattributeData(BatteryReattributeEntity entity) {
            mSlotTimestampStartMs = entity.timestampStart;
            mSlotTimestampEndMs = entity.timestampEnd;
            BatteryReattribute batteryReattribute =
                    ConvertUtils.decodeBatteryReattribute(entity.reattributeData);
            if (batteryReattribute == null) {
                mUidsReattributeRatio = new SparseArray<>();
                return;
            }
            Map<Integer, Float> reattributeDataMap = batteryReattribute.getReattributeDataMap();
            mUidsReattributeRatio = new SparseArray<>(reattributeDataMap.size());
            for (Map.Entry<Integer, Float> entry : reattributeDataMap.entrySet()) {
                mUidsReattributeRatio.put(entry.getKey(), entry.getValue());
            }
        }

        @Override
        public String toString() {
            return "AiCoreReattributeData:\n\t    startTimeMs: "
                    + utcToLocalTimeForLogging(mSlotTimestampStartMs)
                    + "\n\t      endTimeMs: "
                    + utcToLocalTimeForLogging(mSlotTimestampEndMs)
                    + "\n\tuidsReattribute: "
                    + mUidsReattributeRatio;
        }

        private boolean sameTimestampSlot(BatteryDiffData batteryDiffData) {
            return mSlotTimestampStartMs == batteryDiffData.getStartTimestamp()
                    && mSlotTimestampEndMs == batteryDiffData.getEndTimestamp();
        }

        private BatteryReattributeEntity toBatteryReattributeEntity() {
            BatteryReattribute.Builder builder =
                    BatteryReattribute.newBuilder()
                            .setTimestampStart(mSlotTimestampStartMs)
                            .setTimestampEnd(mSlotTimestampEndMs);
            for (int i = 0; i < mUidsReattributeRatio.size(); i++) {
                int uid = mUidsReattributeRatio.keyAt(i);
                builder.putReattributeData(uid, mUidsReattributeRatio.get(uid));
            }
            return new BatteryReattributeEntity(builder.build());
        }
    }

    static final class AiCoreData {
        private static final String COLUMN_PACKAGE_UID = "package_uid";
        private static final String COLUMN_START_TIME_MS = "start_time_ms";
        private static final String COLUMN_END_TIME_MS = "end_time_ms";
        private static final String COLUMN_SUSPENDED_DURATION_MS = "suspended_duration_ms";

        final int mUid;
        final String mPackageName;
        final long mStartTimeMs;
        final long mEndTimeMs;
        final long mSuspendDurationMs;
        final long mInferenceDurationMs;

        private AiCoreData(Context context, Cursor cursor, List<BatteryEvent> batteryEventList) {
            this(
                    context,
                    getInt(cursor, COLUMN_PACKAGE_UID),
                    getLong(cursor, COLUMN_START_TIME_MS),
                    getLong(cursor, COLUMN_END_TIME_MS),
                    getLong(cursor, COLUMN_SUSPENDED_DURATION_MS),
                    batteryEventList);
        }

        private AiCoreData(
                Context context, InferenceInfo inferenceInfo, List<BatteryEvent> batteryEventList) {
            this(
                    context,
                    inferenceInfo.getUid(),
                    inferenceInfo.getStartTimeMillis(),
                    inferenceInfo.getEndTimeMillis(),
                    inferenceInfo.getSuspendedTimeMillis(),
                    batteryEventList);
        }

        AiCoreData(
                Context context,
                int uid,
                long startTimeMs,
                long endTimeMs,
                long suspendDurationMs,
                List<BatteryEvent> batteryEventList) {
            mUid = uid;
            mEndTimeMs = endTimeMs;
            mStartTimeMs = startTimeMs;
            mSuspendDurationMs = suspendDurationMs;
            mInferenceDurationMs = calculateInferenceDuration(batteryEventList);
            mPackageName = getPackageNameForUid(context, uid);
        }

        @Override
        public String toString() {
            return "AiCoreData:\n\t            uid: "
                    + mUid
                    + "\n\t    packageName: "
                    + mPackageName
                    + "\n\t    startTimeMs: "
                    + utcToLocalTimeForLogging(mStartTimeMs)
                    + "\n\t      endTimeMs: "
                    + utcToLocalTimeForLogging(mEndTimeMs)
                    + "\n\tsuspendDuration: "
                    + mSuspendDurationMs
                    + "\n\t totalInference: "
                    + mInferenceDurationMs;
        }

        /** Scales the inference duration down by the share of the period spent charging. */
        long calculateInferenceDuration(List<BatteryEvent> batteryEventList) {
            long inferenceDuration = (mEndTimeMs - mStartTimeMs) - mSuspendDurationMs;
            if (batteryEventList == null || batteryEventList.isEmpty()) {
                return inferenceDuration;
            }
            long chargingStartTime = -1;
            long chargingDuration = 0;
            for (BatteryEvent batteryEvent : batteryEventList) {
                long timestamp = batteryEvent.getTimestamp();
                if (batteryEvent.getType() == BatteryEventType.POWER_CONNECTED) {
                    if (timestamp > mEndTimeMs) {
                        break;
                    }
                    if (chargingStartTime == -1) {
                        chargingStartTime = timestamp;
                    }
                } else if (batteryEvent.getType() == BatteryEventType.POWER_DISCONNECTED) {
                    if (chargingStartTime == -1) {
                        if (timestamp > mEndTimeMs) {
                            break;
                        }
                        continue;
                    }
                    if (timestamp < mStartTimeMs) {
                        chargingStartTime = -1;
                    } else if (timestamp > chargingStartTime) {
                        chargingDuration +=
                                Math.min(timestamp, mEndTimeMs)
                                        - Math.max(chargingStartTime, mStartTimeMs);
                        chargingStartTime = -1;
                    }
                }
            }
            if (chargingDuration == 0) {
                return inferenceDuration;
            }
            long totalDuration = mEndTimeMs - mStartTimeMs;
            float ratio = (float) (totalDuration - chargingDuration) / totalDuration;
            if (ratio < 0f) {
                Log.e(TAG, String.format("invalid ratio:%f for %s", ratio, toString()));
                ratio = 0f;
            }
            if (ratio > 1f) {
                Log.e(TAG, String.format("invalid ratio:%f for %s", ratio, toString()));
                ratio = 1f;
            }
            return (long) (ratio * inferenceDuration);
        }

        private boolean isValid() {
            return mUid >= 0
                    && mStartTimeMs >= 0
                    && mEndTimeMs >= 0
                    && mSuspendDurationMs >= 0
                    && mEndTimeMs > mStartTimeMs;
        }

        private static int getInt(Cursor cursor, String columnName) {
            int columnIndex = cursor.getColumnIndex(columnName);
            return columnIndex == -1 ? -1 : cursor.getInt(columnIndex);
        }

        private static long getLong(Cursor cursor, String columnName) {
            int columnIndex = cursor.getColumnIndex(columnName);
            return columnIndex == -1 ? -1L : cursor.getLong(columnIndex);
        }
    }
}
