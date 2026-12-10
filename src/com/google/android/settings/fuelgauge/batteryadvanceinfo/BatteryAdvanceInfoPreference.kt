/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge.batteryadvanceinfo

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.text.method.LinkMovementMethod
import android.util.AttributeSet
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.ActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.preference.Preference
import androidx.preference.PreferenceViewHolder
import androidx.preference.internal.PreferenceImageView
import com.android.settings.R as AR
import com.android.settings.applications.AppInfoBase
import com.android.settings.applications.AppStoreUtil
import com.android.settings.applications.appinfo.AppInfoDashboardFragment
import com.android.settings.core.InstrumentedPreferenceFragment
import com.google.android.settings.R

/** Banner on the battery usage page that shows a battery usage summary and its feedback. */
class BatteryAdvanceInfoPreference
@JvmOverloads
constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
    defStyleRes: Int = 0,
) : Preference(context, attrs, defStyleAttr, defStyleRes) {

    enum class ErrorState {
        UNKNOWN,
        PACKAGE_DISABLED,
        PACKAGE_OUT_OF_DATE,
        PACKAGE_NO_RESPONSE,
        INVALID_USAGE_DATA,
        MODEL_DOWNLOADING,
        WIFI_UNAVAILABLE,
        TIMEOUT,
    }

    enum class UiState {
        UNKNOWN,
        INIT,
        LOADING,
        SUCCESS,
        ERROR,
        ERROR_WITH_ACTION,
    }

    private lateinit var bannerRootView: View
    private lateinit var titleIconView: PreferenceImageView
    private lateinit var titleTextView: TextView
    private lateinit var contentLoadingView: ShimmerLoadingAnimationView
    private lateinit var bottomPaddingView: View
    private lateinit var contentRootView: View
    private lateinit var errorTextView: TextView
    private lateinit var errorActionButton: Button
    private lateinit var errorPaddingView: View
    private lateinit var feedbackRootView: View
    private lateinit var eventContainer1: BatteryAdvanceInfoView
    private lateinit var eventContainer2: BatteryAdvanceInfoView
    private lateinit var eventContainer3: BatteryAdvanceInfoView
    private lateinit var thumbUpButton: ThumbButton
    private lateinit var thumbDownButton: ThumbButton

    private var currentUiState = UiState.UNKNOWN
    private var selectedDay: String? = DEFAULT_SELECTED_DAY
    private var outputContent1: String? = null
    private var outputContent2: String? = null
    private var outputContent3: String? = null
    private var currentErrorMessage: String? = null
    private var errorButtonTextResId: Int? = null
    private var errorButtonClickListener: View.OnClickListener? = null
    private var feedbackLauncher: ActivityResultLauncher<Intent>? = null
    private var isSubmitted = false
    private var isThumbUp = false

    var onFeedbackSubmit: ((ByteArray) -> Unit)? = null

    init {
        layoutResource = R.layout.battery_advance_info_banner
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        bannerRootView = holder.itemView
        titleIconView = holder.findViewById(R.id.battery_advance_info_icon) as PreferenceImageView
        titleTextView = holder.findViewById(R.id.battery_advance_info_title) as TextView
        contentLoadingView =
            holder.findViewById(R.id.content_shimmer_loading_view) as ShimmerLoadingAnimationView
        bottomPaddingView = holder.findViewById(R.id.bottom_padding_space)!!
        contentRootView = holder.findViewById(R.id.content_root_view)!!
        errorTextView = holder.findViewById(R.id.error_text_view) as TextView
        errorActionButton = holder.findViewById(R.id.error_action_button) as Button
        errorPaddingView = holder.findViewById(R.id.error_padding_space)!!
        feedbackRootView = holder.findViewById(R.id.feedback_root_view)!!
        eventContainer1 = holder.findViewById(R.id.event_container_1) as BatteryAdvanceInfoView
        eventContainer2 = holder.findViewById(R.id.event_container_2) as BatteryAdvanceInfoView
        eventContainer3 = holder.findViewById(R.id.event_container_3) as BatteryAdvanceInfoView
        thumbUpButton =
            (holder.findViewById(R.id.thumb_up) as ThumbButton).apply {
                setIsThumbUpButton(true)
                updateThumbButton(this, true)
            }
        thumbDownButton =
            (holder.findViewById(R.id.thumb_down) as ThumbButton).apply {
                setIsThumbUpButton(false)
                updateThumbButton(this, false)
            }
        (holder.findViewById(R.id.help_link_textview) as TextView).apply {
            movementMethod = LinkMovementMethod.getInstance()
            contentDescription =
                context.getString(R.string.battery_advance_info_learn_more_description)
        }
        updateViewState()
    }

    fun setPreferenceVisible(isVisible: Boolean) {
        if (this.isVisible == isVisible) {
            return
        }
        this.isVisible = isVisible
        notifyChanged()
    }

    fun registerForActivityResult(fragment: InstrumentedPreferenceFragment) {
        feedbackLauncher =
            fragment.registerForActivityResult(
                ActivityResultContracts.StartActivityForResult(),
                ::onReceiveActivityResult,
            )
    }

    fun setThumbButtonState(isSubmitted: Boolean, isThumbUp: Boolean) {
        this.isSubmitted = isSubmitted
        this.isThumbUp = isThumbUp
        notifyChanged()
    }

    fun setInit() {
        if (currentUiState != UiState.UNKNOWN) {
            return
        }
        currentUiState = UiState.INIT
        notifyChanged()
    }

    fun setLoading(selectedDay: String?) {
        this.selectedDay = selectedDay
        currentUiState = UiState.LOADING
        notifyChanged()
    }

    fun setContentLoadingCompleted(content1: String?, content2: String?, content3: String?) {
        outputContent1 = content1
        outputContent2 = content2
        outputContent3 = content3
        currentUiState = UiState.SUCCESS
        notifyChanged()
    }

    fun setErrorState(errorState: ErrorState, packageLabel: String? = null) {
        if (!isVisible) {
            return
        }
        when (errorState) {
            ErrorState.PACKAGE_DISABLED -> {
                currentErrorMessage =
                    context.getString(R.string.battery_advance_info_disabled_error, packageLabel)
                currentUiState = UiState.ERROR_WITH_ACTION
            }
            ErrorState.PACKAGE_OUT_OF_DATE -> {
                currentErrorMessage =
                    context.getString(R.string.battery_advance_info_version_error, packageLabel)
                currentUiState = UiState.ERROR_WITH_ACTION
            }
            ErrorState.PACKAGE_NO_RESPONSE -> {
                currentErrorMessage =
                    context.getString(R.string.battery_advance_info_no_response_error, packageLabel)
                currentUiState = UiState.ERROR
            }
            ErrorState.INVALID_USAGE_DATA -> {
                currentErrorMessage =
                    context.getString(R.string.battery_advance_info_battery_usage_data_error)
                currentUiState = UiState.ERROR
            }
            ErrorState.MODEL_DOWNLOADING -> {
                currentErrorMessage =
                    context.getString(R.string.battery_advance_info_model_download_content)
                currentUiState = UiState.ERROR
            }
            ErrorState.WIFI_UNAVAILABLE -> {
                currentErrorMessage = context.getString(R.string.battery_advance_info_wifi_error)
                currentUiState = UiState.ERROR
            }
            else -> {
                currentErrorMessage =
                    context.getString(R.string.battery_advance_info_error_unavailable)
                currentUiState = UiState.ERROR
            }
        }
        notifyChanged()
    }

    fun setErrorButtonToSettings(
        packageName: String,
        uid: Int,
        fragment: InstrumentedPreferenceFragment,
        sourceMetricsCategory: Int,
    ) {
        errorButtonTextResId = R.string.battery_advance_info_error_action
        errorButtonClickListener = View.OnClickListener {
            try {
                AppInfoBase.startAppInfoFragment(
                    AppInfoDashboardFragment::class.java,
                    context.getString(AR.string.application_info_label),
                    packageName,
                    uid,
                    fragment,
                    APP_INFO_REQUEST_CODE,
                    sourceMetricsCategory,
                )
            } catch (e: Exception) {
                Log.e(TAG, "startAppInfoFragment failed", e)
            }
        }
    }

    fun setErrorButtonToPlayStore(packageName: String) {
        errorButtonTextResId = R.string.battery_advance_info_update_action
        errorButtonClickListener = View.OnClickListener {
            try {
                context.startActivity(
                    AppStoreUtil.getAppStoreLink(
                        context,
                        AppStoreUtil.getInstallerPackageName(context, packageName),
                        packageName,
                    )
                )
            } catch (e: Exception) {
                Log.e(TAG, "start activity failed", e)
            }
        }
    }

    private fun updateViewState() {
        if (currentUiState == UiState.UNKNOWN) {
            return
        }
        bannerRootView.visibility = View.VISIBLE
        updateTitleView()
        updateLoadingView()
        updateContentView()
        updateErrorView()
    }

    private fun updateTitleView() {
        val isInit = currentUiState == UiState.INIT
        val visibility = if (isInit) View.INVISIBLE else View.VISIBLE
        titleIconView.visibility = visibility
        titleTextView.visibility = visibility
        if (isInit) {
            return
        }
        titleTextView.text =
            when (selectedDay) {
                DEFAULT_SELECTED_DAY -> context.getString(AR.string.battery_advance_info)
                null -> context.getString(R.string.battery_advance_info_since_last_full_charge)
                else -> context.getString(AR.string.battery_advance_info_for_slot, selectedDay)
            }
    }

    private fun updateLoadingView() {
        contentLoadingView.visibility =
            when (currentUiState) {
                UiState.LOADING -> View.VISIBLE
                UiState.INIT -> View.INVISIBLE
                else -> View.GONE
            }
        bottomPaddingView.visibility =
            if (currentUiState == UiState.LOADING || currentUiState == UiState.INIT) {
                View.VISIBLE
            } else {
                View.GONE
            }
    }

    private fun updateContentView() {
        val isSuccess = currentUiState == UiState.SUCCESS
        contentRootView.visibility = if (isSuccess) View.VISIBLE else View.GONE
        feedbackRootView.visibility = if (isSuccess) View.VISIBLE else View.GONE
        if (isSuccess) {
            outputContent1?.let { eventContainer1.setDescription(it) }
            outputContent2?.let { eventContainer2.setDescription(it) }
            outputContent3?.let { eventContainer3.setDescription(it) }
        } else {
            eventContainer1.reset()
            eventContainer2.reset()
            eventContainer3.reset()
        }
    }

    private fun updateErrorView() {
        val isError = currentUiState == UiState.ERROR
        val isErrorWithAction = currentUiState == UiState.ERROR_WITH_ACTION
        errorTextView.visibility = if (isError || isErrorWithAction) View.VISIBLE else View.GONE
        errorTextView.text =
            if (errorTextView.visibility == View.VISIBLE) currentErrorMessage else ""
        errorPaddingView.visibility = if (isError) View.VISIBLE else View.GONE
        errorActionButton.visibility = if (isErrorWithAction) View.VISIBLE else View.GONE
        if (isErrorWithAction) {
            errorButtonTextResId?.let { errorActionButton.setText(it) }
            errorButtonClickListener?.let { errorActionButton.setOnClickListener(it) }
        }
    }

    private fun updateThumbButton(thumbButton: ThumbButton, isThumbUpButton: Boolean) {
        thumbButton.updateDrawable(isSubmitted && isThumbUp == isThumbUpButton)
        if (isSubmitted) {
            thumbButton.setOnClickListener(null)
        } else {
            thumbButton.setOnClickListener {
                updateThumbButtonClickListener(isThumbUpButton)
                launchFeedbackActivity(isThumbUpButton)
                thumbButton.updateDrawable(true)
            }
        }
    }

    private fun updateThumbButtonClickListener(isThumbUp: Boolean) {
        if (isThumbUp) {
            thumbDownButton.setOnClickListener(null)
        } else {
            thumbUpButton.setOnClickListener(null)
        }
    }

    private fun launchFeedbackActivity(isThumbUp: Boolean) {
        val intent =
            Intent(context, BatteryAdvanceInfoFeedbackActivity::class.java)
                .putExtra(KEY_IS_THUMB_UP, isThumbUp)
        try {
            feedbackLauncher?.launch(intent)
        } catch (e: Exception) {
            Log.e(TAG, "start feedback activity failed", e)
        }
    }

    private fun onReceiveActivityResult(result: ActivityResult) {
        if (result.resultCode != Activity.RESULT_OK) {
            setThumbButtonState(isSubmitted = false, isThumbUp = false)
            return
        }
        val feedbackResult = result.data?.getByteArrayExtra(KEY_FEEDBACK_RESULT) ?: return
        Toast.makeText(context, R.string.battery_advance_info_feedback_done, Toast.LENGTH_SHORT)
            .show()
        onFeedbackSubmit?.invoke(feedbackResult)
        setThumbButtonState(
            isSubmitted = true,
            isThumbUp =
                SubmitResponseInput.parseFrom(feedbackResult).responseType ==
                    ResponseType.RESPONSE_TYPE_1,
        )
    }

    companion object {
        private const val TAG = "BatteryAdvanceInfoPreference"
        private const val DEFAULT_SELECTED_DAY = "default"
        private const val APP_INFO_REQUEST_CODE = 1
        private const val KEY_IS_THUMB_UP = "KEY_IS_THUMB_UP"
        private const val KEY_FEEDBACK_RESULT = "KEY_FEEDBACK_RESULT"
    }
}
