# 📚 API Documentation

## Overview

The `rn-sms-otp-autofill` library provides a React Native module for automatic OTP code filling from SMS using Google's SMS Retriever API. It requires no SMS permissions and provides graceful fallbacks on unsupported platforms.

## 🔧 SMS Retriever API Implementation

This library implements Google's SMS Retriever API following the [official Android documentation](https://developer.android.com/identity/sms-retriever#send-code-to-server). The implementation includes:

### ✅ **Official Documentation Compliance**

1. **SMS Retriever Client**: Uses `SmsRetriever.getClient()` and `startSmsRetriever()`
2. **BroadcastReceiver Pattern**: Implements the recommended `BroadcastReceiver` pattern
3. **Proper Permissions**: Uses `com.google.android.gms.auth.api.phone.permission.SEND` correctly
4. **Status Handling**: Handles `SUCCESS`, `TIMEOUT`, and error status codes
5. **Phone Number Hints**: Optional phone number hint flow for better UX
6. **No SMS Permissions**: Follows Google Play Store guidelines

### 📱 **Implementation Flow**

The library follows the 5-step process from the official documentation:

1. **Get Phone Number Hint** (Optional): Uses Credentials API for phone number detection
2. **Start SMS Retriever**: Calls `startSmsRetriever()` to begin listening
3. **Send Phone Number to Server**: App should send phone number to verification server
4. **Receive Verification Messages**: Handles `SmsRetriever.SMS_RETRIEVED_ACTION` broadcasts
5. **Extract and Send OTP**: Extracts OTP and sends to JavaScript layer

### 🛡️ **Security Features**

- **No SMS Permissions**: Uses Google's approved APIs only
- **Google Play Compliant**: Follows Play Store policies
- **Privacy-Friendly**: No access to user's SMS inbox
- **Automatic Timeout**: 5-minute timeout as per API specification

## 📱 Core API Functions

### `requestOtpAutofill()`

**Purpose:** Initiates the SMS retrieval process using Google's SMS Retriever API.

**Signature:**

```typescript
function requestOtpAutofill(): void;
```

**Parameters:** None

**Returns:** `void`

**Description:** This function starts the background SMS listening process. It should be called when you want to begin listening for incoming SMS messages, typically when the OTP input screen is displayed.

**Usage:**

```js
import { requestOtpAutofill } from 'rn-sms-otp-autofill';

// Start listening for SMS
requestOtpAutofill();
```

**Platform Support:** Android (full support), iOS (graceful fallback with console warnings)

**Implementation Details:**

- Calls `SmsRetriever.getClient()` to get SMS Retriever client
- Starts SMS retrieval with `startSmsRetriever()`
- Optionally prepares phone number hint flow
- Listens for SMS broadcasts for up to 5 minutes

---

### `listenOtpAutofill(onOtp, onError?, onStatus?)`

**Purpose:** Sets up event listeners for OTP-related events and returns a cleanup function.

**Signature:**

```typescript
function listenOtpAutofill(
  onOtp: (otp: string) => void,
  onError?: (error: string) => void,
  onStatus?: (status: string) => void
): () => void;
```

**Parameters:**

| Parameter  | Type                       | Required | Description                                   |
| ---------- | -------------------------- | -------- | --------------------------------------------- |
| `onOtp`    | `(otp: string) => void`    | ✅ Yes   | Callback function called when OTP is received |
| `onError`  | `(error: string) => void`  | ❌ No    | Callback function called when an error occurs |
| `onStatus` | `(status: string) => void` | ❌ No    | Callback function called for status updates   |

**Returns:** `() => void` - A cleanup function that removes all event listeners

**Description:** This function sets up the event system for receiving OTP codes, errors, and status updates. It returns a cleanup function that should be called when you want to stop listening for events.

**Usage:**

```js
import { listenOtpAutofill } from 'rn-sms-otp-autofill';

const cleanup = listenOtpAutofill(
  (otp) => {
    // OTP received - handle the code
    console.log('Received OTP:', otp);
    setOtpCode(otp);
  },
  (error) => {
    // Handle errors
    console.error('OTP Error:', error);
    setErrorMessage(error);
  },
  (status) => {
    // Handle status updates
    console.log('Status:', status);
    setStatusMessage(status);
  }
);

// Later, when cleaning up:
cleanup();
```

**Event Callbacks:**

#### `onOtp(otp: string)`

