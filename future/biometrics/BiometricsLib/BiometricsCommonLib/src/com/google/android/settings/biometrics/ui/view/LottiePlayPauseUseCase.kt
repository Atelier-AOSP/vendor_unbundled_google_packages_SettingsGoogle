/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.biometrics.ui.view

import android.animation.Animator
import android.util.Log
import android.view.View
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.airbnb.lottie.LottieAnimationView
import com.airbnb.lottie.LottieDrawable
import com.android.settingslib.widget.preference.illustration.R
import kotlinx.coroutines.delay

class LottiePlayPauseUseCase(private val lottie: LottieAnimationView) {

    private val accessibilityUpdater =
        object : Animator.AnimatorListener {
            override fun onAnimationStart(animation: Animator) {}

            override fun onAnimationEnd(animation: Animator) {
                forceConfigureAccessibilityDelegate(false)
            }

            override fun onAnimationCancel(animation: Animator) {}

            override fun onAnimationRepeat(animation: Animator) {}
        }

    fun startAnimationAndSetupAccessibility() {
        startAnimationAndSetAccessibility()
    }

    suspend fun startAnimAndSetAccessibilityWithDelightCase(applyAnimatedIcon: Boolean) {
        if (applyAnimatedIcon) {
            val delayMs =
                lottie.context.resources.getInteger(
                    com.google.android.setupdesign.R.integer.sud_lottie_animation_delay_ms
                )
            if (delayMs > 0) {
                delay(delayMs.toLong())
            } else {
                Log.e(TAG, "0 delayMs for animatedIcon")
            }
        }
        startAnimationAndSetAccessibility()
    }

    private fun startAnimationAndSetAccessibility() {
        lottie.addAnimatorListener(accessibilityUpdater)
        configureAccessibilityDelegate(true)
        lottie.playAnimation()
        lottie.setOnClickListener {
            if (lottie.isAnimating) {
                forceConfigureAccessibilityDelegate(false)
                lottie.pauseAnimation()
            } else {
                forceConfigureAccessibilityDelegate(true)
                if (lottie.repeatCount == LottieDrawable.INFINITE) {
                    lottie.resumeAnimation()
                } else {
                    lottie.playAnimation()
                }
            }
        }
    }

    fun clearResources() {
        lottie.removeAnimatorListener(accessibilityUpdater)
        lottie.accessibilityDelegate = null
        lottie.setOnClickListener(null)
    }

    private fun forceConfigureAccessibilityDelegate(isPlaying: Boolean) {
        configureAccessibilityDelegate(isPlaying)
        lottie.sendAccessibilityEvent(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED)
    }

    private fun configureAccessibilityDelegate(isPlaying: Boolean) {
        lottie.accessibilityDelegate =
            object : View.AccessibilityDelegate() {
                override fun onInitializeAccessibilityNodeInfo(
                    host: View,
                    info: AccessibilityNodeInfo,
                ) {
                    super.onInitializeAccessibilityNodeInfo(host, info)
                    info.className = null
                    info.addAction(
                        AccessibilityNodeInfo.AccessibilityAction(
                            AccessibilityNodeInfo.ACTION_CLICK,
                            lottie.context.getString(
                                if (isPlaying) {
                                    R.string.settingslib_action_label_pause
                                } else {
                                    R.string.settingslib_action_label_resume
                                }
                            ),
                        )
                    )
                }
            }
    }

    companion object {
        private const val TAG = "LottiePlayPauseUseCase"
    }
}
