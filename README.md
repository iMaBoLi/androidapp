# Vibe Music

An offline Android music player built with Kotlin, Jetpack Compose and Media3.

## Version 1.1.0
- Liquid-glass inspired translucent interface and artwork surfaces
- System, light and dark appearance modes
- Persian RTL and English interface selection
- Vazirmatn Regular typography for Persian text (downloaded from the official font project during build)
- Embedded album-art extraction from audio metadata, with a designed fallback when artwork is missing
- Compact bottom mini-player and expanded full-screen player
- Play/pause, previous/next, seek, shuffle and repeat-one controls
- Search, favorites and rescan local audio library
- MediaSession playback service for background playback and system media controls
- Custom Vibe Music launcher icon

## Build
Requires JDK 17 and Android SDK 35. Run `gradle assembleDebug`.
The build downloads the open-source Vazirmatn font before Android resource processing.
APK: `app/build/outputs/apk/debug/app-debug.apk`
Application ID: `com.imaboli.vibemusic`

## Font license
Vazirmatn is licensed under the SIL Open Font License 1.1: https://github.com/rastikerdar/vazirmatn.
