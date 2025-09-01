package com.rnsmsotpautofill

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.android.gms.auth.api.phone.SmsRetriever
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Status

/**
 * BroadcastReceiver to wait for SMS messages as per official documentation
 * This follows the pattern from: https://developer.android.com/identity/sms-retriever#send-code-to-server
 */
class SmsRetrieverBroadcastReceiver : BroadcastReceiver() {

  companion object {
    private const val TAG = "SmsRetrieverBroadcastReceiver"
  }

  override fun onReceive(context: Context?, intent: Intent?) {
    if (SmsRetriever.SMS_RETRIEVED_ACTION == intent?.action) {
      val extras = intent.extras
      val status = extras?.get(SmsRetriever.EXTRA_STATUS) as? Status

      when (status?.statusCode) {
        CommonStatusCodes.SUCCESS -> {
          // Get SMS message contents as per official docs
          val message = extras.getString(SmsRetriever.EXTRA_SMS_MESSAGE)
          message?.let { smsMessage ->
            Log.d(TAG, "SMS retrieved successfully: $smsMessage")
            
            // Extract one-time code from the message
            val otp = extractOtp(smsMessage)
            if (otp != null) {
              Log.d(TAG, "OTP extracted: $otp")
              // Send broadcast to main module
              val otpIntent = Intent("SMS_OTP_RETRIEVED")
              otpIntent.putExtra("otp", otp)
              context?.sendBroadcast(otpIntent)
            } else {
              Log.w(TAG, "No valid OTP found in SMS")
              // Send error broadcast
              val errorIntent = Intent("SMS_RETRIEVAL_ERROR")
              errorIntent.putExtra("error", "No valid OTP found in SMS")
              context?.sendBroadcast(errorIntent)
            }
          } ?: run {
            Log.w(TAG, "SMS message is null")
            val errorIntent = Intent("SMS_RETRIEVAL_ERROR")
            errorIntent.putExtra("error", "SMS message is null")
            context?.sendBroadcast(errorIntent)
          }
        }
        CommonStatusCodes.TIMEOUT -> {
          Log.w(TAG, "SMS retrieval timeout (5 minutes)")
          // Send timeout broadcast
          val timeoutIntent = Intent("SMS_RETRIEVAL_TIMEOUT")
          context?.sendBroadcast(timeoutIntent)
        }
        else -> {
          Log.e(TAG, "SMS retrieval failed with status: ${status?.statusCode}")
          // Send error broadcast
          val errorIntent = Intent("SMS_RETRIEVAL_ERROR")
          errorIntent.putExtra("error", "SMS retrieval failed: ${status?.statusCode}")
          context?.sendBroadcast(errorIntent)
        }
      }
    }
  }

  /**
   * Extract OTP from SMS message using regex
   * This should be customized based on your server's SMS format
   */
  private fun extractOtp(message: String): String? {
    // Regex to find 4-6 digit codes
    // This should be customized based on your server's SMS format
    val regex = Regex("\\b\\d{4,6}\\b")
    return regex.find(message)?.value
  }
}
