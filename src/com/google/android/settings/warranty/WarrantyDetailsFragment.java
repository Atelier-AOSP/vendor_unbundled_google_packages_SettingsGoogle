/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.warranty;

import android.app.settings.SettingsEnums;
import android.content.Intent;
import android.os.Bundle;
import android.text.Html;
import android.text.TextUtils;
import android.text.method.LinkMovementMethod;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.android.settings.core.InstrumentedFragment;

import com.google.android.settings.R;

/** Shows the text of the warranty named by the gpn extra. */
public class WarrantyDetailsFragment extends InstrumentedFragment {
    private static final String TAG = "WarrantyDetailsFragment";

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.LIMITED_WARRANTY_DETAILS;
    }

    @Override
    public View onCreateView(
            LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.warranty_content, container, false);
    }

    // Like stock, each check only finishes the activity and carries on.
    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        final Intent intent = getActivity().getIntent();
        if (!intent.hasExtra(WarrantyFragment.EXTRA_GPN)) {
            Log.e(TAG, "No file name, close activity.");
            getActivity().finish();
        }
        final String gpn = intent.getStringExtra(WarrantyFragment.EXTRA_GPN);
        if (TextUtils.isEmpty(gpn)) {
            Log.e(TAG, "Invalid file name, close activity.");
            getActivity().finish();
        }
        final String warranty = WarrantyUtils.readRawFile(getContext(), gpn);
        if (TextUtils.isEmpty(warranty)) {
            Log.e(TAG, "Invalid warranty content, close activity.");
            getActivity().finish();
        }
        final TextView textView = view.findViewById(R.id.warranty_text);
        textView.setText(Html.fromHtml(warranty, Html.FROM_HTML_MODE_COMPACT));
        textView.setMovementMethod(LinkMovementMethod.getInstance());
    }
}
