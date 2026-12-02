/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.future.biometrics.faceenroll;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.Log;

import com.google.android.settings.biometrics.face.Utils;

/**
 * One arc of the segmented progress ring. The arc is split into up to three portions so that it can
 * fill clockwise, counterclockwise or outward from its middle.
 */
public class RingSegment {
    private static final String TAG = "FaceEnroll/RingSegment";

    // ??? Names reconstructed; the values are stock's.
    static final int FILL_UNIFORM = 0;
    static final int FILL_CLOCKWISE = 1;
    static final int FILL_COUNTERCLOCKWISE = 2;
    static final int FILL_OUTWARD = 3;

    private static final int ANIMATION_STATE_IDLE = 0;
    private static final int ANIMATION_STATE_ENROLLED = 1;
    private static final int ANIMATION_STATE_ERROR_HIGHLIGHT = 2;
    private static final int ANIMATION_STATE_ERROR_NO_HIGHLIGHT = 3;

    private static final int PORTION_UNFILLED = 0;
    private static final int PORTION_FILLED = 1;

    private static final float TICK_SWEEP_ANGLE = 0.5f;
    private static final long FILL_DURATION_MS = 200;

    private final int mPaddingPx;
    private final float mStartAngle;
    private final float mSweepAngle;
    private final float mEndAngle;
    private final float mTickIntervalAngle;
    private final float mTickMarginAngle;
    private final int mColorIdle;
    private final int mColorEnrolled;
    private final int mColorErrorHighlight;
    private final int mColorErrorNoHighlight;
    private final int mColorTick;
    private final Paint mPaintFilled;
    private final ValueAnimator.AnimatorUpdateListener mFilledColorUpdateListener;
    private final Paint mPaintUnfilled;
    private final ValueAnimator.AnimatorUpdateListener mUnfilledColorUpdateListener;
    private final Paint mPaintTick;
    private final ValueAnimator.AnimatorUpdateListener mTickColorUpdateListener;
    private final float[] mPortionAngles;
    private final int[] mPortionStates;
    private final Animator.AnimatorListener mFillProgressListener;
    private final ValueAnimator.AnimatorUpdateListener mFirstAngleUpdateListener;
    private final ValueAnimator.AnimatorUpdateListener mSecondAngleUpdateListener;
    private ValueAnimator mFilledColorAnimator;
    private ValueAnimator mUnfilledColorAnimator;
    private ValueAnimator mTickColorAnimator;
    private int mAnimationState = ANIMATION_STATE_IDLE;
    private boolean mIsAnimatingFillProgress = false;
    private boolean mIsPreviouslyEnrolled = false;
    private boolean mIsFinishing = false;

