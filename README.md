# ASCEND AI 31.0

Android personal AI workspace built around one main chat, local profile and memory, OpenRouter function calling, project/task management, web research and imported-document intelligence.

## Capabilities
- One persistent main chat; previous conversations are consolidated without deleting messages.
- OpenRouter-compatible streaming tool calls, with a bounded four-round execution loop.
- Specialist routing for learning, planning, research, projects, files, analysis and general chat.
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
- Added a versioned AES-GCM backup envelope using a dedicated Android Keystore key.
- Payload validation, size bounds and authenticated decryption reject malformed or modified archives.
- The backup primitive deliberately does not include API keys or secrets.
- Full user-facing export/import and atomic restoration across every database still require integration.

## 29.0 Learning Scheduler
- Added a deterministic spaced-repetition interval calculator with bounded ease factor and review interval.
- Failed recall schedules a short retry; successful recall progressively increases intervals.
- Exposed as an assistant tool for calculating the next review.

## 30.0 Local Diagnostics
- Added an on-device diagnostics report for Android API level, notification state, local automation count and storage.
- No telemetry, secret inspection or network upload is performed.

## 31.0 Safety and Reliability Layer
- New features are permission-gated where they write persistent data.
- Automation actions are intentionally limited to reminders.
- Backup encryption uses authenticated AES-GCM and schema/version validation.
- Learning scheduling and diagnostics are deterministic and locally computed.

## Known integration gaps
- Backup encryption is implemented as a reusable primitive; a complete SAF export/import screen, full database snapshot, migration preview and atomic restore are not yet integrated.
- Reminder scheduling is implemented through WorkManager; device-level behavior still needs validation with notifications disabled, battery restrictions and reboot scenarios.
- LearningScheduler is available to the assistant but existing flashcard records do not yet persist its interval/ease/repetition fields.
- UI surfaces for automation management, backup management and diagnostics are still minimal; assistant tools expose the current capabilities.
- GitHub Actions and real-device validation are required before treating this release as production-ready.
