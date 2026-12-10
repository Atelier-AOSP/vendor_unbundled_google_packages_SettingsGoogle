/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.future.biometrics.faceenroll;

import static android.hardware.biometrics.BiometricFaceConstants.FACE_ACQUIRED_GOOD;
import static android.hardware.biometrics.BiometricFaceConstants.FACE_ERROR_TIMEOUT;
import static android.hardware.biometrics.BiometricFaceConstants.FACE_ERROR_VENDOR_BASE;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.hardware.face.Face;
import android.hardware.face.FaceEnrollStages;
import android.hardware.face.FaceManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.os.UserHandle;
import android.text.Layout;
import android.text.TextUtils;
import android.util.Log;
import android.util.Pair;
import android.view.SurfaceHolder;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.LinearInterpolator;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.window.layout.WindowMetrics;
import androidx.window.layout.WindowMetricsCalculator;

import com.android.settings.biometrics.BiometricsOnboardingProto.OnboardingAction;
import com.android.settings.biometrics.BiometricsOnboardingProto.OnboardingScreen;
import com.android.systemui.unfold.compat.ScreenSizeFoldProvider;
import com.android.systemui.unfold.updates.FoldProvider;

import com.google.android.settings.future.biometrics.faceenroll.metrics.BiometricsLogger;
import com.google.android.settings.future.biometrics.faceenroll.metrics.OnboardingEvent;
import com.google.android.settings.future.biometrics.faceenroll.metrics.OnboardingScreenInfoEvent;
import com.google.android.setupcompat.template.FooterBarMixin;
import com.google.android.setupcompat.template.FooterButton;
import com.google.android.setupcompat.util.WizardManagerHelper;
import com.google.android.setupdesign.GlifLayout;
import com.google.android.setupdesign.template.FloatingSetupProgressIndicatorMixin;
import com.google.android.setupdesign.util.ThemeHelper;

import java.util.ArrayList;

/**
 * Face enrollment screen: shows the camera preview with the progress ring and help messages, then
 * hands over to Settings' confirmation screen.
 */
public class EnrollActivity extends AppCompatActivity {
    private static final String TAG = "FaceEnroll/EnrollActivity";

    // Extras and saved state keys, as in AOSP Settings' BiometricEnrollBase and
    // ChooseLockSettingsHelper.
    private static final String EXTRA_KEY_CHALLENGE_TOKEN = "hw_auth_token";
    private static final String EXTRA_KEY_REQUIRE_DIVERSITY = "accessibility_diversity";
    private static final String EXTRA_KEY_NEXT_LAUNCHED = "next_launched";
    private static final String EXTRA_KEY_START_TIME = "start_time";
    private static final String EXTRA_KEY_ONBOARDING_EVENT = "onboarding_event";
    private static final String EXTRA_KEY_ONBOARDING_ACTIONS = "onboarding_actions";
    private static final String EXTRA_LAUNCHED_POSTURE_GUIDANCE = "launched_posture_guidance";
    private static final String EXTRA_KEY_DEBUG_CONSENT = "debug_consent";

    private static final String ACTION_CONFIRM_FACE_ENROLLMENT =
            "com.google.android.settings.action.CONFIRM_FACE_ENROLLMENT";
    private static final String SETTINGS_PACKAGE = "com.android.settings";

    // Result codes, as in AOSP Settings' BiometricEnrollBase.
    private static final int RESULT_FINISHED = RESULT_FIRST_USER;
    private static final int RESULT_SKIP = RESULT_FIRST_USER + 1;
    private static final int RESULT_TIMEOUT = RESULT_FIRST_USER + 2;

    private static final int CONFIRM_FACE_ENROLLMENT_REQUEST = 1; // ??? name
    private static final int REQUEST_POSTURE_GUIDANCE = 7;

    // Postures, as in AOSP Settings' BiometricUtils.
    private static final int DEVICE_POSTURE_UNKNOWN = 0;
    private static final int DEVICE_POSTURE_CLOSED = 1;
    private static final int DEVICE_POSTURE_OPENED = 3;

    // ??? Names reconstructed; the values are stock's.
    private static final int CANCEL_REASON_CONFIGURATION_CHANGED = 0;
    private static final int CANCEL_REASON_SKIP = 1;
    private static final int CANCEL_REASON_POSTURE_CHANGED = 2;
    private static final int CANCEL_REASON_BACK = 3;

