/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dream;

import android.app.Activity;
import android.app.settings.SettingsEnums;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.util.SparseIntArray;
import android.view.View;

import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.android.settings.dream.DreamAdapter;
import com.android.settings.dream.DreamItemViewTypes;
import com.android.settings.dream.IDreamItem;
import com.android.settings.overlay.FeatureFactory;
import com.android.settingslib.dream.DreamBackend;

import com.google.android.settings.R;
import com.google.android.settings.setup.dock.DockSetupLoggingUtils;
import com.google.android.settings.setup.dock.DockWizardHelper;
import com.google.android.setupcompat.template.FooterBarMixin;
import com.google.android.setupcompat.template.FooterButton;
import com.google.android.setupcompat.util.WizardManagerHelper;
import com.google.android.setupdesign.GlifRecyclerLayout;
import com.google.android.setupdesign.util.ContentStyler;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Dock setup page that picks the screen saver. */
public class DreamSetupActivity extends Activity {
    private static final String EXTRA_SETUP_TYPE = "setup_type";
    private static final int REQUEST_CODE_CUSTOMIZE_DREAM = 101; // ???
    // DockSetupLoggingUtils step of this page.
    private static final int DOCK_SETUP_STEP_DREAM = 2; // ???

    private DreamBackend mBackend;
    private DreamBackend.DreamInfo mActiveDream;
    private boolean mNoDreamSelected = false;
    private FooterButton mPrimaryButton;
    private String[] mPriorityDreams;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        DockWizardHelper.setTheme(this);
        setContentView(R.layout.dream_setup_layout);
        mPriorityDreams =
                getResources().getStringArray(R.array.config_preinstalled_dream_components);
        mBackend = DreamBackend.getInstance(this);
        final List<DreamBackend.DreamInfo> dreamInfos = mBackend.getDreamInfos();
        final List<IDreamItem> items =
                dreamInfos.stream()
                        .sorted(getDreamsComparator())
                        .map(DreamItem::new)
                        .collect(Collectors.toCollection(ArrayList::new));
        items.add(new NoDreamItem());
        mActiveDream =
                mBackend.isEnabled()
                        ? dreamInfos.stream()
                                .filter(dreamInfo -> dreamInfo.isActive)
                                .findFirst()
                                .orElse(null)
                        : null;
        if (getIntent().getIntExtra(EXTRA_SETUP_TYPE, 0) > 0 && mActiveDream != null) {
            DockWizardHelper.goToNext(this, RESULT_FIRST_USER, getIntent());
            finish();
            return;
        }

        final SparseIntArray layouts = new SparseIntArray();
        layouts.append(DreamItemViewTypes.DREAM_ITEM, R.layout.dream_item_suw_layout);
        layouts.append(DreamItemViewTypes.NO_DREAM_ITEM, R.layout.dream_no_screensaver_layout);
        final DreamAdapter adapter = new DreamAdapter<>(layouts, items);

        final GlifRecyclerLayout layout = findViewById(R.id.setup_wizard_layout);
        final RecyclerView recyclerView = layout.getRecyclerView();
        final int margin = (int) ContentStyler.getPartnerContentMarginStart(this);
        recyclerView.setPadding(margin, 0, margin, 0);
        recyclerView.setLayoutManager(
                new DreamSetupAutoFitGridLayoutManager(
                        this,
                        /* spanCount= */ 1,
                        getResources()
                                .getDimensionPixelSize(R.dimen.suw_dream_item_min_column_width)));
        recyclerView.setHasFixedSize(true);
        recyclerView.setAdapter(adapter);
        final GridLayoutManager layoutManager = (GridLayoutManager) recyclerView.getLayoutManager();
        layoutManager.setSpanSizeLookup(
                new GridLayoutManager.SpanSizeLookup() {
                    @Override
                    public int getSpanSize(int position) {
                        final int viewType = recyclerView.getAdapter().getItemViewType(position);
                        final boolean isDreamItem =
                                viewType == DreamItemViewTypes.DREAM_ITEM
                                        || viewType == DreamItemViewTypes.NO_DREAM_ITEM;
                        return position == 0 && !isDreamItem ? layoutManager.getSpanCount() : 1;
                    }
                });

