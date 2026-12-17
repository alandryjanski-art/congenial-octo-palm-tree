# ASCEND AI

ASCEND AI is a focused Android AI chat application powered by OpenRouter.

## Chat experience

- Live streaming responses, rendered as the model generates them.
- Markdown-style formatting for headings, lists, bold text, inline code and fenced code blocks.
- Persistent local multi-turn chat history.
- Retry after provider errors and regenerate the latest assistant answer.
- Copy individual messages and share a conversation through Android's share sheet.
- Polish speech input and text-to-speech playback.
- Suggested starter prompts and keyboard send action.

## AI controls

- Choose an OpenRouter model by its model identifier.
- Add personal instructions for the assistant.
- Maintain a user-managed local memory: review, add and delete saved facts.
- Route requests through lightweight learning, planning, research and project-oriented system guidance.
- Keep recent context within a bounded message and character budget to avoid unbounded prompt growth.

## Privacy

Chat history and memories are stored in the app's local databases. When sending a prompt, the configured model provider receives the current prompt, selected recent conversation context, relevant saved memories and personal instructions. The API key is encrypted locally with AES-GCM and Android Keystore. Never commit the key or paste it into source code.

Starting a new chat clears conversation history only. Saved memories and AI settings remain available. Users can review and delete memories from the chat screen.

New installations create a chat-only database. Upgrading an existing installation preserves existing database tables and stored data.

## Build and verification

The project uses JDK 17, Android SDK 35, Kotlin and Jetpack Compose. GitHub Actions runs `:app:assembleDebug`, `:app:testDebugUnitTest` and `:app:lintDebug`. CI success verifies compilation, unit tests and lint, but does not replace testing on a physical Android device.

## OpenRouter setup

Open AI settings from the chat screen, enter an OpenRouter API key and a model identifier, then save. The key is encrypted locally with Android Keystore.
