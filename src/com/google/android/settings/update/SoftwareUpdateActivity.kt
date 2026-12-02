/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.update

import com.android.settings.CatalystSettingsActivity

class SoftwareUpdateActivity :
    CatalystSettingsActivity(SoftwareUpdateScreen.KEY, SoftwareUpdateFragment::class.java)
