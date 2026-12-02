/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn;

import android.net.Uri;

public class AccountItem {
    private Uri mAvatarUri;
    private String mName;

    public AccountItem(String name, Uri avatarUri) {
        mName = name;
        mAvatarUri = avatarUri;
    }

    public String getName() {
        return mName;
    }

    public Uri getAvatarUri() {
        return mAvatarUri;
    }
}
