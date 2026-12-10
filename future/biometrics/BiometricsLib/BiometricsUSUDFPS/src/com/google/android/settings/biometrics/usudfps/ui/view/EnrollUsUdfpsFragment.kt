/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.biometrics.usudfps.ui.view

import android.hardware.biometrics.BiometricFingerprintConstants.FINGERPRINT_ACQUIRED_IMAGER_DIRTY
import android.hardware.biometrics.BiometricFingerprintConstants.FINGERPRINT_ACQUIRED_IMMOBILE
import android.os.Bundle
import android.text.Layout
import android.util.Log
import android.view.View
import android.widget.ScrollView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.airbnb.lottie.LottieAnimationView
import com.airbnb.lottie.LottieCompositionFactory
import com.android.settings.R as AR
import com.android.settings.biometrics.BiometricsOnboardingProto.OnboardingAction
import com.android.settings.biometrics.BiometricsOnboardingProto.OnboardingScreen
import com.android.settings.biometrics.fingerprint2.lib.model.FingerEnrollState
import com.android.settingslib.display.DisplayDensityUtils
import com.android.systemui.biometrics.shared.model.FingerprintSensor
import com.google.android.settings.biometrics.R
import com.google.android.settings.biometrics.combination.ui.viewmodel.VibratorViewModel
import com.google.android.settings.biometrics.fingerprint.model.HareMode
import com.google.android.settings.biometrics.fingerprint.ui.view.NavOptionsUseCase
import com.google.android.settings.biometrics.fingerprint.ui.viewmodel.FingerprintEnrollResult
import com.google.android.settings.biometrics.fingerprint.ui.viewmodel.FingerprintMetricsViewModel
import com.google.android.settings.biometrics.fingerprint.ui.viewmodel.SetEnrollResultViewModel
import com.google.android.settings.biometrics.usudfps.R as UsUdfpsR
import com.google.android.settings.biometrics.usudfps.factory.UsudfpsViewModelFactory
import com.google.android.settings.biometrics.usudfps.ui.model.UsudfpsProgress
import com.google.android.settings.biometrics.usudfps.ui.viewmodel.EnrollUsUdfpsViewModel
import com.google.android.settings.biometrics.usudfps.ui.viewmodel.UsUdfpsCalibratorViewModel
import com.google.android.settings.biometrics.usudfps.ui.widget.UdfpsEnrollEnrollingView
import com.google.android.settings.biometrics.usudfps.ui.widget.UdfpsEnrollHelper
import com.google.android.settings.biometrics.usudfps.ui.widget.UdfpsEnrollView
import com.google.android.setupcompat.template.FooterBarMixin
import com.google.android.setupcompat.template.FooterButton
import com.google.android.setupdesign.template.FloatingSetupProgressIndicatorMixin
import com.google.android.setupdesign.util.LottieAnimationHelper
import com.google.android.setupdesign.util.ThemeHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield

class EnrollUsUdfpsFragment : Fragment(UsUdfpsR.layout.enroll_usudfps_fragment) {

    private val setEnrollResultViewModel: SetEnrollResultViewModel by activityViewModels()
    private val metricsViewModel: FingerprintMetricsViewModel by activityViewModels()
    private val vibratorViewModel: VibratorViewModel by activityViewModels()
    private val viewModel: EnrollUsUdfpsViewModel by
        viewModels(extrasProducer = { requireActivity().defaultViewModelCreationExtras }) {
            defaultViewModelProviderFactory
        }

    private val useExpressStyle: Boolean by lazy {
        ThemeHelper.shouldApplyGlifExpressiveStyle(requireContext())
    }

    private val lottieColorMappings: List<String> by lazy {
        activity?.resources?.getStringArray(R.array.expressive_color_mapping)?.toList() ?: emptyList()
    }

    private var rotation: Int? = null
    private var rotationJob: Job? = null
    private var progressJob: Job? = null
    private var helpMsgJob: Job? = null
    private var errorMsgJob: Job? = null
    private var acquiredJob: Job? = null
    private var pointerDownJob: Job? = null
    private var pointerUpJob: Job? = null

    private val enrollHelper: UdfpsEnrollHelper by lazy { UdfpsEnrollHelper(requireContext()) }

    private val onSkipClickListener = View.OnClickListener {
        cancelEnroll()
        lifecycleScope.launch {
            setEnrollResultViewModel.emit(FingerprintEnrollResult.ENROLL_SKIP_BUTTON)
        }
    }

