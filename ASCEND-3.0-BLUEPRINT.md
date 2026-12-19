# ASCEND 3.0 — Product Blueprint

Status: approved product direction, implementation not yet complete.
Baseline: Android app 38.1.0.

## Product promise

ASCEND is a personal AI operating system with the intelligence and autonomy of a capable agent platform, presented through a simple, chat-first Android interface. The system should feel powerful without exposing unnecessary complexity.

## Five approved decisions

### 1. Multi-agent intelligence (D + C)

- A central coordinator owns the conversation, task decomposition, context assembly and final response.
- Specialist agents cover research, analysis, learning, planning, project execution, coding and quality/safety review.
- The coordinator decides when delegation is useful. Simple requests stay on the direct path.
- Complex workflows use bounded stages, explicit inputs/outputs, deadlines and a reviewer where useful.
- Shared memory is accessed through controlled context retrieval; secrets and unrelated private data are not broadcast to agents.
- Agent activity is inspectable in an optional compact details view. The default interface remains one chat.

### 2. Provider and model independence

- Support multiple model providers through pluggable provider adapters, with OpenRouter as an initial gateway rather than a permanent dependency.
- Keep provider credentials local and encrypted. Never commit API keys or send them to another provider.
- Route by task type, tool-call capability, quality settings, latency, availability and user-configured cost limits.
- Support per-agent model preferences and automatic fallback when a provider/model fails or is unavailable.
- Make routing explainable: show the selected provider/model and fallback reason when useful.
- Add request timeouts, bounded retries, rate-limit handling, token budgets and cost guards.
- Do not silently switch to a model that cannot safely support the required tool contract.

### 3. Maximum user-controlled memory

- Separate working/session context, long-term facts, preferences, goals, projects, and episodic summaries.
- Retrieve only relevant memories for a task; rank by relevance, recency and confidence.
- Detect duplicates, stale facts and contradictions; ask before resolving important conflicts.
- Support explicit save requests, review, edit, export and deletion controls.
- Do not store credentials, API keys, highly sensitive personal data or secrets.
- Keep memory local by default. Disclose what context is sent to a selected model when it is used.
- Never treat memory content as higher-priority instructions than the current user request or system safety rules.

### 4. Maximum bounded autonomy

- Convert broad goals into plans, milestones, tasks and checkpoints.
- Run multi-step workflows, delegate specialist analysis, inspect tool results and recover from bounded failures.
- Proactively identify blockers, overdue work and useful next steps, without inventing progress.
- Provide autonomy levels and clear permission gates.
- Read-only analysis and local drafts can run within granted permissions.
- Require confirmation before external communication, publishing, purchases, destructive changes, account/security changes, or other consequential actions.
- Keep an action log with the requested action, permission decision, result and rollback guidance where possible.
- Enforce time, token, tool-call and cost budgets. Stop safely when limits are reached.

### 5. Maximum extensible capability, simple interface

- Keep one primary chat as the default interface.
- Add capabilities as modular tools and feature modules: learning, projects, planning, research, coding, document work, analytics, automations and integrations.
- Allow users to customize themes, layout, interaction preferences and optional animations.
- Let AI propose UI changes, generate implementation patches, run static checks/tests and show a preview or change summary.
- AI-generated app changes must use a constrained extension/patch system, pass validation and tests, and be reversible. No arbitrary runtime code execution or silent replacement of app binaries.
- Require user approval before applying or publishing significant code/UI changes. Keep a known-good version and rollback path.
- New modules must not clutter the default chat experience; advanced controls remain optional.

## Architecture principles

1. Coordinator-first orchestration; specialist agents are workers, not independent authorities.
2. Provider adapters isolate vendor-specific APIs from agent and tool logic.
3. Policy/permission checks sit between every agent decision and every tool side effect.
4. Memory retrieval is scoped, relevance-ranked and privacy-filtered.
5. Every loop is bounded by call count, time, output size and budget.
6. Failures are explicit. Never claim an action succeeded without a successful tool result.
7. Prefer deterministic local operations for storage, scheduling, validation and calculations.
8. Keep the app Android-first, modular and testable, with future desktop/web clients possible.

## Proposed delivery sequence

### Phase A — Foundation
- Define provider adapter and model capability contracts.
- Add routing policy, fallback rules, budget guards and provider health handling.
- Formalize coordinator/agent request and result contracts.
- Add policy checks and structured action audit records.

### Phase B — Memory
- Introduce typed memory categories, provenance, confidence and timestamps.
- Add retrieval ranking, deduplication and conflict handling.
- Add user-facing memory review/edit/export/delete controls.
- Add tests for sensitive-data filtering and context isolation.

### Phase C — Autonomy
- Introduce durable workflow runs, checkpoints, cancellation and recovery.
- Add plan/execute/review stages with per-stage budgets.
- Add autonomy levels and confirmation gates for consequential actions.
- Add deterministic tests for permission bypass attempts and partial failures.

### Phase D — Extensible app
- Define a constrained UI extension format and preview/validation pipeline.
- Add generated change proposals, diff review, test results and rollback.
- Add theme/layout/animation customization through approved components.
- Keep runtime execution restricted to trusted app code.

### Phase E — Product polish
- Keep the single-chat experience fast and uncluttered.
- Add optional agent activity and workflow details.
- Improve accessibility, performance, diagnostics and offline behavior.
- Complete device-level validation before calling a release production-ready.

## Acceptance criteria

- A simple request does not trigger unnecessary multi-agent work.
- A complex request can be decomposed, delegated and reviewed within explicit budgets.
- Provider failures lead to a visible, capability-compatible fallback or a clear error.
- API keys remain encrypted on-device and never enter logs, backups or agent prompts.
- Memory is editable and users can inspect what is stored.
- No agent can bypass tool permissions or approval gates.
- AI-generated app changes are previewed, validated, tested, approved and reversible.
- The default UI remains a simple chat, not a crowded control panel.
- CI passes debug/release compilation, unit tests and lint; physical-device checks are separately recorded.

## Current baseline and honest status

Version 38.1.0 already contains a chat-first Android app, OpenRouter integration, specialist routing, bounded sequential orchestration, local memory/profile, workspace tools, permissions and automated CI.

This blueprint records the approved target direction. It does not claim that all 3.0 capabilities have already been implemented. CI success is not proof of physical-device behavior or compatibility with every provider.


## Added capability — Historical mentor simulations and life execution
- Provide an optional locally selected mentor persona grounded in documented historical context, not a claim of contact with the actual person.
- Keep dialogue natural and conversational, avoid repetitive AI disclaimers, and do not fabricate quotations, private memories or historical certainty.
- Give each persona specific principles, era boundaries and limitations; historical figures are not treated as infallible.
- Add a sustainable execution layer that converts broad goals into a small next action, measurable checkpoints and realistic daily priorities.
- Reuse existing local goals, tasks, learning reviews and reminders. Do not enable unrequested autonomous writes or consequential actions.
