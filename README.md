# ASCEND AI Chat 4.1.0

ASCEND is a focused Android AI chat app powered by OpenRouter. The main experience is intentionally one conversation screen, not a collection of separate productivity modules.

## Chat features

- Persistent local conversation history.
- Multi-turn context: the latest 16 chat messages are sent with each request.
- Specialist response routing for learning, planning, research and project-related questions.
- Relevant user-managed memories, stored locally and selected by relevance.
- Personal instructions that shape the assistant's response style.
- Configurable OpenRouter model and locally encrypted API key (AES-GCM with Android Keystore).
- Polish speech input through Android speech recognition.
- Text-to-speech playback for AI responses.
- Copyable and selectable messages.
- Quick-start prompt suggestions, clear-chat/new-chat action and busy/error states.
- Memory management from the chat screen.

## Privacy and data

Chat history and memories are stored in the app's local SQLite databases. The latest 16 messages, the current prompt, relevant saved memories and personal chat instructions may be sent to the configured OpenRouter model. The API key is encrypted locally and is not included in source control or chat backups. Do not send sensitive personal information unless you understand the provider's data policies.

Starting a new chat clears conversation history only. It does not erase saved memories or AI settings. Memories can be reviewed and deleted from the memory button in the chat screen.

## Build and verification

The project uses JDK 17, Android SDK 35, Kotlin and Jetpack Compose. GitHub Actions runs:

```bash
gradle :app:assembleDebug
gradle :app:testDebugUnitTest
gradle :app:lintDebug
```

A successful CI run verifies compilation, unit tests and lint. It does not replace testing on a physical Android device.

## OpenRouter setup

Open the AI settings from the top-right button, enter an OpenRouter API key and a model identifier, then save. The key is encrypted locally with Android Keystore. Never commit the key or paste it into source code.
