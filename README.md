# Lucky's Lake Swim for Android

An unofficial native Android app for swimmers at [Lucky's Lake Swim](https://luckyslakeswim.com) on Lake Cane in Orlando, Florida. It is written in Kotlin with Jetpack Compose.

> **Status: prototype.** Your swims are stored on your phone, and the leaderboard's other swimmers are sample data. It will connect to the shared Lucky's data once API access is arranged.

## Features

- **Automatic import from your watch** through [Health Connect](https://developer.android.com/health-and-fitness/guides/health-connect). Garmin Connect, Samsung Health, Fitbit and other apps can sync workouts there. Only open water swims are imported, and the app refreshes on every launch.
- **Lake Cane geofence:** swims whose GPS route is mostly within 800 m of the lake's centre are kept, and swims elsewhere are skipped. Swims with no route are kept but flagged so you can confirm them.
- **Crossing count:** the lake is about 1 km long and only full crossings count, with 150 m of slack for GPS reading short. So 1,500 m is 1 crossing and 1,850 m is 2. You can override the count.
- **Manual logging and editing** with stroke, notes and weather. Deleted imports stay deleted after a refresh.
- **Conditions:** air temperature, estimated water temperature, wind, UV and a swim rating from [Open-Meteo](https://open-meteo.com).
- **Leaderboard** for today, this month and all time.
- **Laps of Honor badges**, from Wall of Famer (1 lap) to Lucky's Golden Fish (2,000+).

## Build and run

1. Open the project in Android Studio (a recent version that supports AGP 9.5).
2. Let Gradle sync, then run the `app` configuration on a phone with USB debugging turned on.
3. On Android 13 or older, install [Health Connect](https://play.google.com/store/apps/details?id=com.google.android.apps.healthdata) from the Play Store. It is built in from Android 14.

Each push to `main` also builds a debug APK in GitHub Actions. You can download it from the run's **Artifacts** section.

Run the unit tests with:

```
./gradlew testDebugUnitTest
```

## Project layout

| Package | What it holds |
| --- | --- |
| `domain` | Plain Kotlin rules: crossings, Lake Cane geofence, badges, leaderboard, conditions rating (unit tested) |
| `health` | Health Connect import |
| `weather` | Open-Meteo client |
| `data` | Local swim storage and sample swimmers |
| `ui` | Compose screens |

## Roadmap

1. ~~Prototype: Health Connect import, geofence, conditions, leaderboard, badges~~
2. Strava import
3. Connect to the shared Lucky's backend (accounts, shared leaderboard)
4. Google Play release

## Notes

- This app is not affiliated with Lucky's Lake Swim or its official apps.
- Open-Meteo's free API is for non-commercial use.
- API secrets such as the future Strava client secret belong in `secrets.properties`, which is git-ignored.
