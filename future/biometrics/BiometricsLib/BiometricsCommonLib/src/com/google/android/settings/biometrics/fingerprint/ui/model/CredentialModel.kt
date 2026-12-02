/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.biometrics.fingerprint.ui.model

import android.content.Intent
import android.os.Bundle
import android.os.UserHandle
import com.android.settings.biometrics.BiometricEnrollBase.EXTRA_KEY_CHALLENGE
import com.android.settings.password.ChooseLockSettingsHelper.EXTRA_KEY_CHALLENGE_TOKEN
import com.android.settings.password.ChooseLockSettingsHelper.EXTRA_KEY_GK_PW_HANDLE
import java.time.Clock

interface CredentialModel {
    val userId: Int
    var gkPwHandle: Long
    var challenge: Long
    var token: ByteArray?
    val isValidGkPwHandle: Boolean
    val isValidChallenge: Boolean
    val isValidToken: Boolean
    val isValidUserId: Boolean

    fun clearGkPwHandle()
}

class CredentialModelImpl(extras: Bundle?, private val clock: Clock) : CredentialModel {

    private val mInitMillis: Long = clock.millis()
    private var clearGkPwHandleMillis: Long? = null
    private var updateChallengeMillis: Long? = null
    private var updateTokenMillis: Long? = null

    override val userId: Int =
        (extras ?: Bundle()).getInt(Intent.EXTRA_USER_ID, UserHandle.myUserId())
    override var gkPwHandle: Long = (extras ?: Bundle()).getLong(EXTRA_KEY_GK_PW_HANDLE, 0L)

    override var challenge: Long = (extras ?: Bundle()).getLong(EXTRA_KEY_CHALLENGE, -1L)
        set(value) {
            updateChallengeMillis = clock.millis()
            field = value
        }

    override var token: ByteArray? = (extras ?: Bundle()).getByteArray(EXTRA_KEY_CHALLENGE_TOKEN)
        set(value) {
            updateTokenMillis = clock.millis()
            field = value
        }

    override val isValidGkPwHandle: Boolean
        get() = gkPwHandle != 0L

    override val isValidChallenge: Boolean
        get() = challenge != -1L

    override val isValidToken: Boolean
        get() = token != null

    override val isValidUserId: Boolean
        get() = userId != UserHandle.USER_NULL

    override fun clearGkPwHandle() {
        clearGkPwHandleMillis = clock.millis()
        gkPwHandle = 0L
    }

    override fun toString(): String {
        val tokenLength = token?.size ?: 0
        return "${javaClass.simpleName}:{initMillis:$mInitMillis, userId:$userId, " +
            "challenge:{len:${challenge.toString().length}, updateMillis:$updateChallengeMillis}, " +
            "token:{len:$tokenLength, isValid:$isValidToken, updateMillis:$updateTokenMillis}, " +
            "gkPwHandle:{len:${gkPwHandle.toString().length}, isValid:$isValidGkPwHandle, " +
            "clearMillis:$clearGkPwHandleMillis} }"
    }
}
