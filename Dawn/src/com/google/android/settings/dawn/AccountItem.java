/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn;

import android.net.Uri;

public class AccountItem {
    private Uri mAvatarUri;
    private String mDisplayName;
    private String mName;

    public AccountItem(String name, String displayName, Uri avatarUri) {
        mName = name;
        mDisplayName = displayName;
        mAvatarUri = avatarUri;
    }

    public String getName() {
        return mName;
    }

    public Uri getAvatarUri() {
        return mAvatarUri;
    }

    public String getDisplayName() {
        return mDisplayName;
    }
}
