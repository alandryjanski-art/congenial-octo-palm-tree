# ASCEND AI 10.0

ASCEND AI is a focused Android AI workspace built around one powerful, persistent chat. It connects to OpenRouter and keeps user-controlled conversation history, memory and settings on the device.

## Chat and conversation workspace

- Live streaming responses with incremental rendering.
- Multiple independent conversations, each with its own local history and context.
- Automatic conversation titles based on the first user message.
- Conversation archive with independent threads and deletion controls.
- Edit an earlier user message and regenerate the thread from that point.
- Retry failed responses and regenerate the latest assistant answer.
- Copy messages, share a conversation and read assistant responses aloud.
- Markdown-style formatting for headings, lists, bold text, inline code and fenced code blocks.
- Polish speech input and keyboard send action.

## Personal AI controls

- OpenRouter model selection by model identifier.
- Encrypted local API key storage using Android Keystore and AES-GCM.
- Personal assistant instructions.
- User-managed memory with add, review and delete controls.
- Lightweight request routing for learning, planning, research and project-oriented guidance.
- Bounded recent-context window to avoid sending unbounded chat history.

## Privacy and data

Conversation history, conversation titles, memories and preferences are stored locally in the app's private storage. A request to OpenRouter includes the current conversation's recent messages, relevant saved memories, the current prompt and personal instructions. The configured model provider receives this content to generate a response.

The API key is encrypted locally and must never be committed to the repository. New installations create the conversation schema. Existing version 5 databases are upgraded non-destructively: their previous chat is preserved as a conversation.

Deleting a conversation removes only that conversation. Starting a new conversation does not delete other conversations, memories or settings.

## Build and verification

The project uses JDK 17, Android SDK 35, Kotlin and Jetpack Compose. GitHub Actions runs `:app:assembleDebug`, `:app:testDebugUnitTest` and `:app:lintDebug`. CI success verifies compilation, unit tests and lint; it does not replace testing on a physical Android device.

## OpenRouter setup

Open AI settings from the chat screen, enter an OpenRouter API key and a model identifier, then save. The key is encrypted locally with Android Keystore.