    private val progressCollector =
        FlowCollector<UsudfpsProgress?> { progress ->
            if (progress == null || progress.totalStepsRequired < 0) {
                return@FlowCollector
            }
            if (!isFinished(progress)) {
                if (viewModel.getHareMode() is HareMode.Enabled) {
                    updateHareTitleAndDescription()
                } else {
                    updateTitleAndDescription()
                }
            }
            viewLifecycleOwner.lifecycleScope.launch {
                yield()
                val currentView = view ?: return@launch
                updateProgress(isFromFlow = true, progress = progress)
                if (viewModel.isScreenReaderEnabled()) {
                    val totalSteps = progress.totalStepsRequired
                    Companion.getUdfpsEnrollView(currentView).contentDescription =
                        currentView.context.getString(
                            AR.string.security_settings_udfps_enroll_progress_a11y_message,
                            ((totalSteps - progress.remainingSteps).toFloat() / totalSteps * 100f)
                                .toInt(),
                        )
                }
            }
        }

    private val helpMsgCollector =
        FlowCollector<FingerEnrollState.EnrollHelp?> { enrollHelp ->
            if (enrollHelp != null) {
                Log.d(TAG, "helpMsgCollector(${enrollHelp.helpMsgId}, ${enrollHelp.helpString})")
                if (enrollHelp.helpMsgId == FINGERPRINT_ACQUIRED_IMAGER_DIRTY) {
                    showError(
                        resources.getString(AR.string.fingerprint_acquired_imager_dirty_udfps)
                    )
                    enrollHelper.onEnrollmentHelp()
                } else if (enrollHelp.helpMsgId == FINGERPRINT_ACQUIRED_IMMOBILE) {
                    if (viewModel.getHareMode() is HareMode.Enabled) {
                        showError(getString(UsUdfpsR.string.fingerprint_acquired_immobile_simple))
                        enrollHelper.onEnrollmentHelp()
                    } else if (enrollHelp.helpString.isNotEmpty()) {
                        showError(enrollHelp.helpString)
                        enrollHelper.onEnrollmentHelp()
                    }
                } else if (enrollHelp.helpString.isNotEmpty()) {
                    showError(enrollHelp.helpString)
                    enrollHelper.onEnrollmentHelp()
                }
                adjustScrollableHeaderIfNeeded(view as UdfpsEnrollEnrollingView)
            }
        }

    private val errorMsgCollector =
        FlowCollector<FingerEnrollState.EnrollError?> { enrollError ->
            if (enrollError != null) {
                Log.d(TAG, "errorMsgCollector(${enrollError.errorId})")
                cancelEnroll()
                EnrollUsUdfpsErrorDialog.newInstance(enrollError.errorId, viewModel.isSuw)
                    .show(parentFragmentManager, EnrollUsUdfpsErrorDialog::class.java.name)
            }
        }

    private val acquiredCollector =
        FlowCollector<FingerEnrollState.Acquired?> { acquired ->
            if (acquired != null) {
                enrollHelper.onAcquired(acquired.acquiredGood)
                Log.d(TAG, "onAcquired(), acquiredGood:${acquired.acquiredGood}")
            }
        }

    private val pointerDownCollector =
        FlowCollector<FingerEnrollState.PointerDown?> { pointerDown ->
            if (pointerDown != null) {
                enrollHelper.onPointerDown(pointerDown.fingerId)
            }
        }

    private val pointerUpCollector =
        FlowCollector<FingerEnrollState.PointerUp?> { pointerUp ->
            if (pointerUp != null) {
                enrollHelper.onPointerUp(pointerUp.fingerId)
            }
        }

    private val delayedFinishRunnable = Runnable {
        metricsViewModel.appendAction(OnboardingAction.ACTION_NEXT)
        lifecycleScope.launch {
            findNavController()
                .navigate(
                    R.id.action_enrolling_to_finish,
                    null,
                    if (viewModel.isEnrollable() || viewModel.isFastEnroll) {
                        NavOptionsUseCase.newSkipEnrollNavOptions()
                    } else {
                        NavOptionsUseCase.newPopAllScreensNavOptions()
                    },
                )
        }
    }

    private val dialogDetachedCallback =
        object : FragmentManager.FragmentLifecycleCallbacks() {
            override fun onFragmentDetached(fm: FragmentManager, f: Fragment) {
                Log.d(TAG, "onFragmentDetached(), activityIsFinish:${activity?.isFinishing}, $f")
                if (f is EnrollUsUdfpsErrorDialog && activity?.isFinishing == false) {
                    activity?.recreate()
                }
            }
        }

