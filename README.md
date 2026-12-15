<div align="center">
  <img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" width="140" alt="Flambo app icon" style="border-radius: 28px" />
  <h1>Flambo 2.0</h1>
  <p><em>A calm yet expressive voice recorder for Android — record, transcribe, and keep everything on your device.</em></p>
  <p><img src="readme%20photos/flambo%202.0.jpg" width="720" style="max-width: 100%; height: auto;" alt="Flambo 2.0" /></p>
<p><img src="readme%20photos/visual-qr-stamp-2026-12-07.png" width="320" style="max-width: 100%; height: auto;" alt="Flambo QR Code" /></p>
  <p>
    <a href="https://m3.material.io/blog/introducing-m3-expressive"><img src="https://img.shields.io/badge/Material_3-Expressive-6750A4?style=for-the-badge&logo=materialdesign&logoColor=white" alt="Material 3 Expressive" /></a>
    <a href="https://kotlinlang.org"><img src="https://img.shields.io/badge/Kotlin-2.2.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin 2.2.21" /></a>
    <a href="https://developer.android.com/jetpack/compose"><img src="https://img.shields.io/badge/Compose-BOM_2025.10.01-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Compose BOM" /></a>
    <img src="https://img.shields.io/badge/minSdk-24-625B71?style=for-the-badge" alt="minSdk 24" />
    <img src="https://img.shields.io/badge/targetSdk-36-006A60?style=for-the-badge" alt="targetSdk 36" />
    <a href="https://github.com/MoHamed-B-M/flambo/releases"><img src="https://img.shields.io/github/downloads/MoHamed-B-M/flambo/total?label=downloads&color=D8572A&style=for-the-badge&logo=github&logoColor=white" alt="Downloads" /></a>
  </p>
  <p>
    <a href="https://github.com/MoHamed-B-M/flambo/actions/workflows/build.yaml"><img src="https://img.shields.io/github/actions/workflow/status/MoHamed-B-M/flambo/build.yaml?branch=2.0&label=dev%20build&style=flat-square&color=2E7D32" alt="dev build" /></a>
    <img src="https://img.shields.io/github/last-commit/MoHamed-B-M/flambo/2.0?style=flat-square&label=last%20commit&color=6750A4" alt="last commit" />
    <img src="https://img.shields.io/github/commit-activity/m/MoHamed-B-M/flambo?style=flat-square&label=commits%2Fmonth&color=D8572A" alt="commit activity" />
    <a href="https://github.com/MoHamed-B-M/flambo/blob/2.0/CONTRIBUTING.md"><img src="https://img.shields.io/badge/contributions-welcome-006A60?style=flat-square" alt="contributions welcome" /></a>
  </p>
</div>

## What's new in 2.0

Our biggest update yet: Flambo is redesigned from the ground up in Material 3 Expressive, with a rebuilt recording pipeline, a faster, smoother feel, and the features people asked for most. Your audio still stays on your device.

- **Rebuilt core** — one recording and playback pipeline for a smoother, more reliable app.
- **Chunked recording + auto-backup** — long takes rotate through staged chunks at a configurable interval, and an interrupted session can be recovered on the next launch.
- **Call-aware pause** — an incoming call or audio focus loss pauses the active take instead of ruining it.
- **Bookmarks** — mark a moment while recording or during playback, then jump straight to it on the waveform.
- **Speech model manager** — choose a Whisper language model or import your own, all offline.
- **2.0 welcome sheet** — a one-time Material 3 expressive introduction to the redesign, replayable from Settings.

## Features

- **One-tap recording** with an animated-shape record button, live waveform, pause/resume on a continuous timeline, and bookmarks
- **Two sources** — microphone, or system sound (music, videos, app audio) via AudioPlaybackCapture on Android 10+
- **Live notification** with running timer plus Pause/Resume and Save actions, so recording survives the screen turning off
- **Offline transcription** — Whisper turns saved recordings into text on-device; downloadable or imported language models, copy/share/edit, transcripts are searchable
- **Noise reduction** — live AGC and noise suppression while recording (toggle in Settings)
- **Clean audio** — one-tap offline enhancement (hush + leveling) with Light/Balanced/Strong strength, keep or replace the original
- **Playback** with waveform scrubber, 0.5x–2x speed pills, 5 s / 10 s skips, bookmarks, and a floating mini-player
- **Library** — inline rename, tags, favorites, sort/filter, full-text search, soft delete with Undo, auto-purging Trash, custom storage folder and recording name prefix
- **Onboarding tour** on first launch, replayable anytime from Settings → About
- **Shortcuts & automation** — long-press the launcher icon for Start / Pause, or fire recording actions from Key Mapper, Tasker, and other automation apps entirely headlessly
- **Self-updates** — Settings checks stable releases and installs them in-app with auto-cleanup
- **Material 3 Expressive throughout** — dynamic Material You color, tonal surfaces instead of shadows, morphing shapes, bouncy spring motion, edge-to-edge layout

