/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.future.biometrics.faceenroll;

import static android.hardware.biometrics.BiometricFaceConstants.FACE_ACQUIRED_FACE_OBSCURED;
import static android.hardware.biometrics.BiometricFaceConstants.FACE_ACQUIRED_GOOD;
import static android.hardware.biometrics.BiometricFaceConstants.FACE_ACQUIRED_INSUFFICIENT;
import static android.hardware.biometrics.BiometricFaceConstants.FACE_ACQUIRED_NOT_DETECTED;
import static android.hardware.biometrics.BiometricFaceConstants.FACE_ACQUIRED_PAN_TOO_EXTREME;
import static android.hardware.biometrics.BiometricFaceConstants.FACE_ACQUIRED_POOR_GAZE;
import static android.hardware.biometrics.BiometricFaceConstants.FACE_ACQUIRED_ROLL_TOO_EXTREME;
import static android.hardware.biometrics.BiometricFaceConstants.FACE_ACQUIRED_SENSOR_DIRTY;
import static android.hardware.biometrics.BiometricFaceConstants.FACE_ACQUIRED_TILT_TOO_EXTREME;
import static android.hardware.biometrics.BiometricFaceConstants.FACE_ACQUIRED_TOO_BRIGHT;
import static android.hardware.biometrics.BiometricFaceConstants.FACE_ACQUIRED_TOO_CLOSE;
import static android.hardware.biometrics.BiometricFaceConstants.FACE_ACQUIRED_TOO_DARK;
import static android.hardware.biometrics.BiometricFaceConstants.FACE_ACQUIRED_TOO_FAR;
import static android.hardware.biometrics.BiometricFaceConstants.FACE_ACQUIRED_TOO_HIGH;
import static android.hardware.biometrics.BiometricFaceConstants.FACE_ACQUIRED_TOO_LEFT;
import static android.hardware.biometrics.BiometricFaceConstants.FACE_ACQUIRED_TOO_LOW;
import static android.hardware.biometrics.BiometricFaceConstants.FACE_ACQUIRED_TOO_RIGHT;
import static android.hardware.biometrics.BiometricFaceConstants.FACE_ACQUIRED_VENDOR_BASE;
import static android.hardware.biometrics.BiometricFaceConstants.FACE_ERROR_TIMEOUT;
import static android.hardware.biometrics.BiometricFaceConstants.FEATURE_REQUIRE_REQUIRE_DIVERSITY;

import android.content.Context;
import android.content.Intent;
import android.hardware.biometrics.BiometricManager;
import android.hardware.face.FaceEnrollCell;
import android.hardware.face.FaceEnrollOptions;
import android.hardware.face.FaceEnrollStages;
import android.hardware.face.FaceManager;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.util.Pair;
import android.view.Surface;

import com.google.android.setupcompat.util.WizardManagerHelper;

import java.util.ArrayList;
import java.util.List;

/** Runs face enrollment through {@link FaceManager} and forwards its events to listeners. */
public class EnrollStateController {
    private static final String TAG = "FaceEnroll/EnrollStateController";

    // ??? Names reconstructed; the values are stock's.
    private static final int ENROLL_STATE_IDLE = 0;
    private static final int ENROLL_STATE_ENROLLING = 1;
    private static final int ENROLL_STATE_ERROR = 2;
    private static final int ENROLL_STATE_COMPLETE = 3;

    // ??? Vendor acquired codes of the Pixel face HAL; no public names. The first four ranges
    // report the head position (y index) that was just captured.
    private static final int ACQUIRED_VENDOR_Y_INDEX_0_FIRST = FACE_ACQUIRED_VENDOR_BASE + 101;
    private static final int ACQUIRED_VENDOR_Y_INDEX_0_LAST = FACE_ACQUIRED_VENDOR_BASE + 105;
    private static final int ACQUIRED_VENDOR_Y_INDEX_1_FIRST = FACE_ACQUIRED_VENDOR_BASE + 106;
    private static final int ACQUIRED_VENDOR_Y_INDEX_1_LAST = FACE_ACQUIRED_VENDOR_BASE + 110;
    private static final int ACQUIRED_VENDOR_Y_INDEX_3_FIRST = FACE_ACQUIRED_VENDOR_BASE + 111;
    private static final int ACQUIRED_VENDOR_Y_INDEX_3_LAST = FACE_ACQUIRED_VENDOR_BASE + 115;
    private static final int ACQUIRED_VENDOR_Y_INDEX_4_FIRST = FACE_ACQUIRED_VENDOR_BASE + 116;
    private static final int ACQUIRED_VENDOR_Y_INDEX_4_LAST = FACE_ACQUIRED_VENDOR_BASE + 120;
    private static final int ACQUIRED_VENDOR_PARTIAL_1 = FACE_ACQUIRED_VENDOR_BASE + 140;
    private static final int ACQUIRED_VENDOR_PARTIAL_2 = FACE_ACQUIRED_VENDOR_BASE + 144;
    private static final int ACQUIRED_VENDOR_PARTIAL_3 = FACE_ACQUIRED_VENDOR_BASE + 151;

