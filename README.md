# Island Studio

A native Android Dynamic Island customizer inspired by the Vivo-style floating island in the supplied reference.

## Features

- **Live island preview** with animated scale and blur.
- **Native floating overlay** above other apps after the user grants Android's Display over other apps permission.
- **Six starter presets:** charging, music, timer, call, recording, and notification.
- **Visual studio:** edit icon, headline, supporting text, right-side value, width, height, corner radius, accent color, base motion blur, and animation duration.
- **Keyframe animation editor:** add markers along a 0–100% timeline, set an individual scale and blur value for each marker, and play the interpolated motion.
- **Overlay controls:** drag to reposition; tap to expand or collapse; stop from the persistent foreground-service notification.
- **Local design storage:** the selected island appearance is saved on the device.

## Build

1. Open this repository in Android Studio (Giraffe or newer).
2. Use JDK 17 and Android SDK 35.
3. Let Gradle sync, then run the `app` configuration on an Android 8.0+ device.
4. In Island Studio, tap **Enable my Dynamic Island** and grant **Display over other apps** when Android opens the permission screen.
5. Tap the enable button once more after granting permission to start the overlay.

GitHub Actions builds a debug APK on pushes and pull requests to `main`, and uploads it as the `island-studio-debug-apk` artifact.

## Current scope

- The floating overlay and visual editor are implemented.
- Keyframe values are currently kept in the editor session; the saved on-device design stores the active island appearance, not a reusable animation project/export.
- Charging, media-session, call, and notification presets use sample content. Live system-data integrations are not connected yet.
- The app requests overlay access only when the user chooses to enable the island. Stop it from the app or its ongoing notification.

## Tech

Kotlin · Jetpack Compose · Android WindowManager · Foreground service
