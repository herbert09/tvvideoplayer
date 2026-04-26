# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

Android TV video player application built with Jetpack Compose. Supports browsing video folders from USB storage devices and local directories via Storage Access Framework (SAF), with ExoPlayer-based playback.

## Build Commands

```bash
./gradlew assembleDebug      # Build debug APK
./gradlew installDebug       # Build and install on TV device
./gradlew clean              # Clean build artifacts
```

Requires Android SDK 35, JDK 17+.

## Architecture

### UI Layer
- **HomeScreen** (`ui/home/HomeScreen.kt`): Displays folder grid with USB devices and user-added local directories via SAF
- **VideoGridScreen** (`ui/folder/VideoGridScreen.kt`): Displays videos within a selected folder using a lazy grid
- **PlayerActivity** (`player/PlayerActivity.kt`): Full-screen video playback with ExoPlayer, custom controls overlay, and episode list

### State Management
- **MediaViewModel** (`viewmodel/MediaViewModel.kt`): Single ViewModel for all UI state, exposes folderMap, folderList, allVideos, and scanning status via StateFlow

### Data Layer
- **MediaRepository** (`data/repository/MediaRepository.kt`): Aggregates USB videos and local SAF directory videos into unified folderMap
- **MediaScanner** (`data/scanner/MediaScanner.kt`): Queries MediaStore for USB-removable storage videos, supports natural sort ordering
- **LocalDirectoryScanner** (`data/scanner/LocalDirectoryScanner.kt`): Uses DocumentFile/SAF to scan user-selected directory subdirectories for videos

### Key Data Flow
1. App starts → MediaViewModel.init calls MediaRepository.refreshScan()
2. MediaRepository.refreshScan() queries MediaStore for all videos, filters by USB removable storage paths
3. User adds local SAF directory → persisted in SharedPreferences, scanned by LocalDirectoryScanner
4. Both sources merged in MediaRepository.folderMap → consumed by UI via MediaViewModel

### Supported Video Formats
MP4, MKV, AVI, MOV, WMV, FLV, WebM, 3GP, MPEG, TS, MTS, M2TS via MediaStore MIME type detection or extension fallback.

## Navigation

Navigation between HomeScreen → VideoGridScreen uses AndroidX Navigation Compose with URL-encoded folder paths. Video playback launches PlayerActivity via Intent (separate Activity, not NavHost) to handle ExoPlayer lifecycle independently.

## DI

Hilt is used throughout. Application class TvVideoPlayerApp is annotated @HiltAndroidApp. All components use @AndroidEntryPoint/@HiltViewModel/@Singleton/@Inject pattern.
