# ASCEND 3.0 implementation status

## Implemented in source

- Kotlin + Jetpack Compose Android application shell.
- SQLite storage and version-2 migration for tasks, projects, notes, chat, project milestones and review cards.
- CORE OpenRouter client with contextual chat history, specialist intent routing and actionable provider error messages.
- User-managed local CORE memory with keyword relevance lookup and delete controls.
- Daily task creation, completion and deletion, with a WorkManager daily notification for unfinished tasks due today (requires notification permission).
- Project progress, milestones, dependency-aware completion and milestone deletion handling.
- Learning starter lessons, model-assisted answer feedback and flashcard creation.
- Spaced-repetition scheduling with quality-based interval updates.
- Research search using the public Wikipedia API, saved result summaries and source URLs.
- Historical Council perspective selector with explicit historical reconstruction safeguards.
- Android speech-recognition intent and Polish text-to-speech playback.
- Versioned JSON backup and restore for tasks, projects, milestone dependencies, notes, review cards, CORE history and user memories. Version-2 backups remain supported; API keys are excluded.
- Pure unit tests for stable milestone dependency mapping during backup export and restore, including malformed-link rejection.
- Unit tests for intent routing and spaced-repetition rules.
- GitHub Actions workflow for debug APK compilation and unit tests.

## Remaining release gates

- Latest CI build and unit tests must pass.
- Exercise all screens and flows on a physical Android device.
- Add database and UI integration tests, including migration and backup/restore round trips.
- Expand Learning into a full, verified curriculum with progress tracking and richer practice.
- Expand Research beyond Wikipedia and add citation/source quality checks.
- Improve project date handling, milestone editing and task-to-project links.
- Review accessibility, screen-size behavior, error states and offline behavior.
- Add app icon, privacy policy, release signing and distribution configuration.

A source implementation is not proof of a production release. Do not mark the app production-ready until CI, device testing, privacy review and release checks are complete. Never commit API keys.
