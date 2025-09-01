package com.rnsmsotpautofill

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.IntentSender
import android.util.Log
import com.facebook.react.bridge.*
import com.facebook.react.module.annotations.ReactModule
import com.facebook.react.modules.core.DeviceEventManagerModule
import com.google.android.gms.auth.api.credentials.Credential
import com.google.android.gms.auth.api.credentials.Credentials
import com.google.android.gms.auth.api.credentials.HintRequest
import com.google.android.gms.auth.api.phone.SmsRetriever
import com.google.android.gms.auth.api.phone.SmsRetrieverClient
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.GoogleApiClient
import com.google.android.gms.common.api.Status
import com.google.android.gms.tasks.Task

@ReactModule(name = RnSmsOtpAutofillModule.NAME)
class RnSmsOtpAutofillModule(reactContext: ReactApplicationContext) :
  NativeRnSmsOtpAutofillSpec(reactContext) {

  private var smsRetrieverClient: SmsRetrieverClient? = null
  private var smsRetrieverTask: Task<Void>? = null
  private var currentActivity: Activity? = null
  private var pendingIntentSender: IntentSender? = null
  private var smsBroadcastReceiver: BroadcastReceiver? = null
  
  private val PHONE_HINT_REQUEST_CODE = 1001

  init {
    // Register broadcast receiver for SMS retrieval results
    registerSmsBroadcastReceiver()
  }

  private fun sendOtpToJs(otp: String) {
    val params: WritableMap = Arguments.createMap()
    params.putString("otp", otp)
    reactApplicationContext
      .getJSModule(DeviceEventManagerModule.RCTDeviceEventEmitter::class.java)
      .emit("onOtpAutofill", params)
  }

  private fun sendErrorToJs(error: String) {
    val params: WritableMap = Arguments.createMap()
    params.putString("error", error)
    reactApplicationContext
      .getJSModule(DeviceEventManagerModule.RCTDeviceEventEmitter::class.java)
      .emit("onOtpAutofillError", params)
  }

  private fun sendStatusToJs(status: String) {
    val params: WritableMap = Arguments.createMap()
    params.putString("status", status)
    reactApplicationContext
      .getJSModule(DeviceEventManagerModule.RCTDeviceEventEmitter::class.java)
      .emit("onOtpAutofillStatus", params)
  }

  /**
   * BroadcastReceiver to wait for SMS messages as per official documentation
   * This follows the pattern from: https://developer.android.com/identity/sms-retriever#send-code-to-server
   */
  private fun registerSmsBroadcastReceiver() {
    smsBroadcastReceiver = object : BroadcastReceiver() {
      override fun onReceive(context: Context?, intent: Intent?) {
        when (intent?.action) {
          // Handle direct SMS Retriever broadcasts
          SmsRetriever.SMS_RETRIEVED_ACTION -> {
            val extras = intent.extras
            val status = extras?.get(SmsRetriever.EXTRA_STATUS) as? Status

            when (status?.statusCode) {
              CommonStatusCodes.SUCCESS -> {
                // Get SMS message contents as per official docs
                val message = extras.getString(SmsRetriever.EXTRA_SMS_MESSAGE)
                message?.let { smsMessage ->
                  Log.d(NAME, "SMS retrieved successfully: $smsMessage")
                  
                  // Extract one-time code from the message
                  val otp = extractOtp(smsMessage)
                  if (otp != null) {
                    Log.d(NAME, "OTP extracted: $otp")
                    sendOtpToJs(otp)
                    sendStatusToJs("OTP extracted successfully")
                  } else {
                    Log.w(NAME, "No valid OTP found in SMS")
                    sendErrorToJs("No valid OTP found in SMS")
                  }
                } ?: run {
                  sendErrorToJs("SMS message is null")
                }
              }
              CommonStatusCodes.TIMEOUT -> {
                Log.w(NAME, "SMS retrieval timeout (5 minutes)")
                sendErrorToJs("SMS retrieval timeout")
              }
              else -> {
                Log.e(NAME, "SMS retrieval failed with status: ${status?.statusCode}")
                sendErrorToJs("SMS retrieval failed: ${status?.statusCode}")
              }
            }
          }
          // Handle broadcasts from SmsRetrieverBroadcastReceiver
          "SMS_OTP_RETRIEVED" -> {
            val otp = intent.getStringExtra("otp")
            otp?.let {
              Log.d(NAME, "OTP received from broadcast receiver: $it")
              sendOtpToJs(it)
              sendStatusToJs("OTP extracted successfully")
            }
          }
          "SMS_RETRIEVAL_TIMEOUT" -> {
            Log.w(NAME, "SMS retrieval timeout")
            sendErrorToJs("SMS retrieval timeout")
          }
          "SMS_RETRIEVAL_ERROR" -> {
            val error = intent.getStringExtra("error")
            Log.e(NAME, "SMS retrieval error: $error")
            sendErrorToJs(error ?: "SMS retrieval failed")
          }
        }
      }
    }

    // Register receiver for both direct SMS Retriever and our custom broadcasts
    val filter = IntentFilter().apply {
      addAction(SmsRetriever.SMS_RETRIEVED_ACTION)
      addAction("SMS_OTP_RETRIEVED")
      addAction("SMS_RETRIEVAL_TIMEOUT")
      addAction("SMS_RETRIEVAL_ERROR")
    }
    
    reactApplicationContext.registerReceiver(smsBroadcastReceiver, filter)
  }

  /**
   * Requests the native module to attempt OTP autofill using Google's SMS Retriever API
   * Follows the official documentation pattern
   */
  override fun requestOtpAutofill() {
    try {
      // Get an instance of SmsRetrieverClient as per official docs
      smsRetrieverClient = SmsRetriever.getClient(reactApplicationContext)
      
      // Start SMS retrieval
      startSmsRetrieval()
      
      // Optionally start phone number hint flow for better UX
      startPhoneNumberHintFlow()
      
    } catch (e: Exception) {
      Log.e(NAME, "Error starting SMS retrieval: ${e.message}")
      sendErrorToJs("Failed to start SMS retrieval: ${e.message}")
    }
  }

  /**
   * Start SMS retrieval as per official documentation
   */
  private fun startSmsRetrieval() {
    // Starts SmsRetriever, which waits for ONE matching SMS message until timeout (5 minutes)
    smsRetrieverTask = smsRetrieverClient?.startSmsRetriever()
    
    // Listen for success/failure of the start Task as per official docs
    smsRetrieverTask?.addOnSuccessListener {
      Log.d(NAME, "SMS Retriever started successfully")
      sendStatusToJs("SMS Retriever started - listening for SMS messages")
    }?.addOnFailureListener { exception ->
      Log.e(NAME, "SMS Retriever failed to start: ${exception.message}")
      sendErrorToJs("SMS Retriever failed to start: ${exception.message}")
    }
  }

  /**
   * Start phone number hint flow as per official documentation
   */
  private fun startPhoneNumberHintFlow() {
    try {
      // Request phone number hint as per official docs
      val hintRequest = HintRequest.Builder()
        .setPhoneNumberIdentifierSupported(true)
        .build()

      val credentialsClient = Credentials.getClient(reactApplicationContext, GoogleApiClient.Builder(reactApplicationContext).build())
      val task = credentialsClient.getHintPickerIntent(hintRequest)
      
      task.addOnSuccessListener { intentSender ->
        pendingIntentSender = intentSender
        sendStatusToJs("Phone number hint available")
        
        // Note: The actual phone number hint UI should be triggered by the app
        // This is just preparation for when the app wants to show the hint picker
      }.addOnFailureListener { exception ->
        Log.w(NAME, "Phone hint failed: ${exception.message}")
        // Continue without phone hint - this is optional
      }
    } catch (e: Exception) {
      Log.w(NAME, "Phone number hint flow failed: ${e.message}")
      // Continue without phone hint - this is optional
    }
  }

  /**
   * Stops the SMS listener and cleans up resources
   */
  override fun stopOtpAutofill() {
    try {
      smsRetrieverTask?.let {
        if (!it.isComplete) {
          it.addOnCompleteListener { }
        }
      }
      smsRetrieverClient = null
      smsRetrieverTask = null
      pendingIntentSender = null
      
      Log.d(NAME, "SMS autofill stopped")
      sendStatusToJs("SMS autofill stopped")
    } catch (e: Exception) {
      Log.e(NAME, "Error stopping SMS autofill: ${e.message}")
    }
  }

  /**
   * Handle activity results for phone hint
   */
  fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
    when (requestCode) {
      PHONE_HINT_REQUEST_CODE -> {
        if (resultCode == Activity.RESULT_OK && data != null) {
          val credential = data.getParcelableExtra<Credential>(Credential.EXTRA_KEY)
          credential?.id?.let { phoneNumber ->
            Log.d(NAME, "Phone number hint received: $phoneNumber")
            sendStatusToJs("Phone number detected: $phoneNumber")
            // Note: The phone number should be sent to your server for SMS verification
            // as per the official documentation step 3
          }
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

  /**
   * Set current activity for handling results
   */
  fun setCurrentActivity(activity: Activity?) {
    currentActivity = activity
  }

  /**
   * Get pending intent sender for phone hint
   */
  fun getPendingIntentSender(): IntentSender? {
    return pendingIntentSender
  }

  override fun onCatalystInstanceDestroy() {
    stopOtpAutofill()
    
    // Unregister broadcast receiver
    smsBroadcastReceiver?.let {
      try {
        reactApplicationContext.unregisterReceiver(it)
      } catch (e: Exception) {
        Log.w(NAME, "Error unregistering broadcast receiver: ${e.message}")
      }
    }
    
    super.onCatalystInstanceDestroy()
  }

  companion object {
    const val NAME = "RnSmsOtpAutofill"
  }
}
