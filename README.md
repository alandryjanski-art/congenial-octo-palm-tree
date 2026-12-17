# ASCEND Android 3.0.0

ASCEND is a Kotlin + Jetpack Compose personal assistant for Android. It is designed as a small set of connected tools rather than a crowded dashboard.

## Implemented modules

- **CORE**: OpenRouter chat, conversation context, intent-based routing for general help, planning, learning, research and projects.
- **Memory**: user-managed local memories with search relevance, listing, editing-by-replacement and deletion controls.
- **Daily**: local tasks with create, edit, completion and deletion, due dates, and a WorkManager reminder for unfinished tasks due today (notification permission required).
- **Projects**: project progress, milestones and dependency-aware completion.
- **Learning**: starter lesson library for school subjects, AI feedback on written answers and adding topics to spaced repetition.
- **Review**: local flashcards with interval scheduling, due-card review, and full-list management/deletion.
- **Research**: Wikipedia search results with summaries and source links, plus saved research notes.
- **Historical Council**: eight historical perspectives, explicitly framed as modern analysis rather than fabricated historical quotations.
- **Voice**: Android speech recognition intent and Polish text-to-speech playback.
- **Backups**: versioned JSON export/import for tasks, projects, milestone dependencies, notes, flashcards, CORE history and user memories. Restore validates the backup version and writes app data and memories transactionally. API keys and model credentials are excluded; version-2 backups remain importable.
- **Settings**: selected OpenRouter model is persisted locally; API key input is masked and the key remains encrypted by Android Keystore.
- **Storage**: version-3 SQLite indexes improve common task, milestone, note and review-card lookups, with automatic migration from version 2.

## Build and verification

The project uses JDK 17, Android SDK 35, Kotlin and Jetpack Compose. GitHub Actions runs:

```bash
gradle :app:assembleDebug
gradle :app:testDebugUnitTest
```

This repository is under active development. Do not treat a feature as production-ready until the latest CI build and tests pass and the app has been exercised on a physical Android device. The starter lesson library is not a complete national curriculum. Research currently uses Wikipedia's public API and should be cross-checked against primary or specialist sources.

## OpenRouter setup

Enter the OpenRouter API key in the app's Settings screen. It is encrypted locally with AES-GCM using a key held by Android Keystore. Never commit the key or paste it into chat. The model identifier is configurable.

## Privacy and data

Tasks, projects, notes, chat history and memories are stored locally. When CORE or Learning uses AI, the relevant prompt and selected conversation context are sent to the configured OpenRouter model. Review the provider's data policies before entering sensitive information. The API key is not included in exported backups.
