# ASCEND AI 40.0.0 (Android 3.1.0)

Android personal AI assistant built around a single chat. All AI capabilities are available through natural language and tool calling in the conversation; a compact chat menu provides only device-level utilities such as settings, file picking and portable backup.

## Capabilities
- One persistent main chat; previous conversations are consolidated without deleting messages.
- Chat-first interface: no dashboard tab or separate navigation area. Profile, memory, projects, tasks and utility actions are reachable from one compact chat menu.
- Attach documents directly from the chat composer; the assistant can search, inspect and read imported content.
- Goals, tasks, projects, reminders, flashcards, spaced repetition, research sources and memory can be managed by asking the assistant in natural language.
- OpenRouter-compatible streaming tool calls, with a bounded four-round execution loop.
- Specialist routing for learning, planning, research, projects, files, analysis and general chat.
- Optional historically grounded mentor simulations: Józef Piłsudski, Marcus Aurelius, Benjamin Franklin, Maria Skłodowska-Curie, Socrates, Leonardo da Vinci, Sun Tzu, Nicolaus Copernicus and Abraham Lincoln.
- A practical life-execution coaching layer with daily briefings, up to three priorities, evening reflection and honest weekly reviews.
- Interactive profile interview started directly from the chat menu; ASCEND asks one question at a time and stores only low-risk answers in the locally editable profile.
- Birthday entry in the profile and through the interview. The full date of birth stays in app-private storage; only the calculated current age is included in AI request context. The age updates automatically as calendar time passes.
- Six additional historically grounded mentors: Kazimierz Wielki, Ignacy Jan Paderewski, Ada Lovelace, Nikola Tesla, Confucius and Frederick Douglass. All mentor modes remain clearly marked educational simulations.
- Calculator, local date/time, public web search, local memory search/save, project and task management, editable memory, document search/read/create.
- Local project/task database with statuses, priorities, optional due dates and project associations.
- Import and text extraction for PDF, DOCX, TXT, Markdown, CSV, JSON, XML and HTML.
- Editable personal profile and user-managed memory.
- Tool permissions can be changed in app settings.
- Retry/regenerate, message editing, Polish speech input/output, share and copy.
- Adjustable context depth and character budget, response token limit and generation temperature.
- Generation controls are stored locally and applied to OpenRouter requests; defaults remain conservative.

## Privacy and permissions
Profile, chat, memory, projects, tasks and imported documents stay in app-private storage. Chat context and any tool results used to answer are sent to the configured OpenRouter model. Web search sends the search query to DuckDuckGo. Imported document content is sent to OpenRouter only when the model uses document tools.

Local planner and memory tools can create/update records when requested. No model tool for deleting projects, tasks, documents or memories is exposed. Publishing, purchases and irreversible external actions are not available. Web search, file access, memory writes and planner writes can be disabled in settings.

Never store passwords, API keys, home address or secrets in profile or imported documents. API key remains encrypted locally with Android Keystore and is never committed to source control.

## Build
JDK 17, Android SDK 35, Kotlin, Jetpack Compose and Gradle 8.9. GitHub Actions runs debug compilation, unit tests and Android lint. CI is not a substitute for testing on a physical Android device.

## OpenRouter
Enter an OpenRouter API key and a model that supports OpenAI-compatible function/tool calling. Tool support depends on the selected model/provider.


## ASCEND Intelligence Platform 24.0
- Local goals and milestones with structured five-step goal breakdown.
- Flashcard decks with active-recall streak tracking.
- Persistent long-project checkpoints.
- Research source library with HTTPS validation and notes.
- Intelligence dashboard aggregating goals, tasks, projects, memories, documents, study cards and checkpoints.
- Memory assessment, quality heuristics, agent delegation planning and token budget guard helpers.
- New structured records stored in a separate app-private SQLite database.
- New write tools are permission-gated and remain available through the existing single main chat.
- Agent delegation creates explicit role plans; it does not claim hidden parallel execution.

## Research 2.0
- Bounded public HTTPS page fetch with title, source URL and extracted text.
- Redirect, content-type, timeout, response-size and private-network checks.
- Web page content is treated as untrusted input; no scripts are executed.
- Research source saving remains an explicit local action.

