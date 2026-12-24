# ChessBot

ChessBot is an Android chess-learning assistant built with Kotlin and Jetpack Compose.

## Current implementation

- Android Compose starter UI and dark theme.
- User-provided Gemini API key stored with AndroidX Security Crypto encrypted preferences.
- Gemini text coaching repository for FEN-based position explanations.
- Chess rules, legal move generation, FEN loading and move history backed by chesslib.
- Gemini Vision board recognition: converts a user-approved screenshot into FEN and validates it with the chess rules layer.
- MediaProjection one-frame screen capture service. Android's system consent dialog is required; capture is not silent.
- Stockfish UCI process adapter and local training move runner. The engine executable must be installed at the app-private path `filesDir/engine/stockfish`; this repository does not bundle a Stockfish binary or NNUE file.
- Unit tests for initial legal move count, move validation, FEN update and undo.
- GitHub Actions workflow runs unit tests, assembles a debug APK and uploads it as an artifact.

## Build

- Android Gradle Plugin 8.9.2
- Gradle 8.11.1
- Kotlin 2.1.20
- JDK 17
- Android SDK 35

The workflow generates the Gradle wrapper during CI before running tests and the APK build. To create and commit the standard wrapper files locally, run `gradle wrapper --gradle-version 8.11.1` from a machine with Gradle installed. The checked-in `gradle/wrapper/gradle-wrapper.properties` pins the distribution.

## Gemini API key

Enter your own Gemini API key in Settings. It is encrypted at rest on the device. Client-side keys cannot be completely hidden from the device owner; use a backend proxy for production distribution.

## Screen capture and recognition

Screen capture uses Android MediaProjection and requires explicit system consent each session. Captured frames are written to app cache and can be sent to Gemini Vision for FEN recognition. Recognition may be uncertain on cropped, rotated, low-resolution or obstructed boards; always verify the returned position before analysis.

## Stockfish

The UCI adapter expects an Android-compatible Stockfish executable at `filesDir/engine/stockfish`. It is not bundled in this source commit. Stockfish is GPL-3.0; include the corresponding source/license and network files when distributing a build that bundles it. The local training runner re-validates the engine's move against the legal move generator before applying it.

## Fair-use boundary

ChessBot's automated move runner is restricted to its own local training board or environments where automation is explicitly permitted. It must not automate live rated games or bypass another platform's rules.

## Known remaining work

- Connect the new capture flow and training engine actions to the Compose UI.
- Add an engine installer / packaged Stockfish Android binary and verify its ABI compatibility.
- Add visual board orientation / crop calibration and user confirmation before accepting recognized FEN.
- Add device-level MediaProjection tests and end-to-end UI tests.
- Verify all dependency resolution and CI build results before calling the APK release-ready.

## License

Project license is not selected yet. Third-party library and engine licenses must be preserved.
