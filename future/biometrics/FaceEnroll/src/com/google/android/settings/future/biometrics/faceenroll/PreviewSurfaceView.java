/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.future.biometrics.faceenroll;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Outline;
import android.util.AttributeSet;
import android.util.DisplayMetrics;
import android.util.Log;
import android.util.TypedValue;
import android.view.SurfaceView;
import android.view.View;
import android.view.ViewOutlineProvider;

import com.google.android.settings.biometrics.face.Utils;

/**
 * Camera preview surface with a fixed size, scaled to the display density or to the measured
 * size, and clipped to the enrollment circle.
 */
public class PreviewSurfaceView extends SurfaceView {
    private static final String TAG = "PreviewSurfaceView";
    // Same inset as TrafficLightDrawable's cutout.
    private static final int CUTOUT_PADDING_DP = 36;

    private final boolean mUseDynamicScaling;
    private final float mScale;
    private final int mWidth;
    private final int mHeight;

    public PreviewSurfaceView(Context context) {
        this(context, null);
    }

    public PreviewSurfaceView(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public PreviewSurfaceView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        final Resources res = mContext.getResources();
        mUseDynamicScaling = res.getBoolean(R.bool.config_face_preview_dynamic_scaling);
        final DisplayMetrics metrics = res.getDisplayMetrics();
        final TypedValue scale = new TypedValue();
        res.getValue(R.dimen.face_preview_scale, scale, true);
        mScale = (metrics.densityDpi / (float) DisplayMetrics.DENSITY_420) * scale.getFloat();
        mWidth = res.getInteger(R.integer.face_preview_width);
        mHeight = res.getInteger(R.integer.face_preview_height);
        getHolder().setFormat(res.getInteger(R.integer.config_surface_pixel_format));
        final float padding = Utils.dpToPx(context, CUTOUT_PADDING_DP);
        setOutlineProvider(
                new ViewOutlineProvider() {
                    @Override
                    public void getOutline(View view, Outline outline) {
                        final float scaleX = view.getScaleX();
                        final float scaleY = view.getScaleY();
                        if (scaleX > 0 && scaleY > 0 && view.getParent() instanceof View parent) {
                            // The parent's circle inset, in unscaled surface coordinates.
                            final float radiusX = (parent.getWidth() / 2f - padding) / scaleX;
                            final float radiusY = (parent.getHeight() / 2f - padding) / scaleY;
                            if (radiusX <= 0 || radiusY <= 0) {
                                outline.setEmpty();
                                return;
                            }
                            final float centerX = view.getWidth() / 2f;
                            final float centerY = view.getHeight() / 2f;
                            outline.setOval(
                                    (int) Math.ceil(centerX - radiusX),
                                    (int) Math.ceil(centerY - radiusY),
                                    (int) Math.floor(centerX + radiusX),
                                    (int) Math.floor(centerY + radiusY));
                            return;
                        }
                        outline.setEmpty();
                    }
                });
        setClipToOutline(true);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        final float scale =
                mUseDynamicScaling
                        ? Math.max(
                                MeasureSpec.getSize(widthMeasureSpec) / (float) mWidth,
                                MeasureSpec.getSize(heightMeasureSpec) / (float) mHeight)
                        : mScale;
        if (getScaleX() != scale || getScaleY() != scale) {
            setScaleX(scale);
            setScaleY(scale);
            invalidateOutline();
        }
        Log.d(TAG, "scale: " + scale + " width: " + mWidth + " height: " + mHeight);
        setMeasuredDimension(mWidth, mHeight);
    }
}
