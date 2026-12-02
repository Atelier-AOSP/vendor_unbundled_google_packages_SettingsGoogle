/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.setup.dock;

import android.frameworks.stats.IStats;
import android.frameworks.stats.VendorAtom;
import android.frameworks.stats.VendorAtomValue;
import android.os.ServiceManager;
import android.util.Log;

import java.util.Optional;

/** Logs the dock setup flow to the Pixel stats HAL. */
public abstract class DockSetupLoggingUtils {
    private static final String TAG = "DockSetupLoggingUtils";
    private static final String ISTATS_INSTANCE = IStats.DESCRIPTOR + "/default";

    // ??? Pixel atom and field values newer than this tree's pixelatoms.proto.
    private static final int ATOM_DOCK_SETUP = 100134;
    private static final int EVENT_SETUP_START = 1;

    private static Optional<IStats> tryConnectingToStatsService() {
        if (!ServiceManager.isDeclared(ISTATS_INSTANCE)) {
            Log.e(TAG, "IStats is not registered");
            return Optional.empty();
        }
        return Optional.ofNullable(
                IStats.Stub.asInterface(ServiceManager.waitForDeclaredService(ISTATS_INSTANCE)));
    }

    private static void reportVendorAtom(int event, int setupStep, int value) {
        final VendorAtom atom = new VendorAtom();
        atom.reverseDomainName = "";
        atom.atomId = ATOM_DOCK_SETUP;
        atom.values =
                new VendorAtomValue[] {
                    VendorAtomValue.intValue(event),
                    VendorAtomValue.intValue(setupStep),
                    VendorAtomValue.intValue(value)
                };
        try {
            final Optional<IStats> stats = tryConnectingToStatsService();
            if (stats.isPresent()) {
                stats.get().reportVendorAtom(atom);
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to log atom to IStats service, " + e);
        }
    }

    /** Logs the start of the dock setup step {@code setupStep}. */
    public static void logSetupStart(int setupStep) {
        reportVendorAtom(EVENT_SETUP_START, setupStep, 0);
    }
}
