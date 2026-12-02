/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.display.comfortfilters.ui

import android.graphics.ImageDecoder
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.carousel.MaskableFrameLayout
import kotlin.math.max
import kotlin.math.min

class ComfortFiltersImageCarouselAdapter(
    private val imageList: List<Int>,
    private val resources: ComfortFiltersImageCarouselAdapterResources,
) : RecyclerView.Adapter<ComfortFiltersImageCarouselAdapter.ImageViewHolder>() {

    inner class ImageViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val maskableFrameLayout = view as MaskableFrameLayout
        val imageView: ImageView =
            view.findViewById<ImageView>(resources.carouselImageItemImageViewId).also { imageView ->
                maskableFrameLayout.setOnMaskChangedListener { maskRect ->
                    imageView.alpha =
                        linearInterpolate(
                            0f,
                            1f,
                            resources.carouselFrameMaskWidthInputMinPx.toFloat(),
                            resources.carouselFrameMaskWidthInputMaxPx.toFloat(),
                            maskRect.width(),
                        )
                }
            }
    }

    override fun getItemCount(): Int = imageList.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ImageViewHolder =
        ImageViewHolder(
            LayoutInflater.from(parent.context)
                .inflate(resources.carouselImageItemLayoutId, parent, false)
        )

    override fun onBindViewHolder(holder: ImageViewHolder, position: Int) {
        val imageResId = imageList[position]
        val imageView = holder.imageView
        if (imageView.width > 0 && imageView.height > 0) {
            decodeAndSetImage(imageView, imageResId)
        } else {
            imageView.viewTreeObserver.addOnPreDrawListener(
                object : ViewTreeObserver.OnPreDrawListener {
                    override fun onPreDraw(): Boolean {
                        imageView.viewTreeObserver.removeOnPreDrawListener(this)
                        decodeAndSetImage(imageView, imageResId)
                        return true
                    }
                }
            )
        }
    }

    private fun decodeAndSetImage(imageView: ImageView, imageResId: Int) {
        try {
            val source = ImageDecoder.createSource(imageView.resources, imageResId)
            val drawable =
                ImageDecoder.decodeDrawable(source) { decoder, _, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_DEFAULT
                }
            imageView.setImageDrawable(drawable)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode image for image carousel: $imageResId", e)
        }
    }

    private fun lerp(start: Float, stop: Float, amount: Float): Float =
        start + amount * (stop - start)

    private fun linearInterpolate(
        outputMin: Float,
        outputMax: Float,
        inputMin: Float,
        inputMax: Float,
        value: Float,
    ): Float =
        lerp(
            outputMin,
            outputMax,
            (max(inputMin, min(inputMax, value)) - inputMin) / (inputMax - inputMin),
        )

    private companion object {
        const val TAG = "ComfortFiltersImageCarouselAdapter"
    }
}

data class ComfortFiltersImageCarouselAdapterResources(
    val carouselImageItemLayoutId: Int,
    val carouselImageItemImageViewId: Int,
    val carouselFrameMaskWidthInputMaxPx: Int,
    val carouselFrameMaskWidthInputMinPx: Int,
)