    RingSegment(Context context, int paddingPx, float startAngle, float sweepAngle, int numTicks) {
        mPaddingPx = paddingPx;
        mStartAngle = startAngle;
        mSweepAngle = sweepAngle;
        mEndAngle = startAngle + sweepAngle;
        mTickIntervalAngle = sweepAngle / numTicks;
        mTickMarginAngle = (mTickIntervalAngle - TICK_SWEEP_ANGLE) / 2;

        mColorIdle = context.getColor(R.color.face_enroll_ring_not_acquired);
        mColorEnrolled = context.getColor(R.color.face_enroll_ring_enrolled);
        mColorErrorHighlight = context.getColor(R.color.face_enroll_ring_error_highlight);
        mColorErrorNoHighlight = context.getColor(R.color.face_enroll_ring_error_no_highlight);
        mColorTick = context.getColor(R.color.face_enroll_ring_tick);

        final float strokeWidthPx = Utils.dpToPx(context, 8);
        mPaintFilled = createPaint(mColorEnrolled, strokeWidthPx);
        mFilledColorUpdateListener =
                animation -> mPaintFilled.setColor((int) animation.getAnimatedValue());
        mPaintUnfilled = createPaint(mColorIdle, strokeWidthPx);
        mUnfilledColorUpdateListener =
                animation -> mPaintUnfilled.setColor((int) animation.getAnimatedValue());
        mPaintTick = createPaint(mColorTick, strokeWidthPx);
        mTickColorUpdateListener =
                animation -> mPaintTick.setColor((int) animation.getAnimatedValue());

        mPortionAngles = new float[] {mEndAngle, mEndAngle};
        mPortionStates = new int[] {PORTION_UNFILLED, PORTION_UNFILLED, PORTION_UNFILLED};
        mFillProgressListener =
                new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        mIsAnimatingFillProgress = false;
                    }
                };
        mFirstAngleUpdateListener =
                animation -> mPortionAngles[0] = (float) animation.getAnimatedValue();
        mSecondAngleUpdateListener =
                animation -> mPortionAngles[1] = (float) animation.getAnimatedValue();
    }

    private static Paint createPaint(int color, float strokeWidthPx) {
        final Paint paint = new Paint();
        paint.setAntiAlias(true);
        paint.setColor(color);
        paint.setStrokeWidth(strokeWidthPx);
        paint.setStyle(Paint.Style.STROKE);
        return paint;
    }

    boolean isPreviouslyEnrolled() {
        return mIsPreviouslyEnrolled;
    }

    void draw(Canvas canvas) {
        canvas.save();
        canvas.rotate(-90, canvas.getWidth() / 2f, canvas.getHeight() / 2f);
        // Filled portions are drawn last so that they stay on top.
        for (int i = 0; i < mPortionStates.length; i++) {
            if (mPortionStates[i] != PORTION_FILLED) {
                drawPortion(canvas, i);
            }
        }
        for (int i = 0; i < mPortionStates.length; i++) {
            if (mPortionStates[i] == PORTION_FILLED) {
                drawPortion(canvas, i);
            }
        }
        float tickAngle = mStartAngle + mTickMarginAngle;
        for (int i = 0; i < mPortionStates.length; i++) {
            while (tickAngle < getPortionEndAngle(i)) {
                if (mPortionStates[i] == PORTION_FILLED) {
                    drawArc(canvas, tickAngle, TICK_SWEEP_ANGLE, mPaintTick);
                }
                tickAngle += mTickIntervalAngle;
            }
        }
        canvas.restore();
    }

    private void drawPortion(Canvas canvas, int index) {
        final float startAngle = getPortionStartAngle(index);
        if (startAngle >= mEndAngle) {
            return;
        }
        final int state = mPortionStates[index];
        final Paint paint = getPaintForState(state);
        if (paint == null) {
            return;
        }
        final float endAngle = getPortionEndAngle(index);
        final float margin = state == PORTION_FILLED ? mTickMarginAngle : 0;
        drawArc(canvas, startAngle - margin, endAngle - startAngle + margin * 2, paint);
    }

    private void drawArc(Canvas canvas, float startAngle, float sweepAngle, Paint paint) {
        canvas.drawArc(
                mPaddingPx,
                mPaddingPx,
                canvas.getWidth() - mPaddingPx,
                canvas.getHeight() - mPaddingPx,
                startAngle,
                sweepAngle,
                false,
                paint);
    }

    private float getPortionStartAngle(int index) {
        return index > 0 ? mPortionAngles[index - 1] : mStartAngle;
    }

    private float getPortionEndAngle(int index) {
        return index < mPortionAngles.length ? mPortionAngles[index] : mEndAngle;
    }

    void animateToIdle() {
        if (mAnimationState == ANIMATION_STATE_IDLE) {
            return;
        }
        mAnimationState = ANIMATION_STATE_IDLE;
        animatePaintColors();
    }

    void animateToEnrolled(int fillType) {
        if (mAnimationState == ANIMATION_STATE_ENROLLED) {
            return;
        }
        mAnimationState = ANIMATION_STATE_ENROLLED;
        mIsPreviouslyEnrolled = true;
        animateFillProgress(fillType);
    }

    void animateToError(boolean isHighlighted) {
        final int state =
                isHighlighted
                        ? ANIMATION_STATE_ERROR_HIGHLIGHT
                        : ANIMATION_STATE_ERROR_NO_HIGHLIGHT;
        if (mAnimationState == state) {
            return;
        }
        mAnimationState = state;
        animatePaintColors();
    }

    void startFinishing() {
        if (mIsFinishing) {
            return;
        }
        mIsFinishing = true;
        animatePaintColors();
    }

    private void animatePaintColors() {
        final int filledColor;
        final int unfilledColor;
        int tickColor = Color.TRANSPARENT;
        switch (mAnimationState) {
            case ANIMATION_STATE_ERROR_HIGHLIGHT:
                filledColor = mColorErrorHighlight;
                unfilledColor = filledColor;
                break;
            case ANIMATION_STATE_ERROR_NO_HIGHLIGHT:
                filledColor = mColorErrorNoHighlight;
                unfilledColor = filledColor;
                break;
            default:
                filledColor = mColorEnrolled;
                if (mIsFinishing) {
                    unfilledColor = filledColor;
                } else {
                    unfilledColor = mColorIdle;
                    tickColor = mColorTick;
                }
                break;
        }

        if (mPaintFilled.getColor() != filledColor) {
            AnimationUtils.ensureCanceled(mFilledColorAnimator);
            mFilledColorAnimator = ValueAnimator.ofArgb(mPaintFilled.getColor(), filledColor);
            AnimationUtils.animate(mFilledColorAnimator, mFilledColorUpdateListener);
        }
        if (mPaintUnfilled.getColor() != unfilledColor) {
            AnimationUtils.ensureCanceled(mUnfilledColorAnimator);
            mUnfilledColorAnimator = ValueAnimator.ofArgb(mPaintUnfilled.getColor(), unfilledColor);
            AnimationUtils.animate(mUnfilledColorAnimator, mUnfilledColorUpdateListener);
        }
        if (mPaintTick.getColor() != tickColor) {
            AnimationUtils.ensureCanceled(mTickColorAnimator);
            mTickColorAnimator = ValueAnimator.ofArgb(mPaintTick.getColor(), tickColor);
            AnimationUtils.animate(mTickColorAnimator, mTickColorUpdateListener);
        }
    }

    private void animateFillProgress(int fillType) {
        switch (fillType) {
            case FILL_UNIFORM:
                animateFillUniform();
                break;
            case FILL_CLOCKWISE:
                animateFillClockwise();
                break;
            case FILL_OUTWARD:
                animateFillOutward();
                break;
            case FILL_COUNTERCLOCKWISE:
                animateFillCounterclockwise();
                break;
            default:
                Log.e(TAG, "Unknown fill type: " + fillType);
                break;
        }
    }

    private void animateFillUniform() {
        mPortionAngles[0] = mEndAngle;
        mPortionStates[0] = PORTION_FILLED;
        animatePaintColors();
    }

    private void animateFillClockwise() {
        if (mIsAnimatingFillProgress) {
            return;
        }
        mIsAnimatingFillProgress = true;
        mPortionAngles[0] = mStartAngle;
        mPortionAngles[1] = mEndAngle;
        mPortionStates[0] = PORTION_FILLED;
        mPortionStates[1] = PORTION_UNFILLED;
        final ValueAnimator animator = ValueAnimator.ofFloat(mStartAngle, mEndAngle);
        animator.addListener(mFillProgressListener);
        AnimationUtils.animate(animator, mFirstAngleUpdateListener, FILL_DURATION_MS);
    }

    private void animateFillCounterclockwise() {
        if (mIsAnimatingFillProgress) {
            return;
        }
        mIsAnimatingFillProgress = true;
        mPortionAngles[0] = mEndAngle;
        mPortionAngles[1] = mEndAngle;
        mPortionStates[0] = PORTION_UNFILLED;
        mPortionStates[1] = PORTION_FILLED;
        final ValueAnimator animator = ValueAnimator.ofFloat(mEndAngle, mStartAngle);
        animator.addListener(mFillProgressListener);
        AnimationUtils.animate(animator, mFirstAngleUpdateListener, FILL_DURATION_MS);
    }

    private void animateFillOutward() {
        if (mIsAnimatingFillProgress) {
            return;
        }
        mIsAnimatingFillProgress = true;
        final float middleAngle = mStartAngle + mSweepAngle / 2;
        mPortionAngles[0] = middleAngle;
        mPortionAngles[1] = middleAngle;
        mPortionStates[0] = PORTION_UNFILLED;
        mPortionStates[1] = PORTION_FILLED;
        mPortionStates[2] = PORTION_UNFILLED;
        final ValueAnimator firstAnimator = ValueAnimator.ofFloat(middleAngle, mStartAngle);
        final ValueAnimator secondAnimator = ValueAnimator.ofFloat(mPortionAngles[1], mEndAngle);
        secondAnimator.addListener(mFillProgressListener);
        AnimationUtils.animate(firstAnimator, mFirstAngleUpdateListener, FILL_DURATION_MS);
        AnimationUtils.animate(secondAnimator, mSecondAngleUpdateListener, FILL_DURATION_MS);
    }

    private Paint getPaintForState(int state) {
        switch (state) {
            case PORTION_UNFILLED:
                return mPaintUnfilled;
            case PORTION_FILLED:
                return mPaintFilled;
            default:
                Log.e(TAG, "No valid paint for state: " + state);
                return null;
        }
    }
}
