# ASCEND 4.0 implementation status

## Added in 4.0

- Version-4 SQLite schema with a focus-session table and an index for chronological lookups.
- Focus timer with 25-, 50- and 90-minute presets, pause/resume, manual completion, reset, local timer-state persistence across navigation/app restarts and saved session history.
- Seven-day focus analytics: total focus time, today's time, session count, active days and average session length.
- A compact progress overview combining focus, completed tasks, project progress and flashcards due today.
- Optional CORE weekly review based on aggregate metrics. Standard CORE context may also include relevant user-saved memories; the review does not fetch task titles, note contents or chat history.
- Version-4 backup export/import for focus sessions, with continued support for version-2 and version-3 backups.
- Pure unit tests for calendar-window calculations, future/malformed session filtering, empty history and timer catch-up/pause behavior.
- CI artifact naming updated to ASCEND 4.0.

## Existing foundations retained

- OpenRouter CORE, contextual chat, specialist intent routing and encrypted local API-key storage.
- User-managed local memory, Daily tasks/reminders, projects/milestones, Learning starter content and spaced repetition.
- Research via Wikipedia, saved notes, Historical Council, Polish speech/TTS and versioned backups.
- Android CI compilation, unit tests and lint.

## Remaining release gates

- Run CI on the final 4.0 commit and resolve any failures.
- Add database/UI integration tests for schema migration and complete backup/restore round trips.
- Expand Learning into a verified curriculum with lesson mastery tracking and richer practice; current lessons remain starter material.
- Expand Research with additional independent sources, publication metadata and source-quality checks.
- Add task-to-project links, milestone editing and richer project date handling.
- Test accessibility, screen sizes, network failures, notification behavior and timer behavior on Android devices.
- Add app icon, privacy policy, release signing and distribution configuration.

A green CI run confirms the checks executed by the workflow, not real-device behavior or production readiness. Never commit API keys.
