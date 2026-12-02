/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.future.biometrics.faceenroll;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.CornerPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.hardware.face.FaceEnrollStages;
import android.util.Log;

import com.google.android.settings.biometrics.face.Utils;

/** Shows an arrow above or below the ring pointing to the next head tilt to capture. */
public class ArrowController implements TrafficLightDrawable.Listener {
    private static final String TAG = "FaceEnroll/ArrowController";

    // ??? Names reconstructed; the values are stock's.
    static final int STATE_NONE = 0;
    static final int STATE_UP = 1;
    static final int STATE_DOWN = 2;

    private static final long COLOR_ANIMATION_DURATION_MS = 125;

    private final float mArrowHeightPx;
    private final float mHalfArrowWidthPx;
    private final float mVerticalPaddingPx;
    private final int mNumYPositions;
    private final int mVisibleColor;
    private final boolean[] mYIndexCompletion;
    private final Paint mArrowUpPaint;
    private final ValueAnimator.AnimatorUpdateListener mArrowUpColorUpdateListener;
    private final Paint mArrowDownPaint;
    private final ValueAnimator.AnimatorUpdateListener mArrowDownColorUpdateListener;
    private Path mArrowUpPath;
    private Path mArrowDownPath;
    private ValueAnimator mArrowUpColorAnimator;
    private ValueAnimator mArrowDownColorAnimator;
    private boolean mIsArrowHidden;
    private int mState = STATE_NONE;
    private int mLastKnownYIndex = TrafficLightDrawable.Y_INDEX_UNKNOWN;
    private int mCurrentStage = FaceEnrollStages.UNKNOWN;

    public ArrowController(Context context, int verticalPaddingDp, int numYPositions) {
        mArrowHeightPx = Utils.dpToPx(context, 12);
        mHalfArrowWidthPx = Utils.dpToPx(context, 16) / 2;
        mVerticalPaddingPx = Utils.dpToPx(context, verticalPaddingDp);
        mNumYPositions = numYPositions;
        mVisibleColor = context.getColor(R.color.face_enroll_arrow);
        mYIndexCompletion = new boolean[numYPositions];
        final float cornerRadiusPx = Utils.dpToPx(context, 2);
        mArrowUpPaint = createArrowPaint(cornerRadiusPx);
        mArrowUpColorUpdateListener =
                animation -> mArrowUpPaint.setColor((int) animation.getAnimatedValue());
        mArrowDownPaint = createArrowPaint(cornerRadiusPx);
        mArrowDownColorUpdateListener =
                animation -> mArrowDownPaint.setColor((int) animation.getAnimatedValue());
    }

