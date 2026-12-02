/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.future.biometrics.faceenroll;

import android.content.Context;
import android.graphics.Canvas;
import android.hardware.face.FaceEnrollStages;

/** Single-angle progress ring: rotates while the user is centered. */
public class RotatingRingController implements TrafficLightDrawable.Listener {
    private final RotatingArcCollection mArcCollection;
    private boolean mIsUserCentered;

    RotatingRingController(Context context, int paddingDp) {
        mArcCollection = new RotatingArcCollection(context, paddingDp);
    }

    @Override
    public void onAnimationUpdate(long totalTime, long deltaTime) {
        mArcCollection.update(totalTime, deltaTime);
    }

    @Override
    public void onDraw(Canvas canvas) {
        mArcCollection.draw(canvas);
    }

    @Override
    public void onStageChanged(int oldStage, int newStage) {
        if (newStage == FaceEnrollStages.HOLD_STILL_IN_CENTER) {
            onUserInCenter();
        } else if (newStage == FaceEnrollStages.ENROLLMENT_FINISHED) {
            mArcCollection.startFinishing();
        }
    }

    @Override
    public void onUserAcquired(int yIndex) {
        onUserInCenter();
    }

    @Override
    public void onUserNotDetected() {
        onUserOutOfCenter();
    }

    @Override
    public void onUserTooHigh() {
        onUserOutOfCenter();
    }

    @Override
    public void onUserTooLow() {
        onUserOutOfCenter();
    }

    @Override
    public void onUserTooLeft() {
        onUserOutOfCenter();
    }

    @Override
    public void onUserTooRight() {
        onUserOutOfCenter();
    }

    private void onUserInCenter() {
        mIsUserCentered = true;
        updateAnimation();
    }

    private void onUserOutOfCenter() {
        mIsUserCentered = false;
        updateAnimation();
    }

    private void updateAnimation() {
        if (mIsUserCentered) {
            mArcCollection.startRotating();
        } else {
            mArcCollection.stopRotating();
        }
    }
}
