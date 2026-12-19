# Implementation plan – modernisation & UI refresh

Goal: bring the project up to date, make it build out of the box, add an in-app
API-key settings page, and improve the UI. Local LLM support is out of scope for
now, but the AI layer is shaped so another provider can be added later.

Each step below is **one small commit** so it can be reviewed on its own.

## Build & tooling
1. `docs: add implementation plan` – this file.
2. `build: add Gradle wrapper` – `gradlew`, `gradlew.bat`, wrapper jar, latest Gradle.
3. `build: update AGP, Kotlin, KSP and Hilt` – plugin versions, compile/target SDK.
4. `build: update AndroidX, Compose BOM and libraries` – version catalog only.
5. `refactor: use Material 3 pull-to-refresh` – drop the deprecated
   `androidx.compose.material` pull-refresh dependency.

## AI provider & API key
6. `data: add Keystore-backed secret storage` – AES-GCM key in Android Keystore,
   ciphertext in DataStore (replaces the deprecated EncryptedSharedPreferences).
7. `data: add AI settings repository` – API key + model name as Flows.
8. `ai: add ChatProvider abstraction and Gemini REST client` – streams replies over
   SSE from the Gemini REST API; removes the deprecated `generativeai` SDK and the
   retired `gemini-1.5-flash` model. Lists available models for the picker.
9. `ai: wire chat to saved settings` – saved key first, `local.properties` key as
   fallback; clear “no key” state instead of a raw error.

## Settings page
10. `ui: add settings screen` – paste/show/hide key, test key, pick model, clear key.
11. `nav: type-safe routes and settings entry point` – settings icon in the top bar.

## UI refresh
12. `ui: refresh theme` – colour scheme, typography, shapes.
13. `ui: weather code descriptions` – text + icon per WMO code, shared helpers.
14. `ui: today hero card and hourly strip` – current conditions header, horizontal
    hourly cards, nicer temperature chart.
15. `ui: redesign daily forecast list` – weekday names, temperature range bars,
    rain/wind chips; shared by the 7- and 16-day tabs.
16. `ui: improved location search` – search sheet with results and “use my location”.
17. `ui: redesign chat` – bubbles, suggestion chips, typing indicator, empty state,
    “add API key” call to action.
18. `ui: shared empty, loading and error states`.

## Quality & docs
19. `test: unit tests` – forecast mapper, SSE parsing, weather codes.
20. `docs: update README` – setup, API key page, project layout.

## Branching
- Work happens on the feature branch, then the result is pushed to `master`,
  which becomes the repository's default branch. `main` is kept.

## Verification
- `./gradlew assembleDebug testDebugUnitTest` if the Android SDK is available in
  the build environment; otherwise verified in Android Studio by the owner.

## As built
The commits follow this plan, with these differences:
- An extra early commit, `fix: remove import of nonexistent Foggy icon`, fixes a
  compile error that was already in the original code.
- Search stays an inline field with live suggestions instead of a sheet. The
  location button got its own commit, `data: better device location`, which
  asks for a fresh fix when there is no last known location.
- Verified with `./gradlew assembleDebug testDebugUnitTest` and on an API 37
  emulator. Device location and a real Gemini key still need a check on a phone.
