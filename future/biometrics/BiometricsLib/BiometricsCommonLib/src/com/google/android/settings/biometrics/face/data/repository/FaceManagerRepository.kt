/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.biometrics.face.data.repository

import android.hardware.face.FaceManager

interface FaceManagerRepository {
    val hasEnrolled: Boolean

    fun isSupport(): Boolean
}

class FaceManagerRepositoryImpl(private val userId: Int, private val faceManager: FaceManager?) :
    FaceManagerRepository {

    override val hasEnrolled: Boolean
        get() = faceManager?.hasEnrolledTemplates(userId) ?: false

    override fun isSupport(): Boolean = faceManager != null

    companion object {
        private val instances = LinkedHashMap<Int, FaceManagerRepository>()

        @Synchronized
        fun getInstance(userId: Int, faceManager: FaceManager?): FaceManagerRepository =
            instances.getOrPut(userId) { FaceManagerRepositoryImpl(userId, faceManager) }

        @Synchronized
        fun resetInstancesForTesting() {
            instances.clear()
        }
    }
}