## Planner 2.0
- Goal status and description updates with validated lifecycle states.
- Milestone completion tracking.
- Project task-progress summaries and explicit completion accounting.
- Goal → milestone → project/task workflow guidance in the assistant context.


## 25.0 File Intelligence
- Local file import through Android document selection; no broad storage permission.
- Bounded document chunking, chunk search and document inspection tools.
- Search results include document name and chunk number for traceable references.
- Imported file content remains local until the assistant explicitly uses document tools.

## 26.0 Agent Orchestration
- Sequential specialist pipeline: planner, subject specialist and reviewer.
- Each stage can use separately configured PLANNING, RESEARCH and ANALYSIS models, falling back to the main model.
- Triggered for complex, multi-step prompts; each stage has bounded input/output.
- Specialist stages are read-only analysts. The main assistant remains responsible for permitted tool calls and final response.


## 27.0 Local Automations
- SQLite-backed reminder rules with one-time or daily scheduling through Android WorkManager.
- Reminders only display local notifications; they cannot send messages, publish content, spend money or perform external actions.
- Rules can be listed and paused/resumed through permission-gated assistant tools.
- Android notification settings remain under user control.

## 28.0 Backup Security Primitives
- Added a versioned password-portable AES-GCM backup envelope with PBKDF2-HMAC-SHA256 key derivation.
- Payload validation, size bounds and authenticated decryption reject malformed or modified archives.
- The backup primitive deliberately does not include API keys or secrets.
- User-facing SAF export/import is integrated in the Command Center. The archive is password-portable and excludes API keys.

## 29.0 Learning Scheduler
- Added a deterministic spaced-repetition interval calculator with bounded ease factor and review interval.
- Failed recall schedules a short retry; successful recall progressively increases intervals.
- Later integrated the schedule fields into persisted flashcards and the due-review list.

## 30.0 Local Diagnostics
- Added an on-device diagnostics report for Android API level, notification state, local automation count and storage.
- No telemetry, secret inspection or network upload is performed.

## 31.0 Safety and Reliability Layer
- New features are permission-gated where they write persistent data.
- Automation actions are intentionally limited to reminders.
- Backup encryption uses authenticated AES-GCM and schema/version validation.
- Learning scheduling and diagnostics are deterministic and locally computed.

## 32.0 Backup & Data Center
- Added a user-facing Android SAF export/import flow with a portable password-protected backup.
- Archives include the app's chat, workspace, memory, intelligence and reminder databases plus selected profile/settings/permission preferences.
- API keys and encrypted secret-store files are deliberately excluded.
- Backup encryption uses PBKDF2-HMAC-SHA256 key derivation and authenticated AES-256-GCM; the archive has a versioned manifest and per-file SHA-256 checks.
- Restore validates the full archive before replacing data and rolls back already-replaced files if a later replacement fails.

## 33.0 Command Center
- Added one compact dashboard for tasks, projects, reminders, learning reviews, backup/restore and local diagnostics.
- The dashboard is not a navigation destination in the chat-first interface; the assistant provides summaries directly in conversation.

## 34.0 Learning Intelligence
- Flashcards now persist next-review timestamps, ease factor and repetition count.
- Existing flashcard databases are migrated automatically without deleting cards.
- Review outcomes schedule the next repetition and overdue cards appear in the Command Center.
- The assistant can list due cards and save a 0–5 review result.

## 35.0 Unified Intelligence
- Added a unified assistant tool that summarizes goals, tasks, projects, due reviews and active reminders.
- Agent orchestration remains bounded and sequential; specialists are analytical and do not bypass tool permissions.
- Model selection continues to use configured specialist models with the main model as fallback.

## 36.0 Reliability & Release Readiness
- Added deterministic spaced-repetition tests.
- Backup import restricts archive paths, verifies authenticated encryption and manifest hashes, enforces size bounds and stages files before replacement.
- Notification permission can be requested from the Command Center on Android 13+.
- No telemetry or API key data is included in backup archives.

