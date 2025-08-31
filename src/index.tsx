import { NativeEventEmitter, Platform } from 'react-native';
import RnSmsOtpAutofill from './NativeRnSmsOtpAutofill';

// Export the TurboModule for direct access
export { default as RnSmsOtpAutofill } from './NativeRnSmsOtpAutofill';

export function requestOtpAutofill() {
  if (Platform.OS === 'android') {
    RnSmsOtpAutofill.requestOtpAutofill();
  } else {
    console.warn(
      'rn-sms-otp-autofill: SMS OTP autofill is only supported on Android. iOS has native OTP autofill support.'
    );
  }
}

export function stopOtpAutofill() {
  if (Platform.OS === 'android') {
    RnSmsOtpAutofill.stopOtpAutofill();
  } else {
    console.warn(
      'rn-sms-otp-autofill: SMS OTP autofill is only supported on Android. iOS has native OTP autofill support.'
    );
  }
}

export function listenOtpAutofill(
  callback: (otp: string) => void,
  onError?: (error: string) => void,
  onStatus?: (status: string) => void
) {
  if (Platform.OS === 'android') {
    const emitter = new NativeEventEmitter();
    const subOtp = emitter.addListener('onOtpAutofill', (event) => {
      if (event?.otp) callback(event.otp);
    });

    let subError: { remove: () => void } | undefined;
    if (onError) {
      subError = emitter.addListener('onOtpAutofillError', (event) => {
        if (event?.error) onError(event.error);
      });
    }

    let subStatus: { remove: () => void } | undefined;
    if (onStatus) {
      subStatus = emitter.addListener('onOtpAutofillStatus', (event) => {
        if (event?.status) onStatus(event.status);
      });
    }

    return () => {
      subOtp.remove();
      subError?.remove();
      subStatus?.remove();
    };
  } else {
    console.warn(
      'rn-sms-otp-autofill: SMS OTP autofill is only supported on Android. iOS has native OTP autofill support.'
    );
  }
  return () => {};
}

// Default export with all functions
export default {
  requestOtpAutofill,
  stopOtpAutofill,
  listenOtpAutofill,
  RnSmsOtpAutofill,
};