    // ??? Vendor errors of the Pixel face HAL; no public names.
    private static final int FACE_ERROR_VENDOR_3 = FACE_ERROR_VENDOR_BASE + 3;
    private static final int FACE_ERROR_VENDOR_LOW_QUALITY = FACE_ERROR_VENDOR_BASE + 5;

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private EnrollStateController mEnrollStateController;
    private HelpMessageDisplayController mHelpMessageDisplayController;
    private TrafficLightDrawable mTrafficLightDrawable;
    private SurfaceHolder mSurfaceHolder;
    private ScreenSizeFoldProvider mScreenSizeFoldProvider;
    private FoldProvider.FoldCallback mFoldCallback = null;
    private Intent mPostureGuidanceIntent = null;
    private OnboardingEvent mOnboardingEvent;
    private ArrayList<Integer> mActions = new ArrayList<>();
    private long mStartTimeMillis;
    private int mUserId;
    private int mAllowEnrollPosture = DEVICE_POSTURE_UNKNOWN;
    private int mDevicePostureState = DEVICE_POSTURE_UNKNOWN;
    private boolean mUse2panesLayout;
    private boolean mIsFromSetupWizard;
    private boolean mIsSingleAngle;
    private boolean mIsRetry;
    private boolean mIsPostureChanged;
    private boolean mLaunchedPostureGuidance;
    private boolean mNextLaunched;

    private final SurfaceHolder.Callback mSurfaceHolderCallback =
            new SurfaceHolder.Callback() {
                @Override
                public void surfaceCreated(SurfaceHolder holder) {
                    if (isFinishing()
                            || mEnrollStateController == null
                            || mEnrollStateController.isEnrollmentComplete()) {
                        Log.w(
                                TAG,
                                "surfaceCreated | not starting enrollment - activity is"
                                        + " finishing");
                    } else {
                        Log.d(TAG, "surfaceCreated | starting enrollment");
                        mEnrollStateController.startEnroll(
                                mUserId, holder.getSurface(), getIntent());
                    }
                }

                @Override
                public void surfaceChanged(
                        SurfaceHolder holder, int format, int width, int height) {
                    Log.d(TAG, "surfaceChanged(width=" + width + ", height=" + height + ")");
                }

                @Override
                public void surfaceDestroyed(SurfaceHolder holder) {
                    Log.w(TAG, "surfaceDestroyed | cancelling active enrollment");
                }
            };

    private final EnrollStateController.Listener mEnrollStateListener =
            new EnrollStateController.AbstractListener() {
                @Override
                public void onEnrollmentComplete(boolean isPartial) {
                    fadeOutSurfaceWithAlpha();
                    prepareDefaultHelpMessage();
                    if (isPartial) {
                        showPartialDialog();
                        return;
                    }
                    final long delayMs = mIsSingleAngle ? 500 : 300;
                    updateOnboardingScreenInfoActions(OnboardingAction.ACTION_NEXT_VALUE);
                    mHandler.postDelayed(EnrollActivity.this::startConfirmationActivity, delayMs);
                }

                @Override
                public void onEnrollmentError(int errorCode, boolean isTimeout) {
                    if (isTimeout) {
                        showTimeoutDialog();
                    } else {
                        showErrorDialog(errorCode);
                    }
                    Log.d(
                            TAG,
                            "onEnrollmentError errorCode = "
                                    + errorCode
                                    + " , isTimeout = "
                                    + isTimeout);
                }

                @Override
                public void onEnrollmentHelp(
                        int helpCode, CharSequence title, CharSequence detail) {
                    handleHelpMessage(helpCode, title, detail);
                }

                @Override
                public void onStageChanged(int oldStage, int newStage) {
                    if (oldStage == FaceEnrollStages.HOLD_STILL_IN_CENTER
                            && newStage == FaceEnrollStages.ENROLLING_MOVEMENT_1) {
                        prepareUrgentDefaultHelpMessage();
                    } else {
                        prepareDefaultHelpMessage();
                    }
                }

                @Override
                public void onUserAcquired(int yIndex) {
                    final CharSequence title;
                    final CharSequence detail;
                    if (mIsSingleAngle) {
                        title = getText(R.string.face_enrolling_title_accessibility_progress);
                        detail = "";
                    } else {
                        final Pair<CharSequence, CharSequence> messages = getDefaultHelpMessages();
                        title = messages.first;
                        detail = messages.second;
                    }
                    handleHelpMessage(FACE_ACQUIRED_GOOD, title, detail);
                }
            };

