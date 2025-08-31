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
import com.google.android.gms.common.api.GoogleApiClient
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
  private val USER_CONSENT_REQUEST_CODE = 1002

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

  private fun registerSmsBroadcastReceiver() {
    smsBroadcastReceiver = object : BroadcastReceiver() {
      override fun onReceive(context: Context?, intent: Intent?) {
        when (intent?.action) {
          "SMS_OTP_RETRIEVED" -> {
            val otp = intent.getStringExtra("otp")
            otp?.let {
              Log.d(NAME, "OTP received from service: $it")
              sendOtpToJs(it)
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

    val filter = IntentFilter().apply {
      addAction("SMS_OTP_RETRIEVED")
      addAction("SMS_RETRIEVAL_TIMEOUT")
      addAction("SMS_RETRIEVAL_ERROR")
    }
    
    reactApplicationContext.registerReceiver(smsBroadcastReceiver, filter)
  }

  /**
   * Requests the native module to attempt OTP autofill using Google's SMS Retriever API
   */
  override fun requestOtpAutofill() {
    try {
      // Initialize SMS Retriever client
      smsRetrieverClient = SmsRetriever.getClient(reactApplicationContext)
      
      // Start SMS retrieval
      startSmsRetrieval()
      
      // Also start user consent flow for better user experience
      startUserConsentFlow()
      
    } catch (e: Exception) {
      Log.e(NAME, "Error starting SMS retrieval: ${e.message}")
      sendErrorToJs("Failed to start SMS retrieval: ${e.message}")
    }
  }

  private fun startSmsRetrieval() {
    smsRetrieverTask = smsRetrieverClient?.startSmsRetriever()
    smsRetrieverTask?.addOnSuccessListener {
      Log.d(NAME, "SMS Retriever started successfully")
      sendStatusToJs("SMS Retriever started")
      
      // The service will handle SMS retrieval automatically
      sendStatusToJs("Listening for SMS messages...")
    }?.addOnFailureListener { exception ->
      Log.e(NAME, "SMS Retriever failed to start: ${exception.message}")
      sendErrorToJs("SMS Retriever failed to start: ${exception.message}")
    }
  }

  private fun startUserConsentFlow() {
    try {
      // Request phone number hint
      val hintRequest = HintRequest.Builder()
        .setPhoneNumberIdentifierSupported(true)
        .build()

      val credentialsClient = Credentials.getClient(reactApplicationContext, GoogleApiClient.Builder(reactApplicationContext).build())
      val task = credentialsClient.getHintPickerIntent(hintRequest)
      
      task.addOnSuccessListener { intentSender ->
        pendingIntentSender = intentSender
        sendStatusToJs("Phone number hint requested")
      }.addOnFailureListener { exception ->
        Log.w(NAME, "Phone hint failed: ${exception.message}")
        // Continue without phone hint
      }
    } catch (e: Exception) {
      Log.w(NAME, "User consent flow failed: ${e.message}")
      // Continue without user consent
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
   * Handle activity results for phone hint and user consent
   */
  fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
    when (requestCode) {
      PHONE_HINT_REQUEST_CODE -> {
        if (resultCode == Activity.RESULT_OK && data != null) {
          val credential = data.getParcelableExtra<Credential>(Credential.EXTRA_KEY)
          credential?.id?.let { phoneNumber ->
            Log.d(NAME, "Phone number hint received: $phoneNumber")
            sendStatusToJs("Phone number detected: $phoneNumber")
          }
        }
      }
      USER_CONSENT_REQUEST_CODE -> {
        if (resultCode == Activity.RESULT_OK && data != null) {
          val message = data.getStringExtra(SmsRetriever.EXTRA_SMS_MESSAGE)
          message?.let { smsMessage ->
            val otp = extractOtp(smsMessage)
            if (otp != null) {
              Log.d(NAME, "OTP extracted from user consent: $otp")
              sendOtpToJs(otp)
            } else {
              sendErrorToJs("No valid OTP found in SMS")
            }
          }
        }
      }
    }
  }

  /**
   * Extract OTP from SMS message using regex
   */
  private fun extractOtp(message: String): String? {
    // Regex to find 4-6 digit codes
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
