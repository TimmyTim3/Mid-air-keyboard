# Mid-Air Keyboard

Native Android touchless typing prototype. CameraX shows a live camera preview; MediaPipe Hand Landmarker detects the index fingertip and thumb/index pinch on-device. Pinching while the fingertip is over a virtual key inserts that character.

## Included
- Camera preview with front/back camera switching
- On-device MediaPipe hand landmark detection
- Pinch-to-press interaction and live fingertip reticle
- Floating QWERTY, numbers and symbols layouts
- Shift, backspace, space, enter, message editing and copy
- Sensitivity setting and status feedback
- GitHub Actions build, APK artifact and standard GitHub Release workflow

## Build
Requires JDK 17 and Android SDK 35.

1. Download the official MediaPipe Hand Landmarker model:
   `https://storage.googleapis.com/mediapipe-models/hand_landmarker/hand_landmarker/float16/1/hand_landmarker.task`
2. Save it as `app/src/main/assets/hand_landmarker.task`.
3. Run `gradle :app:assembleDebug`.
4. APK: `app/build/outputs/apk/debug/app-debug.apk`.

GitHub Actions downloads the model automatically before building.

## Interaction
Hold one hand in the camera view. Move your index fingertip over the on-screen keyboard and briefly pinch thumb and index finger to select a key. You can also tap keys as a fallback.

## Important device note
This is true camera-based hand tracking, not a projected hologram. The front camera is recommended so the user can see the hand. Camera framing, hand distance, lighting, and device performance affect tracking. The current first release is a focused air-typing composer; it does not yet register as a system-wide Android IME for typing inside arbitrary apps.

## Privacy
Frames are processed locally using MediaPipe. No account, network API, or camera upload is implemented. The model file is fetched during CI build only.

## Device testing
Test on Android 8+; allow camera permission; use bright, even lighting; keep the full hand visible; begin around 30–60 cm from the camera; test letters, shift, symbols, space, delete, enter, copy and camera switching. Do not test while driving or in unsafe situations.
