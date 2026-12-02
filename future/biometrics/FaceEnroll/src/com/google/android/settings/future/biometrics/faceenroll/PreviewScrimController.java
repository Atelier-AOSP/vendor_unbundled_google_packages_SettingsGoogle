/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.future.biometrics.faceenroll;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.hardware.face.FaceEnrollStages;

import com.google.android.settings.biometrics.face.Utils;

/** Fades a scrim over the preview while the user isn't in position. */
public class PreviewScrimController implements TrafficLightDrawable.Listener {
    private static final float ALPHA_VISIBLE = 255;
    private static final float ALPHA_HIDDEN = 0;

    private final Drawable mScrimDrawable;
    private final int mPaddingPx;
    private ValueAnimator mAnimator;
    private boolean mIsStatic = false;
    private boolean mIsVisible = false;
    private float mAlpha = 0;

    private final ValueAnimator.AnimatorUpdateListener mUpdateListener =
            animation -> mAlpha = (float) animation.getAnimatedValue();

    PreviewScrimController(Context context, int paddingDp) {
        mScrimDrawable = context.getDrawable(R.drawable.face_enroll_scrim);
        mPaddingPx = (int) Utils.dpToPx(context, paddingDp);
    }

    @Override
    public void onAnimationUpdate(long totalTime, long deltaTime) {}

    @Override
    public void onDraw(Canvas canvas) {
        final int start = mPaddingPx;
        final int right = canvas.getWidth() - mPaddingPx;
        final int bottom = canvas.getHeight() - mPaddingPx;
        final Rect bounds = mScrimDrawable.getBounds();
        if (bounds.left != start
                || bounds.top != start
                || bounds.right != right
                || bounds.bottom != bottom) {
            mScrimDrawable.setBounds(start, start, right, bottom);
        }
        mScrimDrawable.setAlpha((int) mAlpha);
        mScrimDrawable.draw(canvas);
    }

    @Override
    public void onStageChanged(int oldStage, int newStage) {
        if (newStage == FaceEnrollStages.FIRST_FRAME_RECEIVED
                || newStage == FaceEnrollStages.WAITING_FOR_CENTERING) {
            updateScrim(true);
            mIsStatic = true;
        } else {
            mIsStatic = false;
        }
    }

    @Override
    public void onUserAcquired(int yIndex) {
        updateScrim(false);
    }

    @Override
    public void onUserNotDetected() {
        updateScrim(true);
    }

    @Override
    public void onUserTooHigh() {
        updateScrim(true);
    }

    @Override
    public void onUserTooLow() {
        updateScrim(true);
    }

    @Override
    public void onUserTooLeft() {
        updateScrim(true);
    }

    @Override
    public void onUserTooRight() {
        updateScrim(true);
    }

    private void updateScrim(boolean visible) {
        if (mIsStatic || mIsVisible == visible) {
            return;
        }
        mIsVisible = visible;
        AnimationUtils.ensureCanceled(mAnimator);
        mAnimator = ValueAnimator.ofFloat(mAlpha, visible ? ALPHA_VISIBLE : ALPHA_HIDDEN);
        AnimationUtils.animate(mAnimator, mUpdateListener);
    }
}
