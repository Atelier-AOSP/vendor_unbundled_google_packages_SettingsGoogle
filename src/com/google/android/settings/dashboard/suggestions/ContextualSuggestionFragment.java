/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dashboard.suggestions;

import android.app.ActivityOptions;
import android.app.PendingIntent;
import android.app.settings.SettingsEnums;
import android.content.Context;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.os.Bundle;
import android.os.SystemClock;
import android.service.settings.suggestions.Suggestion;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.fragment.app.FragmentActivity;

import com.android.settings.R;
import com.android.settings.core.InstrumentedFragment;
import com.android.settings.homepage.SettingsHomepageActivity;
import com.android.settings.homepage.SplitLayoutListener;
import com.android.settings.overlay.FeatureFactory;
import com.android.settingslib.suggestions.SuggestionController;
import com.android.settingslib.utils.ThreadUtils;

import java.util.List;

/** Shows the top Settings Intelligence suggestion as a tile on the homepage. */
public class ContextualSuggestionFragment extends InstrumentedFragment
        implements SplitLayoutListener, SuggestionController.ServiceConnectionListener {
    private static final String TAG = "ContextualSuggestFrag";

    // Not one of the platform Suggestion flags; the name is a guess. ???
    private static final int FLAG_DISMISSIBLE = 1 << 2;

    static final String SUGGESTIONS = "suggestions";

    private static List<Suggestion> sSuggestions;

    SuggestionController mSuggestionController;

    private View mSuggestionTile;
    private View mIconFrame;
    private ImageView mIcon;
    private TextView mTitle;
    private TextView mSummary;
    private ImageView mDismiss;
    private boolean mIconVisible = true;
    private boolean mSplitLayoutSupported;
    private boolean mSuggestionsRestored;
    private long mStartTime;

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.SETTINGS_HOMEPAGE;
    }

    @Override
    public void onAttach(Context context) {
        super.onAttach(context);
        mSuggestionController =
                new SuggestionController(
                        context,
                        FeatureFactory.getFeatureFactory()
                                .getSuggestionFeatureProvider()
                                .getSuggestionServiceComponent(),
                        this /* serviceConnectionListener */);
    }

    @Override
    public View onCreateView(
            LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        mSuggestionTile = inflater.inflate(R.layout.suggestion_tile, container, true);
        mIcon = mSuggestionTile.findViewById(android.R.id.icon);
        mIconFrame = mSuggestionTile.findViewById(android.R.id.icon_frame);
        mTitle = mSuggestionTile.findViewById(android.R.id.title);
        mSummary = mSuggestionTile.findViewById(android.R.id.summary);
        mDismiss = mSuggestionTile.findViewById(android.R.id.closeButton);
        if (!mIconVisible) {
            onSplitLayoutChanged(false);
        }
        if (savedInstanceState != null) {
            Log.d(TAG, "Restoring suggestions");
            final List<Suggestion> suggestions =
                    savedInstanceState.getParcelable(SUGGESTIONS, List.class);
            if (suggestions != null) {
                mSuggestionsRestored = true;
                mStartTime = SystemClock.uptimeMillis();
                updateState(suggestions);
            }
        }
        return super.onCreateView(inflater, container, savedInstanceState);
    }

    @Override
    public void onSaveInstanceState(Bundle outState) {
        outState.putParcelableList(SUGGESTIONS, sSuggestions);
        super.onSaveInstanceState(outState);
    }

    @Override
    public void onStart() {
        super.onStart();
        if (mSuggestionController != null) {
            mSuggestionController.start();
        }
    }

    @Override
    public void onStop() {
        if (mSuggestionController != null) {
            mSuggestionController.stop();
        }
        super.onStop();
    }

    @Override
    public void onSplitLayoutChanged(boolean isRegularLayout) {
        mIconVisible = isRegularLayout;
        if (mSplitLayoutSupported && mIconFrame != null) {
            mIconFrame.setVisibility(isRegularLayout ? View.VISIBLE : View.GONE);
        }
    }

    @Override
    public void setSplitLayoutSupported(boolean supported) {
        mSplitLayoutSupported = supported;
    }

    @Override
    public void onServiceConnected() {
        loadSuggestions();
    }

    @Override
    public void onServiceDisconnected() {}

    void loadSuggestions() {
        if (mSuggestionsRestored) {
            mSuggestionsRestored = false;
            return;
        }
        mStartTime = SystemClock.uptimeMillis();
        if (mSuggestionController == null) {
            Log.w(TAG, "Cannot get SuggestionController");
            showSuggestionTile(false);
            return;
        }
        ThreadUtils.postOnBackgroundThread(() -> {
            Log.d(TAG, "Start loading suggestions");
            final List<Suggestion> suggestions = mSuggestionController.getSuggestions();
            Log.d(
                    TAG,
                    "Loaded suggests: "
                            + (suggestions == null ? "null" : String.valueOf(suggestions.size())));
            ThreadUtils.postOnMainThread(() -> updateState(suggestions));
        });
    }

    void updateState(List<Suggestion> suggestions) {
        sSuggestions = suggestions;
        if (suggestions == null || suggestions.isEmpty()) {
            Log.d(TAG, "Remove suggestion");
            showSuggestionTile(false);
            return;
        }
        final Suggestion suggestion = suggestions.get(0);
        if (mIcon != null) {
            mIcon.setImageIcon(suggestion.getIcon());
            if (getContext() != null) {
                mIcon.setColorFilter(
                        new PorterDuffColorFilter(
                                getContext()
                                        .getColor(
                                                com.android.settingslib.widget.theme.R.color
                                                        .settingslib_materialColorOnSecondaryContainer),
                                PorterDuff.Mode.SRC_IN));
            }
        }
        if (mTitle == null || TextUtils.isEmpty(suggestion.getTitle())) {
            Log.d(TAG, "No Suggestion title, removing");
            showSuggestionTile(false);
            return;
        }
        mTitle.setText(suggestion.getTitle());
        if (mSummary != null) {
            if (TextUtils.isEmpty(suggestion.getSummary())) {
                mSummary.setVisibility(View.GONE);
            } else {
                mSummary.setVisibility(View.VISIBLE);
                mSummary.setText(suggestion.getSummary());
            }
        }
        if (mDismiss != null && (suggestion.getFlags() & FLAG_DISMISSIBLE) != 0) {
            mDismiss.setVisibility(View.VISIBLE);
            mDismiss.setOnClickListener(v -> {
                ThreadUtils.postOnBackgroundThread(
                        () -> mSuggestionController.dismissSuggestions(suggestion));
                if (suggestions.size() > 1) {
                    mDismiss.setVisibility(View.GONE);
                    updateState(suggestions.subList(1, suggestions.size()));
                } else {
                    sSuggestions = null;
                    mSuggestionTile.setVisibility(View.GONE);
                }
            });
        }
        mSuggestionTile.setOnClickListener(v -> {
            ThreadUtils.postOnBackgroundThread(
                    () -> mSuggestionController.launchSuggestion(suggestion));
            sSuggestions = null;
            try {
                suggestion
                        .getPendingIntent()
                        .send(
                                ActivityOptions.makeBasic()
                                        .setPendingIntentBackgroundActivityStartMode(
                                                ActivityOptions
                                                        .MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
                                        .toBundle());
            } catch (PendingIntent.CanceledException e) {
                Log.w(TAG, "Failed to start suggestion " + suggestion.getTitle());
            }
        });
        showSuggestionTile(true);
    }

    void showSuggestionTile(boolean show) {
        final long loadTime = SystemClock.uptimeMillis() - mStartTime;
        Log.d(TAG, "Total loading time: " + loadTime + " ms");
        mMetricsFeatureProvider.action(
                getContext(), SettingsEnums.ACTION_CONTEXTUAL_HOME_SHOW, (int) loadTime);
        final FragmentActivity activity = getActivity();
        if (activity != null && activity instanceof SettingsHomepageActivity) {
            ((SettingsHomepageActivity) activity).showHomepageWithSuggestion(show);
        }
    }
}
