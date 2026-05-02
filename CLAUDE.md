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
 
# CLAUDE.md

Behavioral guidelines to reduce common LLM coding mistakes. Merge with project-specific instructions as needed.

**Tradeoff:** These guidelines bias toward caution over speed. For trivial tasks, use judgment.

## 1. Think Before Coding

**Don't assume. Don't hide confusion. Surface tradeoffs.**

Before implementing:
- State your assumptions explicitly. If uncertain, ask.
- If multiple interpretations exist, present them - don't pick silently.
- If a simpler approach exists, say so. Push back when warranted.
- If something is unclear, stop. Name what's confusing. Ask.

## 2. Simplicity First

**Minimum code that solves the problem. Nothing speculative.**

- No features beyond what was asked.
- No abstractions for single-use code.
- No "flexibility" or "configurability" that wasn't requested.
- No error handling for impossible scenarios.
- If you write 200 lines and it could be 50, rewrite it.

Ask yourself: "Would a senior engineer say this is overcomplicated?" If yes, simplify.

## 3. Surgical Changes

**Touch only what you must. Clean up only your own mess.**

When editing existing code:
- Don't "improve" adjacent code, comments, or formatting.
- Don't refactor things that aren't broken.
- Match existing style, even if you'd do it differently.
- If you notice unrelated dead code, mention it - don't delete it.

When your changes create orphans:
- Remove imports/variables/functions that YOUR changes made unused.
- Don't remove pre-existing dead code unless asked.

The test: Every changed line should trace directly to the user's request.

## 4. Goal-Driven Execution

**Define success criteria. Loop until verified.**

Transform tasks into verifiable goals:
- "Add validation" → "Write tests for invalid inputs, then make them pass"
- "Fix the bug" → "Write a test that reproduces it, then make it pass"
- "Refactor X" → "Ensure tests pass before and after"

For multi-step tasks, state a brief plan:
```
1. [Step] → verify: [check]
2. [Step] → verify: [check]
3. [Step] → verify: [check]
```

Strong success criteria let you loop independently. Weak criteria ("make it work") require constant clarification.

---

**These guidelines are working if:** fewer unnecessary changes in diffs, fewer rewrites due to overcomplication, and clarifying questions come before implementation rather than after mistakes.