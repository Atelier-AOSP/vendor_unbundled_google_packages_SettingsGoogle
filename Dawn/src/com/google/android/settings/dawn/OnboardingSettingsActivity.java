/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn;

import android.Manifest;
import android.accounts.Account;
import android.app.Activity;
import android.app.settings.SettingsEnums;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ServiceConnection;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.RemoteException;
import android.os.Trace;
import android.provider.Settings;
import android.util.Log;
import android.view.MenuItem;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;

import com.android.settings.accounts.AddAccountSettings;
import com.android.settings.overlay.FeatureFactory;
import com.android.settingslib.core.instrumentation.MetricsFeatureProvider;

import com.google.android.settings.dawn.MetricEventProperties.ONBOARDING_SOURCE_TYPE;
import com.google.android.settings.intelligence.modules.transit.service.IDataAccessCallback;
import com.google.android.settings.intelligence.modules.transit.service.IDataAccessService;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public class OnboardingSettingsActivity extends FragmentActivity
        implements OnboardingEventInterface, MainServiceRequester {
    private static final String TAG = "OnboardingSettingsActivity";
    static final String ACTION_ONBOARDING = "com.google.android.settings.dawn.action.ONBOARDING";
    private static final String ACTION_ONBOARDING_COMPLETED =
            "com.google.android.settings.dawn.ACTION_ONBOARDING_COMPLETED";
    private static final String SETTINGS_INTELLIGENCE_PACKAGE =
            "com.google.android.settings.intelligence";
    private static final String DATA_ACCESS_SERVICE =
            "com.google.android.settings.intelligence.modules.transit.service.DataAccessService";
    private static final String GMS_PACKAGE = "com.google.android.gms";
    private static final String TIPS_PACKAGE = "com.google.android.apps.tips";
    private static final String EXTRA_ACCOUNT_TYPES = "account_types";
    private static final String EXTRA_ONBOARDING_ENTRY_SOURCE = "extra_onboarding_entry_source";
    private static final String ENTRY_SOURCE_NOTIFICATION = "notification";
    private static final String EXTRA_START_FROM_FIRST_PAGE = "extra_start_from_first_page";
    private static final String ACTION_GET_ACCOUNT_INDEX = "GET_ACCOUNT_INDEX";
    private static final String ACTION_GET_LH_ELIGIBILITY = "GET_LH_ELIGIBILITY";
    private static final String ACTION_RECORD_CONSENT_IMPRESSION = "RECORD_CONSENT_IMPRESSION";
    private static final String ACTION_GET_DATASTORE = "getDatastore";
    private static final String ACTION_SET_DATASTORE = "setDatastore";
    private static final String ACTION_IS_COUNTRY_ALLOWED =
            "IS_COUNTRY_ALLOWED_TO_CONFIG_TRANSIT_CARD";
    private static final String ACTION_SERVICE_DISCONNECTION = "SERVICE_DISCONNECTION";
    private static final String ACTION_BIND_FAILED_MAX_RETRY = "BIND_FAILED_MAX_RETRY";
    private static final String UNKNOWN_ACTION = "UNKNOWN_ACTION_RECEIVED";
    private static final String ERROR_CODE_REMOTE_EXCEPTION = "-1";
    private static final String ERROR_CODE_NOT_BOUND = "-2";
    private static final String ERROR_CODE_JSON = "-3";
    private static final String ERROR_CODE_DISCONNECTED = "-100";
    private static final String LOCATION_HISTORY_STATUS_ON = "3";
    private static final int RESPONSE_CODE_OK = 200;
    private static final int RESPONSE_CODE_UNKNOWN = -999;
    private static final int MAX_RECONNECT_ATTEMPTS = 5;
    private static final long INITIAL_RECONNECT_DELAY_MS = 1000L;
    private static final long MAX_RECONNECT_DELAY_MS = 60000L;

    private static Set<String> sAuthorizedListCache;

    private AccountInfoViewModel mAccountInfoViewModel;
    private ActivityResultLauncher<Intent> mAddAccountActivityResultLauncher;
    private BroadcastReceiver mCompletionReceiver;
    private IDataAccessService mDataAccessService;
    private DataStoreViewModel mDataStoreViewModel;
    private EntrySourceViewModel mEntrySourceViewModel;
    private LocationHistoryViewModel mLocationHistoryViewModel;
    private MetricsFeatureProvider mMetricsFeatureProvider;
    private OnboardingStateViewModel mOnboardingStateViewModel;
    private Bundle mSavedState;
    private TransitCardViewModel mTransitCardViewModel;
    private UserAddressesViewModel mUserAddressesViewModel;
    private boolean mKeepDataStorePrefs = false;
    private boolean mPermissionPageChecked = false;
    private boolean mIsServiceBound = false;
    private boolean mHasAttemptedToBind = false;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private int mReconnectAttempts = 0;
    private boolean mLaunchedFromWallet = false;

    private final Runnable mReconnectServiceRunnable =
            () -> {
                Log.d(
                        TAG,
                        "Attempting to reconnect service via Runnable (retry: "
                                + mReconnectAttempts
                                + ").");
                if (!mIsServiceBound && mDataAccessService == null) {
                    bindServiceInternal();
                } else {
                    Log.d(TAG, "Reconnect skipped: Service already bound or connecting.");
                    resetReconnectAttempts();
                }
            };

    private final ServiceConnection mServiceConnection =
            new ServiceConnection() {
                @Override
                public void onServiceConnected(ComponentName name, IBinder service) {
                    mDataAccessService = IDataAccessService.Stub.asInterface(service);
                    mIsServiceBound = true;
                    Log.d(TAG, "Service connected.");
                    resetReconnectAttempts();
                    if (mUserAddressesViewModel != null) {
                        mUserAddressesViewModel.init(
                                OnboardingSettingsActivity.this, mAccountInfoViewModel);
                    }
                    if (mLocationHistoryViewModel != null) {
                        mLocationHistoryViewModel.init(OnboardingSettingsActivity.this);
                    }
                    if (mTransitCardViewModel != null) {
                        mTransitCardViewModel.init(OnboardingSettingsActivity.this);
                    }
                    if (mDataStoreViewModel != null) {
                        mDataStoreViewModel.init(OnboardingSettingsActivity.this);
                    }
                }

                @Override
                public void onServiceDisconnected(ComponentName name) {
                    mDataAccessService = null;
                    mIsServiceBound = false;
                    Log.d(TAG, "Service disconnected unexpectedly.");
                    scheduleReconnect();
                    if (mUserAddressesViewModel != null) {
                        mUserAddressesViewModel.handleServiceError(
                                ACTION_SERVICE_DISCONNECTION,
                                ERROR_CODE_DISCONNECTED,
                                "service disconnected");
                    }
                    if (mLocationHistoryViewModel != null) {
                        mLocationHistoryViewModel.handleServiceError(
                                ACTION_SERVICE_DISCONNECTION,
                                ERROR_CODE_DISCONNECTED,
                                ACTION_SERVICE_DISCONNECTION);
                    }
                }
            };

    private final IDataAccessCallback mDataAccessCallback =
            new IDataAccessCallback.Stub() {
                @Override
                public void onDataReceived(String dataJson) {
                    String action = UNKNOWN_ACTION;
                    try {
                        JSONObject json = new JSONObject(dataJson);
                        action = json.optString("ACTION", UNKNOWN_ACTION);
                        int responseCode = json.optInt("RESPONSE_CODE", RESPONSE_CODE_UNKNOWN);
                        Log.d(
                                TAG,
                                "Data received, action: "
                                        + action
                                        + ", responseCode: "
                                        + responseCode);
                        if (responseCode == RESPONSE_CODE_OK) {
                            recordTimingMetrics(action, json);
                        }
                        switch (action) {
                            case ACTION_GET_ACCOUNT_INDEX:
                            case UserAddressesViewModel.ACTION_GET_HOME_ADDRESS:
                            case UserAddressesViewModel.ACTION_GET_WORK_ADDRESS:
                                if (mUserAddressesViewModel != null) {
                                    mUserAddressesViewModel.handleServiceData(dataJson);
                                }
                                break;
                            case ACTION_GET_LH_ELIGIBILITY:
                            case ACTION_RECORD_CONSENT_IMPRESSION:
                                if (mLocationHistoryViewModel != null) {
                                    mLocationHistoryViewModel.handleServiceData(dataJson);
                                }
                                break;
                            case ACTION_IS_COUNTRY_ALLOWED:
                                if (mTransitCardViewModel != null) {
                                    mTransitCardViewModel.handleServiceData(dataJson);
                                }
                                break;
                            case ACTION_GET_DATASTORE:
                            case ACTION_SET_DATASTORE:
                                if (mDataStoreViewModel != null) {
                                    mDataStoreViewModel.handleServiceData(dataJson);
                                }
                                break;
                            default:
                                Log.w(TAG, "Unknown ACTION data received： " + action);
                                break;
                        }
                    } catch (JSONException e) {
                        Log.e(TAG, "Failed to parse the service callback JSON:" + e.getMessage());
                        if (mUserAddressesViewModel != null) {
                            mUserAddressesViewModel.handleServiceError(
                                    action, ERROR_CODE_JSON, "Callback for JSON parsing failure");
                        }
                        if (mLocationHistoryViewModel != null) {
                            mLocationHistoryViewModel.handleServiceError(
                                    action, ERROR_CODE_JSON, "Callback for JSON parsing failure");
                        }
                    }
                }

                @Override
                public void onError(String action, String errorCode, String errorMessage) {
                    Log.e(
                            TAG,
                            "Error for action "
                                    + action
                                    + ": Code "
                                    + errorCode
                                    + ", Message: "
                                    + errorMessage);
                    switch (action) {
                        case UserAddressesViewModel.ACTION_GET_WORK_ADDRESS:
                        case ACTION_GET_ACCOUNT_INDEX:
                        case UserAddressesViewModel.ACTION_GET_HOME_ADDRESS:
                            if (mUserAddressesViewModel != null) {
                                mUserAddressesViewModel.handleServiceError(
                                        action, errorCode, errorMessage);
                            }
                            break;
                        case ACTION_RECORD_CONSENT_IMPRESSION:
                        case ACTION_GET_LH_ELIGIBILITY:
                            if (mLocationHistoryViewModel != null) {
                                mLocationHistoryViewModel.handleServiceError(
                                        action, errorCode, errorMessage);
                            }
                            break;
                        case ACTION_GET_DATASTORE:
                        case ACTION_SET_DATASTORE:
                            if (mDataStoreViewModel != null) {
                                mDataStoreViewModel.handleServiceError(
                                        action, errorCode, errorMessage);
                            }
                            break;
                        default:
                            Log.w(TAG, "Unknown ACTION Error： " + action);
                            if (mUserAddressesViewModel != null) {
                                mUserAddressesViewModel.handleServiceError(
                                        action, errorCode, errorMessage);
                            }
                            if (mLocationHistoryViewModel != null) {
                                mLocationHistoryViewModel.handleServiceError(
                                        action, errorCode, errorMessage);
                            }
                            break;
                    }
                }
            };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mSavedState = savedInstanceState;
        Log.d(TAG, "onCreate");
        String callingPackage = getCallingPackage();
        if (callingPackage == null) {
            Log.e(TAG, "Unauthorized launch: calling package is null");
            finish();
            return;
        }
        if (isAuthorized(callingPackage)) {
            Log.d(TAG, "Authorized production launch from: " + callingPackage);
        } else if (isDebugOsBuild()) {
            Log.d(TAG, "Authorized DEBUG-ONLY launch from: " + callingPackage);
        } else {
            Log.e(TAG, "Unauthorized launch from package: " + callingPackage);
            finish();
            return;
        }
        mEntrySourceViewModel = new ViewModelProvider(this).get(EntrySourceViewModel.class);
        mMetricsFeatureProvider = FeatureFactory.getFeatureFactory().getMetricsFeatureProvider();
        Log.d(TAG, "calling package: " + callingPackage);
        recordOnboardingEntryPoint(callingPackage);
        if (callingPackage.equalsIgnoreCase(GMS_PACKAGE)) {
            mLaunchedFromWallet = true;
        }
        setTheme(R.style.DawnMainTheme);
        setContentView(R.layout.onboarding_main_layout);
        initViewModel(savedInstanceState);
        initActivityResultLauncher();
        if (OnboardingUtils.getAccounts(this).length >= 1) {
            bindServiceInternal();
            if (savedInstanceState != null) {
                Log.d(TAG, "onCreate: Activity recreated with accounts.");
            }
        } else if (savedInstanceState == null) {
            Log.d(TAG, "onCreate: no accounts. Launching add account screen.");
            launchAddAccountScreen();
        } else {
            Log.w(TAG, "Finishing because no accounts exist after Activity recreation.");
            finish();
        }
        if (OnboardingUtils.isUiRefreshV2Enabled(this)) {
            mCompletionReceiver =
                    new BroadcastReceiver() {
                        @Override
                        public void onReceive(Context context, Intent intent) {
                            Log.d(TAG, "Onboarding completed broadcast received.");
                            Account activeAccount = OnboardingUtils.getActiveAccount(context);
                            String accountName = activeAccount != null ? activeAccount.name : null;
                            if (accountName != null) {
                                mOnboardingStateViewModel.recordOnboardingCompletion(accountName);
                            }
                        }
                    };
            registerReceiver(
                    mCompletionReceiver,
                    new IntentFilter(ACTION_ONBOARDING_COMPLETED),
                    Manifest.permission.WRITE_SECURE_SETTINGS,
                    null,
                    Context.RECEIVER_EXPORTED);
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        Log.d(TAG, "onStop");
        mHandler.removeCallbacks(mReconnectServiceRunnable);
        Log.d(TAG, "Removed pending reconnect service runnable.");
    }

    private void initViewModel(Bundle savedInstanceState) {
        mAccountInfoViewModel = new ViewModelProvider(this).get(AccountInfoViewModel.class);
        mUserAddressesViewModel = new ViewModelProvider(this).get(UserAddressesViewModel.class);
        mUserAddressesViewModel
                .getAccountIndex()
                .observe(
                        this,
                        mapIndex -> {
                            int accountIndex = getAccountIndex(mapIndex);
                            Log.d(
                                    TAG,
                                    "receive account index： "
                                            + accountIndex
                                            + ", map's index: "
                                            + mapIndex);
                            if (accountIndex < 0) {
                                return;
                            }
                            resetReconnectAttempts();
                            Account[] accounts = OnboardingUtils.getAccounts(this);
                            if (accounts.length >= 1) {
                                setupOnboardingFlow(accounts, accountIndex);
                            }
                            Trace.beginSection("requestLocationHistory");
                            mLocationHistoryViewModel.requestLocationHistoryStatus(accountIndex);
                            Trace.endSection();
                            Trace.beginSection("requestHomeAddress");
                            mUserAddressesViewModel.requestHomeAddress(accountIndex, null);
                            Trace.endSection();
                            Trace.beginSection("requestWorkAddress");
                            mUserAddressesViewModel.requestWorkAddress(accountIndex, null);
                            Trace.endSection();
                        });
        mLocationHistoryViewModel = new ViewModelProvider(this).get(LocationHistoryViewModel.class);
        mLocationHistoryViewModel
                .getLocationHistoryStatus()
                .observe(
                        this,
                        status -> {
                            Log.d(TAG, "receive location history status: " + status);
                            if (mPermissionPageChecked) {
                                return;
                            }
                            mPermissionPageChecked = true;
                            boolean isLocationHistoryOn = LOCATION_HISTORY_STATUS_ON.equals(status);
                            if (isLocationHistoryOn) {
                                Log.d(TAG, "log location history initial on");
                                mMetricsFeatureProvider.action(
                                        this,
                                        SettingsEnums
                                                .ACTION_TRANSIT_ONBOARDING_LOCATION_HISTORY_INITIAL_ON);
                            }
                            boolean isBackgroundLocationOn =
                                    OnboardingUtils.isLocationEnabled(this)
                                            && OnboardingUtils.hasFineLocationPermission(this)
                                            && OnboardingUtils.hasBackgroundLocationPermission(
                                                    this);
                            if (isBackgroundLocationOn) {
                                Log.d(TAG, "log background location initial on");
                                mMetricsFeatureProvider.action(
                                        this,
                                        SettingsEnums
                                                .ACTION_TRANSIT_ONBOARDING_BACKGROUND_LOCATION_INITIAL_ON);
                            }
                            Log.d(
                                    TAG,
                                    "receive isLocationEnabled: "
                                            + OnboardingUtils.isLocationEnabled(this));
                            Log.d(
                                    TAG,
                                    "receive hasFineLocationPermission: "
                                            + OnboardingUtils.hasFineLocationPermission(this));
                            Log.d(
                                    TAG,
                                    "receive hasBackgroundLocationPermission: "
                                            + OnboardingUtils.hasBackgroundLocationPermission(
                                                    this));
                            mLocationHistoryViewModel.setInitialPermissionsEnabled(
                                    isLocationHistoryOn && isBackgroundLocationOn);
                        });
        mTransitCardViewModel = new ViewModelProvider(this).get(TransitCardViewModel.class);
        mDataStoreViewModel = new ViewModelProvider(this).get(DataStoreViewModel.class);
        mOnboardingStateViewModel = new ViewModelProvider(this).get(OnboardingStateViewModel.class);
        mOnboardingStateViewModel.loadInitialState();
    }

    @Override
    public void sendServiceRequest(String action, String requestJson) {
        if (mDataAccessService != null && mIsServiceBound) {
            try {
                mDataAccessService.requestBackendData(requestJson, mDataAccessCallback);
                Log.d(TAG, "Has sent ACTION: " + action + " service request");
            } catch (RemoteException e) {
                Log.e(TAG, "ACTION: " + action + " request failed, " + e.getMessage());
                switch (action) {
                    case UserAddressesViewModel.ACTION_GET_WORK_ADDRESS:
                    case ACTION_GET_ACCOUNT_INDEX:
                    case UserAddressesViewModel.ACTION_GET_HOME_ADDRESS:
                        mUserAddressesViewModel.handleServiceError(
                                action,
                                ERROR_CODE_REMOTE_EXCEPTION,
                                "Remote exception： " + e.getMessage());
                        break;
                    case ACTION_RECORD_CONSENT_IMPRESSION:
                    case ACTION_GET_LH_ELIGIBILITY:
                        mLocationHistoryViewModel.handleServiceError(
                                action,
                                ERROR_CODE_REMOTE_EXCEPTION,
                                "Remote exception：" + e.getMessage());
                        break;
                    case ACTION_GET_DATASTORE:
                    case ACTION_SET_DATASTORE:
                        if (mDataStoreViewModel != null) {
                            mDataStoreViewModel.handleServiceError(
                                    action,
                                    ERROR_CODE_REMOTE_EXCEPTION,
                                    "Remote exception: " + e.getMessage());
                        }
                        break;
                    default:
                        Log.e(TAG, "ACTION: " + action + " is abnormal");
                        break;
                }
            }
            return;
        }
        Log.w(TAG, "service is not bound，can't send ACTION: " + action + " request");
        switch (action) {
            case UserAddressesViewModel.ACTION_GET_WORK_ADDRESS:
            case ACTION_GET_ACCOUNT_INDEX:
            case UserAddressesViewModel.ACTION_GET_HOME_ADDRESS:
                mUserAddressesViewModel.handleServiceError(
                        action, ERROR_CODE_NOT_BOUND, "Service is not bound");
                break;
            case ACTION_RECORD_CONSENT_IMPRESSION:
            case ACTION_GET_LH_ELIGIBILITY:
                mLocationHistoryViewModel.handleServiceError(
                        action, ERROR_CODE_NOT_BOUND, "Service is not bound");
                break;
            case ACTION_GET_DATASTORE:
            case ACTION_SET_DATASTORE:
                if (mDataStoreViewModel != null) {
                    mDataStoreViewModel.handleServiceError(
                            action, ERROR_CODE_NOT_BOUND, "Service is not bound");
                }
                break;
            default:
                Log.w(TAG, "ACTION: " + action + " request bound error");
                break;
        }
    }

    private void bindServiceInternal() {
        if (mIsServiceBound && mDataAccessService != null) {
            Log.d(TAG, "The service has been bound, no need to bind again");
            return;
        }
        if (mServiceConnection == null) {
            Log.e(TAG, "bindServiceInternal: mServiceConnection is null. Cannot bind service.");
            return;
        }
        Intent intent = new Intent(DATA_ACCESS_SERVICE);
        intent.setComponent(new ComponentName(SETTINGS_INTELLIGENCE_PACKAGE, DATA_ACCESS_SERVICE));
        mHasAttemptedToBind = true;
        boolean bound;
        try {
            bound = bindService(intent, mServiceConnection, Context.BIND_AUTO_CREATE);
        } catch (SecurityException e) {
            Log.e(TAG, "SecurityException when trying to bind service: " + e.getMessage());
            resetReconnectAttempts();
            return;
        }
        if (bound) {
            Log.d(TAG, "Attempting to bind service...");
        } else {
            Log.e(
                    TAG,
                    "Failed to initiate service binding. Check service component or"
                            + " manifest.");
            resetReconnectAttempts();
        }
    }

    private void resetReconnectAttempts() {
        mReconnectAttempts = 0;
        mHandler.removeCallbacks(mReconnectServiceRunnable);
        Log.d(TAG, "Reconnect attempts reset.");
    }

    private void scheduleReconnect() {
        int attempt = mReconnectAttempts++;
        if (mReconnectAttempts > MAX_RECONNECT_ATTEMPTS) {
            Log.e(TAG, "Max reconnect attempts reached, giving up on binding service.");
            if (mUserAddressesViewModel != null) {
                mUserAddressesViewModel.handleServiceError(
                        ACTION_BIND_FAILED_MAX_RETRY,
                        "Max retries",
                        "Service binding failed after multiple attempts.");
            }
            if (mLocationHistoryViewModel != null) {
                mLocationHistoryViewModel.handleServiceError(
                        ACTION_BIND_FAILED_MAX_RETRY,
                        "Max retries",
                        "Service binding failed after multiple attempts.");
            }
            return;
        }
        long delayMs =
                Math.min(
                        (long) (Math.pow(2.0d, attempt) * INITIAL_RECONNECT_DELAY_MS),
                        MAX_RECONNECT_DELAY_MS);
        Log.d(
                TAG,
                "Scheduling service reconnect attempt "
                        + mReconnectAttempts
                        + " in "
                        + delayMs
                        + "ms.");
        mHandler.postDelayed(mReconnectServiceRunnable, delayMs);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "onDestroy");
        if (mCompletionReceiver != null) {
            unregisterReceiver(mCompletionReceiver);
            Log.d(TAG, "Unregistered completion receiver.");
        }
        if (mHasAttemptedToBind && mServiceConnection != null) {
            try {
                unbindService(mServiceConnection);
                Log.d(TAG, "Service unbound successfully");
            } catch (IllegalArgumentException e) {
                Log.e(TAG, "Exception during unbinding service: " + e.getMessage());
            }
        } else {
            Log.d(TAG, "Service was never attempted to be bound, no need to unbind.");
        }
        mIsServiceBound = false;
        mDataAccessService = null;
        mHandler.removeCallbacks(mReconnectServiceRunnable);
        if (!mKeepDataStorePrefs) {
            Log.d(TAG, "clear all preferences");
        }
        OnboardingUtils.resetActiveAccount();
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            Log.d(TAG, "onBackPressed");
            onBackPressed();
        }
        return super.onOptionsItemSelected(item);
    }

    private void launchAddAccountScreen() {
        Log.d(TAG, "onActivityResult, add account");
        Intent intent = new Intent(Settings.ACTION_ADD_ACCOUNT);
        intent.setClass(this, AddAccountSettings.class);
        intent.putExtra(EXTRA_ACCOUNT_TYPES, new String[] {OnboardingUtils.ACCOUNT_TYPE_GOOGLE});
        mAddAccountActivityResultLauncher.launch(intent);
    }

    private void initActivityResultLauncher() {
        mAddAccountActivityResultLauncher =
                registerForActivityResult(
                        new ActivityResultContracts.StartActivityForResult(),
                        result -> {
                            Log.d(TAG, "onActivityResult, add account result");
                            if (OnboardingUtils.getAccounts(this).length >= 1) {
                                bindServiceInternal();
                                mUserAddressesViewModel.init(this, mAccountInfoViewModel);
                                return;
                            }
                            Log.d(TAG, "finish the activity");
                            finish();
                        });
    }

    private void showIntroductionFragment() {
        Log.d(TAG, "Showing IntroductionFragment");
        loadFragment(new OnboardingIntroductionFragment());
    }

    private void showAllSetFragment() {
        Log.d(TAG, "Showing OnboardingAllSetFragment");
        loadFragment(new OnboardingAllSetFragment());
    }

    private void loadFragment(Fragment fragment) {
        FragmentManager fragmentManager = getSupportFragmentManager();
        if (fragmentManager.findFragmentByTag(fragment.getClass().getSimpleName()) == null
                || !fragmentManager
                        .findFragmentByTag(fragment.getClass().getSimpleName())
                        .isVisible()) {
            fragmentManager
                    .beginTransaction()
                    .replace(R.id.main_content, fragment, fragment.getClass().getSimpleName())
                    .commit();
            Log.d(TAG, "Showing fragment: " + fragment.getClass().getSimpleName());
        } else {
            Log.d(TAG, "Fragment " + fragment.getClass().getSimpleName() + " is already visible.");
        }
    }

    private void recordOnboardingEntryPoint(String callingPackage) {
        ONBOARDING_SOURCE_TYPE sourceType;
        if (callingPackage.equalsIgnoreCase(GMS_PACKAGE)) {
            sourceType = ONBOARDING_SOURCE_TYPE.WALLET;
        } else if (callingPackage.equalsIgnoreCase(TIPS_PACKAGE)) {
            sourceType = ONBOARDING_SOURCE_TYPE.TIPS;
        } else if (callingPackage.equalsIgnoreCase(SETTINGS_INTELLIGENCE_PACKAGE)) {
            sourceType =
                    ENTRY_SOURCE_NOTIFICATION.equalsIgnoreCase(
                                    getIntent().getStringExtra(EXTRA_ONBOARDING_ENTRY_SOURCE))
                            ? ONBOARDING_SOURCE_TYPE.NOTIFICATION
                            : ONBOARDING_SOURCE_TYPE.MODES;
        } else {
            sourceType = ONBOARDING_SOURCE_TYPE.UNKNOWN;
        }
        mMetricsFeatureProvider.action(
                this, SettingsEnums.ACTION_TRANSIT_ONBOARDING_ENTRY_SOURCE, sourceType.getValue());
        mEntrySourceViewModel.setEntrySource(sourceType);
    }

    private void recordTimingMetrics(String action, JSONObject json) {
        try {
            JSONObject data = new JSONObject(json.optString("DATA"));
            if (action.equals(ACTION_GET_ACCOUNT_INDEX)) {
                recordAmbientTimingMetrics(data.optLong("readAmbientDataDurationMs"));
            } else if (action.equals(ACTION_GET_LH_ELIGIBILITY)) {
                recordEligibilityMetrics(data.optLong("eligibilityCheckDurationMs"));
            } else if (action.equals(UserAddressesViewModel.ACTION_GET_HOME_ADDRESS)
                    || action.equals(UserAddressesViewModel.ACTION_GET_WORK_ADDRESS)) {
                recordAddressTimingMetrics(
                        data.optLong("getAuthTokenDurationMs"),
                        data.optLong("gellerSyncDurationMs"),
                        data.optLong("gellerReadDataDurationMs"),
                        data.optLong("placeApiDurationMs"));
            }
        } catch (JSONException e) {
            Log.w(TAG, "Not JSONObject format: " + e.getMessage());
        }
    }

    private void recordAmbientTimingMetrics(long ambientDataReadTime) {
        if (mMetricsFeatureProvider == null) {
            return;
        }
        Log.d(TAG, "recordAddressTimingMetrics, ambientDataReadTime: " + ambientDataReadTime);
        mMetricsFeatureProvider.action(
                this,
                SettingsEnums.ACTION_TRANSIT_ONBOARDING_AMBIENT_DATA_READ_LATENCY,
                (int) ambientDataReadTime);
    }

    private void recordEligibilityMetrics(long eligibilityReadTime) {
        if (mMetricsFeatureProvider == null) {
            return;
        }
        Log.d(TAG, "recordAddressTimingMetrics, eligibilityReadTime: " + eligibilityReadTime);
        mMetricsFeatureProvider.action(
                this,
                SettingsEnums.ACTION_TRANSIT_ONBOARDING_ELIGIBILITY_CHECK_LATENCY,
                (int) eligibilityReadTime);
    }

    private void recordAddressTimingMetrics(
            long authTokenTime, long gellerSyncTime, long gellerReadTime, long placeApiTime) {
        if (mMetricsFeatureProvider == null) {
            return;
        }
        Log.d(
                TAG,
                "recordAddressTimingMetrics, authTokenTime: "
                        + authTokenTime
                        + ", gellerSyncTime: "
                        + gellerSyncTime
                        + ", gellerReadTime: "
                        + gellerReadTime
                        + ", placeApiTime: "
                        + placeApiTime);
        mMetricsFeatureProvider.action(
                this,
                SettingsEnums.ACTION_TRANSIT_ONBOARDING_LOCATION_FETCH_LATENCY_GET_AUTH_TOKEN,
                (int) authTokenTime);
        mMetricsFeatureProvider.action(
                this,
                SettingsEnums.ACTION_TRANSIT_ONBOARDING_LOCATION_FETCH_LATENCY_GELLER_SYNC,
                (int) gellerSyncTime);
        mMetricsFeatureProvider.action(
                this,
                SettingsEnums.ACTION_TRANSIT_ONBOARDING_LOCATION_FETCH_LATENCY_GELLER_READ,
                (int) gellerReadTime);
        mMetricsFeatureProvider.action(
                this,
                SettingsEnums.ACTION_TRANSIT_ONBOARDING_LOCATION_FETCH_LATENCY_PLACE_API,
                (int) placeApiTime);
        mMetricsFeatureProvider.action(
                this,
                SettingsEnums.ACTION_TRANSIT_ONBOARDING_LOCATION_FETCH_LATENCY_TOTAL,
                (int) (authTokenTime + gellerSyncTime + gellerReadTime + placeApiTime));
    }

    @Override
    public void finishOnboarding() {
        Account activeAccount = OnboardingUtils.getActiveAccount(this);
        mOnboardingStateViewModel.recordOnboardingCompletion(
                activeAccount != null ? activeAccount.name : null);
        Log.d(TAG, "New state has been saved.");
        mKeepDataStorePrefs = true;
        setResult(Activity.RESULT_OK);
        finish();
    }

    public boolean isLaunchedFromWallet() {
        return mLaunchedFromWallet;
    }

    private static boolean isDebugOsBuild() {
        return "userdebug".equals(Build.TYPE) || "eng".equals(Build.TYPE);
    }

    private boolean isAuthorized(String callingPackage) {
        if (sAuthorizedListCache == null) {
            sAuthorizedListCache =
                    Collections.unmodifiableSet(
                            new HashSet<>(
                                    Arrays.asList(
                                            getResources()
                                                    .getStringArray(R.array.authorized_list))));
        }
        return sAuthorizedListCache.contains(callingPackage);
    }

    private void setupInitialFragment() {
        if (mSavedState != null) {
            Log.d(
                    TAG,
                    "Activity recreated, skipping initial fragment setup to let FragmentManager"
                            + " restore state.");
            return;
        }
        boolean startFromFirstPage =
                getIntent().getBooleanExtra(EXTRA_START_FROM_FIRST_PAGE, false);
        Account activeAccount = OnboardingUtils.getActiveAccount(this);
        if (mOnboardingStateViewModel.hasCompletedOnboarding(
                        activeAccount != null ? activeAccount.name : null)
                && !startFromFirstPage) {
            showAllSetFragment();
        } else {
            showIntroductionFragment();
        }
    }

    private void setupOnboardingFlow(Account[] accounts, int accountIndex) {
        mOnboardingStateViewModel
                .isInitialLoadComplete()
                .observe(
                        this,
                        isLoaded -> {
                            if (isLoaded == null || !isLoaded) {
                                return;
                            }
                            Log.d(TAG, "Onboarding state loaded. Setting up initial fragment.");
                            setupInitialFragment();
                        });
    }

    private int getAccountIndex(int mapIndex) {
        return mapIndex == UserAddressesViewModel.ACCOUNT_INDEX_UNKNOWN
                ? OnboardingUtils.getActiveAccountIndex(this)
                : mapIndex;
    }
}
