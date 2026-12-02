/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.vpn2;

import android.app.Application;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.net.VpnManager;
import android.util.Log;

import androidx.annotation.VisibleForTesting;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.common.util.concurrent.FutureCallback;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListeningExecutorService;
import com.google.common.util.concurrent.MoreExecutors;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

/** ViewModel managing the enabled and candidate Pixel VPN app bypass lists. */
public class AppBypassViewModel extends AndroidViewModel {
    private static final String TAG = "AppBypassViewModel";

    private final ListeningExecutorService mExecutorService =
            MoreExecutors.listeningDecorator(Executors.newSingleThreadExecutor());
    private final MutableLiveData<Boolean> mSetAppBypassEnabledLiveData = new MutableLiveData<>();
    private final FutureCallback<Boolean> mAppExclusionListUpdaterCb =
            new FutureCallback<>() {
                @Override
                public void onSuccess(Boolean result) {
                    mSetAppBypassEnabledLiveData.postValue(result);
                }

                @Override
                public void onFailure(Throwable t) {
                    Log.w(TAG, "set VPN application bypass failed.");
                }
            };
    private final VpnManager mVpnManager;

    @VisibleForTesting
    MutableLiveData<List<String>> mAppBypassEnabledLiveData = new MutableLiveData<>();

    @VisibleForTesting
    MutableLiveData<List<String>> mAppBypassCandidateLiveData = new MutableLiveData<>();

    @VisibleForTesting final Comparator<String> mComparator;

    public AppBypassViewModel(Application application) {
        super(application);
        mVpnManager = application.getSystemService(VpnManager.class);
        mComparator =
                Comparator.comparing(
                        pkg -> AppBypassUtils.getApplicationLabel(application, pkg),
                        String.CASE_INSENSITIVE_ORDER);
    }

    public LiveData<List<String>> getAppBypassCandidateLiveData() {
        return mAppBypassCandidateLiveData;
    }

    public LiveData<List<String>> getAppBypassEnabledLiveData() {
        return mAppBypassEnabledLiveData;
    }

    public LiveData<Boolean> getSetAppBypassEnabledLiveData() {
        return mSetAppBypassEnabledLiveData;
    }

    public void fillAppBypassLists() {
        Futures.addCallback(
                Futures.submit(this::queryAppBypassEnabled, mExecutorService),
                new FutureCallback<List<String>>() {
                    @Override
                    public void onSuccess(List<String> bypassList) {
                        mAppBypassEnabledLiveData.postValue(bypassList);
                        fillAppBypassCandidate(bypassList);
                    }

                    @Override
                    public void onFailure(Throwable t) {
                        Log.w(TAG, "get VPN application bypass failed.");
                    }
                },
                mExecutorService);
    }

    @VisibleForTesting
    void fillAppBypassCandidate(List<String> bypassListResult) {
        Futures.addCallback(
                Futures.submit(this::queryAppBypassCandidate, mExecutorService),
                new FutureCallback<List<ApplicationInfo>>() {
                    @Override
                    public void onSuccess(List<ApplicationInfo> installedApps) {
                        List<String> candidates = new ArrayList<>();
                        for (String pkg : AppBypassUtils.fetchNameListFromInfoList(installedApps)) {
                            if (!bypassListResult.contains(pkg)) {
                                candidates.add(pkg);
                            }
                        }
                        candidates.sort(mComparator);
                        mAppBypassCandidateLiveData.postValue(candidates);
                    }

                    @Override
                    public void onFailure(Throwable t) {
                        Log.d(TAG, "get VPN application bypass candidates failed.");
                    }
                },
                mExecutorService);
    }

    public void addAppToBypassList(String packageName) {
        appExclusionListUpdater(packageName, true);
    }

    public void addAppListToBypassList(List<String> packageNameList) {
        appExclusionListUpdater(packageNameList, true);
    }

    public void removeAppFromBypassList(String packageName) {
        appExclusionListUpdater(packageName, false);
    }

    public void removeAppListFromBypassList(List<String> packageNameList) {
        appExclusionListUpdater(packageNameList, false);
    }

    private void appExclusionListUpdater(String targetPackageName, boolean add) {
        Futures.addCallback(
                Futures.submit(this::queryAppBypassEnabled, mExecutorService),
                new FutureCallback<List<String>>() {
                    @Override
                    public void onSuccess(List<String> currentList) {
                        List<String> updatedList = new ArrayList<>();
                        if (currentList != null) {
                            updatedList.addAll(currentList);
                        }
                        if (add) {
                            updatedList.add(targetPackageName);
                            updatedList.sort(mComparator);
                        } else if (updatedList.isEmpty()) {
                            return;
                        } else {
                            updatedList.remove(targetPackageName);
                        }
                        Futures.addCallback(
                                Futures.submit(
                                        () -> setAppExclusionList(updatedList), mExecutorService),
                                mAppExclusionListUpdaterCb,
                                mExecutorService);
                    }

                    @Override
                    public void onFailure(Throwable t) {
                        Log.d(TAG, "set VPN application bypass failed.");
                    }
                },
                mExecutorService);
    }

    private void appExclusionListUpdater(List<String> packageNameList, boolean add) {
        Futures.addCallback(
                Futures.submit(this::queryAppBypassEnabled, mExecutorService),
                new FutureCallback<List<String>>() {
                    @Override
                    public void onSuccess(List<String> currentList) {
                        List<String> updatedList = new ArrayList<>();
                        if (add) {
                            if (currentList.isEmpty()) {
                                updatedList.addAll(packageNameList);
                            } else {
                                Set<String> merged = new HashSet<>(currentList);
                                merged.addAll(packageNameList);
                                updatedList.addAll(merged.stream().toList());
                            }
                            updatedList.sort(mComparator);
                        } else {
                            if (currentList.isEmpty()) {
                                return;
                            }
                            updatedList.addAll(currentList);
                            updatedList.removeAll(packageNameList);
                        }
                        Futures.addCallback(
                                Futures.submit(
                                        () -> setAppExclusionList(updatedList), mExecutorService),
                                mAppExclusionListUpdaterCb,
                                mExecutorService);
                    }

                    @Override
                    public void onFailure(Throwable t) {
                        Log.d(TAG, "set VPN application bypass failed.");
                    }
                },
                mExecutorService);
    }

    private List<String> queryAppBypassEnabled() {
        PackageManager pm = getApplication().getPackageManager();
        return AppBypassUtils.getAppExclusionList(getApplication()).stream()
                .filter(pkg ->
                        PackageUtils.hasLauncherIntent(pm, pkg)
                                || PackageUtils.hasCarIntent(pm, pkg))
                .collect(Collectors.toCollection(ArrayList::new));
    }

    private List<ApplicationInfo> queryAppBypassCandidate() {
        PackageManager pm = getApplication().getPackageManager();
        return pm
                .getInstalledApplications(
                        PackageManager.ApplicationInfoFlags.of(PackageManager.GET_META_DATA))
                .stream()
                .filter(info ->
                        info.enabled
                                && (PackageUtils.hasLauncherIntent(pm, info.packageName)
                                        || PackageUtils.hasCarIntent(pm, info.packageName)))
                .collect(Collectors.toCollection(ArrayList::new));
    }

    private boolean setAppExclusionList(List<String> exclusionList) {
        for (String pkg :
                AppBypassSharedPreferenceUtils.getPredefinedExclusionList(getApplication())) {
            if (!exclusionList.contains(pkg)) {
                exclusionList.add(pkg);
            }
        }
        return AppBypassUtils.setAppExclusionList(getApplication(), exclusionList);
    }
}
