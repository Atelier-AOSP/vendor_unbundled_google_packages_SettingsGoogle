/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.future.biometrics.faceenroll;

import android.animation.TimeAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.hardware.face.FaceEnrollStages;
import android.media.AudioAttributes;
import android.os.VibrationEffect;
import android.os.Vibrator;

import com.google.android.settings.biometrics.face.Utils;
import com.google.android.settings.biometrics.face.anim.Cutout;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Draws the enrollment overlay (scrim, progress ring and arrows) over the camera preview. */
public class TrafficLightDrawable extends Drawable {
    // ??? Names reconstructed; the values are stock's.
    static final int Y_INDEX_UNKNOWN = -1;
    static final int Y_INDEX_CENTER = 2;
    static final int NUM_Y_POSITIONS = 5;

    static final int ARROW_DIRECTION_NONE = 0;
    static final int ARROW_DIRECTION_UP = 1;
    static final int ARROW_DIRECTION_DOWN = 2;

    private static final int POSITION_STATE_NONE = 0;
    private static final int POSITION_STATE_ACQUIRED = 1;

    private static final int CUTOUT_PADDING_DP = 36;
    private static final int RING_PADDING_DP = 26;
    private static final int ARROW_PADDING_DP = 4;

    private static final VibrationEffect CLICK_VIBRATION =
            VibrationEffect.get(VibrationEffect.EFFECT_CLICK);
    private static final AudioAttributes SONIFICATION =
            new AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .build();

    interface Listener {
        void onAnimationUpdate(long totalTime, long deltaTime);

        void onDraw(Canvas canvas);

        void onStageChanged(int oldStage, int newStage);

        void onUserAcquired(int yIndex);

        void onUserNotDetected();

        void onUserTooHigh();

        void onUserTooLow();

        void onUserTooLeft();

        void onUserTooRight();
    }

    private final Context mContext;
    private final boolean mIsSingleAngle;
    private final List<Listener> mListeners;
    private final ArrowController mArrowController;
    private final int[] mStates;
    private final Vibrator mVibrator;
    private Bitmap mInverseCutoutBitmap;
    private TimeAnimator mTimeAnimator;
    private boolean mIsIgnoringVibrate;

    private final EnrollStateController.Listener mEnrollStateListener =
            new EnrollStateController.AbstractListener() {
                @Override
                public void onEnrollmentError(int errorCode, boolean isTimeout) {
                    if (mTimeAnimator != null) {
                        mTimeAnimator.end();
                    }
                }

                @Override
                public void onStageChanged(int oldStage, int newStage) {
                    TrafficLightDrawable.this.onStageChanged(oldStage, newStage);
                }

                @Override
                public void onUserAcquired(int yIndex) {
                    TrafficLightDrawable.this.onUserAcquired(yIndex);
                }

                @Override
                public void onUserNotDetected() {
                    TrafficLightDrawable.this.onUserNotDetected();
                }

                @Override
                public void onUserTooHigh() {
                    TrafficLightDrawable.this.onUserTooHigh();
                }

                @Override
                public void onUserTooLow() {
                    TrafficLightDrawable.this.onUserTooLow();
                }

                @Override
                public void onUserTooLeft() {
                    TrafficLightDrawable.this.onUserTooLeft();
                }

                @Override
                public void onUserTooRight() {
                    TrafficLightDrawable.this.onUserTooRight();
                }
            };

    TrafficLightDrawable(Context context, boolean isSingleAngle) {
        mContext = context;
        mIsSingleAngle = isSingleAngle;
        mListeners = new ArrayList<>(3);
        mListeners.add(new PreviewScrimController(context, CUTOUT_PADDING_DP));
        if (isSingleAngle) {
            mArrowController = null;
            mListeners.add(new RotatingRingController(context, RING_PADDING_DP));
        } else {
            mArrowController = new ArrowController(context, ARROW_PADDING_DP, NUM_Y_POSITIONS);
            mListeners.add(new SegmentedRingController(context, RING_PADDING_DP, NUM_Y_POSITIONS));
            mListeners.add(mArrowController);
        }
        mStates = new int[NUM_Y_POSITIONS];
        Arrays.fill(mStates, POSITION_STATE_NONE);
        mVibrator = context.getSystemService(Vibrator.class);
    }

