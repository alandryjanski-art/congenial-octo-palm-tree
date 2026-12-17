# ASCEND AI Chat

ASCEND AI is a focused Android chat application powered by OpenRouter. The product has one main experience: a private, persistent conversation with an AI assistant.

## Chat capabilities

- Persistent local chat history and multi-turn context.
- OpenRouter model selection.
- API key encrypted locally with AES-GCM and Android Keystore.
- User-managed AI memory stored locally and selected by relevance.
- Personal instructions for the assistant.
- Polish speech input and text-to-speech playback.
- Copying and selecting message text.
- Clear conversation without clearing saved memories or settings.
- Friendly handling of common provider errors.

## Privacy and data

Chat history and memories are stored in the app's local databases. The latest 16 messages, current prompt, relevant saved memories and personal instructions may be sent to the configured OpenRouter model. The API key is encrypted locally and is not included in source control.

Starting a new chat clears conversation history only. Saved memories and AI settings remain available. Users can review and delete memories from the chat screen.

New installations create a chat-only database. Upgrading an existing installation preserves its existing database tables and stored data; legacy tables are no longer used by the chat application.

## Build and verification

The project uses JDK 17, Android SDK 35, Kotlin and Jetpack Compose. GitHub Actions runs:

```bash
gradle :app:assembleDebug
gradle :app:testDebugUnitTest
gradle :app:lintDebug
```

A successful CI run verifies compilation, unit tests and lint. It does not replace testing on a physical Android device.

## OpenRouter setup

Open AI settings from the chat screen, enter an OpenRouter API key and a model identifier, then save. The key is encrypted locally with Android Keystore. Never commit the key or paste it into source code.
