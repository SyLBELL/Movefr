# Atmosphere

Atmosphere is a dark-mode-first Android weather app for Java, Indonesia. It uses Kotlin, Jetpack Compose, MapLibre Native, Room, WorkManager, and Open-Meteo.

## Current capabilities

- Interactive MapLibre street map centered on Java, with place selection for eight cities.
- Live Open-Meteo current conditions, 7-day forecast, and hourly forecast timeline.
- Forecast cache in Room with offline fallback and periodic background refresh.
- Activity-oriented forecast summaries for cycling, running, hiking, and astrophotography.
- Source and attribution labels, error/loading states, and forecast/observation distinction.

## Build

Requires JDK 17, Android SDK 36, and Gradle 8.13. From this directory, run `gradle :app:assembleDebug`. The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

The Gradle wrapper configuration is present, but the wrapper bootstrap JAR could not be included in this environment because outbound network access is unavailable. Run `gradle wrapper --gradle-version 8.13` once in a Gradle-enabled environment to generate the standard wrapper scripts and JAR. CI installs Gradle directly and builds the app.

## Data and licensing

- Forecasts: [Open-Meteo](https://open-meteo.com/), queried per selected place.
- Base map: OpenStreetMap raster tiles with visible attribution. The public tile server is not used for bulk downloads.
- Satellite imagery, weather raster tiles, radar, and offline map packs need an explicitly licensed provider and are not enabled.

See [BUILD.md](BUILD.md), [RELEASE.md](RELEASE.md), [ARCHITECTURE.md](ARCHITECTURE.md), [DATA_SOURCES.md](DATA_SOURCES.md), [OFFLINE_STORAGE.md](OFFLINE_STORAGE.md), and [ROADMAP.md](ROADMAP.md).
