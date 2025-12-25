package com.rnsmsotpautofill

import android.app.IntentService
import android.content.Intent
import android.util.Log
import com.google.android.gms.auth.api.phone.SmsRetriever
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Status

/**
 * Service to handle SMS retrieval using Google's SMS Retriever API
 */
class SmsRetrieverService : IntentService("SmsRetrieverService") {

  companion object {
    private const val TAG = "SmsRetrieverService"
  }

  override fun onHandleIntent(intent: Intent?) {
    if (intent?.action == SmsRetriever.SMS_RETRIEVED_ACTION) {
      val extras = intent.extras
      val status = extras?.get(SmsRetriever.EXTRA_STATUS) as? Status

      when (status?.statusCode) {
        CommonStatusCodes.SUCCESS -> {
          val message = extras.getString(SmsRetriever.EXTRA_SMS_MESSAGE)
          message?.let { smsMessage ->
            Log.d(TAG, "SMS retrieved successfully: $smsMessage")
            // Extract OTP and send to main module
            val otp = extractOtp(smsMessage)
            if (otp != null) {
              // Send broadcast to main module
              val otpIntent = Intent("SMS_OTP_RETRIEVED")
              otpIntent.putExtra("otp", otp)
              sendBroadcast(otpIntent)
            }
          }
        }
        CommonStatusCodes.TIMEOUT -> {
          Log.w(TAG, "SMS retrieval timeout")
          // Send timeout broadcast
          val timeoutIntent = Intent("SMS_RETRIEVAL_TIMEOUT")
          sendBroadcast(timeoutIntent)
        }
        else -> {
          Log.e(TAG, "SMS retrieval failed with status: ${status?.statusCode}")
          // Send error broadcast
          val errorIntent = Intent("SMS_RETRIEVAL_ERROR")
          errorIntent.putExtra("error", "SMS retrieval failed: ${status?.statusCode}")
          sendBroadcast(errorIntent)
        }
      }
    }
  }

  private fun extractOtp(message: String): String? {
    // Regex to find 4-6 digit codes
    val regex = Regex("\\b\\d{4,6}\\b")
    return regex.find(message)?.value
  }
}
