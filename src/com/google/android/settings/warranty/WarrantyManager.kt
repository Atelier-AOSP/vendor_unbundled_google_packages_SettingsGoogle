/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.warranty

import android.content.Context
import android.icu.text.Collator
import android.os.SystemProperties
import android.util.Log
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import org.json.JSONTokener

/** Loads the warranties of this device's SKU from the warranty mapping table. */
class WarrantyManager
@JvmOverloads
constructor(
    private val context: Context,
    private val warrantyMappingSupplier: () -> String? = {
        WarrantyUtils.readRawFile(context, WARRANTY_MAPPING_FILE)
    },
) {

    /** Returns the warranties sorted by their display name. */
    fun getWarrantyInfos(): List<WarrantyInfo> {
        val sku = SystemProperties.get(PROPERTY_WARRANTY_SKU)
        if (sku.isBlank()) {
            Log.e(TAG, "There is no warranty sku in system property.")
            return emptyList()
        }
        val warrantyInfos =
            try {
                loadWarrantyInfos(sku)
            } catch (e: JSONException) {
                Log.e(TAG, "Initial warranties failed.", e)
                return emptyList()
            }
        if (warrantyInfos.isEmpty()) {
            Log.e(TAG, "Can not find any warranties.")
        }
        return warrantyInfos.sortedWithCollatorBy { it.displayName }
    }

    private fun loadWarrantyInfos(sku: String): List<WarrantyInfo> {
        val mapping = warrantyMappingSupplier()
        if (mapping.isNullOrBlank()) {
            Log.e(TAG, "Invalid mapping table.")
            return emptyList()
        }
        val warranties = (JSONTokener(mapping).nextValue() as JSONObject).getJSONArray(sku)
        return (0 until warranties.length())
            .map { warranties.getJSONArray(it) }
            .mapNotNull { buildWarrantyInfo(it) }
    }

    // Each entry is "<country>_<gpn>" or "<country>_<language>_<gpn>".
    private fun buildWarrantyInfo(entry: JSONArray): WarrantyInfo? {
        if (entry.length() < 1) return null
        val parts = entry.getString(0).split(SEPARATOR)
        return when (parts.size) {
            3 -> WarrantyInfo(context, parts[0], parts[1], parts[2])
            2 -> WarrantyInfo(context, parts[0], null, parts[1])
            else -> null
        }
    }

    companion object {
        private const val TAG = "WarrantyManager"
        private const val PROPERTY_WARRANTY_SKU = "ro.boot.warranty.sku"
        private const val WARRANTY_MAPPING_FILE = "warranty_mapping"
        private const val SEPARATOR = "_"
    }
}

private inline fun <T> List<T>.sortedWithCollatorBy(crossinline selector: (T) -> String?): List<T> {
    val collator = Collator.getInstance().freeze()
    return map { it to collator.getCollationKey(selector(it)) }
        .sortedBy { it.second }
        .map { it.first }
}
