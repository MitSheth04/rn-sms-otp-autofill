# 📱 rn-sms-otp-autofill

[![Português](https://img.shields.io/badge/lang-Português-green.svg)](README.md)
[![English](https://img.shields.io/badge/lang-English-blue.svg)](README.en.md)

**React Native module for automatic OTP code filling from SMS using Google's SMS Retriever API - No SMS permissions required! 🚀**

---

## ✨ What's New in v1.2.0

🎉 **Major Update: Now using Google's SMS Retriever API!**

- ✅ **No SMS permissions required** - More privacy-friendly
- ✅ **Google Play Store compliant** - Follows industry standards
- ✅ **Better user experience** - No permission dialogs
- ✅ **More secure** - Uses Google's approved APIs
- ✅ **Automatic SMS detection** - Works seamlessly in background

---

## 📦 Installation

```sh
npm install rn-sms-otp-autofill
```

### 🏗️ Requirements

This module is implemented as a TurboModule and requires:

- **React Native 0.68+**
- **New Architecture enabled**

#### To enable New Architecture in your project:

**Android**  
In `android/gradle.properties`:

```properties
newArchEnabled=true
```

**iOS**  
In `ios/Podfile`:

```ruby
use_frameworks! :linkage => :static
$RNNewArchEnabled = true
```

---

### Android

1. **No SMS Permissions Required!** 🎉  
   The module now uses Google's SMS Retriever API, which doesn't require any SMS permissions.

2. **Google Play Services:**  
   The module automatically includes the necessary Google Play Services dependencies.

3. **React Native 0.68+:**  
   The module is automatically linked via autolinking (TurboModule).

> **Note:** This module requires React Native 0.68+ with New Architecture enabled, as it's implemented as a TurboModule.

---

### iOS

iOS has native OTP autofill support, so this module provides a graceful fallback on iOS with informative console warnings. The library can now be installed on any platform without restrictions.

---

## 🚀 API Reference

The library provides **three main functions** for OTP autofill functionality:

### Core Functions

#### 1. `requestOtpAutofill()`

**Purpose:** Initiates the SMS retrieval process using Google's SMS Retriever API.

**Usage:**

```js
import { requestOtpAutofill } from 'rn-sms-otp-autofill';

// Start listening for incoming SMS
requestOtpAutofill();
```

**When to call:** Call this function when you want to start listening for SMS messages (typically when the OTP input screen is displayed).

---

#### 2. `listenOtpAutofill(onOtp, onError?, onStatus?)`

**Purpose:** Sets up event listeners for OTP-related events.

**Parameters:**

- `onOtp: (otp: string) => void` - **Required** - Callback when OTP is received
- `onError?: (error: string) => void` - **Optional** - Callback for error handling
- `onStatus?: (status: string) => void` - **Optional** - Callback for status updates

**Returns:** A cleanup function that removes all listeners

**Usage:**

```js
import { listenOtpAutofill } from 'rn-sms-otp-autofill';

const removeListeners = listenOtpAutofill(
  (otp) => {
    console.log('OTP received:', otp);
    // Auto-fill your OTP input here
    setOtpCode(otp);
  },
  (error) => {
    console.error('OTP error:', error);
    // Handle errors (e.g., show error message)
  },
  (status) => {
    console.log('Status update:', status);
    // Handle status updates (e.g., "Listening for SMS", "SMS detected")
  }
);

// Later, when cleaning up:
removeListeners();
```

---

#### 3. `stopOtpAutofill()`

**Purpose:** Stops the SMS retrieval process and cleans up resources.

**Usage:**

```js
import { stopOtpAutofill } from 'rn-sms-otp-autofill';

// Stop listening for SMS
stopOtpAutofill();
```

**When to call:** Call this when you want to stop listening for SMS (typically when leaving the OTP screen or when OTP is successfully entered).

---

## 🎯 Complete Usage Examples

### Basic Implementation

```jsx
import React, { useEffect, useState } from 'react';
import { View, TextInput, Text } from 'react-native';
import {
  requestOtpAutofill,
  listenOtpAutofill,
  stopOtpAutofill,
} from 'rn-sms-otp-autofill';

function OtpScreen() {
  const [otpCode, setOtpCode] = useState('');
  const [status, setStatus] = useState('');
  const [error, setError] = useState('');

  useEffect(() => {
    // Step 1: Start listening for SMS
    requestOtpAutofill();

    // Step 2: Set up event listeners
    const removeListeners = listenOtpAutofill(
      (otp) => {
        // OTP received - auto-fill the input
        setOtpCode(otp);
        setStatus('OTP automatically filled!');
        setError('');
      },
      (errorMsg) => {
        // Handle errors
        setError(errorMsg);
        setStatus('');
      },
      (statusMsg) => {
        // Handle status updates
        setStatus(statusMsg);
      }
    );

    // Step 3: Cleanup when component unmounts
    return () => {
      removeListeners();
      stopOtpAutofill();
    };
  }, []);

  return (
    <View>
      <Text>Enter OTP Code</Text>
      <TextInput
        value={otpCode}
        onChangeText={setOtpCode}
        placeholder="Enter 6-digit code"
        keyboardType="numeric"
        maxLength={6}
      />
      {status ? <Text style={{ color: 'green' }}>{status}</Text> : null}
      {error ? <Text style={{ color: 'red' }}>{error}</Text> : null}
    </View>
  );
}
```

### Using the Custom Hook (Recommended)

```jsx
import React, { useState } from 'react';
import { View, TextInput, Text } from 'react-native';
import { useOtpAutofill } from 'rn-sms-otp-autofill';

function OtpScreen() {
  const [otpCode, setOtpCode] = useState('');

  // The hook handles all the complexity for you
  useOtpAutofill(
    (otp) => {
      // OTP received
      setOtpCode(otp);
    },
    (error) => {
      // Handle errors
      console.error('OTP Error:', error);
    },
    (status) => {
      // Handle status updates
      console.log('Status:', status);
    }
  );

  return (
    <View>
      <Text>Enter OTP Code</Text>
      <TextInput
        value={otpCode}
        onChangeText={setOtpCode}
        placeholder="Enter 6-digit code"
        keyboardType="numeric"
        maxLength={6}
      />
    </View>
  );
}
```

### Advanced Implementation with Manual Control

```jsx
import React, { useState, useRef } from 'react';
import { View, TextInput, Button, Text } from 'react-native';
import {
  requestOtpAutofill,
  listenOtpAutofill,
  stopOtpAutofill,
} from 'rn-sms-otp-autofill';

function AdvancedOtpScreen() {
  const [otpCode, setOtpCode] = useState('');
  const [isListening, setIsListening] = useState(false);
  const removeListenersRef = useRef(() => {});

  const startListening = () => {
    requestOtpAutofill();

    const removeListeners = listenOtpAutofill(
      (otp) => {
        setOtpCode(otp);
        setIsListening(false);
      },
      (error) => {
        console.error('Error:', error);
        setIsListening(false);
      },
      (status) => {
        console.log('Status:', status);
      }
    );

    removeListenersRef.current = removeListeners;
    setIsListening(true);
  };

  const stopListening = () => {
    removeListenersRef.current();
    stopOtpAutofill();
    setIsListening(false);
  };

  return (
    <View>
      <Text>Advanced OTP Screen</Text>
      <TextInput
        value={otpCode}
        onChangeText={setOtpCode}
        placeholder="Enter OTP"
        keyboardType="numeric"
      />

      {!isListening ? (
        <Button title="Start Listening for SMS" onPress={startListening} />
      ) : (
        <Button title="Stop Listening" onPress={stopListening} />
      )}

      <Text>
        Status: {isListening ? 'Listening for SMS...' : 'Not listening'}
      </Text>
    </View>
  );
}
```

---

## 🔧 Import Options

```js
// Option 1: Named imports (recommended)
import {
  requestOtpAutofill,
  listenOtpAutofill,
  stopOtpAutofill,
} from 'rn-sms-otp-autofill';

// Option 2: Default import
import RnSmsOtpAutofill from 'rn-sms-otp-autofill';
// Use: RnSmsOtpAutofill.requestOtpAutofill()

// Option 3: Import the custom hook
import { useOtpAutofill } from 'rn-sms-otp-autofill';
```

---

## 📱 Events

The library emits these events internally:

- `onOtpAutofill` - When OTP is received
- `onOtpAutofillError` - When an error occurs
- `onOtpAutofillStatus` - For status updates

> **Note:** You don't need to handle these events directly. Use the `listenOtpAutofill` function instead.

---

## 🎯 How It Works

1. **App calls `requestOtpAutofill()`** - Starts Google's SMS Retriever API
2. **Google's API listens for SMS** - Automatically detects incoming SMS messages
3. **SMS arrives** - Google processes the message in the background
4. **OTP extraction** - The library extracts the OTP code from the SMS
5. **Callback triggered** - Your `onOtp` callback receives the extracted OTP
6. **Auto-fill** - You can now automatically fill your OTP input fields

---

## 🔒 Privacy & Security

- **No SMS permissions required** - Users don't need to grant SMS access
- **Google approved** - Uses official Google APIs
- **Privacy-friendly** - Only processes SMS messages when your app is active
- **Secure** - Follows Google's security best practices
- **Background processing** - Works even when the app is in the background

---

## 🚨 Common Issues & Solutions

### Issue: OTP not being received

**Solution:** Ensure you're calling `requestOtpAutofill()` before setting up listeners.

### Issue: Multiple OTP inputs

**Solution:** Use a single instance of the listeners per screen. Don't call the functions multiple times.

### Issue: Memory leaks

**Solution:** Always call the cleanup function returned by `listenOtpAutofill()` and `stopOtpAutofill()` in your cleanup.

---

## 📱 Example App

Check out the complete example in the `example/` folder:

- Firebase phone authentication
- Modern UI with animations
- OTP auto-filling demonstration
- Error handling and status updates
- Complete implementation patterns

---

## 🤝 Contributing

We welcome contributions! Please see [CONTRIBUTING.md](CONTRIBUTING.md) for details.

---

## 📄 License

MIT License - see [LICENSE](LICENSE) for details.
