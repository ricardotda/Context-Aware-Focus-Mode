# Context-Aware Focus Mode

MVP Android implementation for the senior Android technical assessment. The app lets a user start and stop a focus session, samples microphone and accelerometer signals, logs simple threshold-based distraction events, shows basic session stats, notifies the user when thresholds are crossed, stores sessions locally, and attempts to sync finished sessions to a mock REST API.

## Architecture

The project uses a small layered architecture:

- `ui`: Jetpack Compose screen and `FocusViewModel`.
- `domain`: pure Kotlin models, repository contract, threshold detector, sensor and notification abstractions.
- `device`: Android framework adapters for microphone, accelerometer, and notifications.
- `data/local`: Room database, DAO, entities, and local mappers.
- `data/remote`: Retrofit API interface and DTOs.
- `data`: repository implementation that coordinates local persistence and API sync.
- `di`: minimal app container for wiring dependencies without introducing a DI framework.
- `mock-api`: runnable Kotlin/JVM MockWebServer used to demonstrate the REST integration.

Android framework dependencies are isolated behind `SensorMonitor` and `NotificationDispatcher`. The threshold detection and notification throttling logic are pure Kotlin and covered by unit tests.

```mermaid
%%{init: {'flowchart': {'curve': 'linear'}} }%%
flowchart TB
    subgraph Presentation[Presentation Layer]
        UI[Compose UI]
        VM[FocusViewModel]
    end

    subgraph Domain[Domain Layer]
        Detector[Threshold detector]
        Contract[Repository contract]
    end

    subgraph Device[Device Layer]
        Sensors[Microphone and accelerometer monitors]
        Notifications[Android notification dispatcher]
    end

    subgraph Data[Data Layer]
        Repository[Repository implementation]
        Room[Room database]
        Retrofit[Retrofit API client]
    end

    subgraph Infrastructure[Demo Infrastructure]
        MockApi[MockWebServer REST API]
    end

    UI --> VM
    VM --> Detector
    VM --> Contract
    VM --> Sensors
    VM --> Notifications
    Sensors --> VM
    Contract --> Repository
    Repository --> Room
    Repository --> Retrofit
    Retrofit --> MockApi
```

## Native Resource Handling

Microphone access is implemented with `AudioRecord`, sampled at a low rate and converted to a normalized RMS value. At the start of each session, the app spends two seconds measuring ambient sound and derives a noise threshold from that device-specific baseline: `max(0.012, ambientRms * 3.5)`. This keeps the MVP sensitive to small nearby noises while adapting to the device's ambient microphone floor. The UI shows a brief calibration state before noise monitoring begins. Accelerometer access uses `SensorManager` with `SENSOR_DELAY_NORMAL` and measures movement as the delta from gravity magnitude. Both monitors start only during an active focus session and are stopped when the session stops or the `ViewModel` is cleared.

Runtime permissions are requested from `MainActivity` only after the user taps **Start focus session**:

- `RECORD_AUDIO` for microphone sampling.
- `POST_NOTIFICATIONS` on Android 13 and above.

If notification permission is not granted, the dispatcher safely skips sending notifications while the session still logs events.

If microphone access is granted during an active session, the app starts microphone monitoring immediately and runs the same two-second ambient calibration before recording noise events.

## Notifications

The app creates a notification channel and posts a local notification when a distraction threshold is reached. Notification spam is limited by `NotificationThrottle`, which allows one notification every 30 seconds by default.

I did not implement a foreground service for this MVP. The requirement is focused on active user-driven focus sessions in the foreground, and a foreground service would add extra lifecycle and UX overhead. For production background tracking, I would add a foreground service with a persistent notification and explicit user controls.

## Persistence and API Integration

Sessions and events are persisted with Room before any network operation. The repository exposes domain models and hides Room entities from the UI. On stop, the app saves the final session locally and calls:

- `POST /sessions`

The Retrofit contract and mock API also include:

- `GET /sessions`
- `GET /session/{id}`

The debug build is configured to use `http://10.0.2.2:8080/`, which routes from the Android Emulator to the mock API running on the development machine. A successful response produces `Session saved and synced`; a server failure still preserves the locally stored session.

## Run the Mock REST API

Start the server in a terminal before running the Android app:

```bash
./gradlew :mock-api:run
```

The mock API stores sessions in memory for the current run and serves:

- `POST /sessions`
- `GET /sessions`
- `GET /session/{id}`

For Android Emulator demos, run the app normally after starting the server. For a physical device, rebuild the debug app with your Mac's LAN address:

```bash
./gradlew :app:assembleDebug -PFOCUS_API_BASE_URL=http://192.168.1.10:8080/
```

Replace `192.168.1.10` with the development machine's LAN address. The device and machine must be on the same network.

## Test Microphone Input on Android Emulator

Microphone input is disabled by default in the Android Emulator. Open the emulator's **More controls**, select **Microphone**, and enable **Enable Host Microphone Access**. Grant the app microphone permission, start a focus session, and keep the room quiet during the two-second calibration. After calibration finishes, speak near the computer microphone or make a noticeably louder sound to test noise detection.

## Trade-offs

- The noise threshold adapts to the startup environment, but it does not continually recalibrate during a session.
- Sensor readings are approximate and intentionally not ML-based.
- The UI is functional and accessible, but not pixel-polished.
- The dependency graph uses a small manual container instead of Hilt to keep the MVP compact.
- API sync is one-shot on session stop. There is no retry worker or offline queue yet.

## What Did I Intentionally Deprioritize?

- Foreground service and long-running background collection.
- Historical session detail screens.
- User-adjustable sensitivity controls.
- WorkManager retry and conflict handling.
- Full accessibility audit.
- Instrumented database tests.

## Testability

The core distraction decision and adaptive noise-threshold calculation are pure Kotlin with no Android dependencies. Notification throttling is similarly pure Kotlin. Device-specific classes are adapters that can be replaced with fake `SensorMonitor` implementations in tests.

Run tests with:

```bash
GRADLE_USER_HOME="$PWD/work/.gradle" \
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
work/gradle-runtime/gradle-8.7/bin/gradle testDebugUnitTest
```

Or open the project in Android Studio and run the `testDebugUnitTest` Gradle task from the Gradle tool window.

## What Would I Prioritize Next?

With more time, I would add:

- Hilt modules and scoped dependencies.
- WorkManager-backed sync with retries and backoff.
- Foreground service mode for intentional background sessions.
- More robust audio calibration and device-specific threshold tuning.
- Historical analytics and session detail views.
- Room migration coverage and instrumented persistence tests.
- Better permission education UI and graceful degraded modes.
- Battery-aware sampling policies and pause/resume lifecycle handling.

## Architectural Improvements I Would Make

- Move network configuration into build variants and inject the Retrofit client with Hilt.
- Add WorkManager-based retry and backoff for failed session uploads.
- Persist a sync state locally so uploads can be audited and resumed after process death.
- Add MockWebServer repository tests for successful, malformed, and failed API responses.
