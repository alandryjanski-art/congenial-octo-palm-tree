# ASCEND AI 15.0

ASCEND AI is an Android personal AI workspace built around one continuous main chat. It connects to OpenRouter and keeps chat history, user-controlled memory, the editable personal profile and settings in the app's private local storage.

## One main chat

- One persistent main conversation instead of separate chat threads.
- Existing conversation messages are consolidated into the main chat during upgrade. Message records are preserved and displayed in their original database insertion order.
- Live streaming responses with incremental rendering.
- Edit an earlier user message and regenerate the conversation from that point.
- Retry failed responses and regenerate the latest assistant answer.
- Copy messages, share the main chat and read assistant responses aloud.
- Markdown-style formatting for headings, lists, bold text, inline code and fenced code blocks.
- Polish speech input and keyboard send action.

## Personal context

- Editable personal profile, stored locally on the device.
- The profile is added to the AI request context so the model can account for the user's goals, interests and preferred working style.
- The profile can be changed or deleted from the profile screen.
- User-managed memory with add, review and delete controls.
- Lightweight request routing for learning, planning, research and project-oriented guidance.
- Bounded recent chat context to avoid sending unbounded history.

The repository does not contain a prefilled personal profile. This is intentional: the repository is public, so personal information must be entered and stored on the device rather than committed to source control.

## Privacy and data

Chat history, the personal profile, memories and preferences are stored in the app's private local storage. A chat request to OpenRouter includes the current request, recent main-chat messages, relevant saved memories, the personal profile and personal instructions. The configured model provider receives this content to generate a response.

The profile is user-controlled. Avoid storing passwords, API keys, home address, or other information that should not be sent to a model provider. The API key is encrypted locally with Android Keystore and must never be committed to the repository.

Existing installations are upgraded without deleting chat messages. The former conversation threads are merged into one main chat. New installations create a single main chat.

## Build and verification

The project uses JDK 17, Android SDK 35, Kotlin and Jetpack Compose. GitHub Actions runs `:app:assembleDebug`, `:app:testDebugUnitTest` and `:app:lintDebug`. CI success verifies compilation, unit tests and lint; it does not replace testing on a physical Android device.

## OpenRouter setup

Open AI settings from the chat screen, enter an OpenRouter API key and a model identifier, then save. The key is encrypted locally with Android Keystore.
