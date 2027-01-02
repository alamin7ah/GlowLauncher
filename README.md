# Glow Launcher

A native Android home-screen launcher inspired by the translucent, colorful XOS 16 visual language.

## Current implementation
- Native Kotlin + Jetpack Compose application.
- Registers as an Android HOME launcher.
- Reads installed launchable apps and launches them.
- Multi-page home screen with horizontal swipe navigation.
- App Library with app search and category groupings.
- Launcher settings for icon scale, grid columns and app labels.
- Translucent surfaces and animated screen transitions.

## Build
Open this project in Android Studio with JDK 17 and Android SDK 35, or run `gradle assembleDebug`.
The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

## Notes
This is an independent launcher. It does not replace or modify the Infinix system launcher until the user chooses Glow Launcher as the default Home app in Android settings.
