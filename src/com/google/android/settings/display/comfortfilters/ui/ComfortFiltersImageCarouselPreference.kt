/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.display.comfortfilters.ui

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import androidx.preference.PreferenceViewHolder
import androidx.recyclerview.widget.RecyclerView
import com.android.settings.R as AR
import com.android.settingslib.widget.LayoutPreference
import com.google.android.material.carousel.CarouselLayoutManager
import com.google.android.material.carousel.CarouselSnapHelper
import com.google.android.material.carousel.FullScreenCarouselStrategy
import com.google.android.settings.R

class ComfortFiltersImageCarouselPreference
@JvmOverloads
constructor(context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0) :
    LayoutPreference(context, attrs, defStyleAttr) {

    private val activeDotDrawableRes = R.drawable.ic_comfort_filters_indicator_focused
    private val inactiveDotDrawableRes = R.drawable.ic_comfort_filters_indicator_unfocused
    private val imageList =
        listOf(
            AR.drawable.color_mode_preview1,
            AR.drawable.color_mode_preview2,
            AR.drawable.color_mode_preview3,
        )
    private val dotSizePx by lazy {
        context.resources.getDimensionPixelSize(R.dimen.comfort_filters_dot_size)
    }
    private val dotMarginHorizontalPx by lazy {
        context.resources.getDimensionPixelSize(R.dimen.comfort_filters_dot_margin_horizontal)
    }
    private val dotMarginVerticalPx by lazy {
        context.resources.getDimensionPixelSize(R.dimen.comfort_filters_dot_margin_vertical)
    }
    private val carouselSnapHelper by lazy { CarouselSnapHelper() }

    private var currentPosition = 0
    private var recyclerView: RecyclerView? = null
    private var leftArrow: ImageView? = null
    private var rightArrow: ImageView? = null
    private var imageIndicators: LinearLayout? = null
    private var scrollListener: RecyclerView.OnScrollListener? = null

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        recyclerView =
            holder.findViewById(R.id.comfort_filters_carousel_image_slider) as RecyclerView
        leftArrow = holder.findViewById(R.id.comfort_filters_left_arrow) as ImageView
        rightArrow = holder.findViewById(R.id.comfort_filters_right_arrow) as ImageView
        imageIndicators = holder.findViewById(R.id.comfort_filters_image_indicators) as LinearLayout
        recyclerView?.let { recyclerView ->
            setupRecyclerView(recyclerView)
            setUpArrowsListeners(recyclerView)
            setUpDotIndicatorsListener(recyclerView)
            recyclerView.addOnAttachStateChangeListener(
                object : View.OnAttachStateChangeListener {
                    override fun onViewAttachedToWindow(view: View) {}

                    override fun onViewDetachedFromWindow(view: View) {
                        scrollListener?.let { recyclerView.removeOnScrollListener(it) }
                        this@ComfortFiltersImageCarouselPreference.recyclerView = null
                        leftArrow = null
                        rightArrow = null
                        imageIndicators = null
                        scrollListener = null
                        view.removeOnAttachStateChangeListener(this)
                    }
                }
            )
        }
        updateIndicatorDots()
        updateArrowVisibility()
    }

    private fun setupRecyclerView(recyclerView: RecyclerView) {
        val layoutManager = CarouselLayoutManager(FullScreenCarouselStrategy())
        layoutManager.setCarouselAlignment(CarouselLayoutManager.ALIGNMENT_CENTER)
        recyclerView.layoutManager = layoutManager
        recyclerView.isNestedScrollingEnabled = false
        recyclerView.adapter =
            ComfortFiltersImageCarouselAdapter(
                imageList,
                ComfortFiltersImageCarouselAdapterResources(
                    R.layout.comfort_filters_carousel_image_item,
                    R.id.comfort_filters_carousel_image_item,
                    context.resources.getDimensionPixelSize(
                        R.dimen.comfort_filters_carousel_mask_width_hiding
                    ),
                    context.resources.getDimensionPixelSize(
                        R.dimen.comfort_filters_carousel_mask_width_hidden
                    ),
                ),
            )
        carouselSnapHelper.attachToRecyclerView(recyclerView)
    }

    private fun setUpArrowsListeners(recyclerView: RecyclerView) {
        leftArrow?.setOnClickListener {
            if (currentPosition > 0) {
                recyclerView.smoothScrollToPosition(currentPosition - 1)
            }
        }
        rightArrow?.setOnClickListener {
            if (currentPosition < imageList.size - 1) {
                recyclerView.smoothScrollToPosition(currentPosition + 1)
            }
        }
    }

    private fun setUpDotIndicatorsListener(recyclerView: RecyclerView) {
        val listener =
            object : RecyclerView.OnScrollListener() {
                override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                    super.onScrollStateChanged(recyclerView, newState)
                    if (newState != RecyclerView.SCROLL_STATE_IDLE) {
                        return
                    }
                    val snapView = carouselSnapHelper.findSnapView(recyclerView.layoutManager)
                    val position =
                        snapView?.let { recyclerView.getChildAdapterPosition(it) }
                            ?: RecyclerView.NO_POSITION
                    if (position == RecyclerView.NO_POSITION || position == currentPosition) {
                        return
                    }
                    currentPosition = position
                    updateIndicatorDots()
                    updateArrowVisibility()
                }
            }
        scrollListener = listener
        recyclerView.addOnScrollListener(listener)
    }

    private fun updateIndicatorDots() {
        val indicators = imageIndicators ?: return
        indicators.removeAllViews()
        val layoutParams = LinearLayout.LayoutParams(dotSizePx, dotSizePx)
        layoutParams.setMargins(
            dotMarginHorizontalPx,
            dotMarginVerticalPx,
            dotMarginHorizontalPx,
            dotMarginVerticalPx,
        )
        for (i in imageList.indices) {
            val isActive = i == currentPosition
            val imageView = ImageView(context)
            imageView.layoutParams = layoutParams
            imageView.setImageDrawable(
                ContextCompat.getDrawable(
                    imageView.context,
                    if (isActive) activeDotDrawableRes else inactiveDotDrawableRes,
                )
            )
            imageView.alpha = if (isActive) ACTIVE_DOT_ALPHA else INACTIVE_DOT_ALPHA
            indicators.addView(imageView)
        }
    }

    private fun updateArrowVisibility() {
        val lastPosition = imageList.size - 1
        leftArrow?.visibility = if (currentPosition == 0) View.INVISIBLE else View.VISIBLE
        rightArrow?.visibility =
            if (currentPosition == lastPosition) View.INVISIBLE else View.VISIBLE
    }

    private companion object {
        const val ACTIVE_DOT_ALPHA = 1f
        const val INACTIVE_DOT_ALPHA = 0.38f
    }
}
