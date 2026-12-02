/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.future.biometrics.faceenroll;

import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.Pair;

import java.lang.ref.WeakReference;
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;

/**
 * Shows a help message only once its help code dominates the recent frames, and keeps each message
 * on screen for a minimum time.
 */
public class HelpMessageDisplayController {
    private static final int HELP_CODE_BUFFER_SIZE = 7;
    private static final int MIN_HELP_CODE_COUNT = 5;
    private static final long URGENT_DISPLAY_TIME_MS = 250;

    interface Listener {
        void onDisplay(CharSequence title, CharSequence detail);
    }

    private final Listener mListener;
    private final ArrayDeque<Integer> mHelpCodeBuffer = new ArrayDeque<>(HELP_CODE_BUFFER_SIZE);
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private long mDisplayStartTimeMs = 0;
    private CharSequence mHelpTitle;
    private CharSequence mHelpDetail;

    HelpMessageDisplayController(Listener listener) {
        mListener = listener;
        for (int i = 0; i < HELP_CODE_BUFFER_SIZE; i++) {
            mHelpCodeBuffer.addLast(0);
        }
    }

    void onHelpReceived(int helpCode, CharSequence title, CharSequence detail) {
        mHelpCodeBuffer.removeFirst();
        mHelpCodeBuffer.addLast(helpCode);
        final Pair<Integer, Integer> mostCommon = countMostCommon(mHelpCodeBuffer);
        if (mostCommon.first == helpCode && mostCommon.second >= MIN_HELP_CODE_COUNT) {
            maybeDisplay(title, detail);
        }
    }

    void prepareMessage(CharSequence title, CharSequence detail) {
        prepareMessage(
                title,
                detail,
                Math.max(
                        getMinDisplayTimeMs() - (System.currentTimeMillis() - mDisplayStartTimeMs),
                        0));
    }

    void prepareUrgentMessage(CharSequence title, CharSequence detail) {
        prepareMessage(
                title,
                detail,
                Math.max(
                        URGENT_DISPLAY_TIME_MS - (System.currentTimeMillis() - mDisplayStartTimeMs),
                        0));
    }

    private static long getMinDisplayTimeMs() {
        return 1000;
    }

    private static Pair<Integer, Integer> countMostCommon(Collection<Integer> values) {
        final ArrayMap<Integer, Integer> counts = new ArrayMap<>();
        for (Integer value : values) {
            counts.merge(value, 1, Integer::sum);
        }
        final Map.Entry<Integer, Integer> max =
                Collections.max(counts.entrySet(), Map.Entry.comparingByValue());
        return Pair.create(max.getKey(), max.getValue());
    }

    private void prepareMessage(CharSequence title, CharSequence detail, long delayMs) {
        mHandler.removeCallbacksAndMessages(null);
        mHandler.postDelayed(
                new DisplayMessageRunnable(new WeakReference<>(this), title, detail), delayMs);
    }

    private void maybeDisplay(CharSequence title, CharSequence detail) {
        if (TextUtils.equals(mHelpTitle, title) && TextUtils.equals(mHelpDetail, detail)) {
            return;
        }
        if (System.currentTimeMillis() - mDisplayStartTimeMs >= getMinDisplayTimeMs()) {
            display(title, detail);
        }
    }

    private void display(CharSequence title, CharSequence detail) {
        mHandler.removeCallbacksAndMessages(null);
        mDisplayStartTimeMs = System.currentTimeMillis();
        mHelpTitle = title;
        mHelpDetail = detail;
        mListener.onDisplay(title, detail);
    }

    static class DisplayMessageRunnable implements Runnable {
        private WeakReference<HelpMessageDisplayController> mControllerRef;
        private CharSequence mHelpTitle;
        private CharSequence mHelpDetail;

        DisplayMessageRunnable(
                WeakReference<HelpMessageDisplayController> controllerRef,
                CharSequence title,
                CharSequence detail) {
            mControllerRef = controllerRef;
            mHelpTitle = title;
            mHelpDetail = detail;
        }

        @Override
        public void run() {
            if (mControllerRef.get() != null) {
                mControllerRef.get().display(mHelpTitle, mHelpDetail);
            }
        }
    }
}