    @Override
    public void draw(Canvas canvas) {
        canvas.save();
        canvas.drawBitmap(mInverseCutoutBitmap, 0, 0, null);
        for (Listener listener : mListeners) {
            listener.onDraw(canvas);
        }
        canvas.restore();
    }

    @Override
    public void onBoundsChange(Rect bounds) {
        final int size = bounds.width();
        mInverseCutoutBitmap =
                Cutout.createCutoutBitmap(
                        mContext, size, size / 2 - (int) Utils.dpToPx(mContext, CUTOUT_PADDING_DP));
        if (mTimeAnimator == null) {
            mTimeAnimator = new TimeAnimator();
            mTimeAnimator.setTimeListener((animation, totalTime, deltaTime) -> {
                onAnimationUpdate(totalTime, deltaTime);
                invalidateSelf();
            });
            mTimeAnimator.start();
        }
    }

    @Override
    public void setAlpha(int alpha) {}

    @Override
    public void setColorFilter(ColorFilter colorFilter) {}

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }

    EnrollStateController.Listener getEnrollStateListener() {
        return mEnrollStateListener;
    }

    int getArrowDirection() {
        if (mArrowController == null) {
            return ARROW_DIRECTION_NONE;
        }
        switch (mArrowController.getState()) {
            case ArrowController.STATE_UP:
                return ARROW_DIRECTION_UP;
            case ArrowController.STATE_DOWN:
                return ARROW_DIRECTION_DOWN;
            default:
                return ARROW_DIRECTION_NONE;
        }
    }

    void onAnimationUpdate(long totalTime, long deltaTime) {
        for (Listener listener : mListeners) {
            listener.onAnimationUpdate(totalTime, deltaTime);
        }
    }

    void onStageChanged(int oldStage, int newStage) {
        mIsIgnoringVibrate = isPreCenteringStage(newStage);
        if (isPostCenteringStage(newStage)) {
            onUserAcquired(Y_INDEX_CENTER);
        }
        for (Listener listener : mListeners) {
            listener.onStageChanged(oldStage, newStage);
        }
    }

    void onUserAcquired(int yIndex) {
        if (!mIsIgnoringVibrate
                && !mIsSingleAngle
                && yIndex != Y_INDEX_UNKNOWN
                && mStates[yIndex] != POSITION_STATE_ACQUIRED) {
            mVibrator.vibrate(CLICK_VIBRATION, SONIFICATION);
        }
        for (Listener listener : mListeners) {
            listener.onUserAcquired(yIndex);
        }
        if (yIndex != Y_INDEX_UNKNOWN) {
            mStates[yIndex] = POSITION_STATE_ACQUIRED;
        }
    }

    void onUserNotDetected() {
        for (Listener listener : mListeners) {
            listener.onUserNotDetected();
        }
    }

    void onUserTooHigh() {
        for (Listener listener : mListeners) {
            listener.onUserTooHigh();
        }
    }

    void onUserTooLow() {
        for (Listener listener : mListeners) {
            listener.onUserTooLow();
        }
    }

    void onUserTooLeft() {
        for (Listener listener : mListeners) {
            listener.onUserTooLeft();
        }
    }

    void onUserTooRight() {
        for (Listener listener : mListeners) {
            listener.onUserTooRight();
        }
    }

    private static boolean isPreCenteringStage(int stage) {
        return stage == FaceEnrollStages.FIRST_FRAME_RECEIVED
                || stage == FaceEnrollStages.WAITING_FOR_CENTERING;
    }

    private static boolean isPostCenteringStage(int stage) {
        return stage == FaceEnrollStages.HOLD_STILL_IN_CENTER
                || stage == FaceEnrollStages.ENROLLING_MOVEMENT_1
                || stage == FaceEnrollStages.ENROLLING_MOVEMENT_2
                || stage == FaceEnrollStages.ENROLLMENT_FINISHED;
    }
}