        final FooterBarMixin footerBarMixin = layout.getMixin(FooterBarMixin.class);
        mPrimaryButton =
                new FooterButton.Builder(this)
                        .setListener(this::onPrimaryButtonClicked)
                        .setText(com.android.settings.R.string.wizard_next)
                        .setButtonType(FooterButton.ButtonType.NEXT)
                        .setTheme(com.google.android.setupdesign.R.style.SudGlifButton_Primary)
                        .build();
        updatePrimaryButtonState();
        footerBarMixin.setPrimaryButton(mPrimaryButton);
        footerBarMixin.setSecondaryButton(
                new FooterButton.Builder(this)
                        .setListener(this::onSecondaryButtonClicked)
                        .setText(com.android.settings.R.string.sim_action_no_thanks)
                        .setButtonType(FooterButton.ButtonType.SKIP)
                        .setTheme(com.google.android.setupdesign.R.style.SudGlifButton_Secondary)
                        .build());
        DockSetupLoggingUtils.logSetupStart(DOCK_SETUP_STEP_DREAM);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_CODE_CUSTOMIZE_DREAM || resultCode == RESULT_CANCELED) {
            return;
        }
        DockWizardHelper.goToNext(this, resultCode, getIntent());
    }

    private boolean canCustomizeDream() {
        return mActiveDream != null
                && mActiveDream.settingsComponentName != null
                && Arrays.asList(mPriorityDreams)
                        .contains(mActiveDream.componentName.flattenToString());
    }

    private void updatePrimaryButtonState() {
        mPrimaryButton.setEnabled(mActiveDream != null || mNoDreamSelected);
    }

    private void onPrimaryButtonClicked(View view) {
        final Intent intent = getIntent();
        final boolean isDeferredSetupWizard = WizardManagerHelper.isDeferredSetupWizard(intent);
        if (canCustomizeDream()) {
            final Intent customizeIntent =
                    new Intent().setComponent(mActiveDream.settingsComponentName);
            WizardManagerHelper.copyWizardManagerExtras(intent, customizeIntent);
            if (isDeferredSetupWizard) {
                startActivity(customizeIntent);
            } else {
                startActivityForResult(customizeIntent, REQUEST_CODE_CUSTOMIZE_DREAM);
            }
        } else if (!isDeferredSetupWizard) {
            DockWizardHelper.goToNext(this, RESULT_OK, intent);
        }
        if (isDeferredSetupWizard) {
            setResult(RESULT_CANCELED);
            finish();
        }
    }

    private void onSecondaryButtonClicked(View view) {
        mBackend.setWhenToDream(DreamBackend.NEVER);
        if (WizardManagerHelper.isDeferredSetupWizard(getIntent())) {
            setResult(RESULT_CANCELED);
            finish();
        } else {
            DockWizardHelper.goToNext(this, RESULT_FIRST_USER, getIntent());
        }
    }

    private Map<String, Integer> getDreamPrioritiesMap() {
        final Map<String, Integer> priorities = new HashMap<>();
        for (int i = 0; i < mPriorityDreams.length; i++) {
            priorities.put(mPriorityDreams[i], i);
        }
        return priorities;
    }

    // Preinstalled dreams first, in config order, then the rest by component name.
    private Comparator<DreamBackend.DreamInfo> getDreamsComparator() {
        final Map<String, Integer> priorities = getDreamPrioritiesMap();
        return (first, second) -> {
            final String firstName = first.componentName.flattenToString();
            final String secondName = second.componentName.flattenToString();
            final Integer firstPriority = priorities.get(firstName);
            final Integer secondPriority = priorities.get(secondName);
            if (firstPriority == null && secondPriority == null) {
                return firstName.compareTo(secondName);
            }
            if (firstPriority == null) {
                return 1;
            }
            if (secondPriority == null) {
                return -1;
            }
            return firstPriority.compareTo(secondPriority);
        };
    }

    private class DreamItem implements IDreamItem {
        private final DreamBackend.DreamInfo mDreamInfo;

        private DreamItem(DreamBackend.DreamInfo dreamInfo) {
            mDreamInfo = dreamInfo;
        }

        @Override
        public CharSequence getTitle() {
            return mDreamInfo.caption;
        }

        @Override
        public CharSequence getSummary() {
            return mDreamInfo.description;
        }

        @Override
        public Drawable getIcon() {
            return mDreamInfo.icon;
        }

        @Override
        public void onItemClicked() {
            if (mActiveDream == null) {
                mBackend.setEnabled(true);
            }
            mNoDreamSelected = false;
            mActiveDream = mDreamInfo;
            FeatureFactory.getFeatureFactory()
                    .getMetricsFeatureProvider()
                    .action(
                            SettingsEnums.PAGE_UNKNOWN,
                            SettingsEnums.ACTION_DREAM_SELECT_TYPE,
                            SettingsEnums.SUW_DREAM,
                            mDreamInfo.componentName.flattenToString(),
                            1);
            mBackend.setActiveDream(mDreamInfo.componentName);
            updatePrimaryButtonState();
        }

        @Override
        public Drawable getPreviewImage() {
            return mDreamInfo.previewImage;
        }

        @Override
        public boolean isActive() {
            final ComponentName componentName = mDreamInfo.componentName;
            return mActiveDream != null
                    && componentName != null
                    && componentName.equals(mActiveDream.componentName);
        }
    }

    private class NoDreamItem implements IDreamItem {

        @Override
        public int viewType() {
            return DreamItemViewTypes.NO_DREAM_ITEM;
        }

        @Override
        public CharSequence getTitle() {
            return getText(R.string.dream_no_screen_saver_caption);
        }

        @Override
        public CharSequence getSummary() {
            return getText(R.string.dream_no_screen_saver_description);
        }

        @Override
        public Drawable getIcon() {
            return getDrawable(R.drawable.ic_no_screen_saver);
        }

        @Override
        public void onItemClicked() {
            mActiveDream = null;
            mNoDreamSelected = true;
            FeatureFactory.getFeatureFactory()
                    .getMetricsFeatureProvider()
                    .action(
                            SettingsEnums.PAGE_UNKNOWN,
                            SettingsEnums.ACTION_DREAM_SELECT_TYPE,
                            SettingsEnums.SUW_DREAM,
                            null,
                            1);
            mBackend.setWhenToDream(DreamBackend.NEVER);
            updatePrimaryButtonState();
        }

        @Override
        public Drawable getPreviewImage() {
            return getDrawable(R.drawable.nest_eco_leaf);
        }

        @Override
        public boolean isActive() {
            return mNoDreamSelected;
        }
    }

    private static class DreamSetupAutoFitGridLayoutManager extends GridLayoutManager {
        private final float mColumnWidth;

        DreamSetupAutoFitGridLayoutManager(Context context, int spanCount, float columnWidth) {
            super(context, spanCount);
            mColumnWidth = columnWidth;
        }

        @Override
        public void onLayoutChildren(RecyclerView.Recycler recycler, RecyclerView.State state) {
            final int width = getWidth() - getPaddingRight() - getPaddingLeft();
            setSpanCount(Math.max(1, (int) (width / mColumnWidth)));
            super.onLayoutChildren(recycler, state);
        }
    }
}