    protected int getOnboardingScreen() {
        return OnboardingScreen.SCREEN_ENROLLING_VALUE;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        overridePendingTransition(R.anim.sud_slide_next_in, R.anim.sud_slide_next_out);
        super.onCreate(savedInstanceState);
        if (ThemeHelper.shouldApplyGlifExpressiveStyle(getApplicationContext())) {
            if (!ThemeHelper.trySetSuwTheme(this)) {
                setTheme(ThemeHelper.getSuwDefaultTheme(getApplicationContext()));
                ThemeHelper.trySetDynamicColor(this);
            }
        } else {
            ThemeHelper.applyTheme(this);
            ThemeHelper.trySetDynamicColor(this);
        }

        mUse2panesLayout = getResources().getBoolean(R.bool.config_use_face_enroll_2panes_layout);
        Log.d(TAG, "onCreate() mUse2panesLayout:" + mUse2panesLayout);
        setContentView(mUse2panesLayout ? R.layout.face_enroll_2panes : R.layout.face_enroll);

        if (savedInstanceState != null) {
            mLaunchedPostureGuidance =
                    savedInstanceState.getBoolean(EXTRA_LAUNCHED_POSTURE_GUIDANCE);
            mNextLaunched = savedInstanceState.getBoolean(EXTRA_KEY_NEXT_LAUNCHED);
            mStartTimeMillis = savedInstanceState.getLong(EXTRA_KEY_START_TIME, 0);
            mActions = savedInstanceState.getIntegerArrayList(EXTRA_KEY_ONBOARDING_ACTIONS);
            mOnboardingEvent =
                    savedInstanceState.getParcelable(
                            EXTRA_KEY_ONBOARDING_EVENT, OnboardingEvent.class);
        }
        if (mStartTimeMillis <= 0) {
            mStartTimeMillis = SystemClock.elapsedRealtime();
        }
        if (mOnboardingEvent == null) {
            mOnboardingEvent = getOnboardingEventFromIntent(getIntent());
        }
        if (BiometricsLogger.LOGGABLE) {
            Log.d(
                    BiometricsLogger.TAG,
                    getClass().getSimpleName() + ".onCreate event=" + mOnboardingEvent);
        }

        final Intent intent = getIntent();
        mUserId = intent.getIntExtra(Intent.EXTRA_USER_ID, UserHandle.myUserId());
        mIsFromSetupWizard = WizardManagerHelper.isAnySetupWizard(intent);
        mIsSingleAngle = !intent.getBooleanExtra(EXTRA_KEY_REQUIRE_DIVERSITY, true);
        mIsRetry = false;

        final TextView headerTextView = getLayout().getHeaderTextView();
        headerTextView.setMaxLines(getResources().getInteger(R.integer.face_enroll_title_max_lines));
        headerTextView.setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE);
        headerTextView.setBreakStrategy(Layout.BREAK_STRATEGY_SIMPLE);
        setHeader(
                mIsSingleAngle
                        ? getText(R.string.face_enrolling_title_accessibility)
                        : getText(R.string.face_enrolling_center_head_circle));

        mHelpMessageDisplayController =
                new HelpMessageDisplayController((title, detail) -> {
                    setHeader(title);
                    setDescription(detail);
                });
        mTrafficLightDrawable = new TrafficLightDrawable(this, mIsSingleAngle);
        mSurfaceHolder = ((PreviewSurfaceView) findViewById(R.id.surface_view)).getHolder();
        mSurfaceHolder.addCallback(mSurfaceHolderCallback);
        ((ImageView) findViewById(R.id.animation_view)).setImageDrawable(mTrafficLightDrawable);

        final FooterBarMixin footerBarMixin = getLayout().getMixin(FooterBarMixin.class);
        footerBarMixin.setRemoveFooterBarWhenEmpty(false);
        footerBarMixin.setSecondaryButton(
                new FooterButton.Builder(this)
                        .setText(
                                mIsFromSetupWizard
                                        ? R.string.face_enrolling_do_it_later
                                        : R.string.face_enrolling_cancel)
                        .setListener(view -> {
                            updateOnboardingScreenInfoActions(OnboardingAction.ACTION_SKIP_VALUE);
                            cancelWithResult(RESULT_SKIP, CANCEL_REASON_SKIP);
                        })
                        .setButtonType(FooterButton.ButtonType.CANCEL)
                        .setTheme(R.style.SudGlifButton_Secondary)
                        .build());
        footerBarMixin.getSecondaryButton().setVisibility(View.VISIBLE);

        final FloatingSetupProgressIndicatorMixin progressIndicatorMixin =
                getLayout().getMixin(FloatingSetupProgressIndicatorMixin.class);
        if (progressIndicatorMixin != null) {
            Log.d(TAG, "disableIndicatorClick() as custom string");
            progressIndicatorMixin.disableIndicatorClick(
                    getString(R.string.restore_snackbar_msg_during_face_unlock_enrolling));
        }

