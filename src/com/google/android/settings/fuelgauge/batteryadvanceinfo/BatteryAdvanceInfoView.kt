/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge.batteryadvanceinfo

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.LinearLayout
import android.widget.TextView
import com.google.android.settings.R

/** One bulleted line of a battery usage summary. */
class BatteryAdvanceInfoView
@JvmOverloads
constructor(context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0) :
    LinearLayout(context, attrs, defStyleAttr) {

    private val textView: TextView by lazy { findViewById(R.id.description_textview) }

    init {
        LayoutInflater.from(context).inflate(R.layout.battery_advance_info_view, this)
    }

    fun setDescription(description: String) {
        textView.text = description
        visibility = VISIBLE
    }

    fun reset() {
        textView.text = ""
        visibility = GONE
    }
}
