/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.deviceinfo

import android.os.SystemProperties

object DesktopVersionUtils {
    private const val PROPERTY_DESKTOP_OS_VERSION = "ro.build.version.desktop_os"

    @JvmStatic
    fun getDesktopVersion(): String = SystemProperties.get(PROPERTY_DESKTOP_OS_VERSION, "")
}
