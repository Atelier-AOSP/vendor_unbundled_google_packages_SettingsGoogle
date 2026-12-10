/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.system.lights.color

import android.content.Context
import android.graphics.Color
import android.provider.ContactsContract
import androidx.annotation.StringRes
import com.google.android.settings.R

/** Light color offered by the picker, named after a `ContactsContract` contact color. */
data class ConfigColor(val name: String, val colorInt: Int)

/** Reads the light colors the framework maps contact colors to. */
open class LightAnimationColorProvider(private val context: Context) {

    open val colorList: List<ConfigColor> by lazy { readColorList() }

    private fun readColorList(): List<ConfigColor> {
        val resources = context.resources
        val id =
            resources.getIdentifier(
                "config_notificationPriorityLightColorsMap",
                "array",
                ANDROID_PACKAGE,
            )
        val colors = mutableListOf<ConfigColor>()
        if (id != 0) {
            for (entry in resources.getStringArray(id)) {
                val parts = entry.split(",")
                if (parts.size == 2) {
                    try {
                        colors.add(ConfigColor(parts[0], Color.parseColor(parts[1])))
                    } catch (e: IllegalArgumentException) {}
                }
            }
        }
        return colors
    }

    @StringRes
    open fun getContentDescriptionResId(name: String): Int =
        ColorName.entries.find { it.name.equals(name, ignoreCase = true) }?.nameResId
            ?: R.string.light_animations_aria_none

    open fun getDefaultColor(): ConfigColor {
        val colors = colorList
        check(colors.isNotEmpty()) { "Colors list cannot be empty" }
        val id =
            context.resources.getIdentifier(
                "config_notificationPriorityLightColorDefault",
                "color",
                ANDROID_PACKAGE,
            )
        if (id != 0) {
            val color = context.getColor(id)
            return colors.find { it.colorInt == color }
                ?: ConfigColor(ContactsContract.COLOR_WHITE, color)
        }
        return colors.find { it.name.equals(ContactsContract.COLOR_WHITE, ignoreCase = true) }
            ?: DEFAULT_CONFIG_COLOR
    }

    private enum class ColorName(private val colorInt: Int, @StringRes val nameResId: Int) {
        WHITE(Color.WHITE, R.string.light_animations_aria_color_white),
        RED(Color.RED, R.string.light_animations_aria_color_red),
        BLUE(Color.BLUE, R.string.light_animations_aria_color_blue),
        GREEN(Color.GREEN, R.string.light_animations_aria_color_green),
        CYAN(Color.CYAN, R.string.light_animations_aria_color_cyan),
        PINK(0xFFEE2496.toInt(), R.string.light_animations_aria_color_pink),
        PURPLE(0xFF8465F2.toInt(), R.string.light_animations_aria_color_purple),
        YELLOW(0xFFDEA902.toInt(), R.string.light_animations_aria_color_yellow),
        TEAL(0xFF00D4A3.toInt(), R.string.light_animations_aria_color_teal),
    }

    companion object {
        private const val ANDROID_PACKAGE = "android"
        private val DEFAULT_CONFIG_COLOR = ConfigColor(ContactsContract.COLOR_WHITE, Color.WHITE)
    }
}
