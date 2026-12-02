/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn

import android.content.Context
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.ViewGroup
import android.widget.ImageView
import androidx.preference.Preference
import androidx.preference.PreferenceViewHolder
import com.android.settingslib.widget.GroupSectionDividerMixin
import com.android.settingslib.widget.theme.R as ThemeR

class CustomizedZeroStatePreference
@JvmOverloads
constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
    defStyleRes: Int = 0,
) : Preference(context, attrs, defStyleAttr, defStyleRes), GroupSectionDividerMixin {

    private val iconTint = context.getColor(ThemeR.color.settingslib_materialColorPrimary)
    private var layoutHeight = ViewGroup.LayoutParams.WRAP_CONTENT
    private var tintedIcon: Drawable? = null

    init {
        isSelectable = false
        layoutResource = R.layout.customized_zero_state_preference
        applyColorFilterToIcon()
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        holder.isDividerAllowedBelow = false
        holder.isDividerAllowedAbove = false
        holder.itemView.isFocusable = false
        holder.itemView.isClickable = false
        holder.itemView.layoutParams.height = layoutHeight
        (holder.findViewById(android.R.id.icon) as? ImageView)?.setImageDrawable(tintedIcon ?: icon)
    }

    override fun setIcon(iconResId: Int) {
        super.setIcon(iconResId)
        applyColorFilterToIcon()
    }

    private fun applyColorFilterToIcon() {
        icon?.let {
            tintedIcon =
                it.mutate().apply {
                    colorFilter = PorterDuffColorFilter(iconTint, PorterDuff.Mode.SRC_IN)
                }
        }
    }
}
