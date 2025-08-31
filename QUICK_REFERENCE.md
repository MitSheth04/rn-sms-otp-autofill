# 🚀 Quick Reference Guide

## 📱 Core Functions

### 1. `requestOtpAutofill()`

```js
import { requestOtpAutofill } from 'rn-sms-otp-autofill';

// Start listening for SMS
requestOtpAutofill();
```

### 2. `listenOtpAutofill(onOtp, onError?, onStatus?)`

```js
import { listenOtpAutofill } from 'rn-sms-otp-autofill';

const cleanup = listenOtpAutofill(
  (otp) => {
    // OTP received - auto-fill your input
    setOtpCode(otp);
  },
  (error) => {
    // Handle errors
    console.error(error);
  },
  (status) => {
    // Handle status updates
    console.log(status);
  }
);

// Later: cleanup()
```

### 3. `stopOtpAutofill()`

```js
import { stopOtpAutofill } from 'rn-sms-otp-autofill';

// Stop listening for SMS
stopOtpAutofill();
```

## 🎯 Basic Usage Pattern

```jsx
import React, { useEffect, useState } from 'react';
import {
  requestOtpAutofill,
  listenOtpAutofill,
  stopOtpAutofill,
} from 'rn-sms-otp-autofill';

function OtpScreen() {
  const [otpCode, setOtpCode] = useState('');

  useEffect(() => {
    // 1. Start listening
    requestOtpAutofill();

    // 2. Set up listeners
    const cleanup = listenOtpAutofill(
      (otp) => setOtpCode(otp),
      (error) => console.error(error),
      (status) => console.log(status)
    );

    // 3. Cleanup
    return () => {
      cleanup();
      stopOtpAutofill();
    };
  }, []);

  return (
    <TextInput
      value={otpCode}
      onChangeText={setOtpCode}
      placeholder="Enter OTP"
      keyboardType="numeric"
    />
  );
}
```

## 🪝 Using the Hook (Easiest)

```jsx
import { useOtpAutofill } from 'rn-sms-otp-autofill';

function OtpScreen() {
  const [otpCode, setOtpCode] = useState('');

  useOtpAutofill(
    (otp) => setOtpCode(otp),
    (error) => console.error(error),
    (status) => console.log(status)
  );

  return <TextInput value={otpCode} />;
}
```

## 📋 Function Summary

| Function               | Purpose               | When to Call                  |
| ---------------------- | --------------------- | ----------------------------- |
| `requestOtpAutofill()` | Start SMS listening   | When OTP screen appears       |
| `listenOtpAutofill()`  | Set up event handlers | After starting, to handle OTP |
| `stopOtpAutofill()`    | Stop SMS listening    | When leaving OTP screen       |

## ⚠️ Important Notes

- **Call order matters**: `requestOtpAutofill()` → `listenOtpAutofill()` → cleanup
- **Always cleanup**: Call the cleanup function and `stopOtpAutofill()`
- **Cross-platform**: Works on Android (full support), iOS (graceful fallback)
- **No permissions**: Uses Google's SMS Retriever API (no SMS permissions needed)

## 🔧 Troubleshooting

- **OTP not received?** Make sure you called `requestOtpAutofill()` first
- **Memory leaks?** Always call cleanup functions
- **Multiple instances?** Use one listener per screen
