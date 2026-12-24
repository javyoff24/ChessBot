# ChessBot

Android-first chess training assistant built with Kotlin and Jetpack Compose.

## Project status

Early foundation. The first milestone is a local training board, secure user-managed Gemini API configuration, and permission-based screen capture. ChessBot is designed for learning and analysis in permitted training environments; it does not automate moves in live rated games.

## Planned stack

- Kotlin, Jetpack Compose, Material 3
- Android MediaProjection for user-approved screen capture
- OpenCV / on-device recognition for board and piece detection
- Stockfish for local chess analysis
- Gemini API for coaching explanations
- Android Keystore-backed encrypted local API-key storage

## Build

Open this repository in Android Studio (current stable) and let Gradle sync. Minimum Android version and build instructions will be finalized with the initial app scaffold.

## API key safety

Users may enter their own Gemini API key in Settings. The key is stored locally using Android Keystore-backed encryption and is never committed to this repository. A client-side key cannot be made completely secret from the device owner or reverse engineering; use a trusted backend proxy for production distribution.

## Permissions

Screen capture is opt-in and uses Android's system MediaProjection consent dialog. Capture stops when the user stops the session. No accessibility-based tapping or remote device control is included.

## License

TBD.
