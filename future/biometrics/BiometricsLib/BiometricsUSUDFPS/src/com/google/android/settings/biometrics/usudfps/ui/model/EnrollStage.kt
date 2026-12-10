/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.biometrics.usudfps.ui.model

import com.android.settings.R as AR
import com.google.android.settings.biometrics.R

enum class EnrollStage(
    val value: Int,
    val lottieConfig: LottieConfig? = null,
    val titleResId: Int,
    val subtitleResId: Int? = null,
    val vibratorDisabledSubtitleResId: Int? = null,
    val setFocusOnEnrollingView: Boolean = true,
    val adjustScrollableHeaderIfNeeded: Boolean = true,
    val updateActivityTitle: Boolean = false,
) {
    UNKNOWN(
        value = -1,
        titleResId = AR.string.security_settings_fingerprint_enroll_udfps_title,
        subtitleResId = R.string.security_settings_udfps_enroll_start_message_new,
        vibratorDisabledSubtitleResId =
            R.string.security_settings_udfps_enroll_start_message_without_haptic,
        setFocusOnEnrollingView = false,
        adjustScrollableHeaderIfNeeded = false,
        updateActivityTitle = true,
    ),
    CENTER(
        value = 0,
        lottieConfig =
            LottieConfig(
                R.raw.udfps_center_hint_lottie_expressive,
                AR.string.security_settings_sfps_enroll_finger_center_title,
            ),
        titleResId = AR.string.security_settings_fingerprint_enroll_repeat_title,
        subtitleResId = R.string.security_settings_udfps_enroll_start_message_new,
        vibratorDisabledSubtitleResId =
            R.string.security_settings_udfps_enroll_start_message_without_haptic,
    ),
    GUIDED(
        value = 1,
        lottieConfig =
            LottieConfig(
                R.raw.udfps_center_hint_lottie_expressive,
                AR.string.security_settings_fingerprint_enroll_repeat_message,
            ),
        titleResId = AR.string.security_settings_fingerprint_enroll_repeat_title,
        subtitleResId = AR.string.security_settings_udfps_enroll_repeat_a11y_message,
        vibratorDisabledSubtitleResId = AR.string.security_settings_udfps_enroll_repeat_a11y_message,
    ),
    FINGERTIP(
        value = 2,
        lottieConfig =
            LottieConfig(
                R.raw.udfps_tip_hint_lottie_expressive,
                AR.string.security_settings_udfps_tip_fingerprint_help,
            ),
        titleResId = AR.string.security_settings_udfps_enroll_fingertip_title,
    ),
    LEFT_EDGE1(
        value = 3,
        lottieConfig =
            LottieConfig(
                R.raw.udfps_left_edge_hint_lottie_expressive,
                AR.string.security_settings_udfps_side_fingerprint_help,
            ),
        titleResId = AR.string.security_settings_udfps_enroll_left_edge_title,
        subtitleResId = AR.string.security_settings_udfps_enroll_edge_message,
        vibratorDisabledSubtitleResId = AR.string.security_settings_udfps_enroll_edge_message,
    ),
    LEFT_EDGE2(
        value = 4,
        lottieConfig =
            LottieConfig(
                R.raw.udfps_left_edge_hint_lottie_expressive,
                AR.string.security_settings_udfps_side_fingerprint_help,
            ),
        titleResId = AR.string.security_settings_udfps_enroll_left_edge_title,
        subtitleResId = AR.string.security_settings_fingerprint_enroll_repeat_message,
        vibratorDisabledSubtitleResId =
            AR.string.security_settings_fingerprint_enroll_repeat_message,
    ),
    RIGHT_EDGE1(
        value = 5,
        lottieConfig =
            LottieConfig(
                R.raw.udfps_right_edge_hint_lottie_expressive,
                AR.string.security_settings_udfps_side_fingerprint_help,
            ),
        titleResId = AR.string.security_settings_udfps_enroll_right_edge_title,
        subtitleResId = AR.string.security_settings_udfps_enroll_edge_message,
        vibratorDisabledSubtitleResId = AR.string.security_settings_udfps_enroll_edge_message,
    ),
    RIGHT_EDGE2(
        value = 6,
        lottieConfig =
            LottieConfig(
                R.raw.udfps_right_edge_hint_lottie_expressive,
                AR.string.security_settings_udfps_side_fingerprint_help,
            ),
        titleResId = AR.string.security_settings_udfps_enroll_right_edge_title,
        subtitleResId = AR.string.security_settings_fingerprint_enroll_repeat_message,
        vibratorDisabledSubtitleResId =
            AR.string.security_settings_fingerprint_enroll_repeat_message,
    );

    companion object {
        val THRESHOLD_STAGES = arrayOf(CENTER, GUIDED, FINGERTIP, LEFT_EDGE1, RIGHT_EDGE1)
        val HALF_COMPLETED_STAGES = mapOf(LEFT_EDGE1 to LEFT_EDGE2, RIGHT_EDGE1 to RIGHT_EDGE2)
        val INIT_STAGE = UNKNOWN
        val LAST_STAGE = RIGHT_EDGE2
        val STAGES =
            arrayOf(
                UNKNOWN,
                CENTER,
                GUIDED,
                FINGERTIP,
                LEFT_EDGE1,
                LEFT_EDGE2,
                RIGHT_EDGE1,
                RIGHT_EDGE2,
            )
    }
}
