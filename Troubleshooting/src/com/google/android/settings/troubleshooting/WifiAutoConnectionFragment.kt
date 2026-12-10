/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.troubleshooting

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.wifi.WifiManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.ResultReceiver
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.view.accessibility.AccessibilityEvent
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.VisibleForTesting
import androidx.core.view.ViewCompat
import androidx.core.view.updateLayoutParams
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.android.settings.troubleshooting.TroubleshootingServiceConnection
import com.android.settings.wifi.WifiPickerTrackerHelper
import com.android.wifitrackerlib.WifiEntry
import com.android.wifitrackerlib.WifiPickerTracker
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Connects to the network Pixel Troubleshooting asks for, and falls back to [WifiSelectionActivity]
 * when it has no network or the connection doesn't come up in time.
 */
class WifiAutoConnectionFragment : Fragment(), WifiPickerTracker.WifiPickerTrackerCallback {
    private var ssid: String? = null
    private var wifiManager: WifiManager? = null
    private var wifiPickerTrackerHelper: WifiPickerTrackerHelper? = null
    private var wifiPickerTracker: WifiPickerTracker? = null
    private var isConnecting = false
    private var selectionActivityLaunched = false
    private var launchJob: Job? = null
    private var troubleshootingServiceConnection: TroubleshootingServiceConnection? = null

    private val launcher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            Log.i(TAG, "launcher result: $result")
            activity?.setResult(result.resultCode, result.data)
            activity?.finish()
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
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View? {
        Log.i(TAG, "onCreateView")
        if (ssid == null) {
            return View(context)
        }
        val view = inflater.inflate(R.layout.progress_loader_preference, container, false)
        view.findViewById<TextView>(R.id.progress_preference_text).text =
            context?.getString(R.string.wifi_auto_connection_text)
        view.findViewById<View>(R.id.toolbar_spacer)?.let { spacer ->
            val typedArray =
                activity?.obtainStyledAttributes(intArrayOf(android.R.attr.actionBarSize))
                    ?: return@let
            val actionBarSize = typedArray.getDimensionPixelSize(0, 0)
            spacer.updateLayoutParams { height = actionBarSize }
            typedArray.recycle()
        }
        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val textView = view.findViewById<TextView>(R.id.progress_preference_text) ?: return
        ViewCompat.setAccessibilityPaneTitle(view, textView.text)
        val contentGroup = view.findViewById<LinearLayout>(R.id.content_group) ?: return
        contentGroup.viewTreeObserver.addOnGlobalLayoutListener(
            object : ViewTreeObserver.OnGlobalLayoutListener {
                override fun onGlobalLayout() {
                    contentGroup.sendAccessibilityEvent(
                        AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUSED
                    )
                    Log.i(TAG, "Requested accessibility focus on content_group")
                    contentGroup.viewTreeObserver.removeOnGlobalLayoutListener(this)
                }
            }
        )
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
        Log.i(TAG, "onStart")
        if (selectionActivityLaunched) return
        val ssid = ssid
        if (ssid == null) {
            Log.i(TAG, "Ssid not found, proceeding to Wi-Fi selection")
            selectionActivityLaunched = true
            launchSelectionActivity()
        } else if (launchJob == null) {
            Log.i(TAG, "Ssid from intent: $ssid")
            launchJob =
                viewLifecycleOwner.lifecycleScope.launch {
                    delay(CONNECTION_TIMEOUT)
                    selectionActivityLaunched = true
                    launchSelectionActivity()
                }
        }
        if (wifiManager != null) {
            wifiPickerTrackerHelper = context?.let { WifiPickerTrackerHelper(lifecycle, it, this) }
            wifiPickerTracker = wifiPickerTrackerHelper?.wifiPickerTracker
            if (wifiPickerTracker == null) {
                Log.w(TAG, "wifiPickerTracker is null")
            }
        }
    }

