/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.emoney

import android.app.settings.SettingsEnums
import android.content.Context
import android.content.Intent
import android.text.TextUtils
import android.util.Log
import androidx.activity.result.ActivityResult
import androidx.activity.result.ActivityResultCallback
import androidx.activity.result.ActivityResultCaller
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.VisibleForTesting
import androidx.fragment.app.Fragment
import androidx.preference.Preference
import com.android.settings.core.BasePreferenceController
import com.android.settings.overlay.FeatureFactory.Companion.featureFactory
import com.android.settingslib.core.instrumentation.MetricsFeatureProvider
import com.google.android.settings.i18n.EmoneyUtils

class EmoneyPreferenceController(context: Context, preferenceKey: String) :
    BasePreferenceController(context, preferenceKey) {

    @VisibleForTesting var emoneyLauncher: ActivityResultLauncher<Intent>? = null

    var metricsFeatureProvider: MetricsFeatureProvider = featureFactory.metricsFeatureProvider

    @VisibleForTesting
    val onActivityResultCallback: (ActivityResult) -> Unit = { result ->
        Log.i(TAG, "result:${result.resultCode}, $result")
        metricsFeatureProvider.action(
            mContext,
            SettingsEnums.ACTION_ERASE_EMONEY_SERVICES_RESULT,
            result.resultCode,
        )
    }

    private var registrar: ActivityResultRegistrar? = null

    interface ActivityResultRegistrar {
        fun <I, O> registerForActivityResult(
            contract: ActivityResultContract<I, O>,
            callback: ActivityResultCallback<O>,
        ): ActivityResultLauncher<I>
    }

    private class DefaultRegistrar(private val caller: ActivityResultCaller) :
        ActivityResultRegistrar {
        override fun <I, O> registerForActivityResult(
            contract: ActivityResultContract<I, O>,
            callback: ActivityResultCallback<O>,
        ): ActivityResultLauncher<I> = caller.registerForActivityResult(contract, callback)
    }

    fun setActivityResultRegistrar(registrar: ActivityResultRegistrar) {
        this.registrar = registrar
    }

    fun setFragment(fragment: Fragment) {
        val registrar = registrar ?: DefaultRegistrar(fragment)
        emoneyLauncher =
            registrar.registerForActivityResult(
                ActivityResultContracts.StartActivityForResult(),
                onActivityResultCallback,
            )
    }

    override fun handlePreferenceTreeClick(preference: Preference): Boolean {
        if (!TextUtils.equals(preference.key, preferenceKey)) {
            return false
        }
        emoneyLauncher?.launch(EmoneyUtils.EMONEY_INTENT)
        metricsFeatureProvider.action(mContext, SettingsEnums.ACTION_ERASE_EMONEY_SERVICES)
        return true
    }

    override fun getAvailabilityStatus(): Int {
        val isAdmin = EmoneyUtils.isAdminUser(mContext)
        Log.d(TAG, "isAdmin:$isAdmin")
        if (EmoneyUtils.isOkAppVersionSufficient(mContext) && isAdmin) {
            val packageManager = mContext.packageManager
            if (
                packageManager.resolveContentProvider(
                    "com.google.android.apps.pixel.countrydetectionproxy",
                    0,
                ) == null
            ) {
                Log.d(TAG, "Authority could not be resolved")
                return AVAILABLE
            }
            if (EmoneyUtils.isDeviceInJapan(mContext)) {
                return AVAILABLE
            }
        }
        return CONDITIONALLY_UNAVAILABLE
    }

    companion object {
        private const val TAG = "EmoneyPreferenceController"
    }
}
