/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.contextualcursor

import android.app.settings.SettingsEnums
import android.os.Bundle
import android.view.View
import com.android.settings.R as SettingsR
import com.android.settings.dashboard.DashboardFragment
import com.android.settings.search.BaseSearchIndexProvider
import com.android.settingslib.HelpUtils
import com.android.settingslib.search.SearchIndexable
import com.android.settingslib.widget.CollapsableTextView
import com.android.settingslib.widget.preference.topintro.R as TopIntroR
import com.google.android.settings.R

/** Magic Pointer page, opened from the desktop System page. */
@SearchIndexable
class ContextualCursorSettings : DashboardFragment() {

    override fun getMetricsCategory() = SettingsEnums.CONTEXTUAL_CURSOR_SETTINGS

    override fun getLogTag() = TAG

    override fun getPreferenceScreenResId() = R.xml.contextual_cursor_settings

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val header = setPinnedHeaderView(TopIntroR.layout.settingslib_expressive_top_intro)
        view.findViewById<View>(SettingsR.id.pinned_header)?.apply {
            elevation = 0f
            background = null
        }
        val introView =
            header?.findViewById<CollapsableTextView>(TopIntroR.id.collapsable_text_view)
        introView?.apply {
            setText(getString(R.string.contextual_cursor_summary))
            setHyperlinkListener {
                val context = requireContext()
                val helpUrl = getString(R.string.help_url_magic_pointer)
                HelpUtils.getHelpIntent(context, helpUrl, introView.javaClass.name)?.let {
                    context.startActivity(it)
                }
            }
        }
    }

    companion object {
        private const val TAG = "ContextualCursorSettings"

        @JvmField
        val SEARCH_INDEX_DATA_PROVIDER = BaseSearchIndexProvider(R.xml.contextual_cursor_settings)
    }
}