    interface Listener {
        void onEnrollmentComplete(boolean isPartial);

        void onEnrollmentError(int errorCode, boolean isTimeout);

        void onEnrollmentHelp(int helpCode, CharSequence title, CharSequence detail);

        void onStageChanged(int oldStage, int newStage);

        void onUserAcquired(int yIndex);

        void onUserNotDetected();

        void onUserTooHigh();

        void onUserTooLow();

        void onUserTooLeft();

        void onUserTooRight();
    }

    abstract static class AbstractListener implements Listener {
        @Override
        public void onEnrollmentComplete(boolean isPartial) {}

        @Override
        public void onEnrollmentHelp(int helpCode, CharSequence title, CharSequence detail) {}

        @Override
        public void onUserNotDetected() {}

        @Override
        public void onUserTooHigh() {}

        @Override
        public void onUserTooLow() {}

        @Override
        public void onUserTooLeft() {}

        @Override
        public void onUserTooRight() {}
    }

    private final Context mContext;
    private final FaceManager mFaceManager;
    private final byte[] mHardwareAuthToken;
    private final boolean mIsDebugConsentGiven;
    private final int[] mDisabledFeatures;
    private final List<Listener> mListeners;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private CancellationSignal mCancellationSignal;
    private int mEnrollState = ENROLL_STATE_IDLE;
    private int mCurrentStage = FaceEnrollStages.UNKNOWN;
    private boolean mIsPartialEnroll;

