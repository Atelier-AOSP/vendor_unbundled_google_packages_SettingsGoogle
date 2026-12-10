/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn;

/** Values logged with the Dawn onboarding metric events. */
public final class MetricEventProperties {
    private MetricEventProperties() {}

    public enum ADDRESS_CHANGE_STATUS {
        HOME_CHANGED(0),
        WORK_CHANGED(1);

        private final int mValue;

        ADDRESS_CHANGE_STATUS(int value) {
            mValue = value;
        }

        public int getValue() {
            return mValue;
        }
    }

    public enum ADDRESS_EXISTENCE_STATUS {
        NONE(0),
        HOME_ONLY(1),
        WORK_ONLY(2),
        BOTH(3);

        private final int mValue;

        ADDRESS_EXISTENCE_STATUS(int value) {
            mValue = value;
        }

        public int getValue() {
            return mValue;
        }
    }

    public enum ONBOARDING_FINISH_ACTION {
        DONE(0),
        WALLET(1),
        ALL_SET_SETTINGS(2),
        ALL_SET_WALLET(3);

        private final int mValue;

        ONBOARDING_FINISH_ACTION(int value) {
            mValue = value;
        }

        public int getValue() {
            return mValue;
        }
    }

    public enum ONBOARDING_SOURCE_TYPE {
        UNKNOWN(0),
        WALLET(1),
        TIPS(2),
        MODES(3),
        NOTIFICATION(4);

        private final int mValue;

        ONBOARDING_SOURCE_TYPE(int value) {
            mValue = value;
        }

        public int getValue() {
            return mValue;
        }
    }

    public enum SWITCH_STATE {
        ON(0),
        OFF(1);

        private final int mValue;

        SWITCH_STATE(int value) {
            mValue = value;
        }

        public int getValue() {
            return mValue;
        }
    }
}
