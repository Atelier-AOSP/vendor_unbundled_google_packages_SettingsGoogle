/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.vpn2;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.settings.R;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/** Bottom sheet prompting the user to exclude carrier apps from Pixel VPN. */
public class CarrierAppsBottomSheetActivity extends Activity {
    static final String EXTRA_CARRIER_APP_LIST = "carrier_app_list";
    static final String EXTRA_INITIALIZE_ALL_CARRIER_APPS = "initialize_all_carrier_apps";

    private final ArrayList<String> mCarrierAppList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        UiUtils.hideNavigationBar(this);
        setContentView(R.layout.vpn_app_bypass_carrier_bottom_sheet);
        List<String> carrierApps = getIntent().getStringArrayListExtra(EXTRA_CARRIER_APP_LIST);
        if (carrierApps == null) {
            carrierApps = new ArrayList<>();
        }
        boolean initializeAll =
                getIntent().getBooleanExtra(EXTRA_INITIALIZE_ALL_CARRIER_APPS, true);
        TextView titleView = requireViewById(R.id.bottom_sheet_title);
        int count = carrierApps.size();
        if (count == 0) {
            titleView.setText(R.string.vpn_bypass_bottom_sheet_zero_carrier_app_title);
        } else if (count == 1) {
            titleView.setText(
                    getString(R.string.vpn_bypass_bottom_sheet_one_carrier_app_title, count));
        } else {
            titleView.setText(
                    getString(
                            R.string.vpn_bypass_bottom_sheet_more_than_one_carrier_app_title,
                            count));
        }
        requireViewById(R.id.bottom_sheet_description)
                .setVisibility(initializeAll ? View.GONE : View.VISIBLE);
        initAdapter(carrierApps);
        requireViewById(R.id.ok_button).setOnClickListener(v -> onOkClick());
        requireViewById(R.id.cancel_button).setOnClickListener(v -> onCancelClick());
        ((TextView) requireViewById(R.id.notification_text))
                .setVisibility(initializeAll ? View.VISIBLE : View.GONE);
    }

    private void initAdapter(List<String> carrierApps) {
        RecyclerView recyclerView = requireViewById(R.id.carrier_apps_list);
        FrameLayout carrierAppsLayout = requireViewById(R.id.carrier_apps_layout);
        if (carrierApps == null || carrierApps.isEmpty()) {
            carrierAppsLayout.setVisibility(View.GONE);
            return;
        }
        mCarrierAppList.addAll(
                carrierApps.stream()
                        .filter(pkg -> PackageUtils.isExistApp(this, pkg))
                        .collect(Collectors.toList()));
        carrierAppsLayout.setVisibility(View.VISIBLE);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        AppBypassCarrierAdapter adapter = new AppBypassCarrierAdapter(this, null);
        recyclerView.setAdapter(adapter);
        adapter.updateDataList(mCarrierAppList);
        adapter.notifyDataSetChanged();
    }

    private void onOkClick() {
        setResult(
                RESULT_OK,
                new Intent().putStringArrayListExtra(EXTRA_CARRIER_APP_LIST, mCarrierAppList));
        finish();
    }

    private void onCancelClick() {
        setResult(RESULT_CANCELED);
        finish();
    }
}