    private final FaceManager.EnrollmentCallback mEnrollmentCallback =
            new FaceManager.EnrollmentCallback() {
                @Override
                public void onEnrollmentError(int errMsgId, CharSequence errString) {
                    mEnrollState = ENROLL_STATE_ERROR;
                    final boolean isTimeout = errMsgId == FACE_ERROR_TIMEOUT;
                    for (Listener listener : mListeners) {
                        listener.onEnrollmentError(errMsgId, isTimeout);
                    }
                }

                @Override
                public void onEnrollmentHelp(int helpMsgId, CharSequence helpString) {
                    Log.d(TAG, "Acquired: " + helpMsgId + ", " + helpString);
                    final Pair<CharSequence, CharSequence> message =
                            translateHelpMessage(helpMsgId, helpString);
                    final CharSequence title = message.first;
                    final CharSequence detail = message.second;
                    switch (helpMsgId) {
                        case ACQUIRED_VENDOR_Y_INDEX_0_FIRST:
                        case ACQUIRED_VENDOR_Y_INDEX_0_FIRST + 1:
                        case ACQUIRED_VENDOR_Y_INDEX_0_FIRST + 2:
                        case ACQUIRED_VENDOR_Y_INDEX_0_FIRST + 3:
                        case ACQUIRED_VENDOR_Y_INDEX_0_LAST:
                            EnrollStateController.this.onUserAcquired(0);
                            break;
                        case ACQUIRED_VENDOR_Y_INDEX_1_FIRST:
                        case ACQUIRED_VENDOR_Y_INDEX_1_FIRST + 1:
                        case ACQUIRED_VENDOR_Y_INDEX_1_FIRST + 2:
                        case ACQUIRED_VENDOR_Y_INDEX_1_FIRST + 3:
                        case ACQUIRED_VENDOR_Y_INDEX_1_LAST:
                            EnrollStateController.this.onUserAcquired(1);
                            break;
                        case ACQUIRED_VENDOR_Y_INDEX_3_FIRST:
                        case ACQUIRED_VENDOR_Y_INDEX_3_FIRST + 1:
                        case ACQUIRED_VENDOR_Y_INDEX_3_FIRST + 2:
                        case ACQUIRED_VENDOR_Y_INDEX_3_FIRST + 3:
                        case ACQUIRED_VENDOR_Y_INDEX_3_LAST:
                            EnrollStateController.this.onUserAcquired(3);
                            break;
                        case ACQUIRED_VENDOR_Y_INDEX_4_FIRST:
                        case ACQUIRED_VENDOR_Y_INDEX_4_FIRST + 1:
                        case ACQUIRED_VENDOR_Y_INDEX_4_FIRST + 2:
                        case ACQUIRED_VENDOR_Y_INDEX_4_FIRST + 3:
                        case ACQUIRED_VENDOR_Y_INDEX_4_LAST:
                            EnrollStateController.this.onUserAcquired(4);
                            break;
                        case ACQUIRED_VENDOR_PARTIAL_1:
                        case ACQUIRED_VENDOR_PARTIAL_2:
                        case ACQUIRED_VENDOR_PARTIAL_3:
                            mIsPartialEnroll = true;
                            break;
                        case FACE_ACQUIRED_GOOD:
                            EnrollStateController.this.onUserAcquired(
                                    TrafficLightDrawable.Y_INDEX_UNKNOWN);
                            break;
                        case FACE_ACQUIRED_INSUFFICIENT:
                        case FACE_ACQUIRED_TOO_BRIGHT:
                        case FACE_ACQUIRED_TOO_DARK:
                        case FACE_ACQUIRED_TOO_CLOSE:
                        case FACE_ACQUIRED_TOO_FAR:
                        case FACE_ACQUIRED_POOR_GAZE:
                        case FACE_ACQUIRED_NOT_DETECTED:
                        case FACE_ACQUIRED_PAN_TOO_EXTREME:
                        case FACE_ACQUIRED_TILT_TOO_EXTREME:
                        case FACE_ACQUIRED_ROLL_TOO_EXTREME:
                        case FACE_ACQUIRED_FACE_OBSCURED:
                        case FACE_ACQUIRED_SENSOR_DIRTY:
                            EnrollStateController.this.onUserNotDetected();
                            onHelpReceived(helpMsgId, title, detail);
                            break;
                        // As on stock, TOO_HIGH and TOO_LOW report the opposite direction.
                        case FACE_ACQUIRED_TOO_HIGH:
                            EnrollStateController.this.onUserTooLow();
                            onHelpReceived(helpMsgId, title, detail);
                            break;
                        case FACE_ACQUIRED_TOO_LOW:
                            EnrollStateController.this.onUserTooHigh();
                            onHelpReceived(helpMsgId, title, detail);
                            break;
                        case FACE_ACQUIRED_TOO_RIGHT:
                            EnrollStateController.this.onUserTooRight();
                            onHelpReceived(helpMsgId, title, detail);
                            break;
                        case FACE_ACQUIRED_TOO_LEFT:
                            EnrollStateController.this.onUserTooLeft();
                            onHelpReceived(helpMsgId, title, detail);
                            break;
                        default:
                            onHelpReceived(helpMsgId, title, detail);
                            break;
                    }
                }

                @Override
                public void onEnrollmentFrame(
                        int helpCode,
                        CharSequence helpMessage,
                        FaceEnrollCell cell,
                        int stage,
                        float pan,
                        float tilt,
                        float distance) {
                    onEnrollmentStage(stage);
                    onEnrollmentHelp(helpCode, helpMessage);
                }

                @Override
                public void onEnrollmentProgress(int remaining) {
                    if (remaining == 0) {
                        for (Listener listener : mListeners) {
                            listener.onEnrollmentComplete(mIsPartialEnroll);
                        }
                        mEnrollState = ENROLL_STATE_COMPLETE;
                    }
                }
            };

    public EnrollStateController(
            Context context,
            byte[] hardwareAuthToken,
            boolean isDebugConsentGiven,
            boolean isSingleAngle) {
        mContext = context;
        mFaceManager = context.getSystemService(FaceManager.class);
        mHardwareAuthToken = hardwareAuthToken;
        mIsDebugConsentGiven = isDebugConsentGiven;
        mDisabledFeatures =
                isSingleAngle ? new int[] {FEATURE_REQUIRE_REQUIRE_DIVERSITY} : new int[0];
        mListeners = new ArrayList<>();
    }

    void addListener(Listener listener) {
        mListeners.add(listener);
    }

    void removeListener() {
        mListeners.clear();
    }

