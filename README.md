# Mid-Air Keyboard — Android Gesture Control

Mid-Air Keyboard is an Android system-wide hand-gesture controller for the OPPO Reno5 5G (Android 13) and compatible Android devices.

## Features in this build

- Background hand tracking: CameraX + on-device MediaPipe Hand Landmarker; no camera preview is placed over or inside the active app.
- Front and rear cameras: switch between cameras from the main control screen. The app uses one camera at a time for compatibility.
- Screen-floating Air Buttons: draggable overlay panel with Home, Back, Recents, Scroll Up/Down, Keyboard picker, Copy, Paste, Screenshot, Notifications, Quick Settings and Hide.
- Hand cursor: shows the tracked index-finger position; pinch to activate buttons or tap screen controls.
- System-wide scrolling and tapping: Android Accessibility Service dispatches gestures into the foreground app.
- Air Keyboard IME: QWERTY, shift, number/symbol layout, backspace, space and enter. Select it in Android keyboard settings.
- Macro Studio: save and run local action sequences for navigation, scrolling, opening Settings, opening Camera and showing the keyboard picker.
- Sensitivity and setup guide: camera permissions, overlay permission, accessibility setup, keyboard setup and basic calibration guidance.

## Install

1. Download the Mid-Air-Keyboard-debug-apk artifact from the latest successful GitHub Actions run.
2. Extract app-debug.apk from the artifact ZIP and install it on the phone.
3. Open Mid-Air Keyboard and grant Camera permission.
4. Enable Mid-Air Keyboard under Android Accessibility settings.
5. Allow Display over other apps.
6. Enable and select Mid-Air Keyboard in Android keyboard settings.
7. Start tracking, choose Front or Rear, and enable the floating Air Buttons.

## Build

GitHub Actions expands midair-system-wide-source.tar.xz.b64, applies the Android IME compatibility patch, downloads the official MediaPipe hand model, and runs gradle assembleDebug. The build is ARM64-only to keep the APK smaller for the Reno5.

## Android and device limitations

- Android camera privacy indicators and the ongoing foreground-service notification remain visible; the app does not hide them.
- Tracking starts from the visible app after permission is granted. Sustained background operation depends on Android/Oppo battery management.
- Front and rear camera modes are selectable; simultaneous dual-camera capture is not assumed.
- Accessibility actions may be restricted by secure screens or individual apps. Copy/paste depends on the focused app exposing an accessible text node.
- Screen Air Buttons are overlay controls, not physical-space anchored 3D holograms.
- This APK has passed a cloud build, but camera alignment, gesture reliability, latency and battery use still require physical testing on the Reno5.

## Privacy

Hand frames are processed locally by MediaPipe. No account, video upload or remote inference endpoint is used. Android's camera privacy indicator and ongoing notification remain visible while tracking.