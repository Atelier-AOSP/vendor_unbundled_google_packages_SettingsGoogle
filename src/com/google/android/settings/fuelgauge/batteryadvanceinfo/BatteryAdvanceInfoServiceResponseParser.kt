/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge.batteryadvanceinfo

import android.util.Log

/** Extracts the text of a battery usage summary from a [ServiceOutput]. */
object BatteryAdvanceInfoServiceResponseParser {
    private const val TAG = "BatteryAdvanceInfoServiceResponseParser"

    fun processServiceOutput(serviceOutput: ServiceOutput): String =
        when (serviceOutput.outputPayloadCase) {
            ServiceOutput.OutputPayloadCase.SERVICE_RESULT ->
                processServiceResult(serviceOutput.serviceResult)
            ServiceOutput.OutputPayloadCase.ERROR_DETAILS -> {
                val errorDetails = serviceOutput.errorDetails
                Log.w(
                    TAG,
                    "Service Error for type ${errorDetails.requestedResultTypeValue} " +
                        "(Key: ${errorDetails.requestedActionKey}): " +
                        "${errorDetails.errorCode} - ${errorDetails.errorMessage}",
                )
                errorDetails.errorCode.toString()
            }
            else -> {
                Log.w(TAG, "Unknown or empty response from service")
                ""
            }
        }

    private fun processServiceResult(serviceResult: ServiceResultOutput): String =
        when (serviceResult.payloadCase) {
            ServiceResultOutput.PayloadCase.TEXT_PAYLOAD -> serviceResult.textPayload.text
            else -> {
                Log.w(TAG, "No specific payload in ServiceOutput")
                ""
            }
        }
}
