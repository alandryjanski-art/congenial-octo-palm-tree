# ASCEND Android

ASCEND is a Kotlin + Jetpack Compose personal assistant for Android. The project is being developed in small, testable modules.

## Current implementation

- Android app shell with CORE, Daily, Projects, Learning and More sections.
- Local SQLite storage for tasks, projects, notes and chat history.
- OpenRouter chat client with a locally encrypted API key store (Android Keystore).
- Intent-based CORE agent routing for general help, planning, learning, research and projects.
- Separate local memory database with explicit add, search and delete operations.
- Research adapter for searching introductory Wikipedia extracts.
- Spaced-repetition scheduling logic.
- JSON export for tasks, projects and notes.
- GitHub Actions workflow for Android compilation and unit tests.

## Important status

This is active development, not a production release. Some foundations are implemented but are not yet fully exposed in the app UI. In particular, memory management, research search results, spaced repetition, complete course content, milestones/dependencies, and backup import still need UI integration and end-to-end testing. A successful CI run and device testing are required before calling a build release-ready.

## Build

Open the project in Android Studio with JDK 17 and Android SDK 35, then run:

```bash
gradle :app:assembleDebug
gradle :app:testDebugUnitTest
```

## OpenRouter setup

Add your OpenRouter API key in the app's settings. The key must remain local and must never be committed to this repository or pasted into chat. You can change the model identifier in settings.

## Privacy

Tasks, projects, notes, chat history and memory are stored locally on the device. Chat prompts are sent to the configured OpenRouter model when AI is used. Review the provider's data policies before entering personal information.
