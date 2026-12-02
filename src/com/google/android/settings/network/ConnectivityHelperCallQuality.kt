/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.network

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.booleanResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.android.settingslib.spa.framework.theme.SettingsDimension
import com.android.settingslib.spa.widget.preference.SwitchPreference
import com.android.settingslib.spa.widget.preference.SwitchPreferenceModel
import com.android.settingslib.spa.widget.ui.AnnotatedText
import com.android.settingslib.spa.widget.ui.Category
import com.android.settingslib.spa.widget.ui.Footer
import com.android.settingslib.spa.widget.ui.SettingsBody
import com.android.settingslib.spa.widget.ui.SettingsIcon
import com.google.android.settings.R
import kotlinx.coroutines.launch

/** Compose section rendering Connectivity Helper call-quality and D2D toggles. */
@Composable
fun ConnectivityHelperCallQualityImpl(
    callQualityDefaultValue: Boolean =
        booleanResource(R.bool.config_connectivity_helper_call_quality_default_value),
    callQualityDeviceSupport: Boolean =
        booleanResource(R.bool.config_show_connectivity_helper_call_quality),
    deviceToDeviceDefaultValue: Boolean =
        booleanResource(R.bool.config_connectivity_helper_d2d_default_value),
    deviceToDeviceDeviceSupport: Boolean =
        booleanResource(R.bool.config_show_connectivity_helper_d2d),
    connectivityHelperRepository: ConnectivityHelperRepository =
        ConnectivityHelperRepository(
            LocalContext.current,
            callQualityDefaultValue,
            deviceToDeviceDefaultValue,
        ),
) {
    val result =
        remember(connectivityHelperRepository) {
                connectivityHelperRepository.connectivityHelperFlow()
            }
            .collectAsStateWithLifecycle(initialValue = null)
            .value ?: return

    val isCallQualityAvailable =
        rememberSaveable(result) { callQualityDeviceSupport && result.isFeatureEnabled }
    val callQualityState =
        rememberSaveable(result) { mutableStateOf(result.callQualityFeatureState) }
    val isDeviceToDeviceAvailable =
        rememberSaveable(result) { deviceToDeviceDeviceSupport && result.isFeatureEnabled }
    val deviceToDeviceState =
        rememberSaveable(result) { mutableStateOf(result.deviceToDeviceFeatureState) }

    val callQualitySummary = stringResource(R.string.connectivity_helper_call_quality_summary)
    val deviceToDeviceSummary = stringResource(R.string.connectivity_helper_d2d_summary)

    if (!isCallQualityAvailable) {
        return
    }

    val coroutineScope = rememberCoroutineScope()
    Category(title = stringResource(R.string.connectivity_helper_call_quality_category)) {
        SwitchPreference(
            object : SwitchPreferenceModel {
                override val title = stringResource(R.string.connectivity_helper_call_quality_title)
                override val summary = { callQualitySummary }
                override val icon =
                    @Composable {
                        SettingsIcon(
                            ImageVector.vectorResource(
                                R.drawable.ic_connectivity_helper_call_quality
                            )
                        )
                    }
                override val checked = { callQualityState.value }
                override val onCheckedChange: (Boolean) -> Unit = { newChecked ->
                    coroutineScope.launch {
                        if (connectivityHelperRepository.setCallQualitySettingsValue(newChecked)) {
                            callQualityState.value = newChecked
                        }
                    }
                }
            }
        )
        if (isDeviceToDeviceAvailable) {
            SwitchPreference(
                object : SwitchPreferenceModel {
                    override val title = stringResource(R.string.connectivity_helper_d2d_title)
                    override val summary = { deviceToDeviceSummary }
                    override val checked = { deviceToDeviceState.value }
                    override val onCheckedChange: (Boolean) -> Unit = { newChecked ->
                        coroutineScope.launch {
                            if (
                                connectivityHelperRepository.setDeviceToDeviceSettingsValue(
                                    newChecked
                                )
                            ) {
                                deviceToDeviceState.value = newChecked
                            }
                        }
                    }
                }
            )
        }
        Footer {
            SettingsBody(stringResource(R.string.connectivity_helper_footnote))
            Spacer(Modifier.height(SettingsDimension.itemPaddingVertical))
            AnnotatedText(R.string.learnMore_help_url_connectivity_helper)
        }
    }
}
