/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.warranty;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Html;
import android.text.Spanned;
import android.text.method.LinkMovementMethod;
import android.util.Log;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.VisibleForTesting;
import androidx.fragment.app.FragmentActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.settings.R;
import com.google.android.setupcompat.template.FooterBarMixin;
import com.google.android.setupcompat.template.FooterButton;
import com.google.android.setupcompat.util.WizardManagerHelper;
import com.google.android.setupdesign.GlifLayout;
import com.google.android.setupdesign.items.IItem;
import com.google.android.setupdesign.items.Item;
import com.google.android.setupdesign.items.ItemGroup;
import com.google.android.setupdesign.items.RecyclerItemAdapter;
import com.google.android.setupdesign.template.RecyclerMixin;
import com.google.android.setupdesign.util.ThemeHelper;

import java.util.List;
import java.util.concurrent.TimeUnit;

/** Setup wizard page that shows the warranties of this device. */
public class SuwWarrantyActivity extends FragmentActivity
        implements RecyclerItemAdapter.OnItemSelectedListener {
    private static final String TAG = "SuwWarrantyActivity";
    private static final String KEY_IS_DIALOG_SHOWN = "isDialogShown";
    private static final String PARAGRAPH_SEPARATOR = "<br/><br/>";
    private static final String DIALOG_FONT_FAMILY = "google-sans-text";

    @VisibleForTesting static final String FIELD_LOADING_TEXT_DURATION = "loadingTextDuration";
    @VisibleForTesting static final String FIELD_USER_STAY_DURATION = "userStayDuration";

    @VisibleForTesting static AlertDialog sAlertDialog;
    @VisibleForTesting static AlertDialog.Builder sAlertDialogBuilder;

    private final Intent mData = new Intent();
    private GlifLayout mGlifLayout;
    private List<WarrantyInfo> mWarrantyInfos;
    @VisibleForTesting boolean mIsDialogShown;
    @VisibleForTesting long mLoadingTextTimeNano;
    @VisibleForTesting long mStartPageTimeNano;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        final boolean isInitialSetupWizard = WizardManagerHelper.isInitialSetupWizard(getIntent());
        mWarrantyInfos = getWarrantyInfos();
        if (!isInitialSetupWizard || mWarrantyInfos.isEmpty()) {
            Log.w(
                    TAG,
                    "Warranty page skipped, isInitSuw="
                            + isInitialSetupWizard
                            + ", or warranty is empty");
            setResult(RESULT_FIRST_USER);
            finish();
            return;
        }
        setThemeForPage();
        setupLayout();
        setupContent();
        createFooterButton();
        tryShowDialogWhenConfigChanged(savedInstanceState);
    }

    @VisibleForTesting
    List<WarrantyInfo> getWarrantyInfos() {
        return new WarrantyManager(this).getWarrantyInfos();
    }

    @Override
    protected void onStart() {
        super.onStart();
        mStartPageTimeNano = System.nanoTime();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(KEY_IS_DIALOG_SHOWN, mIsDialogShown);
        if (sAlertDialog != null && mIsDialogShown) {
            sAlertDialog.dismiss();
        }
    }

    @Override
    public void onItemSelected(IItem item) {
        if (!(item instanceof CountryItem)) {
            Log.w(TAG, "Unknown item clicked.");
            return;
        }
        showWarrantyContentDialog(((CountryItem) item).getWarrantyContent());
    }

    private void tryShowDialogWhenConfigChanged(Bundle savedInstanceState) {
        if (savedInstanceState == null
                || !savedInstanceState.getBoolean(KEY_IS_DIALOG_SHOWN)
                || sAlertDialog == null) {
            return;
        }
        mIsDialogShown = true;
        sAlertDialog.show();
    }

    private void setThemeForPage() {
        if (ThemeHelper.trySetSuwTheme(this)) {
            Log.i(TAG, "Successfully set SUW theme");
        } else {
            Log.w(TAG, "Failed to set SUW theme");
        }
    }

    private void setupLayout() {
        setContentView(R.layout.suw_warranty_layout);
        mGlifLayout = findViewById(R.id.setup_wizard_layout);
        if (ThemeHelper.shouldApplyGlifExpressiveStyle(this)) {
            mGlifLayout.setIcon(getDrawable(R.drawable.ic_logo_google_expressive));
        }
        mGlifLayout.setDescriptionText(
                styledString(getResources().getString(R.string.suw_warranty_description)));
        mGlifLayout
                .findManagedViewById(com.android.settings.R.id.sud_layout_subtitle)
                .setContentDescription(
                        getResources().getString(R.string.suw_warranty_description_content));
    }

    private void setupContent() {
        final RecyclerItemAdapter adapter =
                (RecyclerItemAdapter) mGlifLayout.getMixin(RecyclerMixin.class).getAdapter();
        adapter.setOnItemSelectedListener(this);
        final ItemGroup itemGroup = (ItemGroup) adapter.getRootItemHierarchy();
        itemGroup.clear();
        if (mWarrantyInfos == null) {
            return;
        }
        final long startTimeNano = System.nanoTime();
        for (WarrantyInfo warrantyInfo : mWarrantyInfos) {
            itemGroup.addChild(
                    new CountryItem(warrantyInfo.getDisplayName(), warrantyInfo.getWarranty(this)));
        }
        // Stock divides the start time, not the elapsed time, by the number of warranties.
        mLoadingTextTimeNano =
                calculateDurationInMillisUnitNow(startTimeNano / mWarrantyInfos.size());
    }

    private void createFooterButton() {
        mGlifLayout
                .getMixin(FooterBarMixin.class)
                .setPrimaryButton(
                        new FooterButton.Builder(this)
                                .setListener(this::onPrimaryButtonClicked)
                                .setText(R.string.suw_warranty_next_button_text)
                                .setButtonType(FooterButton.ButtonType.NEXT)
                                .setTheme(
                                        com.google.android.setupdesign.R.style
                                                .SudGlifButton_Primary)
                                .build());
    }

    private void onPrimaryButtonClicked(View view) {
        mData.putExtra(
                FIELD_USER_STAY_DURATION, calculateDurationInMillisUnitNow(mStartPageTimeNano));
        mData.putExtra(FIELD_LOADING_TEXT_DURATION, mLoadingTextTimeNano);
        setResult(RESULT_OK, mData);
        finish();
    }

    private DialogInterface.OnClickListener dialogListener() {
        return (dialog, which) -> {
            cleanupDialog();
            dialog.dismiss();
        };
    }

    private void showWarrantyContentDialog(String warrantyContent) {
        mIsDialogShown = true;
        final View view =
                LayoutInflater.from(this).inflate(R.layout.suw_warranty_dialog_layout, null);
        final LinearLayout container = view.findViewById(R.id.suw_warranty_dialog);
        for (String paragraph : warrantyContent.split(PARAGRAPH_SEPARATOR)) {
            final TextView textView = new TextView(this);
            setupTextViewStyle(textView);
            textView.setText(styledString(paragraph));
            textView.setMovementMethod(LinkMovementMethod.getInstance());
            container.addView(textView);
        }
        if (ThemeHelper.shouldApplyGlifExpressiveStyle(this)) {
            // Stock does not keep this dialog in sAlertDialog, so it is not restored after a
            // configuration change.
            new MaterialAlertDialogBuilder(this)
                    .setView(view)
                    .setPositiveButton(R.string.suw_warranty_ok_button_text, dialogListener())
                    .setCancelable(false)
                    .setOnCancelListener(dialog -> cleanupDialog())
                    .create()
                    .show();
            return;
        }
        sAlertDialogBuilder = new AlertDialog.Builder(this);
        sAlertDialogBuilder.setView(view);
        sAlertDialogBuilder.setPositiveButton(
                R.string.suw_warranty_positive_button_text, dialogListener());
        sAlertDialog = sAlertDialogBuilder.create();
        sAlertDialog.show();
        sAlertDialog.setCanceledOnTouchOutside(false);
        sAlertDialog.setOnCancelListener(dialog -> cleanupDialog());
        sAlertDialog.getWindow().setTitle(getString(R.string.limited_warranty_title));
    }

    private void setupTextViewStyle(TextView textView) {
        textView.setPadding(
                getResources()
                        .getDimensionPixelSize(R.dimen.suw_warranty_dialog_textview_padding_left),
                0,
                0,
                getResources()
                        .getDimensionPixelSize(
                                R.dimen.suw_warranty_dialog_textview_padding_bottom));
        textView.setTextSize(
                TypedValue.COMPLEX_UNIT_PX,
                getResources().getDimension(R.dimen.suw_warranty_dialog_textview_text_size));
        textView.setTextColor(
                getColor(com.google.android.setupdesign.R.color.sud_system_primary_text));
        textView.setTypeface(Typeface.create(DIALOG_FONT_FAMILY, Typeface.NORMAL));
    }

    private Spanned styledString(String text) {
        return Html.fromHtml(text, Html.FROM_HTML_MODE_COMPACT);
    }

    private static long calculateDurationInMillisUnitNow(long startTimeNano) {
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startTimeNano);
    }

    private void cleanupDialog() {
        mIsDialogShown = false;
        sAlertDialog = null;
    }

    class CountryItem extends Item {
        private final String mWarrantyContent;

        CountryItem(String title, String warrantyContent) {
            setTitle(title);
            mWarrantyContent = warrantyContent;
        }

        public String getWarrantyContent() {
            return mWarrantyContent;
        }
    }
}
