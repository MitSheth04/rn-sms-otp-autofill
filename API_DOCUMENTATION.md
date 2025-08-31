# 📚 API Documentation

## Overview

The `rn-sms-otp-autofill` library provides a React Native module for automatic OTP code filling from SMS using Google's SMS Retriever API. It requires no SMS permissions and provides graceful fallbacks on unsupported platforms.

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

Called when an error occurs during the OTP retrieval process.

- **Parameter:** `error` - Error message describing what went wrong
- **When called:** When SMS retrieval fails, timeout occurs, or other errors happen
- **Common usage:** Display error messages to users, log errors, retry logic

#### `onStatus(status: string)`

Called for status updates during the SMS retrieval process.

- **Parameter:** `status` - Status message describing current state
- **When called:** When starting to listen, SMS detected, processing, etc.
- **Common usage:** Show loading states, progress indicators, user feedback

---

### `stopOtpAutofill()`

**Purpose:** Stops the SMS retrieval process and cleans up resources.

**Signature:**

```typescript
function stopOtpAutofill(): void;
```

**Parameters:** None

**Returns:** `void`

**Description:** This function stops the background SMS listening process and frees up system resources. It should be called when you want to stop listening for SMS messages.

**Usage:**

```js
import { stopOtpAutofill } from 'rn-sms-otp-autofill';

// Stop listening for SMS
stopOtpAutofill();
```

**When to call:**

- When leaving the OTP input screen
- When OTP is successfully entered and verified
- When the component unmounts
- When manually stopping the process

---

## 🪝 Custom Hook: `useOtpAutofill`

**Purpose:** A React hook that simplifies the OTP autofill implementation by handling all the complexity internally.

**Signature:**

```typescript
function useOtpAutofill(
  onOtp: (otp: string) => void,
  onError?: (error: string) => void,
  onStatus?: (status: string) => void
): void;
```

**Parameters:** Same as `listenOtpAutofill`

**Returns:** `void`

**Description:** This hook automatically handles the complete lifecycle of OTP autofill:

1. Calls `requestOtpAutofill()` when the component mounts
2. Sets up event listeners using `listenOtpAutofill()`
3. Automatically cleans up when the component unmounts
4. Calls `stopOtpAutofill()` during cleanup

**Usage:**

```jsx
import { useOtpAutofill } from 'rn-sms-otp-autofill';

function OtpScreen() {
  const [otpCode, setOtpCode] = useState('');

  useOtpAutofill(
    (otp) => setOtpCode(otp),
    (error) => console.error(error),
    (status) => console.log(status)
  );

  return (
    <TextInput
      value={otpCode}
      onChangeText={setOtpCode}
      placeholder="Enter OTP"
    />
  );
}
```

---

## 🔄 Complete Implementation Patterns

### Pattern 1: Manual Control (Most Flexible)

```jsx
import React, { useEffect, useState } from 'react';
import {
  requestOtpAutofill,
  listenOtpAutofill,
  stopOtpAutofill,
} from 'rn-sms-otp-autofill';

function OtpScreen() {
  const [otpCode, setOtpCode] = useState('');
  const [isListening, setIsListening] = useState(false);

  useEffect(() => {
    // Start listening
    requestOtpAutofill();
    setIsListening(true);

    // Set up listeners
    const cleanup = listenOtpAutofill(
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

    // Cleanup on unmount
    return () => {
      cleanup();
      stopOtpAutofill();
      setIsListening(false);
    };
  }, []);

  return (
    <View>
      <Text>OTP Code: {otpCode}</Text>
      <Text>Status: {isListening ? 'Listening...' : 'Not listening'}</Text>
    </View>
  );
}
```

### Pattern 2: Using the Hook (Simplest)

```jsx
import React, { useState } from 'react';
import { useOtpAutofill } from 'rn-sms-otp-autofill';

function OtpScreen() {
  const [otpCode, setOtpCode] = useState('');

  useOtpAutofill(
    (otp) => setOtpCode(otp),
    (error) => console.error(error),
    (status) => console.log(status)
  );

  return (
    <TextInput
      value={otpCode}
      onChangeText={setOtpCode}
      placeholder="Enter OTP"
    />
  );
}
```

### Pattern 3: Advanced with Manual Start/Stop

```jsx
import React, { useState, useRef } from 'react';
import {
  requestOtpAutofill,
  listenOtpAutofill,
  stopOtpAutofill,
} from 'rn-sms-otp-autofill';

function AdvancedOtpScreen() {
  const [otpCode, setOtpCode] = useState('');
  const [isListening, setIsListening] = useState(false);
  const cleanupRef = useRef(() => {});

  const startListening = () => {
    requestOtpAutofill();

    const cleanup = listenOtpAutofill(
      (otp) => {
        setOtpCode(otp);
        setIsListening(false);
      },
      (error) => {
        console.error('Error:', error);
        setIsListening(false);
      }
    );

    cleanupRef.current = cleanup;
    setIsListening(true);
  };

  const stopListening = () => {
    cleanupRef.current();
    stopOtpAutofill();
    setIsListening(false);
  };

  return (
    <View>
      <TextInput value={otpCode} onChangeText={setOtpCode} />
      <Button
        title={isListening ? 'Stop Listening' : 'Start Listening'}
        onPress={isListening ? stopListening : startListening}
      />
    </View>
  );
}
```

---

## 📋 Function Call Order

**Important:** The functions must be called in the correct order for proper operation:

1. **`requestOtpAutofill()`** - Start the SMS retrieval process
2. **`listenOtpAutofill()`** - Set up event listeners
3. **Cleanup** - Call the cleanup function and `stopOtpAutofill()`

**Incorrect order example:**

```js
// ❌ Wrong - listeners before starting
const cleanup = listenOtpAutofill(onOtp);
requestOtpAutofill();

// ✅ Correct - start first, then listen
requestOtpAutofill();
const cleanup = listenOtpAutofill(onOtp);
```

---

## 🔒 Platform Support

| Platform    | Support         | Notes                           |
| ----------- | --------------- | ------------------------------- |
| **Android** | ✅ Full Support | Uses Google's SMS Retriever API |
| **iOS**     | ❌ No Support   | iOS has native OTP autofill     |

---

## ⚠️ Important Considerations

### Memory Management

- Always call the cleanup function returned by `listenOtpAutofill()`
- Always call `stopOtpAutofill()` when done
- Use `useEffect` cleanup or component unmount handlers

### Error Handling

- Implement proper error handling in your `onError` callback
- Consider retry logic for failed SMS retrievals
- Provide user feedback for errors

### Performance

- Don't call these functions multiple times unnecessarily
- Use one listener per screen/component
- Clean up listeners when switching between screens

### User Experience

- Show loading states while listening for SMS
- Provide clear feedback when OTP is received
- Handle cases where SMS might not arrive immediately
