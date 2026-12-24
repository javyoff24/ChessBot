# ChessBot

ChessBot is an Android chess-learning assistant built with Kotlin and Jetpack Compose.

## Implemented modules

- Jetpack Compose training UI with a local chessboard and UCI move input.
- User-provided Gemini API key stored with AndroidX Security Crypto encrypted preferences.
- Gemini text coach connected to the current FEN.
- Chess rules, legal move generation, FEN loading and move history backed by chesslib.
- Android MediaProjection one-frame screen capture; the Android system consent dialog is mandatory.
- Gemini Vision recognition converts a captured frame into FEN and validates it through the chess rules layer.
- Stockfish UCI adapter and local training move runner. The app expects an Android Stockfish executable at `filesDir/engine/stockfish`; the binary is not bundled in this repository.
- Unit tests for legal move count, move validation, FEN update and undo.
- Standard Gradle 8.11.1 Wrapper checked in.
- GitHub Actions runs unit tests, builds a debug APK and uploads it as an artifact.

## Build

- Android Gradle Plugin 8.9.2
- Gradle 8.11.1 (via checked-in wrapper)
- Kotlin 2.1.20
- JDK 17
- Android SDK 35

Run:

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

## Gemini API key

Enter your own Gemini API key in Settings. It is encrypted at rest on the device. Client-side keys cannot be completely hidden from the device owner; use a backend proxy for production distribution.

## Screen capture and recognition

Screen capture uses Android MediaProjection and requires explicit system consent each session. Captured frames are written to app cache and sent to Gemini Vision for FEN recognition. Recognition may be uncertain on cropped, rotated, low-resolution or obstructed boards; verify the returned position before analysis.

## Stockfish

The UCI adapter expects an Android-compatible Stockfish executable at `filesDir/engine/stockfish`. It is not bundled in this source commit. Stockfish is GPL-3.0; include corresponding source/license and network files when distributing a build that bundles it. The local training runner re-validates the engine move against the legal move generator before applying it.

## Fair-use boundary

Automated moves are restricted to ChessBot's own local training board or environments where automation is explicitly permitted. ChessBot must not automate live rated games or bypass another platform's rules.

## Remaining verification

- Add an in-app Stockfish installer and ship an ABI-tested Android engine binary.
- Add device-level MediaProjection tests and more screenshot recognition fixtures.
- Verify CI test/build result and test the APK on a physical Android device.
- Choose and add a project license; preserve all third-party licenses.
