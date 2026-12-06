# Rajasekar AI Android source

## Project layout
The Android Gradle project is at the repository root. GitHub Actions builds `:app:assembleDebug`.

## Cloudflare Worker setup
1. In the Cloudflare Worker `bestie-gateway`, deploy `worker/index.js` and `worker/wrangler.toml` (or copy the worker code into the dashboard and deploy).
2. Ensure the Workers AI binding is named `AI` and points to Workers AI.
3. Set a strong Worker secret named `APP_TOKEN`.
4. In GitHub repository Settings → Secrets and variables → Actions, add `BESTIE_APP_TOKEN` with exactly the same value.
5. The Android app has the Worker URL configured in `app/build.gradle.kts`; it is not displayed in the app UI.

## Build APK
Push to `main`, then open Actions → Build Rajasekar AI APK. Download artifact `RajasekarAI-APK`.

## Features in this source
- Tanglish-first assistant with Bestie, Research, Planner and Writer prompt modes.
- Local chat history stored in app-private SharedPreferences.
- Tap-to-speak input using Android speech recognition.
- Spoken replies using Android TextToSpeech.
- Cloudflare Workers AI via `env.AI.run()`; no OpenAI API key is used.

## Important limitations and security
- Speech is user-initiated, not an always-listening wake word.
- The current floating bubble is still a simple notification-style popup, not the full interactive overlay chat.
- Research mode changes the assistant prompt; it does not provide live web search by itself.
- `APP_TOKEN` is injected from a GitHub Actions secret and hidden from the normal UI, but any token embedded in an APK can be extracted by a determined user. Use a private/revocable device-auth design before distributing the APK beyond your own phone.
- Chat history is stored locally in app-private storage, not encrypted end-to-end. Clearing chat removes the saved history.
- Workers AI model availability and pricing can change; check Cloudflare's current model/pricing pages before relying on a free allowance.