    override val defaultViewModelProviderFactory: ViewModelProvider.Factory
        get() = UsudfpsViewModelFactory()

    private fun getIllustrationLottieView(): LottieAnimationView? {
        val currentRotation = rotation
        if ((currentRotation != 0 && currentRotation != 2) || !getShouldShowLottie()) {
            return null
        }
        return view!!.requireViewById(UsUdfpsR.id.illustration_lottie)
    }

    private fun getShouldShowLottie(): Boolean {
        val displayDensityUtils = DisplayDensityUtils(requireContext())
        val currentIndex = displayDensityUtils.currentIndex
        val values = displayDensityUtils.values
        val currentDensity = values?.get(currentIndex)
        val defaultDensity = displayDensityUtils.defaultDensity
        Log.d(
            TAG,
            "shouldShowLottie, defaultDensity: $defaultDensity, currentDensity: $currentDensity",
        )
        return requireContext().resources.configuration.fontScale <= 1.0f &&
            currentDensity != null &&
            defaultDensity >= currentDensity
    }

    private val calibratorInitViewModel: UsUdfpsCalibratorViewModel by
        activityViewModels(extrasProducer = { requireActivity().defaultViewModelCreationExtras }) {
            defaultViewModelProviderFactory
        }

    private fun isErrorDialogShown(): Boolean {
        return childFragmentManager.findFragmentByTag(EnrollUsUdfpsErrorDialog::class.java.name) !=
            null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        calibratorInitViewModel.calibrator?.onWaitingPage(lifecycle, childFragmentManager, null)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        observeVibratorStatus()
        viewLifecycleOwner.lifecycleScope.launch {
            rotation = viewModel.rotation.first()
            Companion.bindView(
                view as UdfpsEnrollEnrollingView,
                viewModel.getSensorProp(),
                enrollHelper,
                FooterButton.Builder(requireContext()),
                onSkipClickListener,
            )
            Companion.getTitleText(view).hyphenationFrequency = Layout.HYPHENATION_FREQUENCY_NONE
            Companion.getTitleText(view).accessibilityLiveRegion =
                View.ACCESSIBILITY_LIVE_REGION_ASSERTIVE
            adjustScrollableHeaderIfNeeded(view)

            val lottieView = getIllustrationLottieView()
            lottieView?.setOnClickListener {
                if (lottieView.isAnimating) {
                    lottieView.pauseAnimation()
                } else {
                    lottieView.resumeAnimation()
                }
            }
            Log.d(TAG, "onViewCreated(), bindView finished")
        }

        parentFragmentManager.registerFragmentLifecycleCallbacks(dialogDetachedCallback, true)
        viewLifecycleOwner.lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onStart(owner: LifecycleOwner) {
                    Log.d(
                        TAG,
                        "onStart(), isEnrolling:${viewModel.isEnrolling()}, isErrorDialog:${isErrorDialogShown()}",
                    )
                    if (!isErrorDialogShown()) {
                        if (viewModel.isEnrolling()) {
                            collectEnrollFlows()
                        } else {
                            startEnroll()
                        }
                    }
                    viewLifecycleOwner.lifecycleScope.launch {
                        updateProgressAndHelpMessageWithoutAnimation()
                    }
                    rotationJob = collectInLifecycleScope(viewModel.rotation, ::onRotationChanged)
                    metricsViewModel.setScreen(OnboardingScreen.SCREEN_ENROLLING)
                }

                override fun onStop(owner: LifecycleOwner) {
                    rotationJob?.cancel()
                    cancelEnrollFlows()
                }

                override fun onDestroy(owner: LifecycleOwner) {
                    parentFragmentManager.unregisterFragmentLifecycleCallbacks(
                        dialogDetachedCallback
                    )
                    val isChangingConfigs = requireActivity().isChangingConfigurations
                    Log.d(
                        TAG,
                        "onDestroy(), enrolling:${viewModel.isEnrolling()}, isChangingConfig:$isChangingConfigs",
                    )
                    if (viewModel.isEnrolling() && !isChangingConfigs) {
                        cancelEnroll()
                    }
                }
            }
        )

        Companion.getUdfpsEnrollView(view).accessibilityLiveRegion =
            View.ACCESSIBILITY_LIVE_REGION_ASSERTIVE
    }

    private suspend fun updateProgressAndHelpMessageWithoutAnimation() {
        updateProgress(isFromFlow = false, progress = viewModel.progressFlow.value)
        val enrollHelp = viewModel.helpFlow.replayCache.first()
        if (enrollHelp != null) {
            helpMsgCollector.emit(enrollHelp)
        } else if (viewModel.getHareMode() is HareMode.Enabled) {
            updateHareTitleAndDescription()
        } else {
            updateTitleAndDescription()
        }
    }

    private fun collectEnrollFlows() {
        cancelEnrollFlows()
        progressJob = collectInLifecycleScope(viewModel.progressFlow, progressCollector)
        helpMsgJob = collectInLifecycleScope(viewModel.helpFlow, helpMsgCollector)
        errorMsgJob = collectInLifecycleScope(viewModel.errorFlow, errorMsgCollector)
        acquiredJob = collectInLifecycleScope(viewModel.acquiredFlow, acquiredCollector)
        pointerDownJob = collectInLifecycleScope(viewModel.pointerDownFlow, pointerDownCollector)
        pointerUpJob = collectInLifecycleScope(viewModel.pointerUpFlow, pointerUpCollector)
    }

    private fun cancelEnrollFlows() {
        errorMsgJob?.cancel()
        errorMsgJob = null
        progressJob?.cancel()
        progressJob = null
        helpMsgJob?.cancel()
        helpMsgJob = null
        acquiredJob?.cancel()
        acquiredJob = null
        pointerDownJob?.cancel()
        pointerDownJob = null
        pointerUpJob?.cancel()
        pointerUpJob = null
    }

    private fun startEnroll() {
        if (viewModel.startEnroll()) {
            Log.d(TAG, "startEnroll(), success")
            collectEnrollFlows()
        } else {
            Log.e(TAG, "startEnroll(), failed")
        }
    }

    private fun cancelEnroll() {
        if (!viewModel.isEnrolling()) {
            Log.d(TAG, "cancelEnroll(), failed because isEnrolling is false")
        } else {
            cancelEnrollFlows()
            viewModel.cancelEnroll()
        }
    }

    private fun updateProgress(isFromFlow: Boolean, progress: UsudfpsProgress?) {
        if (!viewModel.isEnrolling()) {
            Log.d(TAG, "Enroll not started yet")
            return
        }
        val finished = isFinished(progress)
        Log.d(TAG, "updateProgress($isFromFlow, $progress), isFinished:$finished")
        if (progress != null) {
            enrollHelper.onEnrollmentProgress(progress.totalStepsRequired, progress.remainingSteps)
            if (finished) {
                if (isFromFlow) {
                    lifecycleScope.launch {
                        delay(400L)
                        delayedFinishRunnable.run()
                    }
                } else {
                    delayedFinishRunnable.run()
                }
            }
        }
    }

    private fun updateHareTitleAndDescription() {
        val stage = viewModel.hareStageFlow.value
        val nextStage = viewModel.nextHareStageFlow.value
        val enrollingView = view as? UdfpsEnrollEnrollingView ?: return
        val shouldShowLottie = getShouldShowLottie()
        Log.d(
            TAG,
            "updateHareTitleAndDescription(): current:$stage, next:$nextStage," +
                " showLottie:$shouldShowLottie",
        )
        val titleText = Companion.getTitleText(enrollingView)
        val title = getString(stage.titleResId)
        titleText.text = title
        titleText.contentDescription = title
        val currentRotation = rotation
        val lottieView =
            if (currentRotation == 0 || currentRotation == 2) {
                enrollingView.requireViewById<LottieAnimationView>(UsUdfpsR.id.illustration_lottie)
            } else {
                null
            }
        val subTitleText = Companion.getSubTitleText(enrollingView)
        val lottieResId = stage.lottieResId
        if (
            lottieView != null &&
                shouldShowLottie &&
                !viewModel.isScreenReaderEnabled() &&
                lottieResId != null
        ) {
            subTitleText.visibility = View.GONE
            LottieCompositionFactory.fromRawRes(requireActivity(), lottieResId).addListener {
                composition ->
                if (composition != lottieView.composition) {
                    lottieView.setComposition(composition)
                    LottieAnimationHelper.get()
                        .applyColor(requireContext(), lottieView, lottieColorMappings)
                }
                lottieView.visibility = View.VISIBLE
                lottieView.playAnimation()
            }
        } else {
            lottieView?.visibility = View.GONE
            val subtitleResId =
                if (vibratorViewModel.isVibratorEnabled().value) {
                    stage.subtitleResId
                } else {
                    stage.vibratorDisabledSubtitleResId
                }
            if (subtitleResId != null) {
                subTitleText.setText(subtitleResId)
                subTitleText.visibility = View.VISIBLE
            } else {
                subTitleText.visibility = View.GONE
            }
        }
        if (
            lottieView != null &&
                shouldShowLottie &&
                !viewModel.isScreenReaderEnabled() &&
                nextStage != stage
        ) {
            preloadNextStageLottie(nextStage.lottieResId, nextStage.toString())
        }
        if (stage.setFocusOnEnrollingView && viewModel.isScreenReaderEnabled()) {
            enrollingView.setFocusOnDescription()
        }
        if (stage.adjustScrollableHeaderIfNeeded) {
            adjustScrollableHeaderIfNeeded(enrollingView)
        }
        if (stage.updateActivityTitle) {
            requireActivity().title = getString(AR.string.security_settings_udfps_enroll_a11y)
        }
    }

    private fun preloadNextStageLottie(nextLottieResId: Int?, nextStage: String) {
        if (nextLottieResId != null) {
            viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
                Log.d(TAG, "preloadNextStageLottie($nextStage)")
                val activity = activity
                if (activity != null) {
                    LottieCompositionFactory.fromRawResSync(activity, nextLottieResId)
                    lottieColorMappings
                }
            }
        }
    }

    private fun updateTitleAndDescription() {
        val stage = viewModel.stageFlow.value
        val nextStage = viewModel.nextStageFlow.value
        val enrollingView = view as? UdfpsEnrollEnrollingView ?: return
        val shouldShowLottie = getShouldShowLottie()
        Log.d(
            TAG,
            "updateTitleAndDescription(): current:$stage, next:$nextStage," +
                " showLottie:$shouldShowLottie",
        )
        val titleText = Companion.getTitleText(enrollingView)
        val title = getString(stage.titleResId)
        titleText.text = title
        titleText.contentDescription = title
        val currentRotation = rotation
        val lottieView =
            if (currentRotation == 0 || currentRotation == 2) {
                enrollingView.requireViewById<LottieAnimationView>(UsUdfpsR.id.illustration_lottie)
            } else {
                null
            }
        val subTitleText = Companion.getSubTitleText(enrollingView)
        val lottieConfig = stage.lottieConfig
        if (
            lottieView != null &&
                shouldShowLottie &&
                !viewModel.isScreenReaderEnabled() &&
                lottieConfig != null
        ) {
            subTitleText.visibility = View.GONE
            val lottieDesc = getString(lottieConfig.descResId)
            LottieCompositionFactory.fromRawRes(requireActivity(), lottieConfig.resId)
                .addListener { composition ->
                    if (composition != lottieView.composition) {
                        lottieView.setComposition(composition)
                        LottieAnimationHelper.get()
                            .applyColor(requireContext(), lottieView, lottieColorMappings)
                    }
                    lottieView.contentDescription = lottieDesc
                    lottieView.visibility = View.VISIBLE
                    lottieView.playAnimation()
                }
        } else {
            lottieView?.visibility = View.GONE
            val subtitleResId =
                if (vibratorViewModel.isVibratorEnabled().value) {
                    stage.subtitleResId
                } else {
                    stage.vibratorDisabledSubtitleResId
                }
            if (subtitleResId != null) {
                subTitleText.setText(subtitleResId)
                subTitleText.visibility = View.VISIBLE
            } else {
                subTitleText.visibility = View.GONE
            }
        }
        if (
            lottieView != null &&
                shouldShowLottie &&
                !viewModel.isScreenReaderEnabled() &&
                nextStage != stage
        ) {
            preloadNextStageLottie(nextStage.lottieConfig?.resId, nextStage.toString())
        }
        if (stage.setFocusOnEnrollingView && viewModel.isScreenReaderEnabled()) {
            enrollingView.setFocusOnDescription()
        }
        if (stage.adjustScrollableHeaderIfNeeded) {
            adjustScrollableHeaderIfNeeded(enrollingView)
        }
        if (stage.updateActivityTitle) {
            requireActivity().title = getString(AR.string.security_settings_udfps_enroll_a11y)
        }
    }

    private fun adjustScrollableHeaderIfNeeded(udfpsEnrollEnrollingView: UdfpsEnrollEnrollingView) {
        val currentRotation = rotation
        if (currentRotation == 0 || currentRotation == 2) {
            adjustScrollableHeader(udfpsEnrollEnrollingView)
        }
    }

    private fun showError(errorMsg: CharSequence) {
        val titleText = Companion.getTitleText(view!!)
        titleText.text = errorMsg
        titleText.contentDescription = errorMsg
        Companion.getSubTitleText(view!!).contentDescription = ""
    }

    private fun onRotationChanged(newRotation: Int) {
        Log.d(TAG, "onRotationChanged(), newRotation: $newRotation oldRotation:$rotation")
        if (rotation == (newRotation + 2) % 4) {
            rotation = newRotation
            (view as UdfpsEnrollEnrollingView?)?.relayoutForFingerprintSensor()
            lifecycleScope.launch {
                Companion.bindView(
                    view as UdfpsEnrollEnrollingView,
                    viewModel.getSensorProp(),
                    enrollHelper,
                    FooterButton.Builder(requireContext()),
                    onSkipClickListener,
                )
                Log.d(TAG, "onRotationChanged(), bindView finished")
            }
        }
    }

    private fun <T> collectInLifecycleScope(flow: Flow<T>, collector: FlowCollector<T>): Job {
        return viewLifecycleOwner.lifecycleScope.launch { flow.collect(collector) }
    }

    private fun isFinished(progress: UsudfpsProgress?): Boolean {
        if (progress == null) return false
        val total = progress.totalStepsRequired + 1
        val completed = (total - progress.remainingSteps).coerceAtLeast(0)
        return (completed * 10000) / total >= 10000
    }

    private fun adjustScrollableHeader(udfpsEnrollEnrollingView: UdfpsEnrollEnrollingView) {
        val scrollView =
            udfpsEnrollEnrollingView.findViewById<ScrollView>(
                com.google.android.setupdesign.R.id.sud_header_scroll_view
            )
        if (scrollView != null) {
            val duration =
                udfpsEnrollEnrollingView.resources
                    .getInteger(AR.integer.config_biometrics_header_scroll_duration)
                    .toLong()
            udfpsEnrollEnrollingView.adjustScrollableHeaderHeight(scrollView, getShouldShowLottie())
            udfpsEnrollEnrollingView.headerVerticalScrolling(scrollView, duration)
        }
    }

    private fun observeVibratorStatus() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                vibratorViewModel.isVibratorEnabled().collect { isEnabled ->
                    Log.d(TAG, "Vibrator enabled: $isEnabled")
                }
            }
        }
    }

    companion object {
        private const val TAG = "EnrollUsUdfpsFragment"

        fun getTitleText(view: View): TextView {
            return view.requireViewById(com.google.android.setupdesign.R.id.suc_layout_title)
        }

        fun getSubTitleText(view: View): TextView {
            return view.requireViewById(com.google.android.setupdesign.R.id.sud_layout_subtitle)
        }

        fun getUdfpsEnrollView(view: View): UdfpsEnrollView {
            return view.requireViewById(UsUdfpsR.id.udfps_animation_view)
        }

        fun bindView(
            udfpsEnrollEnrollingView: UdfpsEnrollEnrollingView,
            fingerprintSensor: FingerprintSensor,
            udfpsEnrollHelper: UdfpsEnrollHelper,
            builder: FooterButton.Builder,
            onClickListener: View.OnClickListener,
        ) {
            udfpsEnrollEnrollingView.initView(fingerprintSensor, udfpsEnrollHelper)
            val footerBarMixin = udfpsEnrollEnrollingView.getMixin(FooterBarMixin::class.java)
            footerBarMixin?.secondaryButton =
                builder
                    .setText(AR.string.security_settings_fingerprint_enroll_enrolling_skip)
                    .setListener(onClickListener)
                    .setButtonType(FooterButton.ButtonType.SKIP)
                    .setTheme(com.google.android.setupdesign.R.style.SudGlifButton_Secondary)
                    .build()
            val progressIndicatorMixin =
                udfpsEnrollEnrollingView.getMixin(FloatingSetupProgressIndicatorMixin::class.java)
            if (progressIndicatorMixin != null) {
                Log.d(TAG, "disableIndicatorClick() as custom string")
                progressIndicatorMixin.disableIndicatorClick(
                    udfpsEnrollEnrollingView.context.getString(
                        R.string.restore_snackbar_msg_during_fingerprint_enrolling
                    )
                )
            }
        }
    }
}