    void startEnroll(int userId, Surface previewSurface, Intent intent) {
        if (mEnrollState == ENROLL_STATE_ENROLLING) {
            Log.d(TAG, "Already enrolling");
            return;
        }
        if (intent.getIntExtra(BiometricManager.EXTRA_ENROLL_REASON, -1) == -1) {
            intent.putExtra(
                    BiometricManager.EXTRA_ENROLL_REASON,
                    WizardManagerHelper.isAnySetupWizard(intent)
                            ? FaceEnrollOptions.ENROLL_REASON_SUW
                            : FaceEnrollOptions.ENROLL_REASON_SETTINGS);
        }
        mCancellationSignal = new CancellationSignal();
        mFaceManager.enroll(
                userId,
                mHardwareAuthToken,
                mCancellationSignal,
                mEnrollmentCallback,
                mDisabledFeatures,
                previewSurface,
                mIsDebugConsentGiven,
                toFaceEnrollOptions(intent));
        mEnrollState = ENROLL_STATE_ENROLLING;
    }

    private FaceEnrollOptions toFaceEnrollOptions(Intent intent) {
        final int reason = intent.getIntExtra(BiometricManager.EXTRA_ENROLL_REASON, -1);
        final FaceEnrollOptions.Builder builder = new FaceEnrollOptions.Builder();
        builder.setEnrollReason(FaceEnrollOptions.ENROLL_REASON_UNKNOWN);
        if (reason != -1) {
            builder.setEnrollReason(reason);
        }
        return builder.build();
    }

    void ensureCanceled() {
        mHandler.removeCallbacksAndMessages(null);
        if (mCancellationSignal != null && mEnrollState == ENROLL_STATE_ENROLLING) {
            mCancellationSignal.cancel();
        }
    }

    void removeEnrollments(int userId, FaceManager.RemovalCallback callback) {
        mFaceManager.removeAll(userId, callback);
    }

    boolean isEnrollmentComplete() {
        return mEnrollState == ENROLL_STATE_COMPLETE;
    }

    int getCurrentStage() {
        return mCurrentStage;
    }

    private void onEnrollmentStage(int stage) {
        if (stage == FaceEnrollStages.UNKNOWN || mCurrentStage == stage) {
            return;
        }
        final int oldStage = mCurrentStage;
        mCurrentStage = stage;
        for (Listener listener : mListeners) {
            listener.onStageChanged(oldStage, stage);
        }
    }

    private void onUserAcquired(int yIndex) {
        for (Listener listener : mListeners) {
            listener.onUserAcquired(yIndex);
        }
    }

    private void onUserNotDetected() {
        for (Listener listener : mListeners) {
            listener.onUserNotDetected();
        }
    }

    private void onUserTooHigh() {
        for (Listener listener : mListeners) {
            listener.onUserTooHigh();
        }
    }

    private void onUserTooLow() {
        for (Listener listener : mListeners) {
            listener.onUserTooLow();
        }
    }

    private void onUserTooLeft() {
        for (Listener listener : mListeners) {
            listener.onUserTooLeft();
        }
    }

    private void onUserTooRight() {
        for (Listener listener : mListeners) {
            listener.onUserTooRight();
        }
    }

    private void onHelpReceived(int helpCode, CharSequence title, CharSequence detail) {
        if (title == null) {
            return;
        }
        for (Listener listener : mListeners) {
            listener.onEnrollmentHelp(helpCode, title, detail);
        }
    }

    // As on stock, TOO_RIGHT and TOO_LEFT show each other's string.
    private Pair<CharSequence, CharSequence> translateHelpMessage(
            int helpCode, CharSequence helpString) {
        CharSequence title = helpString;
        switch (helpCode) {
            case FACE_ACQUIRED_TOO_CLOSE:
                title = mContext.getString(R.string.face_enrolling_too_close);
                break;
            case FACE_ACQUIRED_TOO_FAR:
                title = mContext.getString(R.string.face_enrolling_too_far);
                break;
            case FACE_ACQUIRED_POOR_GAZE:
                title = mContext.getString(R.string.face_enrolling_poor_gaze);
                break;
            case FACE_ACQUIRED_TOO_HIGH:
                title = mContext.getString(R.string.face_enrolling_too_high);
                break;
            case FACE_ACQUIRED_TOO_LOW:
                title = mContext.getString(R.string.face_enrolling_too_low);
                break;
            case FACE_ACQUIRED_TOO_RIGHT:
                title = mContext.getString(R.string.face_enrolling_too_left);
                break;
            case FACE_ACQUIRED_TOO_LEFT:
                title = mContext.getString(R.string.face_enrolling_too_right);
                break;
            case FACE_ACQUIRED_SENSOR_DIRTY:
                title = mContext.getString(R.string.face_enrolling_sensor_dirty);
                break;
            case FACE_ACQUIRED_TOO_DARK:
                title = mContext.getString(R.string.face_enrolling_too_dark);
                break;
        }
        return new Pair<>(title, null);
    }
}
