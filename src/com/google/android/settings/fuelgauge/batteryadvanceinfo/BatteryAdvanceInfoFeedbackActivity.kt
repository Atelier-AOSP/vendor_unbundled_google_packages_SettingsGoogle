/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge.batteryadvanceinfo

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import com.android.settings.overlay.FeatureFactory.Companion.featureFactory

/** Hosts the feedback bottom sheet of a battery usage summary and returns the response. */
class BatteryAdvanceInfoFeedbackActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!featureFactory.powerUsageFeatureProvider.isBatteryAdvanceInfoEnabled) {
            finish()
        }
        showBottomSheetFragment()
    }

    fun sendFeedbackResultIntent(
        isThumbUp: Boolean,
        selectedCategoryIndices: List<Int>,
        comment: String?,
    ) {
        val response =
            SubmitResponseInput.newBuilder()
                .setResultTypeForResponse(ResultType.RESULT_TYPE_3)
                .setResponseType(
                    if (isThumbUp) ResponseType.RESPONSE_TYPE_1 else ResponseType.RESPONSE_TYPE_2
                )
                .addAllResponseCategories(
                    convertIndicesToCategories(selectedCategoryIndices, isThumbUp)
                )
                .setOptionalComment(comment)
                .build()
        setResult(
            Activity.RESULT_OK,
            Intent().putExtra(KEY_FEEDBACK_RESULT, response.toByteArray()),
        )
        finish()
    }

    private fun onDismiss() {
        if (isChangingConfigurations) {
            return
        }
        setResult(Activity.RESULT_CANCELED)
        finish()
    }

    private fun showBottomSheetFragment() {
        val fragment = BatteryAdvanceInfoFeedbackFragment()
        val isThumbUp = intent.getBooleanExtra(KEY_IS_THUMB_UP, false)
        fragment.arguments = Bundle(1).apply { putBoolean(KEY_IS_THUMB_UP, isThumbUp) }
        fragment.setOnDismissListener { onDismiss() }
        fragment.show(supportFragmentManager, FRAGMENT_TAG)
    }

    private fun convertIndicesToCategories(
        indices: List<Int>,
        isThumbUp: Boolean,
    ): List<ResponseCategory> {
        val categories = if (isThumbUp) POSITIVE_FEEDBACK_MAP else NEGATIVE_FEEDBACK_MAP
        return indices.mapNotNull { categories.getOrNull(it) }
    }

    private companion object {
        const val KEY_IS_THUMB_UP = "KEY_IS_THUMB_UP"
        const val KEY_FEEDBACK_RESULT = "KEY_FEEDBACK_RESULT"
        const val FRAGMENT_TAG = "battery_advance_info_feedback_bottom_sheet_fragment"

        // Indices of the chips in positive_feedback_view and negative_feedback_view.
        val POSITIVE_FEEDBACK_MAP =
            listOf(
                ResponseCategory.RESPONSE_CATEGORY_ACCURATE_INFORMATION,
                ResponseCategory.RESPONSE_CATEGORY_INSIGHTFUL,
                ResponseCategory.RESPONSE_CATEGORY_EASY_TO_UNDERSTAND,
                ResponseCategory.RESPONSE_CATEGORY_USEFUL_ACTIONS,
                ResponseCategory.RESPONSE_CATEGORY_OTHER,
            )
        val NEGATIVE_FEEDBACK_MAP =
            listOf(
                ResponseCategory.RESPONSE_CATEGORY_INACCURATE_INFORMATION,
                ResponseCategory.RESPONSE_CATEGORY_NOT_INSIGHTFUL,
                ResponseCategory.RESPONSE_CATEGORY_HARD_TO_UNDERSTAND,
                ResponseCategory.RESPONSE_CATEGORY_POOR_ACTIONS,
                ResponseCategory.RESPONSE_CATEGORY_MISSING_INFORMATION,
                ResponseCategory.RESPONSE_CATEGORY_OTHER,
            )
    }
}
