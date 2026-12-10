/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge.batteryadvanceinfo

import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.ViewStub
import android.view.WindowManager
import android.widget.Button
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.R as MaterialR
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.chip.ChipGroup
import com.google.android.material.textfield.TextInputEditText
import com.google.android.settings.R

/** Bottom sheet that collects the categories and comment of a summary feedback. */
class BatteryAdvanceInfoFeedbackFragment : BottomSheetDialogFragment() {

    private lateinit var categoryChipGroup: ChipGroup
    private lateinit var inputText: TextInputEditText
    private lateinit var submitButton: Button
    private var onDismissListener: DialogInterface.OnDismissListener? = null

    fun setOnDismissListener(listener: DialogInterface.OnDismissListener) {
        onDismissListener = listener
    }

    override fun getTheme(): Int = R.style.BatteryAdvanceInfoBottomSheetStyle

    override fun onCreateDialog(savedInstanceState: Bundle?): BottomSheetDialog {
        val dialog = super.onCreateDialog(savedInstanceState) as BottomSheetDialog
        dialog.window?.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)
        dialog.setOnShowListener {
            dialog.findViewById<View>(MaterialR.id.design_bottom_sheet)?.let {
                BottomSheetBehavior.from(it).apply {
                    skipCollapsed = true
                    isDraggable = false
                    state = BottomSheetBehavior.STATE_EXPANDED
                }
            }
        }
        return dialog
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        val view = inflater.inflate(R.layout.battery_advance_info_feedback_view, container, false)
        val stubId =
            if (arguments?.getBoolean(KEY_IS_THUMB_UP) ?: false) {
                R.id.positive_feedback_category_stub
            } else {
                R.id.negative_feedback_category_stub
            }
        categoryChipGroup = view.findViewById<ViewStub>(stubId).inflate() as ChipGroup
        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        inputText = view.findViewById(R.id.feedback_edit_text)
        submitButton = view.findViewById(R.id.submit_button)
        submitButton.setOnClickListener { submitFeedback() }
        ViewCompat.setOnApplyWindowInsetsListener(view) { v, windowInsets ->
            val insets =
                windowInsets.getInsets(
                    WindowInsetsCompat.Type.navigationBars() or WindowInsetsCompat.Type.ime()
                )
            v.setPadding(v.paddingLeft, v.paddingTop, v.paddingRight, insets.bottom)
            windowInsets
        }
    }

    private fun submitFeedback() {
        val checkedChipIds = categoryChipGroup.checkedChipIds
        val selectedIndices = mutableListOf<Int>()
        for (index in 0 until categoryChipGroup.childCount) {
            for (chipId in checkedChipIds) {
                if (categoryChipGroup.getChildAt(index).id == chipId) {
                    selectedIndices.add(index)
                }
            }
        }
        val comment = inputText.text.toString()
        val isThumbUp = arguments?.getBoolean(KEY_IS_THUMB_UP) ?: false
        (activity as? BatteryAdvanceInfoFeedbackActivity)?.sendFeedbackResultIntent(
            isThumbUp,
            selectedIndices,
            comment,
        )
        dismiss()
    }

    override fun onDismiss(dialog: DialogInterface) {
        super.onDismiss(dialog)
        onDismissListener?.onDismiss(dialog)
    }

    private companion object {
        const val KEY_IS_THUMB_UP = "KEY_IS_THUMB_UP"
    }
}