    private static Paint createArrowPaint(float cornerRadiusPx) {
        final Paint paint = new Paint();
        paint.setAntiAlias(true);
        paint.setColor(Color.TRANSPARENT);
        paint.setPathEffect(new CornerPathEffect(cornerRadiusPx));
        paint.setStyle(Paint.Style.FILL_AND_STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(6);
        return paint;
    }

    int getState() {
        return mState;
    }

    @Override
    public void onAnimationUpdate(long totalTime, long deltaTime) {}

    @Override
    public void onDraw(Canvas canvas) {
        if (mIsArrowHidden) {
            return;
        }
        canvas.drawPath(getArrowUpPath(canvas), mArrowUpPaint);
        canvas.drawPath(getArrowDownPath(canvas), mArrowDownPaint);
    }

    private Path getArrowUpPath(Canvas canvas) {
        if (mArrowUpPath == null) {
            final float centerX = canvas.getWidth() / 2f;
            final float tipY = mVerticalPaddingPx;
            final float baseY = tipY + mArrowHeightPx;
            mArrowUpPath =
                    createTriangularPath(
                            centerX,
                            tipY,
                            centerX + mHalfArrowWidthPx,
                            baseY,
                            centerX - mHalfArrowWidthPx,
                            baseY);
        }
        return mArrowUpPath;
    }

    private Path getArrowDownPath(Canvas canvas) {
        if (mArrowDownPath == null) {
            final float centerX = canvas.getWidth() / 2f;
            final float tipY = canvas.getHeight() - mVerticalPaddingPx;
            final float baseY = tipY - mArrowHeightPx;
            mArrowDownPath =
                    createTriangularPath(
                            centerX,
                            tipY,
                            centerX + mHalfArrowWidthPx,
                            baseY,
                            centerX - mHalfArrowWidthPx,
                            baseY);
        }
        return mArrowDownPath;
    }

    private static Path createTriangularPath(
            float x1, float y1, float x2, float y2, float x3, float y3) {
        final Path path = new Path();
        path.moveTo(x1, y1);
        path.lineTo(x2, y2);
        path.lineTo(x3, y3);
        path.lineTo(x1, y1);
        return path;
    }

    @Override
    public void onStageChanged(int oldStage, int newStage) {
        mCurrentStage = newStage;
        switch (newStage) {
            case FaceEnrollStages.FIRST_FRAME_RECEIVED:
            case FaceEnrollStages.WAITING_FOR_CENTERING:
            case FaceEnrollStages.HOLD_STILL_IN_CENTER:
                mIsArrowHidden = true;
                break;
            case FaceEnrollStages.ENROLLING_MOVEMENT_1:
                updateState(STATE_UP);
            // fall through
            case FaceEnrollStages.ENROLLING_MOVEMENT_2:
            case FaceEnrollStages.ENROLLMENT_FINISHED:
                mIsArrowHidden = false;
                break;
        }
    }

    @Override
    public void onUserAcquired(int yIndex) {
        if (yIndex == TrafficLightDrawable.Y_INDEX_UNKNOWN) {
            yIndex = mLastKnownYIndex;
        }
        if (yIndex < 0 || yIndex >= mNumYPositions) {
            Log.e(TAG, "Invalid yIndex: " + yIndex);
            return;
        }
        mYIndexCompletion[yIndex] = true;
        mLastKnownYIndex = yIndex;
        if (mCurrentStage < FaceEnrollStages.ENROLLING_MOVEMENT_1) {
            updateState(STATE_NONE);
            return;
        }
        int state = STATE_NONE;
        for (int i = 0; i < mYIndexCompletion.length; i++) {
            if (!mYIndexCompletion[i]) {
                state = i >= yIndex ? STATE_DOWN : STATE_UP;
                break;
            }
        }
        updateState(state);
    }

    @Override
    public void onUserNotDetected() {
        updateState(STATE_NONE);
    }

    @Override
    public void onUserTooHigh() {
        onUserNotDetected();
    }

    @Override
    public void onUserTooLow() {
        onUserNotDetected();
    }

    @Override
    public void onUserTooLeft() {
        onUserNotDetected();
    }

    @Override
    public void onUserTooRight() {
        onUserNotDetected();
    }

    private void updateState(int state) {
        final boolean wasUp = mState == STATE_UP;
        final boolean wasDown = mState == STATE_DOWN;
        final boolean isUp = state == STATE_UP;
        final boolean isDown = state == STATE_DOWN;
        if (wasUp != isUp) {
            animateArrowUpColor(isUp);
        }
        if (wasDown != isDown) {
            animateArrowDownColor(isDown);
        }
        mState = state;
    }

    private void animateArrowUpColor(boolean visible) {
        AnimationUtils.ensureCanceled(mArrowUpColorAnimator);
        mArrowUpColorAnimator = createArrowColorAnimator(mArrowUpPaint, visible);
        AnimationUtils.animate(
                mArrowUpColorAnimator, mArrowUpColorUpdateListener, COLOR_ANIMATION_DURATION_MS);
    }

    private void animateArrowDownColor(boolean visible) {
        AnimationUtils.ensureCanceled(mArrowDownColorAnimator);
        mArrowDownColorAnimator = createArrowColorAnimator(mArrowDownPaint, visible);
        AnimationUtils.animate(
                mArrowDownColorAnimator,
                mArrowDownColorUpdateListener,
                COLOR_ANIMATION_DURATION_MS);
    }

    private ValueAnimator createArrowColorAnimator(Paint paint, boolean visible) {
        return ValueAnimator.ofArgb(paint.getColor(), visible ? mVisibleColor : Color.TRANSPARENT);
    }
}