        mEnrollStateController =
                new EnrollStateController(
                        this,
                        intent.getByteArrayExtra(EXTRA_KEY_CHALLENGE_TOKEN),
                        intent.getBooleanExtra(EXTRA_KEY_DEBUG_CONSENT, false),
                        mIsSingleAngle);
        mEnrollStateController.addListener(mEnrollStateListener);
        mEnrollStateController.addListener(mTrafficLightDrawable.getEnrollStateListener());
        mPostureGuidanceIntent = getPostureGuidancePageIntent();

        getOnBackPressedDispatcher()
                .addCallback(
                        this,
                        new OnBackPressedCallback(true) {
                            @Override
                            public void handleOnBackPressed() {
                                updateOnboardingScreenInfoActions(
                                        OnboardingAction.ACTION_CANCEL_VALUE);
                                cancelWithResult(RESULT_CANCELED, CANCEL_REASON_BACK);
                            }
                        });
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(EXTRA_LAUNCHED_POSTURE_GUIDANCE, mLaunchedPostureGuidance);
        outState.putBoolean(EXTRA_KEY_NEXT_LAUNCHED, mNextLaunched);
        if (mOnboardingEvent != null) {
            outState.putLong(EXTRA_KEY_START_TIME, mStartTimeMillis);
            outState.putIntegerArrayList(EXTRA_KEY_ONBOARDING_ACTIONS, mActions);
            outState.putParcelable(EXTRA_KEY_ONBOARDING_EVENT, mOnboardingEvent);
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (mFoldCallback == null) {
            mFoldCallback =
                    isFolded -> {
                        final int previousPosture = mDevicePostureState;
                        mDevicePostureState =
                                isFolded ? DEVICE_POSTURE_CLOSED : DEVICE_POSTURE_OPENED;
                        mIsPostureChanged = previousPosture != mDevicePostureState;
                        if (shouldShowPostureGuidance(mDevicePostureState, mLaunchedPostureGuidance)
                                && !mNextLaunched) {
                            launchPostureGuidance();
                        }
                        if (mDevicePostureState != DEVICE_POSTURE_UNKNOWN && mIsPostureChanged) {
                            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                        }
                    };
        }
        if (mScreenSizeFoldProvider == null) {
            mScreenSizeFoldProvider = new ScreenSizeFoldProvider(getApplicationContext());
            mScreenSizeFoldProvider.registerCallback(mFoldCallback, getMainExecutor());
            mScreenSizeFoldProvider.onConfigurationChange(getResources().getConfiguration());
            mIsPostureChanged = false;
        }
        if (mUse2panesLayout) {
            final View leftPane = findViewById(R.id.left_pane);
            final View rightPane = findViewById(R.id.right_pane);
            final View horizontalContent = findViewById(R.id.horizontal_content);
            if (!isUnfolded()
                    || isGlifLayoutShow2panes()
                    || leftPane == null
                    || rightPane == null
                    || horizontalContent == null) {
                return;
            }
            leftPane.setVisibility(View.VISIBLE);
            final int outerPadding =
                    getResources()
                            .getDimensionPixelSize(R.dimen.enrolling_page_unfolded_outer_padding);
            horizontalContent.setPadding(
                    outerPadding,
                    horizontalContent.getPaddingTop(),
                    outerPadding,
                    horizontalContent.getPaddingBottom());
            rightPane.setPadding(
                    getResources()
                            .getDimensionPixelSize(R.dimen.enrolling_page_unfolded_inner_padding),
                    rightPane.getPaddingTop(),
                    rightPane.getPaddingRight(),
                    rightPane.getPaddingBottom());
            horizontalContent.requestLayout();
        }
    }

    private boolean isUnfolded() {
        final WindowMetrics windowMetrics =
                WindowMetricsCalculator.getOrCreate().computeCurrentWindowMetrics(this);
        final float minSize = getResources().getDimensionPixelSize(R.dimen.unfolded_min_size);
        return windowMetrics.getBounds().width() > minSize
                && windowMetrics.getBounds().height() > minSize;
    }

    private boolean isGlifLayoutShow2panes() {
        final View landscapeContent = getLayout().findViewById(R.id.sud_landscape_content_area);
        return landscapeContent != null && landscapeContent.getVisibility() == View.VISIBLE;
    }

