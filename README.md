# Lucky's Lake Swim for Android

An unofficial native Android app for swimmers at [Lucky's Lake Swim](https://luckyslakeswim.com) on Lake Cane in Orlando, Florida. It is written in Kotlin with Jetpack Compose.

> **Status: prototype.** Your swims are stored on your phone, and the leaderboard's other swimmers are sample data. It will connect to the shared Lucky's data once API access is arranged.

## Features

- **Automatic import from your watch** through [Health Connect](https://developer.android.com/health-and-fitness/guides/health-connect). Garmin Connect, Samsung Health, Fitbit and other apps can sync workouts there. Only open water swims are imported, and the app refreshes on every launch.
- **Strava import:** sign in with Strava and swims sync on every launch. Strava's GPS confirms which swims were at Lake Cane. If the same swim arrives from both Garmin and Strava, it is kept once.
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

### Strava setup

Strava import needs your own Strava API app (Strava requires an active subscription for API access):

1. Go to [strava.com/settings/api](https://www.strava.com/settings/api) and create an app. Set **Authorization Callback Domain** to `localhost`.
2. Copy `secrets.properties.example` to `secrets.properties` in the project root and fill in the Client ID and Client Secret. Git ignores this file, so your keys never reach GitHub.
3. Run the app, tap **Connect Strava**, and approve access.

New Strava API apps start limited to 1 athlete, which you can raise to 10 in Strava's API settings. More than that needs Strava's review. In this prototype the client secret is built into the app. A published version should exchange tokens on a server instead.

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
2. ~~Strava import~~
3. Connect to the shared Lucky's backend (accounts, shared leaderboard)
4. Google Play release

## Notes

- This app is not affiliated with Lucky's Lake Swim or its official apps.
- Open-Meteo's free API is for non-commercial use.
- API secrets such as the future Strava client secret belong in `secrets.properties`, which is git-ignored.
