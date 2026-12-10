/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge.batteryadvanceinfo

import android.app.settings.SettingsEnums
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.provider.Settings
import android.util.Base64
import android.util.Log
import androidx.annotation.VisibleForTesting
import androidx.core.content.edit
import androidx.preference.PreferenceScreen
import com.android.settings.Utils
import com.android.settings.core.InstrumentedPreferenceFragment
import com.android.settings.fuelgauge.batteryusage.BatteryAdvanceInfoController
import com.android.settings.fuelgauge.batteryusage.BatteryChartPreferenceController.SlotUpdateSource
import com.android.settings.fuelgauge.batteryusage.BatteryDiffData
import com.android.settings.overlay.FeatureFactory.Companion.featureFactory
import com.android.settingslib.core.lifecycle.Lifecycle
import com.android.settingslib.core.lifecycle.LifecycleObserver
import com.android.settingslib.core.lifecycle.events.OnCreate
import com.android.settingslib.core.lifecycle.events.OnDestroy
import com.android.settingslib.core.lifecycle.events.OnPause
import com.android.settingslib.core.lifecycle.events.OnResume
import com.android.settingslib.core.lifecycle.events.OnStart
import com.android.settingslib.core.lifecycle.events.OnStop
import com.android.settingslib.spaprivileged.model.app.userId
import com.google.android.settings.fuelgauge.batteryadvanceinfo.BatteryAdvanceInfoPreference.ErrorState
import java.time.Duration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Requests battery usage summaries from the Turbo GenAI service for the battery usage page. */
class BatteryAdvanceInfoGoogleController(
    context: Context,
    val lifecycle: Lifecycle,
    val fragment: InstrumentedPreferenceFragment,
    val batteryAdvanceInfoCallback: BatteryAdvanceInfoController.BatteryAdvanceInfoCallback,
) :
    BatteryAdvanceInfoController(context),
    LifecycleObserver,
    OnCreate,
    OnResume,
    OnStart,
    OnPause,
    OnStop,
    OnDestroy,
    BatteryAdvanceInfoServiceListener {

    private data class PendingRequestData(
        val batteryDiffDataMap: Map<Int?, Map<Int?, BatteryDiffData?>?>?,
        val selectedDailyIndex: Int,
    )

    /** Forwards the service's replies to [serviceResponseChannel]. */
    private class ResponseHandler(private val responseChannel: Channel<ByteArray?>) :
        Handler(Looper.getMainLooper()) {
        override fun handleMessage(msg: Message) {
            if (msg.what == MSG_GEN_AI_RESPONSE) {
                responseChannel.trySend(msg.data?.getByteArray(KEY_GEN_AI_OUTPUT_PROTO))
            } else {
                super.handleMessage(msg)
            }
        }
    }

    @VisibleForTesting lateinit var preference: BatteryAdvanceInfoPreference

    private lateinit var serviceConnector: BatteryAdvanceInfoServiceConnector
    private lateinit var clientMessenger: Messenger
    private var serviceMessenger: Messenger? = null
    private var currentErrorPackageName = AICORE_PACKAGE_NAME
    private var currentDataState = DataState.DATA_STATE_UNSPECIFIED
    private var currentErrorCode = ErrorCode.ERROR_CODE_UNSPECIFIED
    private var currentResultId = 0L
    private var pendingRequestData: PendingRequestData? = null
    private var isBatteryChartInitialized = false
    private var isAdvanceInfoBannerInitialized = false
    private var isRequestInfoTimeout = false
    private var loadingStartTimeMs = 0L
    private var collectionJob: Job? = null
    private var uiUpdateJob: Job? = null
    private var requestInfoTimeoutJob: Job? = null
    private val serviceResponseChannel = Channel<ByteArray?>(Channel.BUFFERED)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val metricsFeatureProvider = featureFactory.metricsFeatureProvider

    init {
        lifecycle.addObserver(this)
    }

    override fun getAvailabilityStatus(): Int = AVAILABLE

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        preference = screen.findPreference(BATTERY_ADVANCE_INFO_PREFERENCE_KEY)!!
        if (!isAdvanceInfoSettingsEnabled()) {
            preference.isVisible = false
        }
        preference.registerForActivityResult(fragment)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        serviceConnector = BatteryAdvanceInfoServiceConnector(context.applicationContext, this)
    }

    override fun onStart() {
        clientMessenger = Messenger(ResponseHandler(serviceResponseChannel))
        collectServiceResponses()
    }

    override fun onResume() {
        if (!isAdvanceInfoSettingsEnabled()) {
            preference.isVisible = false
            isAdvanceInfoBannerInitialized = true
            if (isAllLayoutLoaded()) {
                batteryAdvanceInfoCallback.onInitialized()
            }
            return
        }
        if (!serviceConnector.bindToService()) {
            currentErrorCode = ErrorCode.ERROR_CODE_1
            currentErrorPackageName = TURBO_PACKAGE_NAME
            isAdvanceInfoBannerInitialized = true
            if (isAllLayoutLoaded()) {
                batteryAdvanceInfoCallback.onInitialized()
                scope.launch { refreshUi() }
            }
            return
        }
        preference.onFeedbackSubmit = { storeFeedbackResult(it) }
    }

    override fun onPause() {
        serviceConnector.unbindFromService()
        serviceMessenger = null
    }

    override fun onStop() {
        scope.launch { cleanUpLegacyFeedbackStates() }
        collectionJob?.cancel()
        collectionJob = null
        uiUpdateJob?.cancel()
        uiUpdateJob = null
        pendingRequestData = null
        currentDataState = DataState.DATA_STATE_UNSPECIFIED
        currentErrorCode = ErrorCode.ERROR_CODE_UNSPECIFIED
        stopRequestInfoTimeoutCheck()
    }

    override fun onDestroy() {
        scope.cancel("Controller is being destroyed")
        serviceResponseChannel.close()
    }

    override fun onServiceConnected(messenger: Messenger) {
        metricsFeatureProvider.action(context, SettingsEnums.ACTION_BATTERY_ADVANCED_INFO_CONNECTED)
        serviceMessenger = messenger
        val feedbackResult = getSharedPreference(context).getString(KEY_FEEDBACK_RESULT, null)
        if (!feedbackResult.isNullOrEmpty()) {
            sendFeedback(feedbackResult)
        }
        if (currentDataState == DataState.DATA_STATE_UNSPECIFIED) {
            metricsFeatureProvider.action(
                context,
                SettingsEnums.ACTION_BATTERY_ADVANCED_INFO_START_PRE_CHECK,
            )
            Log.w(TAG, "onServiceConnected: checking model state")
            serviceConnector.sendModelCheckReadiness(clientMessenger)
        }
    }

    override fun updateBatteryChartLayoutStatus(onInitialized: Boolean) {
        isBatteryChartInitialized = onInitialized
    }

    override fun isAllLayoutLoaded(): Boolean {
        val isAllLayoutLoaded = isBatteryChartInitialized && isAdvanceInfoBannerInitialized
        Log.d(TAG, "isAllLayoutLoaded: $isAllLayoutLoaded")
        return isAllLayoutLoaded
    }

    override fun onBatteryChartRefreshed() {
        if (isAdvanceInfoSettingsEnabled()) {
            scope.launch { refreshUi(isFromChartRefresh = true) }
        } else {
            Log.d(TAG, "onBatteryChartRefreshed: settings not enabled")
        }
    }

    override fun onBatteryUsageUpdated(
        batteryDiffDataMap: MutableMap<Int?, MutableMap<Int?, BatteryDiffData?>?>?,
        selectedDailyIndex: Int,
        slotUpdateSource: Int,
        description: String?,
    ) {
        if (!isAdvanceInfoSettingsEnabled()) {
            preference.setPreferenceVisible(false)
            return
        }
        if (slotUpdateSource == SlotUpdateSource.CLICK_HOURLY_CHART) {
            return
        }
        when (currentDataState) {
            DataState.DATA_STATE_UNSPECIFIED -> {
                Log.w(TAG, "onBatteryUsageUpdated: caching service request")
                pendingRequestData = PendingRequestData(batteryDiffDataMap, selectedDailyIndex)
                if (
                    slotUpdateSource != SlotUpdateSource.INITIAL_REFRESH || serviceMessenger == null
                ) {
                    return
                }
                metricsFeatureProvider.action(
                    context,
                    SettingsEnums.ACTION_BATTERY_ADVANCED_INFO_START_PRE_CHECK,
                    -1,
                )
                serviceConnector.sendModelCheckReadiness(clientMessenger)
            }
            DataState.DATA_STATE_READY ->
                startLoadingAndSendRequest(batteryDiffDataMap, selectedDailyIndex, description)
            else -> {}
        }
    }

    override fun onServiceDisconnected() {
        serviceMessenger = null
    }

    fun isServiceConnectorInitialized(): Boolean = ::serviceConnector.isInitialized

    private fun sendRequestToService(
        batteryDiffDataMap: Map<Int?, Map<Int?, BatteryDiffData?>?>?,
        selectedDailyIndex: Int,
    ) {
        scope.launch {
            serviceConnector.sendBatteryAdvanceInfoRequest(
                arrayOf(ResultType.RESULT_TYPE_2),
                clientMessenger,
                selectedDailyIndex,
                batteryDiffDataMap,
            )
        }
    }

    private fun collectServiceResponses() {
        collectionJob?.cancel()
        collectionJob = scope.launch {
            serviceResponseChannel.receiveAsFlow().filterNotNull().collect {
                processServiceOutputBytes(it)
            }
        }
    }

    private suspend fun processServiceOutputBytes(serviceOutputBytes: ByteArray) {
        val serviceOutput = parseAndValidateServiceOutput(serviceOutputBytes) ?: return
        if (
            serviceOutput.outputPayloadCase ==
                ServiceOutput.OutputPayloadCase.CHECK_READINESS_RESULT
        ) {
            withContext(Dispatchers.Main) {
                currentDataState = serviceOutput.checkReadinessResult.dataState
                Log.d(TAG, "Model readiness state: $currentDataState")
            }
            handleInitializationAndRefresh()
            if (!isAllLayoutLoaded()) {
                metricsFeatureProvider.action(
                    context,
                    SettingsEnums.ACTION_BATTERY_ADVANCED_INFO_ON_HOLD,
                )
            }
            withContext(Dispatchers.Main) { pendingRequestData = null }
            return
        }
        if (isRequestInfoTimeout) {
            return
        }
        stopRequestInfoTimeoutCheck()
        val serviceOutputResult =
            BatteryAdvanceInfoServiceResponseParser.processServiceOutput(serviceOutput)
        uiUpdateJob?.cancel()
        uiUpdateJob = scope.launch {
            val elapsedTimeMs = System.currentTimeMillis() - loadingStartTimeMs
            val remainingTimeMs = MIN_LOADING_TIME_MS - elapsedTimeMs
            if (remainingTimeMs > 0) {
                delay(remainingTimeMs)
            }
            if (serviceOutputResult.isEmpty()) {
                metricsFeatureProvider.action(
                    context,
                    SettingsEnums.ACTION_BATTERY_ADVANCED_INFO_REQUEST_FAILED,
                    ErrorCode.ERROR_CODE_UNSPECIFIED.number,
                )
                Log.d(TAG, "processServiceOutputBytes() with empty result")
                withContext(Dispatchers.Main) { preference.setErrorState(ErrorState.UNKNOWN) }
            } else {
                handleServiceOutputResult(serviceOutput, serviceOutputResult)
            }
        }
    }

    private suspend fun refreshUi(isFromChartRefresh: Boolean = false) {
        if (currentErrorCode != ErrorCode.ERROR_CODE_UNSPECIFIED) {
            metricsFeatureProvider.action(
                context,
                SettingsEnums.ACTION_BATTERY_ADVANCED_INFO_REQUEST_FAILED,
                currentErrorCode.number,
            )
            when (currentErrorCode) {
                ErrorCode.ERROR_CODE_1 -> handleErrorCode1Case()
                ErrorCode.ERROR_CODE_4 -> handleErrorCode4Case()
                else -> {
                    Log.d(TAG, "Other error cases, $currentErrorPackageName no response")
                    setPackageNoResponseErrorUI(currentErrorPackageName)
                }
            }
            return
        }
        when (currentDataState) {
            DataState.DATA_STATE_READY -> handleDataStateReadyCase()
            DataState.DATA_STATE_DOWNLOADING -> handleDataStateDownloadingCase()
            DataState.DATA_STATE_TEMPORARY_OFF ->
                withContext(Dispatchers.Main) { preference.setPreferenceVisible(false) }
            else -> {
                if (isFromChartRefresh) {
                    Log.e(TAG, "onBatteryChartRefreshed: invalid data state")
                    return
                }
                metricsFeatureProvider.action(
                    context,
                    SettingsEnums.ACTION_BATTERY_ADVANCED_INFO_PRE_CHECK_FAILED,
                )
                setPackageNoResponseErrorUI(AICORE_PACKAGE_NAME)
            }
        }
    }

    private suspend fun handleServiceOutputResult(
        serviceOutput: ServiceOutput,
        serviceOutputResult: String,
    ) {
        when (serviceOutput.outputPayloadCase) {
            ServiceOutput.OutputPayloadCase.ERROR_DETAILS -> {
                withContext(Dispatchers.Main) {
                    currentErrorCode = serviceOutput.errorDetails.errorCode
                    currentErrorPackageName = AICORE_PACKAGE_NAME
                }
                handleInitializationAndRefresh()
            }
            ServiceOutput.OutputPayloadCase.SERVICE_RESULT -> {
                metricsFeatureProvider.action(
                    context,
                    SettingsEnums.ACTION_BATTERY_ADVANCED_INFO_REQUEST_SUCCESS,
                    serviceOutput.serviceResult.type.number,
                )
                if (serviceOutput.serviceResult.type == ResultType.RESULT_TYPE_2) {
                    val resultLines = serviceOutputResult.split(NEWLINE_REGEX)
                    withContext(Dispatchers.Main) {
                        preference.setContentLoadingCompleted(
                            resultLines.getOrNull(0),
                            resultLines.getOrNull(1),
                            resultLines.getOrNull(2),
                        )
                        storeGenerateState(serviceOutput.serviceResult.timestampMillis)
                    }
                } else {
                    Log.w(TAG, "Unknown result type: ${serviceOutput.serviceResult.type}")
                    setPackageNoResponseErrorUI(TURBO_PACKAGE_NAME)
                }
            }
            else -> {
                metricsFeatureProvider.action(
                    context,
                    SettingsEnums.ACTION_BATTERY_ADVANCED_INFO_REQUEST_FAILED,
                    serviceOutput.outputPayloadCase.number,
                )
                Log.w(TAG, "Unknown service output: ${serviceOutput.outputPayloadCase}")
                setPackageNoResponseErrorUI(TURBO_PACKAGE_NAME)
            }
        }
    }

    private suspend fun handleInitializationAndRefresh() {
        withContext(Dispatchers.Main) { isAdvanceInfoBannerInitialized = true }
        if (!isAllLayoutLoaded()) {
            return
        }
        withContext(Dispatchers.Main) { batteryAdvanceInfoCallback.onInitialized() }
        refreshUi()
    }

    private suspend fun setPackageNoResponseErrorUI(packageName: String) {
        val packageLabel = Utils.getApplicationLabel(context, packageName).toString()
        withContext(Dispatchers.Main) {
            preference.setPreferenceVisible(true)
            preference.setErrorState(ErrorState.PACKAGE_NO_RESPONSE, packageLabel)
        }
    }

    private suspend fun handleErrorCode1Case() {
        try {
            val packageManager = context.packageManager
            val isDisabled =
                packageManager.getApplicationEnabledSetting(currentErrorPackageName) ==
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER
            val applicationInfo = packageManager.getApplicationInfo(currentErrorPackageName, 0)
            val applicationLabel = packageManager.getApplicationLabel(applicationInfo).toString()
            if (isDisabled) {
                Log.d(TAG, "$applicationLabel is disabled")
                withContext(Dispatchers.Main) {
                    preference.setPreferenceVisible(true)
                    preference.setErrorButtonToSettings(
                        currentErrorPackageName,
                        applicationInfo.userId,
                        fragment,
                        metricsCategory,
                    )
                    preference.setErrorState(ErrorState.PACKAGE_DISABLED, applicationLabel)
                }
            } else if (
                !featureFactory.powerUsageFeatureProvider.isBatteryAdvanceInfoVersionEligible(
                    context
                )
            ) {
                Log.d(TAG, "$applicationLabel is out of date")
                withContext(Dispatchers.Main) {
                    preference.setPreferenceVisible(true)
                    preference.setErrorButtonToPlayStore(currentErrorPackageName)
                    preference.setErrorState(ErrorState.PACKAGE_OUT_OF_DATE, applicationLabel)
                }
            } else {
                Log.d(TAG, "$applicationLabel no response")
                setPackageNoResponseErrorUI(currentErrorPackageName)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to handle ERROR_CODE_1, $e")
        }
    }

    private suspend fun handleErrorCode4Case() {
        withContext(Dispatchers.Main) {
            preference.setPreferenceVisible(true)
            preference.setErrorState(ErrorState.INVALID_USAGE_DATA)
        }
    }

    private suspend fun handleDataStateReadyCase() {
        metricsFeatureProvider.action(
            context,
            SettingsEnums.ACTION_BATTERY_ADVANCED_INFO_PRE_CHECK_SUCCESS,
        )
        withContext(Dispatchers.Main) {
            preference.setPreferenceVisible(true)
            preference.setInit()
            val pendingRequest = pendingRequestData ?: return@withContext
            startLoadingAndSendRequest(
                pendingRequest.batteryDiffDataMap,
                pendingRequest.selectedDailyIndex,
            )
        }
    }

    private suspend fun handleDataStateDownloadingCase() {
        metricsFeatureProvider.action(
            context,
            SettingsEnums.ACTION_BATTERY_ADVANCED_INFO_PRE_CHECK_UPDATING,
        )
        val connectivityManager = context.getSystemService(ConnectivityManager::class.java)
        val isWiFiAvailable =
            connectivityManager
                .getNetworkCapabilities(connectivityManager.activeNetwork)
                ?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        withContext(Dispatchers.Main) {
            preference.setPreferenceVisible(true)
            if (isWiFiAvailable) {
                preference.setErrorState(ErrorState.MODEL_DOWNLOADING)
            } else {
                preference.setErrorState(ErrorState.WIFI_UNAVAILABLE)
                Log.d(TAG, "Required Wi-Fi to download")
            }
        }
    }

    private fun startLoadingAndSendRequest(
        batteryDiffDataMap: Map<Int?, Map<Int?, BatteryDiffData?>?>?,
        selectedDailyIndex: Int,
        selectedDay: String? = DEFAULT_SELECTED_DAY,
    ) {
        metricsFeatureProvider.action(
            context,
            SettingsEnums.ACTION_BATTERY_ADVANCED_INFO_START_REQUEST,
        )
        preference.setPreferenceVisible(true)
        preference.setLoading(selectedDay)
        startRequestInfoTimeoutCheck()
        loadingStartTimeMs = System.currentTimeMillis()
        sendRequestToService(batteryDiffDataMap, selectedDailyIndex)
    }

    private fun startRequestInfoTimeoutCheck() {
        isRequestInfoTimeout = false
        Log.w(TAG, "startRequestInfoTimeoutCheck: start")
        requestInfoTimeoutJob?.cancel()
        requestInfoTimeoutJob = scope.launch {
            delay(TIMEOUT_MS)
            withContext(Dispatchers.Main) {
                Log.w(TAG, "startRequestInfoTimeoutCheck: timeout")
                isRequestInfoTimeout = true
                uiUpdateJob?.cancel()
                preference.setErrorState(ErrorState.TIMEOUT)
            }
        }
    }

    private fun stopRequestInfoTimeoutCheck() {
        requestInfoTimeoutJob?.cancel()
        requestInfoTimeoutJob = null
        isRequestInfoTimeout = false
    }

    private suspend fun parseAndValidateServiceOutput(
        serviceOutputBytes: ByteArray
    ): ServiceOutput? {
        val serviceOutput =
            runCatching { ServiceOutput.parseFrom(serviceOutputBytes) }
                .onFailure { Log.e(TAG, "could not parse service output.", it) }
                .getOrNull()
        if (serviceOutput == null) {
            metricsFeatureProvider.action(
                context,
                SettingsEnums.ACTION_BATTERY_ADVANCED_INFO_PROCESS_REQUEST_FAILED,
            )
            withContext(Dispatchers.Main) { preference.setErrorState(ErrorState.UNKNOWN) }
            return null
        }
        when (serviceOutput.outputPayloadCase) {
            ServiceOutput.OutputPayloadCase.ERROR_DETAILS,
            ServiceOutput.OutputPayloadCase.SERVICE_RESULT,
            ServiceOutput.OutputPayloadCase.CHECK_READINESS_RESULT -> {}
            ServiceOutput.OutputPayloadCase.SUBMIT_RESPONSE_RESULT -> {
                Log.d(TAG, "Feedback submitted: ${serviceOutput.submitResponseResult.success}")
                return null
            }
            else -> {
                Log.w(TAG, "Unknown payload case: ${serviceOutput.outputPayloadCase}")
                return null
            }
        }
        return serviceOutput
    }

    private fun sendFeedback(feedbackResult: String) {
        val response = SubmitResponseInput.parseFrom(Base64.decode(feedbackResult, Base64.DEFAULT))
        serviceConnector.sendBatteryAdvanceInfoResponse(response, clientMessenger)
        getSharedPreference(context).edit { remove(KEY_FEEDBACK_RESULT) }
    }

    private fun storeGenerateState(resultId: Long) {
        currentResultId = resultId
        val thumbKey = getThumbKey(resultId)
        preference.setThumbButtonState(
            getSharedPreference(context).contains(thumbKey),
            getSharedPreference(context).getBoolean(thumbKey, true),
        )
    }

    private fun storeFeedbackResult(feedbackResult: ByteArray) {
        val response =
            SubmitResponseInput.parseFrom(feedbackResult)
                .toBuilder()
                .setResultId(currentResultId)
                .build()
        val thumbKey = getThumbKey(currentResultId)
        val encodedResponse = Base64.encodeToString(response.toByteArray(), Base64.DEFAULT)
        getSharedPreference(context).edit {
            when (response.responseType) {
                ResponseType.RESPONSE_TYPE_1 -> putBoolean(thumbKey, true)
                ResponseType.RESPONSE_TYPE_2 -> putBoolean(thumbKey, false)
                else -> remove(thumbKey)
            }
            putString(KEY_FEEDBACK_RESULT, encodedResponse)
        }
    }

    private fun cleanUpLegacyFeedbackStates() {
        val keys = getSharedPreference(context).all.keys
        val currentTimeMs = System.currentTimeMillis()
        getSharedPreference(context).edit {
            for (key in keys) {
                if (!key.startsWith(KEY_FEEDBACK_STATE)) {
                    continue
                }
                val resultId = key.substringAfter(KEY_FEEDBACK_STATE).toLongOrNull() ?: continue
                if (currentTimeMs - resultId > FEEDBACK_EXPIRATION_MS) {
                    remove(key)
                }
            }
        }
    }

    private fun isAdvanceInfoSettingsEnabled(): Boolean =
        Settings.Global.getInt(
            mContext.contentResolver,
            Settings.Global.BATTERY_ADVANCE_INFO_SETTINGS_ENABLED,
            ENABLED,
        ) == ENABLED

    private companion object {
        const val TAG = "BatteryAdvanceInfoGoogleController"
        const val BATTERY_ADVANCE_INFO_PREFERENCE_KEY = "battery_advance_info_pref"
        const val FEEDBACK_STATE_FILE_NAME = "feedback_state_preferences"
        const val KEY_FEEDBACK_RESULT = "feedback_result"
        const val KEY_FEEDBACK_STATE = "thumb_up_"
        const val KEY_THUMB_UP = "thumb_up"
        const val NEWLINE_REGEX = "\n"
        const val AICORE_PACKAGE_NAME = "com.google.android.aicore"
        const val TURBO_PACKAGE_NAME = "com.google.android.apps.turbo"
        const val ENABLED = 1
        const val DEFAULT_SELECTED_DAY = "default"
        const val MSG_GEN_AI_RESPONSE = 101
        const val KEY_GEN_AI_OUTPUT_PROTO =
            "com.google.android.apps.turbo.genaiservice.KEY_GEN_AI_OUTPUT_PROTO"

        val FEEDBACK_EXPIRATION_MS: Long = Duration.ofDays(9).toMillis()
        val MIN_LOADING_TIME_MS: Long = Duration.ofMillis(750).toMillis()
        val TIMEOUT_MS: Long = Duration.ofSeconds(15).toMillis()

        fun getThumbKey(resultId: Long): String = KEY_FEEDBACK_STATE + resultId

        fun getSharedPreference(context: Context): SharedPreferences =
            context.getSharedPreferences(FEEDBACK_STATE_FILE_NAME, Context.MODE_PRIVATE)
    }
}
