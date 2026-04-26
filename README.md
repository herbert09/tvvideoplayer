# TV Video Player

An Android TV video player application built with Jetpack Compose. Supports browsing video folders from USB storage devices and local directories via Storage Access Framework (SAF), with ExoPlayer-based playback.

## Features

- **USB Storage Support**: Browse and play videos from removable USB storage devices
- **Local Directory Support**: Add and scan local directories via Storage Access Framework (SAF)
- **Video Playback**: Full-screen playback with ExoPlayer
- **Episode List**: Quick access to episode list during playback
- **Custom Controls**: Overlay controls for playback management

## Supported Formats

MP4, MKV, AVI, MOV, WMV, FLV, WebM, 3GP, MPEG, TS, MTS, M2TS

## Requirements

- Android SDK 35
- JDK 17+
- Android TV device

## Building

```bash
# Build debug APK
./gradlew assembleDebug

# Build and install on TV device
./gradlew installDebug

# Clean build artifacts
./gradlew clean
```

## Architecture

- **UI Layer**: Jetpack Compose with Material 3
- **State Management**: ViewModel with StateFlow
- **Dependency Injection**: Hilt
- **Navigation**: AndroidX Navigation Compose
- **Video Playback**: ExoPlayer (Media3)

## Project Structure

```
app/
├── ui/
│   ├── home/          # Home screen with folder grid
│   └── folder/        # Video grid screen
├── viewmodel/         # MediaViewModel
├── data/
│   ├── repository/    # MediaRepository
│   └── scanner/      # MediaScanner, LocalDirectoryScanner
└── player/           # PlayerActivity with ExoPlayer

```

## License

MIT License