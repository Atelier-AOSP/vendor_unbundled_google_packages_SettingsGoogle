/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.future.biometrics.faceenroll;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;

import com.google.android.settings.biometrics.face.Utils;

import java.util.ArrayList;
import java.util.List;

/** The arcs of the single-angle progress ring, rotating while the user is centered. */
public class RotatingArcCollection {
    // ??? Names reconstructed; the values are stock's.
    private static final int STATE_INITIAL = 0;
    private static final int STATE_STOPPED = 1;
    private static final int STATE_ROTATING = 2;
    private static final int STATE_STOPPING = 3;
    private static final int STATE_FINISHING = 4;
    private static final int STATE_FINISHED = 5;

    private static final int NUM_ARCS = 4;
    private static final float ROTATE_SPEED = 200;
    private static final long ROTATE_ANIMATION_DURATION_MS = 700;
    private static final long FINISH_ANIMATION_DURATION_MS = 1000;

    private final List<RotatingArc> mArcs;
    private int mState = STATE_INITIAL;
    private float mSweepAngle;
    private float mSpeed;
    private ValueAnimator mSweepAnimator;
    private ValueAnimator mSpeedAnimator;

    public RotatingArcCollection(Context context, int paddingDp) {
        final int[] colors = {
            context.getColor(R.color.face_enroll_rotating_arc_4),
            context.getColor(R.color.face_enroll_rotating_arc_3),
            context.getColor(R.color.face_enroll_rotating_arc_2),
            context.getColor(R.color.face_enroll_rotating_arc_1)
        };
        final List<RotatingArc> arcs = new ArrayList<>();
        final float paddingPx = Utils.dpToPx(context, paddingDp);
        for (int i = 0; i < NUM_ARCS; i++) {
            arcs.add(new RotatingArc(i, paddingPx, colors));
        }
        mArcs = arcs;
    }

    void update(long totalTime, long deltaTime) {
        for (RotatingArc arc : mArcs) {
            arc.update(totalTime, deltaTime);
        }
    }

    void draw(Canvas canvas) {
        for (RotatingArc arc : mArcs) {
            arc.draw(canvas);
        }
    }

    private void setSweepAngle(float sweepAngle) {
        mSweepAngle = sweepAngle;
        for (RotatingArc arc : mArcs) {
            arc.setSweepAngle(sweepAngle);
        }
    }

    private void setSpeed(float speed) {
        mSpeed = speed;
        for (RotatingArc arc : mArcs) {
            arc.setRotateSpeed(speed);
        }
    }

    private void stopCurrentAnimation() {
        if (mSweepAnimator != null && mSweepAnimator.isRunning()) {
            mSweepAnimator.cancel();
        }
        if (mSpeedAnimator != null && mSpeedAnimator.isRunning()) {
            mSpeedAnimator.cancel();
        }
        for (RotatingArc arc : mArcs) {
            arc.stopCurrentAnimation();
        }
    }

    public void stopRotating() {
        if (mState == STATE_STOPPED || mState == STATE_STOPPING) {
            return;
        }
        stopCurrentAnimation();
        mState = STATE_STOPPING;

        mSweepAnimator = ValueAnimator.ofFloat(mSweepAngle, 0);
        mSweepAnimator.setDuration(ROTATE_ANIMATION_DURATION_MS);
        mSweepAnimator.addUpdateListener(
                animation -> setSweepAngle((float) animation.getAnimatedValue()));
        mSweepAnimator.addListener(
                new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        super.onAnimationEnd(animation);
                        mState = STATE_STOPPED;
                    }
                });

        mSpeedAnimator = ValueAnimator.ofFloat(mSpeed, 0);
        mSpeedAnimator.setDuration(ROTATE_ANIMATION_DURATION_MS);
        mSpeedAnimator.addUpdateListener(
                animation -> setSpeed((float) animation.getAnimatedValue()));

        // Stock never starts mSpeedAnimator here, so the arcs keep their speed while the sweep
        // shrinks to zero.
        mSweepAnimator.start();
        for (RotatingArc arc : mArcs) {
            arc.stopRotating(ROTATE_ANIMATION_DURATION_MS);
        }
    }

    public void startRotating() {
        if (mState == STATE_ROTATING) {
            return;
        }
        stopCurrentAnimation();
        mState = STATE_ROTATING;

        mSweepAnimator = ValueAnimator.ofFloat(mSweepAngle, 360f / mArcs.size());
        mSweepAnimator.setDuration(ROTATE_ANIMATION_DURATION_MS);
        mSweepAnimator.addUpdateListener(
                animation -> setSweepAngle((float) animation.getAnimatedValue()));

        mSpeedAnimator = ValueAnimator.ofFloat(mSpeed, ROTATE_SPEED);
        mSpeedAnimator.setDuration(ROTATE_ANIMATION_DURATION_MS);
        mSpeedAnimator.addUpdateListener(
                animation -> setSpeed((float) animation.getAnimatedValue()));

        mSweepAnimator.start();
        mSpeedAnimator.start();
        for (RotatingArc arc : mArcs) {
            arc.startRotating(ROTATE_ANIMATION_DURATION_MS);
        }
    }

    public void startFinishing() {
        if (mState == STATE_FINISHING || mState == STATE_FINISHED) {
            return;
        }
        stopCurrentAnimation();
        mState = STATE_FINISHING;

        mSweepAnimator = ValueAnimator.ofFloat(mSweepAngle, 360);
        mSweepAnimator.setDuration(FINISH_ANIMATION_DURATION_MS);
        mSweepAnimator.addUpdateListener(
                animation -> setSweepAngle((float) animation.getAnimatedValue()));
        mSweepAnimator.addListener(
                new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        super.onAnimationEnd(animation);
                        mState = STATE_FINISHED;
                    }
                });

        mSpeedAnimator = ValueAnimator.ofFloat(mSpeed, ROTATE_SPEED);
        mSpeedAnimator.setDuration(FINISH_ANIMATION_DURATION_MS);
        mSpeedAnimator.addUpdateListener(
                animation -> setSpeed((float) animation.getAnimatedValue()));

        mSweepAnimator.start();
        mSpeedAnimator.start();
        for (RotatingArc arc : mArcs) {
            arc.startFinishing(FINISH_ANIMATION_DURATION_MS);
        }
    }
}