    @Override
    protected void onStop() {
        super.onStop();
        mHandler.removeCallbacks(null);
        if (mScreenSizeFoldProvider != null) {
            mScreenSizeFoldProvider.unregisterCallback(mFoldCallback);
            mScreenSizeFoldProvider = null;
        }
        final boolean isEnrollmentComplete =
                mEnrollStateController == null || mEnrollStateController.isEnrollmentComplete();
        if (isChangingConfigurations()
                || isEnrollmentComplete
                || mIsRetry
                || isPostureGuidanceShowing(mDevicePostureState, mLaunchedPostureGuidance)) {
            return;
        }
        if (!mIsFromSetupWizard && !isFinishing()) {
            setResult(RESULT_TIMEOUT, newResultIntent());
        }
        cancelEnrollment(this::finish);
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (mScreenSizeFoldProvider != null) {
            mScreenSizeFoldProvider.onConfigurationChange(newConfig);
        }
        cancelWithResult(
                RESULT_CANCELED,
                mIsPostureChanged
                        ? CANCEL_REASON_POSTURE_CHANGED
                        : CANCEL_REASON_CONFIGURATION_CHANGED);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        final OnboardingEvent eventFromData = getOnboardingEventFromIntent(data);
        if (BiometricsLogger.LOGGABLE) {
            Log.d(
                    BiometricsLogger.TAG,
                    getClass().getSimpleName()
                            + ": current event="
                            + mOnboardingEvent
                            + ", eventFromData="
                            + eventFromData);
        }
        if (eventFromData != null) {
            mOnboardingEvent = eventFromData;
        }
        mStartTimeMillis = SystemClock.elapsedRealtime();
        if (BiometricsLogger.LOGGABLE) {
            Log.d(
                    BiometricsLogger.TAG,
                    getClass().getSimpleName() + ": received event=" + mOnboardingEvent);
        }

        if (requestCode == REQUEST_POSTURE_GUIDANCE) {
            mLaunchedPostureGuidance = false;
            mScreenSizeFoldProvider.onConfigurationChange(getResources().getConfiguration());
            if (resultCode == RESULT_CANCELED || resultCode == RESULT_SKIP) {
                if (mEnrollStateController == null
                        || mEnrollStateController.isEnrollmentComplete()) {
                    return;
                }
                mEnrollStateController.ensureCanceled();
                setResult(resultCode, data);
                cancelEnrollment(this::finish);
                return;
            }
            restartEnrollment(false);
            return;
        }
        if (requestCode == CONFIRM_FACE_ENROLLMENT_REQUEST) {
            setResult(resultCode, data);
            finish();
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    @Override
    public void onBackPressed() {
        updateOnboardingScreenInfoActions(OnboardingAction.ACTION_CANCEL_VALUE);
        cancelWithResult(RESULT_CANCELED, CANCEL_REASON_BACK);
    }

    void cancelWithResult(int resultCode, int reason) {
        Log.d(TAG, "Face enroll cancelled, reason = " + reason);
        if (reason == CANCEL_REASON_POSTURE_CHANGED) {
            showPostureChangeMessage();
        }
        if (mEnrollStateController == null || mEnrollStateController.isEnrollmentComplete()) {
            return;
        }
        mEnrollStateController.ensureCanceled();
        setResult(resultCode, newResultIntent());
        cancelEnrollment(() -> {
            if (reason == CANCEL_REASON_POSTURE_CHANGED) {
                final View decorView = getWindow().getDecorView();
                if (decorView != null) {
                    decorView.setVisibility(View.GONE);
                }
            }
            finish();
        });
    }

    void showPostureChangeMessage() {
        Toast.makeText(
                        getApplicationContext(),
                        R.string.face_enrolling_posture_changed_message,
                        Toast.LENGTH_LONG)
                .show();
    }

    private void showPartialDialog() {
        if (isFinishing()) {
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.face_enroll_partial_dialog_title)
                .setMessage(R.string.face_enroll_partial_dialog_message)
                .setPositiveButton(
                        R.string.face_enrolling_error_dialog_ok,
                        (dialog, which) -> {
                            updateOnboardingScreenInfoActions(OnboardingAction.ACTION_NEXT_VALUE);
                            startConfirmationActivity();
                        })
                .setNegativeButton(
                        R.string.face_enroll_dialog_try_again,
                        (dialog, which) -> {
                            mIsRetry = true;
                            updateOnboardingScreenInfoActions(
                                    OnboardingAction.ACTION_FACE_ENROLL_TRY_AGAIN_VALUE);
                            restartEnrollment(true);
                        })
                .setCancelable(false)
                .show();
    }

    private void showTimeoutDialog() {
        if (mIsSingleAngle) {
            showSingleAngleTimeoutDialog();
        } else {
            showMultiAngleTimeoutDialog();
        }
    }

    private void showSingleAngleTimeoutDialog() {
        if (isFinishing() || mLaunchedPostureGuidance) {
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.face_enroll_timeout_dialog_accessibility_title)
                .setMessage(R.string.face_enroll_timeout_dialog_try_again_message)
                .setPositiveButton(
                        R.string.face_enrolling_do_it_later,
                        (dialog, which) -> {
                            updateOnboardingScreenInfoActions(OnboardingAction.ACTION_SKIP_VALUE);
                            setResult(RESULT_SKIP, newResultIntent());
                            finish();
                        })
                .setNegativeButton(
                        R.string.face_enroll_dialog_try_again,
                        (dialog, which) -> {
                            updateOnboardingScreenInfoActions(
                                    OnboardingAction.ACTION_FACE_ENROLL_TRY_AGAIN_VALUE);
                            mIsRetry = true;
                            restartEnrollment(false);
                        })
                .setCancelable(false)
                .show();
    }

    private void showMultiAngleTimeoutDialog() {
        if (isFinishing() || mLaunchedPostureGuidance) {
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.face_enroll_timeout_dialog_title)
                .setMessage(R.string.face_enroll_timeout_dialog_try_accessibility_message)
                .setPositiveButton(
                        R.string.face_enroll_timeout_dialog_try_fast_setup,
                        (dialog, which) -> {
                            updateOnboardingScreenInfoActions(
                                    OnboardingAction.ACTION_FACE_TRY_FAST_ENROLL_VALUE);
                            startSingleAngleEnrollment();
                        })
                .setNegativeButton(
                        R.string.face_enroll_dialog_try_again,
                        (dialog, which) -> {
                            updateOnboardingScreenInfoActions(
                                    OnboardingAction.ACTION_FACE_ENROLL_TRY_AGAIN_VALUE);
                            mIsRetry = true;
                            restartEnrollment(false);
                        })
                .setCancelable(false)
                .show();
    }

    private void showErrorDialog(int errorCode) {
        if (isFinishing() || mLaunchedPostureGuidance) {
            return;
        }
        if (errorCode == FACE_ERROR_VENDOR_LOW_QUALITY) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.face_enrolling_low_quality_dialog_title)
                    .setMessage(R.string.face_enrolling_low_quality_dialog_message)
                    .setPositiveButton(
                            R.string.face_enrolling_do_it_later,
                            (dialog, which) -> {
                                updateOnboardingScreenInfoActions(
                                        OnboardingAction.ACTION_SKIP_VALUE);
                                setResult(RESULT_SKIP, newResultIntent());
                                finish();
                            })
                    .setNegativeButton(
                            R.string.face_enroll_dialog_try_again,
                            (dialog, which) -> {
                                updateOnboardingScreenInfoActions(
                                        OnboardingAction.ACTION_FACE_ENROLL_TRY_AGAIN_VALUE);
                                mIsRetry = true;
                                restartEnrollment(false);
                            })
                    .setCancelable(false)
                    .show();
        } else {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.face_enrolling_error_dialog_title)
                    .setMessage(R.string.face_enrolling_error_dialog_message)
                    .setPositiveButton(R.string.face_enrolling_error_dialog_ok, null)
                    .setOnCancelListener(dialog -> finishWithError(errorCode))
                    .setOnDismissListener(dialog -> finishWithError(errorCode))
                    .show();
        }
    }

    private void startConfirmationActivity() {
        final Intent intent = new Intent(ACTION_CONFIRM_FACE_ENROLLMENT);
        intent.setPackage(SETTINGS_PACKAGE);
        intent.putExtras(getIntent());
        if (mOnboardingEvent != null) {
            addScreenInfoToEvent();
            intent.putExtra(
                    BiometricsLogger.EXTRA_BIOMETRICS_ONBOARDING_EVENT_BYTES,
                    BiometricsLogger.eventToMessageByteArray(mOnboardingEvent));
        }
        startActivityForResult(intent, CONFIRM_FACE_ENROLLMENT_REQUEST);
        mNextLaunched = true;
    }

    private void startSingleAngleEnrollment() {
        getIntent().putExtra(EXTRA_KEY_REQUIRE_DIVERSITY, false);
        restartEnrollment(false);
    }

    private void restartEnrollment(boolean removeEnrollments) {
        mSurfaceHolder.removeCallback(mSurfaceHolderCallback);
        if (removeEnrollments) {
            mEnrollStateController.removeEnrollments(
                    mUserId,
                    new FaceManager.RemovalCallback() {
                        @Override
                        public void onRemovalSucceeded(Face face, int remaining) {
                            super.onRemovalSucceeded(face, remaining);
                            recreate();
                        }
                    });
        } else {
            recreate();
        }
    }

    private void cancelEnrollment(Runnable endAction) {
        fadeOutSurfaceWithAlpha(endAction);
        if (mSurfaceHolder != null) {
            mSurfaceHolder.removeCallback(mSurfaceHolderCallback);
            mSurfaceHolder = null;
        }
        if (mEnrollStateController != null) {
            mEnrollStateController.removeEnrollments(mUserId, new FaceManager.RemovalCallback() {});
            mEnrollStateController.removeListener();
            mEnrollStateController = null;
        }
    }

    private void finishWithError(int errorCode) {
        if (mOnboardingEvent != null) {
            mOnboardingEvent.setErrorCode(errorCode);
        }
        setResult(
                errorCode == FACE_ERROR_TIMEOUT || errorCode == FACE_ERROR_VENDOR_3
                        ? RESULT_SKIP
                        : RESULT_FINISHED,
                newResultIntent());
        cancelEnrollment(this::finish);
    }

    private GlifLayout getLayout() {
        return findViewById(R.id.setup_wizard_layout);
    }

    private void setHeader(CharSequence header) {
        final GlifLayout layout = getLayout();
        if (layout.getHeaderTextView().getText().toString().contentEquals(header)) {
            return;
        }
        layout.setHeaderText(header);
        setTitle(header);
    }

    private void setDescription(CharSequence description) {
        final GlifLayout layout = getLayout();
        if (layout.getDescriptionTextView().getText().toString().contentEquals(description)) {
            return;
        }
        layout.setDescriptionText(description);
    }

    private void handleHelpMessage(int helpCode, CharSequence title, CharSequence detail) {
        if (mEnrollStateController != null) {
            final int stage = mEnrollStateController.getCurrentStage();
            if (stage == FaceEnrollStages.FIRST_FRAME_RECEIVED
                    || stage == FaceEnrollStages.WAITING_FOR_CENTERING) {
                final Pair<CharSequence, CharSequence> messages = getDefaultHelpMessages();
                title = messages.first;
                detail = messages.second;
            }
        }
        mHelpMessageDisplayController.onHelpReceived(helpCode, title, detail != null ? detail : "");
    }

    private void prepareDefaultHelpMessage() {
        final Pair<CharSequence, CharSequence> messages = getDefaultHelpMessages();
        mHelpMessageDisplayController.prepareMessage(messages.first, messages.second);
    }

    private void prepareUrgentDefaultHelpMessage() {
        final Pair<CharSequence, CharSequence> messages = getDefaultHelpMessages();
        mHelpMessageDisplayController.prepareUrgentMessage(messages.first, messages.second);
    }

    private void fadeOutSurfaceWithAlpha() {
        fadeOutSurfaceWithAlpha(null);
    }

    private void fadeOutSurfaceWithAlpha(Runnable endAction) {
        final PreviewSurfaceView surfaceView = findViewById(R.id.surface_view);
        if (surfaceView != null) {
            if (surfaceView.isAttachedToWindow()) {
                final ValueAnimator alphaAnimator = ValueAnimator.ofFloat(1, 0);
                alphaAnimator.setDuration(163);
                alphaAnimator.setInterpolator(new LinearInterpolator());
                alphaAnimator.addUpdateListener(
                        animation -> surfaceView.setAlpha((float) animation.getAnimatedValue()));
                alphaAnimator.addListener(
                        new AnimatorListenerAdapter() {
                            @Override
                            public void onAnimationEnd(Animator animation) {
                                super.onAnimationEnd(animation);
                                surfaceView.setVisibility(View.GONE);
                                if (endAction != null) {
                                    endAction.run();
                                }
                            }
                        });
                alphaAnimator.start();
                return;
            }
            surfaceView.setVisibility(View.GONE);
        }
        if (endAction != null) {
            endAction.run();
        }
    }

    private Pair<CharSequence, CharSequence> getDefaultHelpMessages() {
        final int stage =
                mEnrollStateController != null
                        ? mEnrollStateController.getCurrentStage()
                        : FaceEnrollStages.UNKNOWN;
        final CharSequence title;
        switch (stage) {
            case FaceEnrollStages.UNKNOWN:
            case FaceEnrollStages.FIRST_FRAME_RECEIVED:
            case FaceEnrollStages.WAITING_FOR_CENTERING:
            case FaceEnrollStages.HOLD_STILL_IN_CENTER:
                title =
                        mIsSingleAngle
                                ? getText(R.string.face_enrolling_title_accessibility)
                                : getText(R.string.face_enrolling_center_head_circle);
                break;
            default:
                if (mIsSingleAngle) {
                    title =
                            mEnrollStateController.isEnrollmentComplete()
                                    ? getText(R.string.face_enrolling_title_accessibility_progress)
                                    : getText(R.string.face_enrolling_title_accessibility);
                } else if (mTrafficLightDrawable.getArrowDirection()
                        == TrafficLightDrawable.ARROW_DIRECTION_DOWN) {
                    title = getText(R.string.face_enrolling_tilt_head_down);
                } else {
                    title = getText(R.string.face_enrolling_tilt_head_up);
                }
                break;
        }
        return new Pair<>(title, "");
    }

    private void launchPostureGuidance() {
        final boolean isEnrollmentComplete =
                mEnrollStateController == null || mEnrollStateController.isEnrollmentComplete();
        if (mPostureGuidanceIntent == null || mLaunchedPostureGuidance || isEnrollmentComplete) {
            return;
        }
        mSurfaceHolder.removeCallback(mSurfaceHolderCallback);
        mEnrollStateController.ensureCanceled();
        startActivityForResult(mPostureGuidanceIntent, REQUEST_POSTURE_GUIDANCE);
        mLaunchedPostureGuidance = true;
        overridePendingTransition(0, 0);
    }

    private boolean isPostureGuidanceShowing(int devicePosture, boolean isLaunchedPostureGuidance) {
        return !isPostureAllowEnrollment(devicePosture) && isLaunchedPostureGuidance;
    }

    private boolean isPostureAllowEnrollment(int devicePosture) {
        return mAllowEnrollPosture == DEVICE_POSTURE_UNKNOWN
                || devicePosture == mAllowEnrollPosture;
    }

    private boolean shouldShowPostureGuidance(
            int devicePosture, boolean isLaunchedPostureGuidance) {
        return !isPostureAllowEnrollment(devicePosture) && !isLaunchedPostureGuidance;
    }

    // Reads the guidance page and supported posture from the Settings overlays.
    private Intent getPostureGuidancePageIntent() {
        try {
            final Intent intent = new Intent();
            final Resources settingsRes =
                    getPackageManager().getResourcesForApplication(SETTINGS_PACKAGE);
            final int pageId =
                    settingsRes.getIdentifier(
                            "config_face_enroll_guidance_page", "string", SETTINGS_PACKAGE);
            final int postureId =
                    settingsRes.getIdentifier(
                            "config_face_enroll_supported_posture", "integer", SETTINGS_PACKAGE);
            final String flattenedComponent = settingsRes.getString(pageId);
            mAllowEnrollPosture = settingsRes.getInteger(postureId);
            if (TextUtils.isEmpty(flattenedComponent)) {
                return null;
            }
            final ComponentName component = ComponentName.unflattenFromString(flattenedComponent);
            if (component == null) {
                return null;
            }
            intent.setComponent(component);
            WizardManagerHelper.copyWizardManagerExtras(getIntent(), intent);
            return intent;
        } catch (PackageManager.NameNotFoundException e) {
            Log.e(TAG, "Guidance page intent not found", e);
            return null;
        }
    }

    protected void updateOnboardingScreenInfoActions(int action) {
        if (mOnboardingEvent != null) {
            mActions.add(action);
        }
    }

    protected Intent newResultIntent() {
        if (mOnboardingEvent == null) {
            return null;
        }
        addScreenInfoToEvent();
        final Intent intent = new Intent();
        intent.putExtra(
                BiometricsLogger.EXTRA_BIOMETRICS_ONBOARDING_EVENT_BYTES,
                BiometricsLogger.eventToMessageByteArray(mOnboardingEvent));
        return intent;
    }

    protected OnboardingEvent getOnboardingEventFromIntent(Intent intent) {
        if (intent == null
                || !intent.hasExtra(BiometricsLogger.EXTRA_BIOMETRICS_ONBOARDING_EVENT_BYTES)) {
            return null;
        }
        return BiometricsLogger.messageByteArrayToEvent(
                intent.getByteArrayExtra(BiometricsLogger.EXTRA_BIOMETRICS_ONBOARDING_EVENT_BYTES));
    }

    protected void addScreenInfoToEvent() {
        if (mOnboardingEvent == null) {
            return;
        }
        mOnboardingEvent.addScreenInfo(
                new OnboardingScreenInfoEvent(
                        getOnboardingScreen(),
                        SystemClock.elapsedRealtime() - mStartTimeMillis,
                        mActions.stream().mapToInt(Integer::intValue).toArray()));
        if (BiometricsLogger.LOGGABLE) {
            Log.d(
                    BiometricsLogger.TAG,
                    getClass().getSimpleName()
                            + ": add screen info="
                            + mOnboardingEvent.getScreenInfos());
        }
        mActions.clear();
    }
}
