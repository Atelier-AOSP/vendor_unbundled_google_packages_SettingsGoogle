/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.warranty

import android.content.Context
import android.content.res.Resources
import com.google.android.settings.R

/** Reads warranty texts from the raw resources of the warranty overlay package. */
object WarrantyUtils {
    private const val RAW_RESOURCE_TYPE = "raw"

    /** Returns the raw resource [name] as text, or null if the package does not have it. */
    @JvmStatic
    fun readRawFile(context: Context, name: String): String? {
        val packageName =
            context.resources
                .getString(R.string.config_limited_warranty_overlay_package_name)
                .ifBlank { context.packageName }
        val resources = context.packageManager.getResourcesForApplication(packageName)
        val id = resources.getIdentifier(name, RAW_RESOURCE_TYPE, packageName)
        return if (id > 0) readRawResource(resources, id) else null
    }

    private fun readRawResource(resources: Resources, id: Int): String =
        resources.openRawResource(id).bufferedReader().use { it.readText() }
}