Called when an OTP code is successfully extracted from an SMS message.

- **Parameter:** `otp` - The extracted OTP code as a string
- **When called:** Immediately after SMS is received and OTP is extracted
- **Common usage:** Auto-fill OTP input fields, update state, trigger verification

#### `onError(error: string)`

Called when an error occurs during SMS retrieval or OTP extraction.

- **Parameter:** `error` - Error message describing what went wrong
- **Common error types:**
  - `"SMS retrieval timeout"` - 5-minute timeout reached
  - `"SMS Retriever failed to start"` - Google Play Services issue
  - `"No valid OTP found in SMS"` - OTP extraction failed
  - `"SMS retrieval failed: [status_code]"` - API error

#### `onStatus(status: string)`

Called for status updates during the SMS retrieval process.

- **Parameter:** `status` - Status message describing current state
- **Common status messages:**
  - `"SMS Retriever started - listening for SMS messages"`
  - `"Phone number hint available"`
  - `"OTP extracted successfully"`
  - `"SMS autofill stopped"`

---

### `stopOtpAutofill()`

**Purpose:** Stops the SMS retrieval process and cleans up resources.

**Signature:**

```typescript
function stopOtpAutofill(): void;
```

**Parameters:** None

**Returns:** `void`

**Description:** This function stops the SMS listening process and cleans up all resources. It should be called when you want to stop listening for SMS messages, typically when leaving the OTP input screen.

**Usage:**

```js
import { stopOtpAutofill } from 'rn-sms-otp-autofill';

// Stop listening for SMS
stopOtpAutofill();
```

**Implementation Details:**

- Cancels the SMS Retriever task
- Cleans up client references
- Stops listening for broadcasts
- Frees up system resources

## 🔧 Advanced Usage

### Custom OTP Extraction

The library uses a default regex pattern to extract 4-6 digit codes. For custom SMS formats, you can modify the extraction logic in the native code:

```kotlin
// In RnSmsOtpAutofillModule.kt
private fun extractOtp(message: String): String? {
  // Customize this regex based on your server's SMS format
  val regex = Regex("\\b\\d{4,6}\\b")
  return regex.find(message)?.value
}
```

### Phone Number Hint Integration

For better user experience, you can integrate with the phone number hint flow:

```js
// Get the pending intent sender for phone hint
const intentSender = RnSmsOtpAutofill.getPendingIntentSender();

// Launch phone hint picker (requires Activity context)
if (intentSender) {
  startIntentSenderForResult(
    intentSender,
    PHONE_HINT_REQUEST_CODE,
    null,
    0,
    0,
    0
  );
}
```

### Server Integration

As per the official documentation, you should:

1. **Send phone number to server** after getting it from phone hint
2. **Server sends SMS** with verification code
3. **Library receives SMS** automatically via SMS Retriever API
4. **Extract OTP** and send to your server for verification

```js
// Example server integration
const phoneNumber = 'user_phone_number';
const response = await fetch('/api/send-verification', {
  method: 'POST',
  body: JSON.stringify({ phoneNumber }),
});

// Library will automatically receive the SMS and extract OTP
```

## 🚨 Troubleshooting

### Common Issues

1. **SMS not received:**
   - Ensure `requestOtpAutofill()` was called
   - Check Google Play Services is up to date
   - Verify SMS format matches extraction regex

2. **Timeout errors:**
   - SMS Retriever has a 5-minute timeout
   - Ensure server sends SMS promptly
   - Consider retrying with `requestOtpAutofill()`

3. **Google Play Services errors:**
   - Update Google Play Services
   - Check device has internet connection
   - Verify app has proper permissions

### Debug Logging

Enable debug logging to troubleshoot issues:

```js
// Listen for status updates to debug
listenOtpAutofill(
  (otp) => console.log('OTP:', otp),
  (error) => console.error('Error:', error),
  (status) => console.log('Status:', status)
);
```

## 📋 Requirements

- **Android:** API level 19+ with Google Play Services
- **React Native:** 0.68+ with New Architecture enabled
- **Google Play Services:** Version 19.8.31 or higher
- **Permissions:** No SMS permissions required

## 🔗 Related Documentation

- [Android SMS Retriever API](https://developer.android.com/identity/sms-retriever)
- [Google Play Services](https://developers.google.com/android/guides/overview)
- [React Native New Architecture](https://reactnative.dev/docs/the-new-architecture)
