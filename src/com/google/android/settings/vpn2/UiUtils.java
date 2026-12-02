/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.vpn2;

import android.app.Activity;
import android.content.Context;
import android.graphics.drawable.Drawable;
import android.util.TypedValue;
import android.view.WindowInsets;
import android.view.WindowInsetsController;

import androidx.core.content.ContextCompat;

import java.util.Objects;

/** UI helpers for VPN app bypass screens. */
final class UiUtils {
    private UiUtils() {}

    public static int getColorResIdByAttribute(Context context, int attr) {
        TypedValue typedValue = new TypedValue();
        context.getTheme().resolveAttribute(attr, typedValue, true);
        return typedValue.resourceId;
    }

    public static int getColorByAttribute(Context context, int attr) {
        return ContextCompat.getColor(context, getColorResIdByAttribute(context, attr));
    }

    public static Drawable mutateAndSetTintByColorInt(Context context, int drawableRes, int color) {
        Drawable drawable = ContextCompat.getDrawable(context, drawableRes);
        Objects.requireNonNull(drawable);
        Drawable mutated = drawable.mutate();
        mutated.setTint(color);
        return mutated;
    }

    public static Drawable mutateAndSetTintByColorAttr(
            Context context, int drawableRes, int colorAttr) {
        return mutateAndSetTintByColorInt(
                context, drawableRes, getColorByAttribute(context, colorAttr));
    }

    public static void hideNavigationBar(Activity activity) {
        WindowInsetsController controller =
                activity.getWindow().getDecorView().getWindowInsetsController();
        if (controller != null) {
            controller.hide(WindowInsets.Type.navigationBars());
        }
    }
}
