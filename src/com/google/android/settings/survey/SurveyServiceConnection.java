/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.survey;

import android.content.ComponentName;
import android.content.Context;
import android.content.ServiceConnection;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Messenger;
import android.os.RemoteException;
import android.util.Log;

import androidx.annotation.VisibleForTesting;
import androidx.core.util.Consumer;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

import java.lang.ref.WeakReference;
import java.util.concurrent.atomic.AtomicBoolean;

/** Asks the bound HaTS service whether a survey is available for a key. */
public final class SurveyServiceConnection implements ServiceConnection, DefaultLifecycleObserver {
    private static final String TAG = "SurveyServiceConnection";
    private static final String KEY_CHECK_AVAILABILITY = "checkAvailability";
    // ???: message codes of the Settings Intelligence HaTS service; names not recoverable.
    private static final int MSG_CHECK_AVAILABILITY = 1;
    private static final int MSG_AVAILABILITY_RESULT = 2;
    private static final int SURVEY_AVAILABLE = 1;

    final AtomicBoolean mBound = new AtomicBoolean();
    private final WeakReference<Context> mContext;
    private final String mSimpleKey;
    private final WeakReference<Consumer<Boolean>> mListener;
    private final MessengerProvider mMessengerProvider;

    /** Creates the messenger for the service binder. */
    public interface MessengerProvider {
        Messenger getMessenger(IBinder binder);
    }

    private SurveyServiceConnection(
            Context context,
            String simpleKey,
            Consumer<Boolean> listener,
            MessengerProvider messengerProvider) {
        mContext = new WeakReference<>(context);
        mSimpleKey = simpleKey;
        mListener = new WeakReference<>(listener);
        mMessengerProvider = messengerProvider;
    }

    @Override
    public void onServiceConnected(ComponentName name, IBinder service) {
        Messenger messenger = mMessengerProvider.getMessenger(service);
        try {
            Message message = Message.obtain(null, MSG_CHECK_AVAILABILITY, 0, 0);
            Bundle data = new Bundle();
            data.putString(KEY_CHECK_AVAILABILITY, mSimpleKey);
            message.setData(data);
            message.replyTo =
                    new Messenger(
                            new Handler(Looper.getMainLooper()) {
                                @Override
                                public void handleMessage(Message msg) {
                                    handleAvailabilityResponse(msg);
                                }
                            });
            messenger.send(message);
        } catch (RemoteException e) {
            Log.e(TAG, "Error checking survey availability", e);
            handleAvailabilityError();
            unbind();
        }
    }

    @Override
    public void onServiceDisconnected(ComponentName name) {}

    @Override
    public void onDestroy(LifecycleOwner owner) {
        unbind();
    }

    @VisibleForTesting
    void handleAvailabilityResponse(Message message) {
        Consumer<Boolean> listener = mListener.get();
        if (listener == null) {
            return;
        }
        if (message.what == MSG_AVAILABILITY_RESULT) {
            listener.accept(message.arg1 == SURVEY_AVAILABLE);
            return;
        }
        Log.w(TAG, "Unknown message type: " + message.what);
        listener.accept(false);
    }

    @VisibleForTesting
    void handleAvailabilityError() {
        Consumer<Boolean> listener = mListener.get();
        if (listener != null) {
            listener.accept(false);
        }
    }

    private void unbind() {
        if (!mBound.getAndSet(false)) {
            return;
        }
        Context context = mContext.get();
        if (context != null) {
            context.unbindService(this);
        }
    }

    private static class DefaultMessengerProvider implements MessengerProvider {
        @Override
        public Messenger getMessenger(IBinder binder) {
            return new Messenger(binder);
        }
    }

    /** Builder for {@link SurveyServiceConnection}. */
    public static class Builder {
        private final Context mContext;
        private String mSimpleKey;
        private Consumer<Boolean> mListener;
        private MessengerProvider mMessengerProvider;

        public Builder(Context context) {
            mContext = context;
        }

        public Builder setSimpleKey(String simpleKey) {
            mSimpleKey = simpleKey;
            return this;
        }

        public Builder setListener(Consumer<Boolean> listener) {
            mListener = listener;
            return this;
        }

        public SurveyServiceConnection build() {
            if (mSimpleKey == null || mListener == null) {
                throw new IllegalArgumentException("Missing required arguments.");
            }
            if (mMessengerProvider == null) {
                mMessengerProvider = new DefaultMessengerProvider();
            }
            return new SurveyServiceConnection(mContext, mSimpleKey, mListener, mMessengerProvider);
        }
    }
}
