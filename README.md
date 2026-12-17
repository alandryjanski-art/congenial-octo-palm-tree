# ASCEND Android 4.0.0

ASCEND is a Kotlin + Jetpack Compose personal assistant for Android. It is built as a small set of connected tools rather than a crowded dashboard.

## Core modules

- **CORE**: OpenRouter chat, contextual conversation history, specialist intent routing, local memory context and actionable provider error messages.
- **Memory**: user-managed local memories with relevance lookup, editing and deletion.
- **Daily**: local task creation, editing, completion and deletion, due dates, and a WorkManager reminder for unfinished tasks due today.
- **Projects**: project progress, milestones, dependency-aware completion and safe milestone dependency handling.
- **Learning**: starter lesson library, model-assisted feedback and adding topics to spaced repetition. The starter library is not a complete national curriculum.
- **Review**: local flashcards with interval scheduling, due-card review, and full-list management.
- **Focus and Progress**: 25/50/90-minute focus timer with pause/resume, local persistence across navigation and app restarts, saved session history, seven-day metrics, task/project/review overview and an optional AI weekly review based only on aggregate statistics.
- **Research**: Wikipedia search, result summaries, source links and saved research notes. Research should be cross-checked against primary or specialist sources.
- **Historical Council**: eight historical perspectives, explicitly framed as modern analysis rather than fabricated historical quotations.
- **Voice**: Android speech-recognition intent and Polish text-to-speech playback.
- **Backups**: version-4 JSON export/import for tasks, projects, milestone dependencies, notes, flashcards, CORE history, memories and focus sessions. Version-2 and version-3 backups remain importable. API keys and model credentials are excluded.
- **Settings**: selected OpenRouter model is stored locally; API key input is masked and the key is encrypted by Android Keystore.
- **Storage**: version-4 SQLite schema with indexes and automatic migrations from earlier versions.

## Build and verification

The project uses JDK 17, Android SDK 35, Kotlin and Jetpack Compose. GitHub Actions runs:

```bash
gradle :app:assembleDebug
gradle :app:testDebugUnitTest
gradle :app:lintDebug
```

The CI workflow stores the debug APK as a short-lived build artifact. A successful CI run verifies compilation, unit tests and lint; it does not prove that runtime behavior has been tested on a physical Android device. Physical-device testing and release signing remain separate release gates.

## OpenRouter setup

Enter the OpenRouter API key in the app's Settings screen. It is encrypted locally with AES-GCM using a key held by Android Keystore. Never commit the key or paste it into chat. The model identifier is configurable.

## Privacy and data

Tasks, projects, notes, chat history, memories and focus-session history are stored locally. CORE and Learning send the relevant prompt and selected conversation context to the configured OpenRouter model. The optional weekly review sends aggregate focus/task/project/review counts plus the standard CORE context, which may include relevant user-saved memories. It does not fetch task titles, note contents or chat history. Review the provider's data policies before entering sensitive information. API keys are never included in exported backups.
