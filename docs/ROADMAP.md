# ASCEND 3.0 implementation roadmap

## Implemented in the initial codebase
- Android app shell using Kotlin and Jetpack Compose.
- Local SQLite persistence for tasks, projects, notes, and CORE conversation history.
- Task completion and deletion; project progress tracking.
- OpenRouter chat request with configurable model ID.
- API key encryption using AES-GCM with an Android Keystore key.
- Android speech-recognition intent and Polish text-to-speech lifecycle setup.
- Learning lesson starter set and historical-perspective interface.
- GitHub Actions workflow for Android compilation and unit tests.

## Remaining before a production release
- Run CI and fix any compile or runtime failures.
- Add database migrations and automated repository/UI tests.
- Add project milestones and dependency-aware task completion.
- Add spaced repetition, answer checking, and a complete curriculum.
- Add source discovery/search integration and citation validation for Research.
- Add structured agent routing, memory controls, export, backup, and accessibility review.
- Test on multiple Android versions and screen sizes.
- Add privacy policy, data export/deletion review, app icon, and release signing setup.

Do not label features as production-ready until their tests pass. API keys and private data must never be committed.
