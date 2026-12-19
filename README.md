# Weather AI Agent (Android)

A native Android weather app built with **Kotlin** and **Jetpack Compose**, with an AI chat tab that answers questions using the forecast you are looking at.

## Features

- **Today**: current conditions on a weather-tinted hero card, an hourly strip for the next 24 hours, a temperature chart, and details (humidity, wind, UV, rain chance, sunrise and sunset).
- **7 days / 16 days**: daily highs and lows on a shared range bar, with rain chance, wind and condition.
- **Chat**: ask about plans, clothing or umbrellas. Replies come from Google Gemini and stream in, grounded in a snapshot of the loaded forecast. Failed replies can be retried.
- **Settings**: enter, test and remove your Gemini API key, and choose a model.
- **Location**: search cities with instant suggestions, or use the device location.
- **Offline**: the last forecast for each place is cached in Room.

## Setup

1. Open the project in a current **Android Studio** and let Gradle sync. The project uses the Gradle wrapper, so no local Gradle install is needed.
2. Run the **app** configuration on an emulator or a device with Android 8.0 (API 26) or newer.
3. Open **Settings** (the gear icon) and paste a Gemini API key. You can create one for free in [Google AI Studio](https://aistudio.google.com/apikey). Tap **Test** to check it and load the models your key can use.

The weather tabs work without a key; only Chat needs one.

### API key storage

The key you enter in Settings is encrypted with an AES key held in the Android Keystore and stored in DataStore. It is only sent to the Gemini API.

For development you can instead put a fallback key in `local.properties` (gitignored). It is used only when no key has been saved in Settings:

```properties
GEMINI_API_KEY=YOUR_KEY_HERE
```

### Command line

```sh
./gradlew assembleDebug        # build the debug APK
./gradlew testDebugUnitTest    # run unit tests
```

A JDK 17 or newer is required (Android Studio's bundled JBR works).

## Stack

| Area | Library |
| --- | --- |
| Build | Gradle 9.9, Android Gradle Plugin 9.5 (built-in Kotlin), Kotlin 2.4, KSP |
| SDK | compileSdk 37.1, targetSdk 37, minSdk 26 |
| UI | Compose BOM 2026.12, Material 3, Navigation Compose (type-safe routes) |
| DI | Hilt |
| Network | Retrofit 3, OkHttp 5, kotlinx.serialization |
| Weather data | [Open-Meteo](https://open-meteo.com) forecast and geocoding (no key needed) |
| AI | Gemini REST API (`streamGenerateContent` over SSE) |
| Storage | Room, DataStore, Android Keystore |
| Location | Google Play services location, Geocoder |

## Project layout

```
app/src/main/java/com/example/weatherai/
├── ai/               ChatProvider interface and the Gemini implementation
├── data/
│   ├── local/        Room database and DAO
│   ├── model/        Forecast, Place, ChatMessage
│   ├── prefs/        Last place and AI settings (DataStore)
│   ├── remote/       Open-Meteo API and mapper
│   ├── repository/   Weather, location and chat repositories
│   └── security/     Keystore-backed SecretCipher
├── di/               Hilt modules
└── ui/
    ├── chat/         Chat screen and ViewModel
    ├── common/       Weather icons, formatting, daily list
    ├── navigation/   Routes and the app scaffold
    ├── search/       City search
    ├── settings/     API key and model settings
    ├── shared/       Shared weather ViewModel
    ├── theme/        Colours, typography, shapes
    └── today/, week/, extended/
```

### Adding another AI provider

Chat talks to the `ChatProvider` interface (`ai/ChatProvider.kt`). To add another provider, such as a local model, implement `streamReply` and `listModels`, then bind it in `di/AiModule.kt`.

## License

This sample project is provided as-is for learning and extension.