## Screenshots

<p align="center">
  <img src="screenshots/home.jpg" width="180" alt="Home screen" />
  <img src="screenshots/recording.jpg" width="180" alt="Recording screen" />
  <img src="screenshots/playback.jpg" width="180" alt="Playback screen" />
  <img src="screenshots/settings.jpg" width="180" alt="Settings screen" />
</p>
<p align="center">
  <img src="screenshots/about.jpg" width="180" alt="About screen" />
  <img src="screenshots/trash.jpg" width="180" alt="Trash screen" />
</p>

## Get the app

[![Get it on Orion Store](https://raw.githubusercontent.com/RookieEnough/Orion-Store/refs/heads/main/assets/orion-badge.png)](https://rookieenough.github.io/Orion-Data/redirect.html?id=flambo)
<a href="https://komistore.app/app/?repo=MoHamed-B-M/flambo"><img src="https://img.shields.io/badge/Komi_Store-E91E63?style=for-the-badge&logo=android&logoColor=white" alt="Komi Store" /></a>

**Flambo 2.0 previews** are attached to successful runs of the [`2.0` build workflow](https://github.com/MoHamed-B-M/flambo/actions/workflows/build.yaml): open a run, download the `Flambo-2.0-dev<N>` artifact, unzip it, and install the APK. Builds are named `2.0.0-dev(#N)` and kept for 14 days.

The release APK is universal — it bundles `arm64-v8a`, `armeabi-v7a`, and `x86_64` libraries, so there is one file for every device.

> [!NOTE]
> Enable *Install unknown apps* for your browser when sideloading. 2.0 preview artifacts are signed with the project keystore when CI secrets are configured; otherwise an ephemeral preview keystore is used, so you may need to uninstall an older preview before installing a new one.

## Build it yourself

```bash
git clone --recurse-submodules https://github.com/MoHamed-B-M/flambo.git
cd flambo
git checkout 2.0              # active development happens here
./gradlew :app:assembleRelease
```

The recursive clone is needed for the pinned `whisper.cpp` submodule. A debug-keystore fallback means `assembleRelease` works locally with no secrets configured. The universal APK lands in `app/build/outputs/apk/release/`.

Requirements: **JDK 21**, **AGP 8.12.3**, **Kotlin 2.2.21**, **Compose BOM 2025.10.01**, Android SDK `minSdk 24 / targetSdk 36`, NDK `27.0.12077973`, and CMake `3.22.1`.

## How CI works

[`build.yaml`](.github/workflows/build.yaml) builds every push and pull request to `2.0`:

- Produces a signed `2.0.0-dev(#N)` APK with version code `200000 + N` and uploads it as an artifact (14-day retention).
- Runs unit tests and lint, uploading both reports as artifacts.
- Uses the project keystore from secrets when available; otherwise generates an ephemeral preview keystore.
- Does **not** publish GitHub Releases for 2.0 previews — builds come from the workflow run.

### Required secrets

| Secret | Purpose |
|---|---|
| `KEYSTORE_BASE64` | Release keystore, base64-encoded |
| `KEYSTORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | Key alias |
| `KEY_PASSWORD` | Key password |

## Versioning

This app follows a modified **Semantic Versioning**: `MAJOR.MINOR.PATCH+BUILD`

| Number | Meaning | When to increase |
|---|---|---|
| MAJOR | Big update | Breaking changes, redesigns, major architecture |
| MINOR | New feature | Adding features without breaking existing ones |
| PATCH | Fix / small update | Bug fixes, tweaks, performance improvements |
| BUILD | Build number | Every new build/compile (always increments) |

Format examples:

- `1.0.0+1` → first stable release, first build
- `1.7.4+14` → the last release before the redesign
- `2.0.0+120` → complete UI redesign + rebuilt audio pipeline
- `2.0.1+121` → rebuilt with updated libraries

2.0 preview builds follow the release line with a dev tag: `2.0.0-dev(#N)`, where `N` is the CI run number (e.g. `2.0.0-dev(#42)`). Their version code is `200000 + N`, so a preview always installs over an earlier release as an update.

## Project structure

```
app/src/main/java/com/pranshulgg/recordmaster/
├── core/
│   ├── record/          # RecordingController, foreground service, chunk rotation, shortcuts, receiver
│   ├── audio/           # Offline enhancer, chunk merger
│   ├── stt/             # Whisper engine, model manager/store, transcription service
│   ├── playback/        # PlaybackController, service, review controller
│   ├── data/            # Room database, repository, DataStore preferences, SAF folder helpers
│   └── domain/          # Quality, auto-save interval, sort/filter enums
├── ui/
│   ├── components/      # Waveform, cards, segmented list, mini-player, 2.0 welcome sheet
│   ├── expressive/      # Shared expressive buttons and motion
│   └── theme/           # M3 Expressive color / type / shape / motion tokens
├── screens/             # Home, recording, playback, settings, about, onboarding
├── helpers/             # Legacy appearance preferences
└── RecordMasterApp.kt   # Composition root for the 2.0 logic layer
```

MVVM throughout: `ViewModel` + `StateFlow` UI state, repository pattern, thin platform wrappers.

## Permissions

| Permission | Why |
|---|---|
| `RECORD_AUDIO` | Microphone recording — also required by Android for system-sound capture (prompted at first launch and when needed) |
| System-capture consent | One-time system dialog for system-sound recording, like a screen recorder |
| `FOREGROUND_SERVICE_*` | Keeps recording alive with the screen off (mic / playback / projection types, narrowed per take) |
| `POST_NOTIFICATIONS` | Recording timer + update-ready notifications (Android 13+) |
| `INTERNET` | Only for offline speech-model downloads and the update checker — audio never leaves the device |

> [!IMPORTANT]
> When enabling system-sound capture, Android shows a *screen-recording* consent dialog. Flambo only captures audio — no pixels are ever read (the codebase contains no virtual display; the MediaProjection token feeds `AudioPlaybackCaptureConfiguration` exclusively).

## Internal audio recording

On Android 10 or later, open the recording screen and choose **Audio source → Internal audio**. **All applications** is the default for internal audio. Choose **Single application** to select a specific app by name or package, then tap **Record** and approve Android’s capture dialog. Flambo remembers the last package you selected. The source stays fixed until you end the take, and the selected app appears in the recorder and recording notification. The microphone remains available on Android 7 and later.

The picker shows apps visible to Android’s package manager, including apps with launcher activities in the current profile. It does not request broad package visibility. Use **Refresh** after installing or removing apps. Android does not expose a reliable list of other apps that are running. If you grant optional **Usage Access** in Android Settings, Flambo sorts apps used in the past seven days first and marks them **Recently used**. App discovery takes place on-device.

Flambo resolves the package’s current UID when capture starts and gives Android’s playback capture API that one UID. Apps sharing a UID are ineligible because Android would mix their audio. A stopped app produces silence and can resume contributing if it restarts under the same UID. Flambo ends the take if the package is removed or replaced. If Android revokes consent, Flambo ends the take and keeps any usable audio already recorded.

Capture requires `RECORD_AUDIO`, fresh MediaProjection consent and a media-projection foreground service. Flambo attaches the consent token only to the audio input. Playback must be capturable media, games or unknown-usage audio in the same Android profile. Protected audio, app opt-outs and ineligible usages such as calls produce silence. You can switch apps while recording. Screen-off recording depends on the device, the playback app and Android’s projection policy. On Android versions that automatically revoke projection on screen lock, locking ends the take. Internal audio uses the existing quality, output format and post-processing pipeline. Microphone routes and microphone noise suppression apply to microphone takes.

## Build and install a CI preview

Open the fork’s **Actions → Flambo Android CI**. Pushes to the feature branch and pull requests start the workflow automatically. Select **Run workflow** and the feature branch for a manual build. The workflow initializes submodules, uses JDK 21 with Android SDK 36, NDK 27.0.12077973 and CMake 3.22.1, then runs the JVM tests and Android lint. It builds and verifies a single APK for arm64-v8a, armeabi-v7a and x86_64.

Open a successful run and download the **Flambo-universal** artifact from **Artifacts**. Extract `Flambo-universal.apk` and compare its SHA-256 against `Flambo-universal.apk.sha256`. Open the APK on your device and allow installs from that source if Android prompts you. Artifacts are available for 14 days.

With repository signing secrets configured, CI uses the existing release signing setup. Otherwise each workflow run creates a temporary signing key. An official release or a preview signed by a different key cannot update in place. Export recordings and other important app data before uninstalling a differently signed copy. For repeat installs and updates without uninstalling, configure a consistent signing key.

### Device verification checklist

The JVM suite verifies source selection fails closed and checks playback format planning. Run these checks on compatible Android hardware to verify OS mixing and device behavior:

- Play distinct tones in two capturable apps. Record one app and confirm its tone is present while the other is absent. Stop the selected tone and confirm the remaining audio is silent. Repeat with **All applications** and confirm both tones are present.
- Switch apps, then lock the phone. Confirm playback capture follows Android’s projection policy and that a revocation ends the take visibly.
- Terminate and restart the selected app while the other plays. Uninstall or reinstall the selected app with a different UID and verify the take ends instead of switching sources.
- Repeat with an app or fixture that opts out. Deny the system consent prompt, then repeat and revoke an active projection from Android’s system controls.
- Save and play back recordings in each format, run offline transcription, and exercise the editor and enhancement tools. Repeat a microphone take on Android 9 or earlier.

## Shortcuts & automation

Recording is reachable without opening the app:

- **Launcher shortcuts** — long-press the Flambo icon for **Start recording** and **Pause / Resume**.
- **Key Mapper / Tasker** — pick Flambo from an automation app's "launch app shortcut" list and choose one of five discrete actions: **Record**, **Pause**, **Stop**, **Toggle record/pause**, or **Toggle record/stop**. They run headlessly — no activity is foregrounded, even from the lock screen.
- **Broadcasts** — apps that send intents can target the exported `RecordingReceiver` with `com.flambo.recorder.ACTION_START`, `com.flambo.recorder.ACTION_STOP`, or `com.flambo.recorder.ACTION_TOGGLE`.

## Tech stack

Kotlin 2.2.21 · Compose (BOM 2025.10.01) · Material3 1.4.0 · Navigation Compose · Room 2.8.5 (KSP) · DataStore · Media3 ExoPlayer · whisper.cpp 1.9.5 · AGP 8.12.3 · JDK 21. minSdk 24, targetSdk 36.

---

## 📈 Commits

<p align="center">
  <a href="https://github.com/MoHamed-B-M/flambo/graphs/commit-activity">
    <img src="https://ghchart.rshah.org/MoHamed-B-M/flambo" alt="GitHub contribution chart" />
  </a>
</p>

<p align="center">
  <sub>Daily contributions · <a href="https://github.com/MoHamed-B-M/flambo/graphs/commit-activity">commit activity</a> · <a href="https://github.com/MoHamed-B-M/flambo/pulse">pulse</a></sub>
</p>

<div align="center">
  <img src="https://img.shields.io/github/commit-activity/m/MoHamed-B-M/flambo?style=for-the-badge&label=monthly%20commits&color=6750A4" alt="monthly commits" />
  <img src="https://img.shields.io/github/commit-activity/w/MoHamed-B-M/flambo?style=for-the-badge&label=weekly%20commits&color=D8572A" alt="weekly commits" />
</div>

## ⭐ Star History

<a href="https://www.star-history.com/?repos=mohamed-b-m%2Fflambo&type=date&legend=top-left">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/chart?repos=mohamed-b-m/flambo&type=date&theme=dark&legend=top-left" />
    <source media="(prefers-color-scheme: light)" srcset="https://api.star-history.com/chart?repos=mohamed-b-m/flambo&type=date&legend=top-left" />
    <img alt="Star History Chart" src="https://api.star-history.com/chart?repos=mohamed-b-m/flambo&type=date&legend=top-left" />
  </picture>
</a>
