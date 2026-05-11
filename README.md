# Weather AI Agent (Android)

Native Android app built with **Kotlin**, **Jetpack Compose**, **Hilt**, **Retrofit** + **Open-Meteo**, **Room**, and **Google Gemini** for an AI chat tab grounded in the current forecast.

## Features

- **Today** – hourly conditions for the next ~24 hours (Open-Meteo window) with a simple temperature chart.
- **7 days** – daily highs/lows, precipitation, wind, sunrise/sunset.
- **16 days** – same daily view for every day returned by the API (up to 16).
- **Chat** – Gemini (`gemini-1.5-flash`) answers questions using a JSON snapshot of the loaded forecast.
- **Location** – search cities via Open-Meteo geocoding or use device GPS (runtime permission).
- **Offline** – last successful forecast per coordinates is cached in Room.

## Setup

1. Open the project in **Android Studio** (Koala+ recommended). Let Gradle sync finish.
2. Create or edit **`local.properties`** in the project root (already gitignored) and add your Gemini key:

   ```properties
   GEMINI_API_KEY=YOUR_KEY_HERE
   ```

   Get a key from [Google AI Studio](https://aistudio.google.com/apikey).

3. Ensure **`sdk.dir`** is set in `local.properties` as usual for Android Studio.

4. Run the **`app`** configuration on an emulator or device (API 26+).

Without `GEMINI_API_KEY`, weather tabs still work; **Chat** shows an error until the key is set.

## Stack

- Open-Meteo (forecast + geocoding, no API key)
- Room + DataStore
- Google Play Services location + Kotlin coroutines `await()` for `Task`
- Material 3 + pull-to-refresh (`material` dependency)

## Project layout

- `app/src/main/java/com/example/weatherai/` – UI, ViewModels, repositories, Retrofit, Room, preferences.

## License

This sample project is provided as-is for learning and extension.
