/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.warranty

import android.content.Context
import android.os.SystemProperties
import com.android.settings.core.BasePreferenceController
import com.google.android.settings.R

/** Shows the Limited Warranty entry when a warranty overlay and a warranty SKU are present. */
class WarrantyPreferenceController
@JvmOverloads
constructor(
    private val context: Context,
    preferenceKey: String,
    private val sku: () -> String = { SystemProperties.get(PROPERTY_WARRANTY_SKU) },
) : BasePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus() =
        if (isLimitedWarrantyEnabled()) AVAILABLE else UNSUPPORTED_ON_DEVICE

    private fun isLimitedWarrantyEnabled(): Boolean {
        val overlayPackage =
            context.resources.getString(R.string.config_limited_warranty_overlay_package_name)
        return overlayPackage.isNotBlank() && sku().isNotBlank()
    }

    private companion object {
        const val PROPERTY_WARRANTY_SKU = "ro.boot.warranty.sku"
    }
}
