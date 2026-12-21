# Sonora

A clean, AMOLED-first Android music streaming app built with **Kotlin**, **Jetpack Compose**, **Material 3**, and **Media3 ExoPlayer** — inspired by Metrolist.

## Features

- **Pure Black AMOLED UI** — True `#000000` background with hairline borders, smooth animations, Charcoal Dark & Light theme options, and dynamic album-art accent tinting via AndroidX Palette.
- **Ad-Free Streaming via InnerTube** — Browse YouTube Music Home moods & shelves, search songs/videos/albums/artists/playlists with live autocomplete suggestions, and stream with background playback and smart radio autoplay.
- **Synced Lyrics (LRCLIB)** — Real-time rolling lyrics with automatic caching in Room and tap-to-seek support.
- **Full Background Playback (Media3)** — `MediaSessionService` foreground notification, lock-screen & Bluetooth controls, floating swipeable mini-player, full-screen Now Playing overlay, queue reordering, playback speed (0.75x–2.0x), sleep timer, and Skip Silence.
- **Offline Downloads** — Save tracks locally to app storage for seamless offline playback.
- **Local Audio Playback** — Browse and play MP3, FLAC, M4A, and other audio files stored on your device via `MediaStore`.
- **Library & Playlists** — Liked Songs, custom playlists (create/rename/delete/reorder), offline downloads, and listening history persisted with Room + DataStore.

## Tech Stack

- **UI:** Jetpack Compose, Material 3, Edge-to-Edge, Coil 3, AndroidX Palette
- **Audio:** AndroidX Media3 (ExoPlayer + MediaSessionService + OkHttp DataSource)
- **Networking:** OkHttp + Kotlinx Serialization (YouTube Music InnerTube API + LRCLIB + Piped fallback)
- **Persistence:** Room Database + DataStore Preferences
- **Build:** AGP 8.7.3, Kotlin 2.0.21, Gradle 8.11.1, Min SDK 26, Compile/Target SDK 35

## Building Locally

1. Clone this repository:
   ```bash
   git clone https://github.com/Ravikiranurl/Sonora.git
   cd Sonora
   ```
2. Ensure JDK 17 and Android SDK (Platform 35, Build Tools 35.0.0) are installed.
3. Create `local.properties` in the project root with your SDK path:
   ```properties
   sdk.dir=/path/to/Android/Sdk
   ```
3. Run tests and build the debug APK:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```

The APK will be generated at `app/build/outputs/apk/debug/app-debug.apk`.

## Disclaimer

Sonora is an independent open-source client created for educational and personal listening purposes. It is not affiliated with, endorsed by, or sponsored by Google or YouTube.

## License

Licensed under the [MIT License](LICENSE).