    override fun onStop() {
        Log.i(TAG, "onStop")
        super.onStop()
        launchJob?.cancel()
        launchJob = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        Log.i(TAG, "onCreate")
        super.onCreate(savedInstanceState)
        ssid = activity?.intent?.getStringExtra(EXTRA_START_CONNECT_SSID)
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
                        }
                }
    }

    override fun onResume() {
        Log.i(TAG, "onResume")
        super.onResume()
        val context = context ?: return
        if (troubleshootingServiceConnection?.isTroubleshootingServiceExists(context) == true) {
            troubleshootingServiceConnection?.bindService(context)
        } else {
            Log.w(TAG, "Troubleshooting service does not exist")
        }
    }

    override fun onPause() {
        Log.i(TAG, "onPause")
        super.onPause()
        val context = context ?: return
        troubleshootingServiceConnection?.unbindService(context)
    }

    private fun launchSelectionActivity() {
        Log.i(TAG, "Launching selection activity")
        if (activity == null || isDetached) return
        val intent = Intent(requireContext(), WifiSelectionActivity::class.java)
        ssid?.let { intent.putExtra(EXTRA_START_CONNECT_SSID, it) }
        launcher.launch(intent)
    }

    override fun onNumSavedNetworksChanged() {
        Log.i(TAG, "onNumSavedNetworksChanged")
    }

    override fun onNumSavedSubscriptionsChanged() {
        Log.i(TAG, "onNumSavedSubscriptionsChanged")
    }

    override fun onWifiStateChanged() {
        Log.i(TAG, "onWifiStateChanged")
    }

    override fun onWifiEntriesChanged(reason: Int) {
        Log.i(TAG, "onWifiEntriesChanged with reason: $reason")
        val connectedEntry = wifiPickerTracker?.connectedWifiEntry
        val connectedSsid = connectedEntry?.ssid
        if (connectedEntry?.connectedState == WifiEntry.CONNECTED_STATE_CONNECTED) {
            if (connectedSsid == ssid) {
                Log.i(TAG, "Connection established, finishing activity")
                val result = Intent().putExtra(EXTRA_START_CONNECTED_SSID, connectedSsid)
                activity?.setResult(Activity.RESULT_OK, result)
                activity?.finish()
            } else if (!selectionActivityLaunched) {
                Log.i(TAG, "Disconnecting from unwanted network")
                connectedEntry.disconnect(null)
            }
            return
        }
        if (ssid == null || wifiManager == null || isConnecting) return
        val entry = wifiPickerTracker?.wifiEntries?.firstOrNull { it.ssid == ssid }
        if (entry == null || !entry.canConnect()) return
        Log.i(TAG, "Connecting to $ssid")
        isConnecting = true
        entry.connect { status ->
            Log.i(TAG, "onConnectionResult: $status")
            if (status == WifiEntry.ConnectCallback.CONNECT_STATUS_SUCCESS) {
                Log.i(TAG, "Connected to $ssid successfully")
            } else {
                Log.i(TAG, "Connection failed with status: $status")
            }
        }
    }

    private fun updateUiStrings(bundle: Bundle) {
        Log.i(TAG, "updateUiStrings")
        Log.i(TAG, "bundle: $bundle")
        bundle.getString(KEY_SCREEN_TITLE)?.let { title ->
            Log.i(TAG, "updateUiStrings: $title")
            activity?.title = title
        }
        val view = view ?: return
        val textView = view.findViewById<TextView>(R.id.progress_preference_text)
        val loadingTitle = bundle.getString(KEY_LOADING_TITLE) ?: return
        Log.i(TAG, "updateUiStrings: $loadingTitle")
        if (ViewCompat.getAccessibilityPaneTitle(view).toString() == loadingTitle) return
        textView?.text = loadingTitle
        ViewCompat.setAccessibilityPaneTitle(view, loadingTitle)
    }

    companion object {
        private const val TAG = "WifiAutoConnectionFragment"
        private const val EXTRA_START_CONNECT_SSID = "EXTRA_START_CONNECT_SSID"
        private const val EXTRA_START_CONNECTED_SSID = "EXTRA_START_CONNECTED_SSID"
        private const val FUNCTION_ACTIVE_WIFI_CONNECTION = "active_wifi_connection"
        private const val KEY_SCREEN_TITLE = "key_wifi_selection_screen_title"
        private const val KEY_LOADING_TITLE = "key_wifi_auto_connection_loading_title"

        @VisibleForTesting const val CONNECTION_TIMEOUT = 8000L
    }
}
