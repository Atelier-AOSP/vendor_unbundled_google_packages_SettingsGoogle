/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.future.biometrics.faceenroll;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

/** One arc of the single-angle progress ring. */
public class RotatingArc {
    private final int mIndex;
    private final float mPaddingPx;
    private final int[] mColors;
    private final Paint mPaint;
    private float mAngle;
    private float mSweepAngle;
    private float mRotateSpeed;
    private ValueAnimator mColorAnimator;

    public RotatingArc(int index, float paddingPx, int[] colors) {
        mIndex = index;
        mPaddingPx = paddingPx;
        mColors = colors;
        mPaint = new Paint();
        mPaint.setAntiAlias(true);
        mPaint.setStyle(Paint.Style.STROKE);
        mPaint.setStrokeCap(Paint.Cap.ROUND);
        mPaint.setStrokeWidth(20);
        mPaint.setColor(getColor(index));
        mAngle = 360f / colors.length * index;
    }

    void setSweepAngle(float sweepAngle) {
        mSweepAngle = sweepAngle;
    }

    /** Sets the rotation speed in degrees per second. */
    void setRotateSpeed(float rotateSpeed) {
        mRotateSpeed = rotateSpeed;
    }

    int getColor(int index) {
        return mColors[index % mColors.length];
    }

    void update(long totalTime, long deltaTime) {
        mAngle += mRotateSpeed * deltaTime / 1000f;
    }

    void draw(Canvas canvas) {
        final float inset = mPaint.getStrokeWidth() / 2 + mPaddingPx;
        canvas.drawArc(
                inset,
                inset,
                canvas.getWidth() - inset,
                canvas.getHeight() - inset,
                mAngle,
                mSweepAngle,
                false,
                mPaint);
    }

    void stopCurrentAnimation() {
        if (mColorAnimator != null) {
            mColorAnimator.cancel();
        }
    }

    void stopRotating(long durationMs) {
        mColorAnimator = ValueAnimator.ofArgb(mPaint.getColor(), Color.TRANSPARENT);
        mColorAnimator.setDuration(durationMs);
        mColorAnimator.addUpdateListener(
                animation -> mPaint.setColor((int) animation.getAnimatedValue()));
        mColorAnimator.start();
    }

    void startRotating(long durationMs) {
        mColorAnimator = ValueAnimator.ofArgb(mPaint.getColor(), getColor(mIndex));
        mColorAnimator.setDuration(durationMs);
        mColorAnimator.addUpdateListener(
                animation -> mPaint.setColor((int) animation.getAnimatedValue()));
        mColorAnimator.start();
    }

    void startFinishing(long durationMs) {
        startRotating(durationMs);
    }
}
