/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn;

import android.app.Dialog;
import android.content.DialogInterface;
import android.os.Bundle;

import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;

public class AlertDialogFragment extends DialogFragment
        implements DialogInterface.OnClickListener, DialogInterface.OnCancelListener {
    private static final String TAG = "AlertDialog";
    private static final String ARG_RES_ID_TITLE = "arg_res_id_title";
    private static final String ARG_RES_ID_MESSAGE = "arg_res_id_message";
    private static final String ARG_RES_ID_OKAY = "arg_res_id_okay";
    private static final String ARG_RES_ID_CANCEL = "arg_res_id_cancel";
    private static final String ARG_REQUEST_KEY_OKAY = "arg_request_key_okay";
    private static final String ARG_REQUEST_KEY_CANCEL = "arg_request_key_cancel";

    private int mCancel;
    private int mMessage;
    private int mOkay;
    private String mRequestCancel;
    private String mRequestOkay;
    private int mTitle;

    public static void show(
            Fragment fragment,
            int title,
            int message,
            int okay,
            int cancel,
            String requestKeyOkay,
            String requestKeyCancel) {
        Bundle args = new Bundle();
        args.putInt(ARG_RES_ID_TITLE, title);
        args.putInt(ARG_RES_ID_MESSAGE, message);
        args.putInt(ARG_RES_ID_OKAY, okay);
        args.putInt(ARG_RES_ID_CANCEL, cancel);
        args.putString(ARG_REQUEST_KEY_OKAY, requestKeyOkay);
        args.putString(ARG_REQUEST_KEY_CANCEL, requestKeyCancel);
        AlertDialogFragment dialog = new AlertDialogFragment();
        dialog.setArguments(args);
        dialog.show(fragment.getParentFragmentManager(), TAG);
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Bundle args = getArguments();
        if (args != null) {
            mTitle = args.getInt(ARG_RES_ID_TITLE);
            mMessage = args.getInt(ARG_RES_ID_MESSAGE);
            mOkay = args.getInt(ARG_RES_ID_OKAY);
            mCancel = args.getInt(ARG_RES_ID_CANCEL);
            mRequestOkay = args.getString(ARG_REQUEST_KEY_OKAY, null);
            mRequestCancel = args.getString(ARG_REQUEST_KEY_CANCEL, null);
        }
    }

    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        if (mTitle > 0) {
            builder.setTitle(mTitle);
        }
        return builder.setMessage(mMessage)
                .setPositiveButton(mOkay, this)
                .setNegativeButton(mCancel, this)
                .setOnCancelListener(this)
                .create();
    }

    @Override
    public void onClick(DialogInterface dialog, int which) {
        if (which == DialogInterface.BUTTON_NEGATIVE) {
            if (mRequestCancel != null) {
                getParentFragmentManager().setFragmentResult(mRequestCancel, new Bundle());
            }
            dismiss();
        } else if (which == DialogInterface.BUTTON_POSITIVE) {
            if (mRequestOkay != null) {
                getParentFragmentManager().setFragmentResult(mRequestOkay, new Bundle());
            }
            dismiss();
        }
    }

    @Override
    public void onCancel(DialogInterface dialog) {
        super.onCancel(dialog);
        if (mRequestCancel != null) {
            getParentFragmentManager().setFragmentResult(mRequestCancel, new Bundle());
        }
    }
}
