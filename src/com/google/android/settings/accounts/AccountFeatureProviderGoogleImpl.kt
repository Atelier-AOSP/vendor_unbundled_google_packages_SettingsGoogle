/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.accounts

import android.accounts.Account
import android.accounts.AccountManager
import android.content.Context
import com.android.settings.accounts.AccountFeatureProvider

class AccountFeatureProviderGoogleImpl : AccountFeatureProvider {

    // Required by the AOSP interface. Stock has no callers, so R8 stripped it; return the
    // account type getAccounts() uses.
    override fun getAccountType(): String? = ACCOUNT_TYPE

    override fun getAccounts(context: Context): Array<Account> =
        context.getSystemService(AccountManager::class.java)?.getAccountsByType(ACCOUNT_TYPE)
            ?: emptyArray()

    companion object {
        private const val ACCOUNT_TYPE = "com.google"
    }
}
