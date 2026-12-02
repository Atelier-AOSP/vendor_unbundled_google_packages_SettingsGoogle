/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.display.comfortfilters.ui

import android.content.Context
import android.util.AttributeSet
import com.android.settingslib.widget.SliderPreference
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.floor

class ComfortFiltersSliderPreference
@JvmOverloads
constructor(context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0) :
    SliderPreference(context, attrs, defStyleAttr) {

    private var mLocale: Locale? = null
    private var mNumberFormat: NumberFormat? = null

    override fun setValue(value: Int) {
        super.setValue(value)
        updateStateDescription(value)
    }

    private fun updateStateDescription(value: Int) {
        formatStateDescription(value)?.let { setSliderStateDescription(it) }
    }

    private fun formatStateDescription(value: Int): CharSequence? {
        val locale = context.resources.configuration.locales[0]
        if (mLocale == null || mLocale != locale) {
            mLocale = locale
            if (locale != null) {
                mNumberFormat = NumberFormat.getPercentInstance(locale)
            }
        }
        return mNumberFormat?.format(getPercent(value.toFloat()))
    }

    private fun getPercent(value: Float): Double {
        val minValue = min.toFloat()
        val range = max.toFloat() - minValue
        if (range <= 0f) {
            return 0.0
        }
        return floor(((value - minValue) / range).coerceIn(0f, 1f) * 100f).toDouble() / 100.0
    }
}
