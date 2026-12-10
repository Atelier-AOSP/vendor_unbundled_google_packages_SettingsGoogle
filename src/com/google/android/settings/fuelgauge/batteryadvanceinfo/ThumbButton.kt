/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge.batteryadvanceinfo

import android.content.Context
import android.util.AttributeSet
import android.widget.ImageButton
import androidx.core.content.res.ResourcesCompat
import com.android.settings.R

/** Thumb up or thumb down feedback button of a battery usage summary. */
class ThumbButton @JvmOverloads constructor(context: Context?, attrs: AttributeSet? = null) :
    ImageButton(context, attrs) {

    private var isThumbUpButton = true

    fun setIsThumbUpButton(isThumbUpButton: Boolean) {
        this.isThumbUpButton = isThumbUpButton
    }

    fun updateDrawable(isSelected: Boolean) {
        val drawableResId =
            when {
                isThumbUpButton && isSelected -> R.drawable.ic_battery_tips_thumb_up_filled
                isThumbUpButton && !isSelected -> R.drawable.ic_battery_tips_thumb_up
                !isThumbUpButton && isSelected -> R.drawable.ic_battery_tips_thumb_down_filled
                else -> R.drawable.ic_battery_tips_thumb_down
            }
        setImageDrawable(
            ResourcesCompat.getDrawable(context.resources, drawableResId, context.theme)
        )
    }
}
