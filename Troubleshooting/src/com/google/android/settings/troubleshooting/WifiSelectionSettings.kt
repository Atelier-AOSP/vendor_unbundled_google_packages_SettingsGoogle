/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.troubleshooting

import android.app.Activity
import android.app.Dialog
import android.app.settings.SettingsEnums
import android.content.Context
import android.content.DialogInterface
import android.content.Intent
import android.net.wifi.WifiConfiguration
import android.net.wifi.WifiManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.ResultReceiver
import android.os.UserManager
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.MutableLiveData
import androidx.preference.Preference
import androidx.preference.PreferenceCategory
import com.android.settings.R as SettingsR
import com.android.settings.core.SubSettingLauncher
import com.android.settings.dashboard.RestrictedDashboardFragment
import com.android.settings.network.InternetUpdater
import com.android.settings.network.WifiSwitchPreferenceController
import com.android.settings.troubleshooting.TroubleshootingServiceConnection
import com.android.settings.wifi.ConfigureWifiEntryFragment
import com.android.settings.wifi.LongPressWifiEntryPreference
import com.android.settings.wifi.WifiConfigUiBase2
import com.android.settings.wifi.WifiDialog2
import com.android.settings.wifi.WifiPickerTrackerHelper
import com.android.settings.wifi.WifiUtils
import com.android.settings.wifi.details.WifiNetworkDetailsFragment
import com.android.settingslib.RestrictedLockUtils
import com.android.settingslib.RestrictedLockUtilsInternal
import com.android.settingslib.RestrictedSwitchPreference
import com.android.settingslib.widget.FooterPreference
import com.android.settingslib.widget.progressbar.R as ProgressBarR
import com.android.wifitrackerlib.WifiEntry
import com.android.wifitrackerlib.WifiPickerTracker

/**
 * Wi-Fi picker that Pixel Troubleshooting starts. It drops the current connection and turns off
 * auto-join while shown, and returns the SSID the user connects to.
 */
