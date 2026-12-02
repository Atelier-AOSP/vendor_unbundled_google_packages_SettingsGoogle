/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.future.biometrics.faceenroll;

import android.content.Context;
import android.content.res.Resources;
import android.util.AttributeSet;
import android.util.DisplayMetrics;
import android.util.Log;
import android.util.TypedValue;
import android.view.SurfaceView;

/** Camera preview surface with a fixed size, scaled to the display density. */
public class PreviewSurfaceView extends SurfaceView {
    private static final String TAG = "PreviewSurfaceView";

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
        final DisplayMetrics metrics = res.getDisplayMetrics();
        final TypedValue scale = new TypedValue();
        res.getValue(R.dimen.face_preview_scale, scale, true);
        mScale = (metrics.densityDpi / (float) DisplayMetrics.DENSITY_420) * scale.getFloat();
        mWidth = res.getInteger(R.integer.face_preview_width);
        mHeight = res.getInteger(R.integer.face_preview_height);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        setScaleX(mScale);
        setScaleY(mScale);
        Log.d(TAG, "mScale: " + mScale + " width: " + mWidth + " height: " + mHeight);
        setMeasuredDimension(mWidth, mHeight);
    }
}
