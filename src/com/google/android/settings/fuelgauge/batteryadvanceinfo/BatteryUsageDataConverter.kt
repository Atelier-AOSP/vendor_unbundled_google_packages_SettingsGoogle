/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge.batteryadvanceinfo

import com.android.settings.fuelgauge.batteryusage.BatteryDiffData
import com.android.settings.fuelgauge.batteryusage.BatteryDiffEntry

/** Converts the battery usage of the chart slots to the service protos. */
object BatteryUsageDataConverter {

    fun convertToProtoMap(
        batteryDiffDataMap: Map<Int?, Map<Int?, BatteryDiffData?>?>?
    ): Map<Int, BatteryUsageData> {
        if (batteryDiffDataMap.isNullOrEmpty()) {
            return emptyMap()
        }
        val protoMap = LinkedHashMap<Int, BatteryUsageData>()
        for ((dailyIndex, hourlyDataMap) in batteryDiffDataMap) {
            if (dailyIndex == null || hourlyDataMap.isNullOrEmpty()) {
                continue
            }
            val usageData = BatteryUsageData.newBuilder()
            for ((hourlyIndex, batteryDiffData) in hourlyDataMap) {
                if (hourlyIndex != null && batteryDiffData != null) {
                    usageData.putUsageDataMap(
                        hourlyIndex,
                        convertToBatteryUsageSlot(batteryDiffData),
                    )
                }
            }
            protoMap[dailyIndex] = usageData.build()
        }
        return protoMap
    }

    private fun convertToBatteryUsageSlot(batteryDiffData: BatteryDiffData): BatteryUsageSlot {
        val slot = BatteryUsageSlot.newBuilder()
        slot.setStartTimestamp(batteryDiffData.startTimestamp)
        slot.setEndTimestamp(batteryDiffData.endTimestamp)
        slot.setStartBatteryLevel(batteryDiffData.startBatteryLevel)
        slot.setEndBatteryLevel(batteryDiffData.endBatteryLevel)
        slot.setScreenOnTime(batteryDiffData.screenOnTime)
        slot.addAllAppUsage(batteryDiffData.appDiffEntryList.map { convertToBatteryUsageDiff(it) })
        slot.addAllSystemUsage(
            batteryDiffData.systemDiffEntryList.map { convertToBatteryUsageDiff(it) }
        )
        return slot.build()
    }

    private fun convertToBatteryUsageDiff(entry: BatteryDiffEntry): BatteryUsageDiff {
        val diff = BatteryUsageDiff.newBuilder()
        diff.setUid(entry.mUid)
        diff.setUserId(entry.mUserId)
        diff.setPackageName(entry.packageName ?: "")
        diff.setLabel(entry.appLabel ?: "")
        diff.setKey(entry.key ?: "")
        diff.setIsHidden(entry.mIsHidden)
        diff.setComponentId(entry.mComponentId)
        diff.setConsumerType(entry.mConsumerType)
        diff.setConsumePower(entry.mConsumePower)
        diff.setForegroundUsageConsumePower(entry.mForegroundUsageConsumePower)
        diff.setBackgroundUsageConsumePower(entry.mBackgroundUsageConsumePower)
        diff.setForegroundServiceUsageConsumePower(entry.mForegroundServiceUsageConsumePower)
        diff.setCachedUsageConsumePower(entry.mCachedUsageConsumePower)
        diff.setForegroundUsageTime(entry.mForegroundUsageTimeInMs)
        diff.setBackgroundUsageTime(entry.mBackgroundUsageTimeInMs)
        diff.setScreenOnTime(entry.mScreenOnTimeInMs)
        diff.setForegroundServiceUsageTime(entry.mForegroundServiceUsageTimeInMs)
        diff.setAppOptimizationMode(BatteryOptimizationMode.MODE_UNKNOWN)
        if (entry.mDataMetadata != null) {
            val dataMetadata = DataMetadata.newBuilder()
            entry.mDataMetadata?.mErrorTypes?.let { errorTypes ->
                dataMetadata.addAllDataErrorTypes(
                    errorTypes.map {
                        runCatching { DataErrorType.valueOf(it.name) }
                            .getOrDefault(DataErrorType.ERROR_TYPE_UNKNOWN)
                    }
                )
            }
            dataMetadata.setErrorMsg(entry.mDataMetadata?.mErrorMsg ?: "")
            diff.setDataMetadata(dataMetadata.build())
        }
        return diff.build()
    }
}
