# Cat Fight Joy-Con 1 Gyro Bridge (Android source)

This is a **source project with a GitHub Actions APK build workflow**, not a prebuilt APK. It targets the Joy-Con IMU event nodes identified on the Android phone:
- Blue / left Joy-Con IMU: `/dev/input/event12`
- Red / right Joy-Con IMU: `/dev/input/event10`

The app starts a Shizuku **UserService** (not the private `Shizuku.newProcess` method), reads both `getevent` streams, and forwards motion data to a local WebSocket at `ws://127.0.0.1:8765`.

## Build without Android Studio
1. Upload/replace the repository contents with this project.
2. Open the repository's **Actions** tab.
3. Run **Build Cat Fight Joy-Con Gyro Bridge APK** (or push to `main`).
4. When the workflow succeeds, download the `cat-fight-joycon-gyro-debug-apk` artifact.

## Use
1. Pair both Joy-Cons and start Shizuku using wireless debugging / ADB mode.
2. Install and open the APK on the same Android phone.
3. Grant the app Shizuku permission.
4. Tap **Start gyro streaming** and keep the app open.
5. Open the compatible Cat Fight HTML in Chrome on the same phone.
6. Tap **Connect gyro bridge** in the game, then **Calibrate gyro** while holding both controllers still.

## Current limitations
- This source has not yet been built by GitHub Actions or tested on the phone. Do not treat it as a verified working APK until the workflow succeeds and live motion is confirmed.
- The bridge sends raw kernel axis counts divided by 1000; these are not calibrated physical gyro units. Sensitivity may need tuning.
- It assumes Android keeps assigning event12 to the blue/left IMU and event10 to the red/right IMU. Re-check paths if devices reconnect in a different order.
- The WebSocket listens on loopback (`127.0.0.1:8765`) only.
- Keep the companion app open while playing.
