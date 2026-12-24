# ChessBot

ChessBot is an Android chess-learning assistant under active development, built with Kotlin and Jetpack Compose.

## Current status

This repository contains an initial Android app scaffold and a preview board. It is **not yet a functional chess assistant**.

### Implemented
- Android application module and Compose dark-theme starter UI.
- User-entered Gemini API key setting.
- Local encrypted preference storage for the API key.
- A Gemini position-explanation repository (not yet connected to the UI).

### Not implemented yet
- MediaProjection screen capture and foreground capture service.
- Chessboard and piece recognition / FEN extraction.
- Legal chess rules, interactive training board and move validation.
- Stockfish integration.
- Training lesson and puzzle systems.
- Automated tests and release APK validation.

## Build

The repository is configured for Android Gradle Plugin 8.9.2, Gradle 8.11.1, Kotlin 2.1.20 and JDK 17. Open in a recent Android Studio version and sync Gradle. A GitHub Actions debug-build workflow is included to validate compilation on pushes and pull requests.

## Gemini API key

Users can enter their own Gemini API key in Settings. It is stored locally using AndroidX Security Crypto encrypted preferences. Never commit API keys to Git. Encryption at rest does not make a client-side key impossible to extract from a device controlled by its owner; a backend proxy is preferable for a public production app.

## Permissions and fair use

Screen capture will be opt-in through Android's MediaProjection system consent UI. ChessBot is intended for learning and permitted training environments. It must not automate moves or provide prohibited assistance in live rated games.

## License

Not selected yet.
