# Island Studio

A native Android Dynamic Island customizer inspired by the Vivo-style floating island in the supplied reference.

## Features

- **Live island preview** with an animated pill and editable content.
- **Native floating overlay** that appears above other apps after the user grants Android's Display over other apps permission.
- **Six starter presets:** charging, music, timer, call, recording, and notification.
- **Visual studio:** edit the icon, headline, supporting text, right-side value, width, height, corner radius, accent color, motion blur, and animation duration.
- **Keyframe timeline:** add and select timeline markers, then tune the selected preview scale.
- **Drag to reposition** the active island; tap it to expand or collapse.
- **Foreground-service notification** with a Stop action so the user can dismiss the overlay at any time.

## Build

1. Open this repository in Android Studio (Giraffe or newer).
2. Use JDK 17 and Android SDK 35.
3. Let Gradle sync, then run the `app` configuration on an Android 8.0+ device.
4. In Island Studio, tap **Enable my Dynamic Island** and grant **Display over other apps** when Android opens the permission screen.

A GitHub Actions workflow builds a debug APK on pushes and pull requests to `main`, and uploads it as the `island-studio-debug-apk` artifact.

## Notes

- The overlay is opt-in and controlled by the user. Android's overlay permission is required.
- The current editor stores the active design locally on the device.
- Keyframe markers and selected-frame scale are editor controls for shaping the preview; exporting a multi-track animation format is not implemented yet.
- The starter overlay uses locally configured sample content. Live battery, media-session, call, and notification integrations are not wired yet.

## Tech

Kotlin · Jetpack Compose · Android WindowManager · Foreground service
