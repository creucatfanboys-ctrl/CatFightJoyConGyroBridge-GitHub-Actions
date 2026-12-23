# Cat Fight Joy-Con 1 Gyro Bridge (Android source)

This is an **Android Studio source project**, not a prebuilt APK. It is an early prototype based on the exact event nodes you reported:
- Blue / left Joy-Con IMU: `/dev/input/event12`
- Red / right Joy-Con IMU: `/dev/input/event10`

It starts two `getevent -lt` readers using Shizuku and exposes a local WebSocket at `ws://127.0.0.1:8765`. It sends JSON shaped for the HTML bridge:
`{ "type":"joycon-motion", "left":{"gyro":{"x":...,"y":...,"z":...}}, "right":{...} }`

## Build
1. Install Android Studio on a computer.
2. Open this folder as an existing Gradle project.
3. Let Gradle sync and install Android SDK 35 if requested.
4. Build > Build APK(s).
5. Install the debug APK on the same Android phone as the Joy-Cons.

## Use
1. Pair both Joy-Cons and start Shizuku (wireless debugging / ADB mode).
2. Open Cat Fight Gyro Bridge and grant its Shizuku permission.
3. Tap **Start gyro streaming**. Keep the app open.
4. Open `cat-fight-joycon1-gyro-bridge.html` in Chrome on the same phone.
5. Tap **Connect gyro bridge** in the game.
6. Tap **Calibrate gyro** while holding both controllers still.

## Important prototype limitations
- This is source code only; it has not been compiled or tested on your device.
- It uses Shizuku's `newProcess` API to stream `getevent`. Shizuku's current developer guide recommends UserService for new applications and notes that `newProcess` is deprecated/planned for removal. This prototype is deliberately a small diagnostic bridge; it may need migration to UserService for long-term use.
- The kernel event axis values are passed as raw values divided by 1000. The HTML's sensitivity threshold may need tuning after seeing live values. This is not yet a calibrated physical unit conversion.
- It assumes the same event numbers remain assigned after reconnect. If Android changes them, update the paths in `MainActivity.java`.
- WebSocket is bound to loopback only (`127.0.0.1`) and does not accept LAN connections.
- Keep the companion foregrounded while playing; Android may stop background work.
