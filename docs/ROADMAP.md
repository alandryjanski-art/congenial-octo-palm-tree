# ASCEND 3.0 implementation status

## Implemented in source

- Kotlin + Jetpack Compose Android application shell.
- SQLite schema version 3 with automatic version-2 migration and indexes for task due/completion, milestone project/dependency, note chronology and review due-date lookups.
- CORE OpenRouter client with contextual chat history, specialist intent routing and actionable provider error messages.
- User-managed local CORE memory with keyword relevance lookup and delete controls.
- Daily task creation, editing, completion and deletion, with a WorkManager daily notification for unfinished tasks due today (requires notification permission).
- Project progress, milestones, dependency-aware completion and milestone deletion handling.
- Learning starter lessons, model-assisted answer feedback and flashcard creation.
- Spaced-repetition scheduling with quality-based interval updates, due-card review and full flashcard list management/deletion.
- Research search using the public Wikipedia API, saved result summaries and source URLs.
- Historical Council perspective selector with explicit historical reconstruction safeguards.
- Android speech-recognition intent and Polish text-to-speech playback.
- Versioned JSON backup and restore for tasks, projects, milestone dependencies, notes, review cards, CORE history and user memories. Restore validates versions and wraps both app-data and memory writes in transactions. Version-2 backups remain supported; API keys are excluded.
- Locally persisted model selection and masked API-key entry.
- Pure unit tests for stable milestone dependency mapping during backup export and restore, including malformed-link rejection.
- Unit tests for intent routing and spaced-repetition rules.
- GitHub Actions workflow for debug APK compilation and unit tests.

## Remaining release gates

- Run the final CI build, unit tests and Android lint checks on the final commit.
- Physical-device testing is intentionally deferred at the user's request. CI cannot prove runtime behavior on a real device.
- Add database/UI integration tests, including migration and backup/restore round trips.
- Expand Learning into a verified curriculum with progress tracking and richer practice; the included lessons are starter content, not a complete national curriculum.
- Expand Research beyond Wikipedia and add source-quality checks.
- Improve project date handling, milestone editing and task-to-project links.
- Review accessibility, screen-size behavior, error states and offline behavior.
- Add app icon, privacy policy, release signing and distribution configuration.

The 3.0 source scope is being finalized, but this is not a production-release claim. Never commit API keys.
