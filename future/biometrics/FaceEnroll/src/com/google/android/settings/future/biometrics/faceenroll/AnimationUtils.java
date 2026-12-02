/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.future.biometrics.faceenroll;

import android.animation.ValueAnimator;
import android.view.animation.AccelerateDecelerateInterpolator;

// Stock is abstract only because R8 found no instantiation.
class AnimationUtils {
    static void ensureCanceled(ValueAnimator animator) {
        if (animator != null && animator.isRunning()) {
            animator.cancel();
        }
    }

    static void animate(ValueAnimator animator, ValueAnimator.AnimatorUpdateListener listener) {
        animate(animator, listener, 300);
    }

    static void animate(
            ValueAnimator animator,
            ValueAnimator.AnimatorUpdateListener listener,
            long durationMs) {
        animator.setDuration(durationMs);
        animator.setInterpolator(new AccelerateDecelerateInterpolator());
        animator.addUpdateListener(listener);
        animator.start();
    }
}