class WifiSelectionSettings :
    RestrictedDashboardFragment(UserManager.DISALLOW_CONFIG_WIFI),
    WifiPickerTracker.WifiPickerTrackerCallback,
    WifiDialog2.WifiDialog2Listener,
    DialogInterface.OnDismissListener,
    InternetUpdater.InternetChangeListener {

    private var wifiManager: WifiManager? = null
    private var wifiPickerTrackerHelper: WifiPickerTrackerHelper? = null
    private var wifiPickerTracker: WifiPickerTracker? = null
    private var wifiSwitchPreferenceController: WifiSwitchPreferenceController? = null
    private var wifiEntryPreferenceCategory: PreferenceCategory? = null
    private var cantFindWifiFooter: FooterPreference? = null
    private var saveListener: WifiManager.ActionListener? = null
    private var dialog: WifiDialog2? = null
    private var dialogMode: Int? = null
    private var dialogWifiEntry: WifiEntry? = null
    private var dialogWifiEntryKey: String? = null
    private var isConnectionStateClean = false
    private var isUserInitiatedConnection = false
    private var isLaunchingConfigFragment = false
    private var isViewLoading = true
    private var cachedUiStrings = Bundle()
    private var troubleshootingServiceConnection: TroubleshootingServiceConnection? = null

    private val removeLoadingRunnable = Runnable {
        if (isViewLoading) {
            setLoading(false, false)
            isViewLoading = false
        }
    }

    private val troubleshootingReceiver =
        object : ResultReceiver(Handler(Looper.getMainLooper())) {
            override fun onReceiveResult(resultCode: Int, resultData: Bundle?) {
                super.onReceiveResult(resultCode, resultData)
                Log.i(TAG, "onReceiveResult")
                val uiInfo =
                    troubleshootingServiceConnection
                        ?.diagnosticUiInfos
                        ?.get(FUNCTION_ACTIVE_WIFI_CONNECTION)
                if (uiInfo == null || uiInfo.isEmpty) {
                    Log.w(TAG, "No UI info for wifi selection")
                    return
                }
                Log.i(TAG, "UI info for wifi selection: $uiInfo")
                updateUiStrings(uiInfo)
                cachedUiStrings = uiInfo
            }
        }

    override fun getMetricsCategory() = SettingsEnums.TROUBLESHOOTING_WIFI_SELECTION

    override fun getPreferenceScreenResId() = R.xml.wifi_selection_settings

    override fun getLogTag() = TAG

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setPinnedHeaderView(ProgressBarR.layout.progress_header)
        setProgressBarVisible(false)
        if (wifiManager != null) {
            Log.i(TAG, "WifiManager is available")
            setLoading(true, false)
            isViewLoading = true
        }
    }

    override fun onAttach(context: Context) {
        super.onAttach(context)
        if (wifiManager == null) {
            wifiManager = context.getSystemService(WifiManager::class.java)
            if (wifiManager == null) {
                Log.w(TAG, "WifiManager is null, failed to start system service")
            }
        }
    }

    override fun onStart() {
        super.onStart()
        Log.i(TAG, "isConnectionStateClean: $isConnectionStateClean")
        if (!isConnectionStateClean) {
            wifiManager?.disconnect()
            Log.i(TAG, "Requested disconnect from network")
        }
        wifiManager?.allowAutojoinGlobal(false)
        Log.i(TAG, "Auto-join disabled")
        if (isViewLoading) {
            val delayMillis =
                if (wifiManager?.isWifiEnabled == true) {
                    LOADING_DELAY_WIFI_ENABLED_MS
                } else {
                    LOADING_DELAY_WIFI_DISABLED_MS
                }
            view?.postDelayed(removeLoadingRunnable, delayMillis)
        }
    }

    override fun onStop() {
        if (!isLaunchingConfigFragment) {
            isConnectionStateClean = false
            isUserInitiatedConnection = false
            wifiManager?.allowAutojoinGlobal(true)
        }
        isLaunchingConfigFragment = false
        view?.removeCallbacks(removeLoadingRunnable)
        super.onStop()
    }

    override fun onDestroy() {
        super.onDestroy()
    }

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        super.onActivityCreated(savedInstanceState)
        if (wifiManager != null) {
            wifiPickerTrackerHelper = context?.let {
                WifiPickerTrackerHelper(settingsLifecycle, it, this)
            }
            wifiPickerTracker = wifiPickerTrackerHelper?.wifiPickerTracker
            if (wifiPickerTracker == null) {
                Log.w(TAG, "wifiPickerTracker is null")
            }
        }
        saveListener =
            object : WifiManager.ActionListener {
                override fun onSuccess() {}

                override fun onFailure(reason: Int) {
                    activity?.let {
                        Toast.makeText(
                                it,
                                SettingsR.string.wifi_failed_save_message,
                                Toast.LENGTH_SHORT,
                            )
                            .show()
                    }
                }
            }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        Log.i(TAG, "onActivityResult, requestCode: $requestCode, resultCode: $resultCode")
        super.onActivityResult(requestCode, resultCode, data)
        if (wifiManager == null) {
            Log.w(TAG, "WifiManager is null")
            return
        }
        if (requestCode != CONFIG_NETWORK_REQUEST || resultCode != Activity.RESULT_OK) return
        val config =
            data?.getParcelableExtra(
                ConfigureWifiEntryFragment.NETWORK_CONFIG_KEY,
                WifiConfiguration::class.java,
            ) ?: return
        Log.i(TAG, "Connecting to wifi")
        wifiManager?.connect(config, WifiConnectActionListener())
    }

    override fun onCreate(icicle: Bundle?) {
        super.onCreate(icicle)
        Log.i(TAG, "onCreate")
        addWifiSwitchPreferenceController()
        addWifiEntryPreferenceCategory()
        addCantFindWifiFooterPreference()
        setUpWifiSwitchPreference()
        icicle?.getBundle(KEY_CACHED_UI_STRINGS)?.let {
            if (!it.isEmpty) {
                cachedUiStrings = it
                updateUiStrings(it)
            }
        }
        troubleshootingServiceConnection =
            TroubleshootingServiceConnection(
                    hashMapOf(FUNCTION_ACTIVE_WIFI_CONNECTION to troubleshootingReceiver)
                )
                .apply {
                    serviceConnectionListener =
                        TroubleshootingServiceConnection.ServiceConnectionListener { isConnected ->
                            Log.i(TAG, "isConnected: $isConnected")
                            if (!isConnected) return@ServiceConnectionListener
                            val uiInfo =
                                troubleshootingServiceConnection
                                    ?.diagnosticUiInfos
                                    ?.get(FUNCTION_ACTIVE_WIFI_CONNECTION)
                                    ?: return@ServiceConnectionListener
                            Log.i(TAG, "Keys: ${uiInfo.keySet()}")
                            updateUiStrings(uiInfo)
                            cachedUiStrings = uiInfo
                        }
                }
    }

    override fun onResume() {
        Log.i(TAG, "onResume")
        super.onResume()
        if (!cachedUiStrings.isEmpty) {
            updateUiStrings(cachedUiStrings)
            return
        }
        val context = context ?: return
        if (troubleshootingServiceConnection?.isTroubleshootingServiceExists(context) == true) {
            Log.i(TAG, "Troubleshooting service exists, binding service")
            troubleshootingServiceConnection?.bindService(context)
        } else {
            Log.w(TAG, "Troubleshooting service does not exist")
        }
    }

    override fun onPause() {
        Log.i(TAG, "onPause")
        super.onPause()
        val context = context ?: return
        Log.i(TAG, "onPause, unbinding service")
        troubleshootingServiceConnection?.unbindService(context)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (!cachedUiStrings.isEmpty) {
            outState.putBundle(KEY_CACHED_UI_STRINGS, cachedUiStrings)
        }
    }

    override fun onWifiStateChanged() {
        Log.i(TAG, "onWifiStateChanged")
        if (isFinishingOrDestroyed) return
        val tracker = wifiPickerTracker ?: return
        Log.i(TAG, "onWifiStateChanged: ${tracker.wifiState}")
        updateFooterPreference(tracker.wifiState == WifiManager.WIFI_STATE_ENABLED)
        when (tracker.wifiState) {
            WifiManager.WIFI_STATE_DISABLING -> clearWifiEntryPreferences()
            WifiManager.WIFI_STATE_DISABLED -> {
                clearWifiEntryPreferences()
                setProgressBarVisible(false)
            }
            WifiManager.WIFI_STATE_ENABLING -> {
                clearWifiEntryPreferences()
                setProgressBarVisible(true)
            }
            WifiManager.WIFI_STATE_ENABLED -> {
                wifiManager?.allowAutojoinGlobal(false)
                updateWifiEntryPreferences()
            }
        }
    }

    override fun onWifiEntriesChanged(reason: Int) {
        if (isFinishingOrDestroyed) return
        updateWifiEntryPreferences()
        val connectedEntry = wifiPickerTracker?.connectedWifiEntry
        if (
            connectedEntry == null ||
                connectedEntry.connectedState == WifiEntry.CONNECTED_STATE_DISCONNECTED
        ) {
            isConnectionStateClean = true
            Log.i(TAG, "Connection state is now clean")
        }
        if (
            connectedEntry?.connectedState == WifiEntry.CONNECTED_STATE_CONNECTED &&
                isConnectionStateClean &&
                isUserInitiatedConnection
        ) {
            val ssid = connectedEntry.ssid
            Log.i(TAG, "Connected to $ssid")
            val result = Intent().putExtra(EXTRA_START_CONNECTED_SSID, ssid)
            activity?.setResult(Activity.RESULT_OK, result)
            Log.i(TAG, "Finishing activity")
            activity?.finish()
        }
        if (reason == WifiPickerTracker.WIFI_ENTRIES_CHANGED_REASON_SCAN_RESULTS) {
            setProgressBarVisible(false)
        }
    }

    override fun onNumSavedNetworksChanged() {
        Log.i(TAG, "onNumSavedNetworksChanged")
    }

    override fun onNumSavedSubscriptionsChanged() {
        Log.i(TAG, "onNumSavedSubscriptionsChanged")
    }

    override fun onScanRequested() {
        setProgressBarVisible(true)
    }

    override fun onPreferenceTreeClick(preference: Preference): Boolean {
        Log.i(TAG, "onPreferenceTreeClick")
        if (preference.fragment != null) {
            return super.onPreferenceTreeClick(preference)
        }
        if (preference is LongPressWifiEntryPreference) {
            onSelectedWifiPreferenceClick(preference)
            return true
        }
        return super.onPreferenceTreeClick(preference)
    }

    override fun onCreateDialog(dialogId: Int): Dialog? {
        if (dialogMode == null) {
            Log.w(TAG, "dialogMode is null")
        }
        if (dialogId == WIFI_DIALOG_ID) {
            dialog = dialogMode?.let { mode ->
                WifiDialog2(requireContext(), this, dialogWifiEntry, mode)
            }
            return dialog
        }
        return super.onCreateDialog(dialogId)
    }

    override fun onDialogShowing() {
        super.onDialogShowing()
        setOnDismissListener(this)
    }

    override fun onDismiss(dialog: DialogInterface) {
        this.dialog = null
        dialogWifiEntry = null
        dialogWifiEntryKey = null
    }

    override fun onSubmit(dialog: WifiDialog2) {
        Log.i(TAG, "onSubmit")
        if (wifiManager == null) {
            Log.w(TAG, "WifiManager is null")
            return
        }
        val mode = dialog.getMode()
        val config = dialog.getController().config
        val wifiEntry = dialog.wifiEntry
        if (mode == WifiConfigUiBase2.MODE_MODIFY) {
            if (config == null) {
                Toast.makeText(
                        context,
                        SettingsR.string.wifi_failed_save_message,
                        Toast.LENGTH_SHORT,
                    )
                    .show()
            } else {
                wifiManager?.save(config, saveListener)
            }
        } else if (
            mode == WifiConfigUiBase2.MODE_CONNECT ||
                (mode == WifiConfigUiBase2.MODE_VIEW && wifiEntry?.canConnect() == true)
        ) {
            if (config == null) {
                wifiEntry?.let { connect(it, editIfNoConfig = false, fullScreenEdit = false) }
            } else {
                wifiManager?.connect(config, WifiConnectActionListener())
            }
        }
    }

    private fun addWifiSwitchPreferenceController() {
        if (wifiManager == null) {
            Log.w(TAG, "WifiManager is null")
            return
        }
        val controller =
            wifiSwitchPreferenceController
                ?: WifiSwitchPreferenceController(context, settingsLifecycle).also {
                    wifiSwitchPreferenceController = it
                }
        controller.displayPreference(preferenceScreen)
    }

    private fun setUpWifiSwitchPreference() {
        findPreference<RestrictedSwitchPreference>(KEY_WIFI_TOGGLE)
            ?.checkRestrictionAndSetDisabled(UserManager.DISALLOW_CHANGE_WIFI_STATE)
    }

    private fun onSelectedWifiPreferenceClick(preference: LongPressWifiEntryPreference) {
        Log.d(TAG, "onSelectedWifiPreferenceClick")
        val wifiEntry = preference.wifiEntry
        isUserInitiatedConnection = true
        if (wifiEntry.shouldEditBeforeConnect()) {
            launchConfigNewNetworkFragment(wifiEntry)
        } else if (wifiEntry.canConnect()) {
            connect(wifiEntry, editIfNoConfig = true, fullScreenEdit = true)
        }
    }

    private fun connect(wifiEntry: WifiEntry, editIfNoConfig: Boolean, fullScreenEdit: Boolean) {
        wifiEntry.connect(WifiEntryConnectCallback(wifiEntry, editIfNoConfig, fullScreenEdit, this))
    }

    private fun launchConfigNewNetworkFragment(wifiEntry: WifiEntry) {
        Log.d(TAG, "launchConfigNewNetworkFragment")
        isLaunchingConfigFragment = true
        val bundle = Bundle()
        bundle.putString(WifiNetworkDetailsFragment.KEY_CHOSEN_WIFIENTRY_KEY, wifiEntry.key)
        SubSettingLauncher(context)
            .setTitleText(wifiEntry.title)
            .setDestination(ConfigureWifiEntryFragment::class.java.name)
            .setArguments(bundle)
            .setSourceMetricsCategory(metricsCategory)
            .setResultListener(this, CONFIG_NETWORK_REQUEST)
            .launch()
    }

    private fun addWifiEntryPreferenceCategory() {
        wifiEntryPreferenceCategory = findPreference(KEY_WIFI_ENTRIES)
        if (wifiEntryPreferenceCategory == null) {
            Log.d(TAG, "wifiEntryPreferenceCategory is null")
        }
    }

    private fun addCantFindWifiFooterPreference() {
        Log.i(TAG, "addCantFindWifiFooterPreference")
        cantFindWifiFooter = findPreference(KEY_FOOTER)
        if (cantFindWifiFooter == null) {
            Log.d(TAG, "cantFindMyWifiFooter is null")
        }
    }

    private fun updateFooterPreference(isVisible: Boolean) {
        cantFindWifiFooter?.isVisible = isVisible
        Log.i(TAG, "cantFindWifiFooter is visible: $isVisible")
    }

    private fun updateWifiEntryPreferences() {
        if (activity == null || view == null) return
        val tracker = wifiPickerTracker ?: return
        if (tracker.wifiState != WifiManager.WIFI_STATE_ENABLED) return
        wifiEntryPreferenceCategory?.isVisible = true
        cacheRemoveAllPrefs(wifiEntryPreferenceCategory)
        var index = 0
        val connectedEntry = wifiPickerTracker?.connectedWifiEntry
        if (connectedEntry != null) {
            Log.i(TAG, "Has connected entry: $connectedEntry")
            val pref = LongPressWifiEntryPreference(prefContext, connectedEntry, this)
            pref.key = connectedEntry.key
            pref.order = index++
            pref.refresh()
            wifiEntryPreferenceCategory?.addPreference(pref)
            pref.setOnPreferenceClickListener {
                if (connectedEntry.canSignIn()) {
                    connectedEntry.signIn {}
                }
                true
            }
        }
        wifiPickerTracker?.wifiEntries?.forEach { wifiEntry ->
            if (wifiEntry == connectedEntry) return@forEach
            val key = wifiEntry.key
            var pref = getCachedPreference(key) as? LongPressWifiEntryPreference
            if (pref != null && pref.wifiEntry == wifiEntry) {
                pref.order = index++
            } else {
                removePreference(key)
                pref = LongPressWifiEntryPreference(prefContext, wifiEntry, this)
                pref.key = key
                pref.order = index++
                pref.refresh()
            }
            wifiEntryPreferenceCategory?.addPreference(pref)
            pref.setOnPreferenceClickListener {
                Log.i(TAG, "setOnPreferenceClickListener for $key")
                onSelectedWifiPreferenceClick(it as LongPressWifiEntryPreference)
                true
            }
        }
        removeCachedPrefs(wifiEntryPreferenceCategory)
    }

    private fun clearWifiEntryPreferences() {
        Log.d(TAG, "clearWifiEntryPreferences")
        wifiEntryPreferenceCategory?.removeAll()
        wifiEntryPreferenceCategory?.isVisible = false
    }

    private fun setProgressBarVisible(visible: Boolean) {
        showPinnedHeader(visible)
    }

    private fun showDialog(wifiEntry: WifiEntry, dialogMode: Int) {
        if (
            WifiUtils.isNetworkLockedDown(activity, wifiEntry.wifiConfiguration) &&
                wifiEntry.connectedState == WifiEntry.CONNECTED_STATE_CONNECTED
        ) {
            RestrictedLockUtils.sendShowAdminSupportDetailsIntent(
                activity,
                RestrictedLockUtilsInternal.getDeviceOwner(activity),
            )
            return
        }
        if (dialog != null) {
            removeDialog(WIFI_DIALOG_ID)
            dialog = null
        }
        dialogWifiEntry = wifiEntry
        dialogWifiEntryKey = wifiEntry.key
        this.dialogMode = dialogMode
        showDialog(WIFI_DIALOG_ID)
    }

    private fun updateUiStrings(bundle: Bundle) {
        Log.i(TAG, "updateUiStrings with bundle: $bundle")
        bundle.getString(KEY_SCREEN_TITLE)?.let { title ->
            Log.i(TAG, "updateUiStrings, title: $title")
            activity?.title = title
        }
        findPreference<RestrictedSwitchPreference>(KEY_WIFI_TOGGLE)?.let { wifiSwitch ->
            bundle.getString(KEY_TOGGLE_TITLE)?.let { title ->
                Log.i(TAG, "updateUiStrings, wifiSwitchPreference title: $title")
                wifiSwitch.title = title
            }
            bundle.getString(KEY_TOGGLE_SUMMARY_OFF)?.let { summaryOff ->
                Log.i(TAG, "updateUiStrings, wifiSwitchPreference summaryOff: $summaryOff")
                wifiSwitch.summaryOff = summaryOff
            }
        }
        if (wifiEntryPreferenceCategory != null) {
            bundle.getString(KEY_CATEGORY_TITLE)?.let { title ->
                Log.i(TAG, "updateUiStrings, category title: $title")
                findPreference<PreferenceCategory>(KEY_WIFI_ENTRIES)?.title = title
            }
        }
        if (cantFindWifiFooter != null) {
            bundle.getString(KEY_FOOTER_TITLE)?.let { title ->
                Log.i(TAG, "updateUiStrings, footer title: $title")
                findPreference<FooterPreference>(KEY_FOOTER)?.setLearnMoreText(title)
            }
        }
    }

    private inner class WifiEntryConnectCallback(
        private val wifiEntry: WifiEntry,
        private val editIfNoConfig: Boolean,
        private val fullScreenEdit: Boolean,
        lifecycleOwner: LifecycleOwner,
    ) : WifiEntry.ConnectCallback {
        private val connectStatus = MutableLiveData<Int>()

        init {
            connectStatus.observe(lifecycleOwner) { handleConnectResult(it) }
        }

        override fun onConnectResult(status: Int) {
            Log.i(TAG, "onConnectResult, status: $status")
            connectStatus.postValue(status)
        }

        private fun handleConnectResult(status: Int) {
            if (status != WifiEntry.ConnectCallback.CONNECT_STATUS_FAILURE_NO_CONFIG) return
            Log.w(TAG, "No config for wifi connect")
            if (!editIfNoConfig) return
            if (fullScreenEdit) {
                launchConfigNewNetworkFragment(wifiEntry)
            } else {
                showDialog(wifiEntry, WifiConfigUiBase2.MODE_CONNECT)
            }
        }
    }

    private inner class WifiConnectActionListener : WifiManager.ActionListener {
        override fun onSuccess() {}

        override fun onFailure(reason: Int) {
            Log.w(TAG, "Attempt to connect to Wi-Fi failed")
            activity?.setResult(RESULT_CONNECT_FAILED)
            activity?.finish()
        }
    }

    companion object {
        private const val TAG = "WifiSelectionSettings"
        private const val KEY_WIFI_TOGGLE = "main_toggle_wifi"
        private const val KEY_WIFI_ENTRIES = "wifi_entries"
        private const val KEY_FOOTER = "pref_wifi_selection_screen_footer_key"
        private const val KEY_CACHED_UI_STRINGS = "key_cached_ui_strings"
        private const val EXTRA_START_CONNECTED_SSID = "EXTRA_START_CONNECTED_SSID"
        private const val FUNCTION_ACTIVE_WIFI_CONNECTION = "active_wifi_connection"
        private const val KEY_SCREEN_TITLE = "key_wifi_selection_screen_title"
        private const val KEY_TOGGLE_TITLE = "key_wifi_selection_toggle_title"
        private const val KEY_TOGGLE_SUMMARY_OFF = "key_wifi_selection_toggle_summary_off"
        private const val KEY_CATEGORY_TITLE = "key_wifi_selection_category_title"
        private const val KEY_FOOTER_TITLE = "key_wifi_selection_footer_title"
        // Same values as NetworkProviderSettings' WIFI_DIALOG_ID and CONFIG_NETWORK_REQUEST.
        private const val WIFI_DIALOG_ID = 1
        private const val CONFIG_NETWORK_REQUEST = 3
        private const val RESULT_CONNECT_FAILED = 2 // ???
        private const val LOADING_DELAY_WIFI_ENABLED_MS = 1000L // ???
        private const val LOADING_DELAY_WIFI_DISABLED_MS = 100L // ???
    }
}