## 37.0 Chat-first interface
- Removed the row of separate profile, workspace, memory and dashboard navigation buttons.
- Replaced them with one compact chat menu; all primary interaction remains in the single conversation.
- Added direct document attachment from the chat composer.
- The assistant system instructions explicitly route goals, projects, tasks, memory, study, research and reminders through chat tools when requested.
- Settings, profile, memory, file selection and portable backup remain available as lightweight dialogs or Android system pickers, not separate app sections.

## 38.0 Runtime hardening
- OpenRouter tool-call execution bounds the number of calls per round and validates identifiers, function names and JSON argument size.
- Tool execution is limited to four rounds and eight calls per round; malformed or duplicate provider call IDs are rejected before results are sent back.
- API keys are encrypted locally with Android Keystore and malformed stored values are handled without crashing the settings flow.

## 38.1 Stability and regression coverage
- Memory writes made by the AI require an explicit memory request in the user's message. API keys, credentials, contact details, payment-card-like numbers and health-related private information are rejected by the memory store.
- Imported PDF and DOCX text extraction has bounded output, page, entry and expanded-archive limits. HTML imports strip active and non-content elements before indexing.
- Research fetches validate HTTPS destinations and redirect targets, reject non-standard ports and private/local address resolutions, and keep response sizes bounded.
- Local project/task updates reject blank names and empty updates. Search responses are read under a fixed size limit.
- Added regression tests for memory intent/sensitive-data detection, tool-call batch validation and document chunking.
- CI compiles debug and release APK variants, runs JVM unit tests, runs Android lint and uploads generated APKs.

## Validation status
The automated checks above are run by GitHub Actions on each pushed commit. They do not prove installation, backup/restore, notification behavior, battery-policy behavior, or model-provider compatibility on a physical phone. Those device checks remain a separate final release step.


Backup files can be restored by ASCEND 36.0 or a newer compatible version. Restoring replaces app data, so export a fresh backup before importing an older snapshot. The OpenRouter API key is intentionally not transferred and must be entered again on a new installation.


## 39.0 Historical Mentors & Life Execution
- Added a locally selectable historical mentor to AI settings. The selection applies to normal chat and standalone model requests.
- Added nine mentor choices including a neutral ASCEND mode. Persona prompts are grounded in historical context, distinguish known facts from interpretation, and include figure-specific limitations and controversies.
- Role-play is explicitly educational simulation; the model may speak naturally in-character but must not claim to be the real historical person or invent private memories and quotations.
- Added a practical self-development instruction layer: no more than three daily priorities, small first steps, measurable progress, humane review of setbacks, and protection of sleep/rest.
- Existing goals, tasks, flashcards and reminders remain the execution tools; no new autonomous writes or external actions are enabled.
- Fixed stale memory-category assertions in the unit-test suite so tests match the current memory-category enum.


## 40.0 Personal Intelligence & Daily Execution
- Added a user-editable starter profile based only on previously supplied learning goals, interests, ambitions and preferred working style. Users can replace or clear it.
- Added a step-by-step profile interview. It starts only when the user chooses "Poznajmy się", asks one question at a time and writes only the user's exact, low-risk answer to approved profile categories.
- Added a local date-of-birth field and an interview tool. The date is validated and stored in app-private preferences; only age is sent as profile context. If the user types the date in chat, that message is sent once to the configured provider, then matching birthday messages are redacted from later model-history context. Using the profile date picker avoids sending the date to the model.
- Added a profile-write permission switch. Birthday and profile-fact writes can be disabled independently from other tools.
- Added a factual daily briefing tool that reads open tasks, due dates, goals, milestones, due flashcards and active reminders. It selects no more than three priorities and never creates fictional work.
- Extended coaching guidance for daily planning, evening reflection and weekly review. The weekly review explicitly avoids inventing completion dates because the current task store does not retain completion history.
- The six new historical mentor simulations emphasize critical thinking, historical context and peaceful, age-appropriate problem solving. They do not claim to be real people or push the user toward a political or religious viewpoint.
- Added deterministic tests for Polish birthday-date parsing, profile privacy rules, daily-priority limits, empty workspaces and expanded mentor coverage.
