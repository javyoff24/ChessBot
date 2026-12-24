# ChessBot

ChessBot is an Android chess-learning assistant built with Kotlin and Jetpack Compose.

## Implemented modules

- Jetpack Compose training UI with a local chessboard and UCI move input.
- User-provided Gemini API key stored with AndroidX Security Crypto encrypted preferences.
- Gemini 3.5 Flash-Lite text coach connected to the current FEN.
- Gemini 3.5 Flash-Lite Vision recognition converts a captured frame to FEN; chesslib validates the result.
- Chess rules, legal move generation, FEN loading and move history backed by chesslib.
- Android MediaProjection one-frame screen capture; the Android system consent dialog is mandatory.
- Stockfish 19 Android ARM64 universal engine installer. It downloads the official release on request, verifies its SHA-256 digest, and installs it in app-private storage.
- Unit tests for legal move count, move validation, FEN update and undo.
- Standard Gradle 8.11.1 Wrapper checked in.
- GitHub Actions runs unit tests, builds a debug APK and uploads it as an artifact.

## Build

- Android Gradle Plugin 8.9.2
- Gradle 8.11.1
- Kotlin 2.1.20
- JDK 17
- Android SDK 35

Run:

```bash
./gradlew --no-daemon :app:testDebugUnitTest
./gradlew --no-daemon :app:assembleDebug
```

## Gemini API key

Enter your own Gemini API key in Settings. It is encrypted at rest on the device. The app uses the `gemini-3.5-flash-lite` model for text coaching and image recognition. Client-side keys cannot be completely hidden from the device owner; use a backend proxy for production distribution.

## Stockfish

The app can download the official Stockfish 19 Android ARM64 universal archive from the Stockfish GitHub release. The installer verifies the archive SHA-256 before extracting the engine. The first download is approximately 80 MB and requires an internet connection. The app stores the executable privately on-device. Stockfish is GPL-3.0; see the official project and preserve its license/source obligations when redistributing the engine.

## Screen capture and recognition

Screen capture uses Android MediaProjection and requires explicit system consent each session. Captured frames are sent to Gemini Vision for FEN recognition. Recognition may be uncertain on cropped, rotated, low-resolution or obstructed boards; verify the returned position before analysis.

## Fair-use boundary

Automated moves are restricted to ChessBot's own local training board or environments where automation is explicitly permitted. ChessBot must not automate live rated games or bypass another platform's rules.

## Verification

GitHub Actions builds and tests the Android debug variant. Physical-device verification is still required for screen capture, Gemini API access and Stockfish execution.
