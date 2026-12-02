/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.connecteddevice.audiosharing;

import android.graphics.drawable.Drawable;
import android.view.View;
import android.widget.ImageView;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.android.settings.R;
import com.android.settings.connecteddevice.audiosharing.AudioSharingFeatureProvider;

public class AudioSharingFeatureProviderGoogleImpl implements AudioSharingFeatureProvider {

    @Override
    public void setQrCode(
            @NonNull Fragment fragment,
            @NonNull View qrcodeContainer,
            @IdRes int qrCodeImageViewId,
            @NonNull Drawable drawable,
            @NonNull String qrCode) {
        final ImageView qrCodeView = qrcodeContainer.findViewById(qrCodeImageViewId);
        if (qrCodeView != null) {
            qrCodeView.setImageDrawable(drawable);
            qrCodeView.setVisibility(View.VISIBLE);
            qrCodeView.setContentDescription(
                    fragment.getContext().getString(R.string.qr_code_content_description));
        }
    }
}
