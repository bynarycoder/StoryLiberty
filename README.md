# StoryLiberty

An **accessibility-first interactive storytelling app** powered by human-responsive signals using the [Presage SmartSpectra SDK](https://smartspectra.presagetech.com/).

Read a branching story and choose what happens next. Camera sensing is optional:
when enabled, a lantern changes colour and offers a fictional side passage based
on a fresh expression label reported by SmartSpectra. The reader decides whether
to explore that passage; each passage offers its own choices, and the main story
remains available. Labels are estimates, not a determination of feelings. Pulse,
breathing and HRV may be unavailable and do not currently change the story.
The signals panel shows the latest valid SDK estimates, their SDK stability flag,
and a waiting/paused state when no current value is available. It does not invent
values or guarantee accuracy; actual reliability depends on lighting, framing,
device performance and the SDK.

## Accessibility first

- Large-text option, high-contrast theme, and a reduced-motion option that removes navigation fades. Standard Android/Material controls may still animate.
- Experimental **read-aloud** (text-to-speech); needs further device testing.
- Some TalkBack labels and large controls; accessibility testing is still needed.
- Works fully without the camera — sensing is an enhancement, never a requirement.

## Tech

- **Kotlin + Jetpack Compose** (Material 3), minSdk 28.
- **SmartSpectra SDK 3.5.0** (`com.presagetech:smartspectra`) via CameraX preview.
- DataStore for the API key and accessibility preferences.
- Stories are branching JSON in `app/src/main/assets/stories/`.

## Get a SmartSpectra API key

1. Register at the [Presage Developer Portal](https://physiology.presagetech.com/auth/register).
2. Log in at [physiology.presagetech.com](https://physiology.presagetech.com/auth/login) and copy your API key.
3. Paste it into the app (onboarding or Settings). Do not commit or publicly share your key. A key embedded in an APK can be extracted; do not ship a public APK with a real key baked in.

Sensing requires user consent and the camera; stop it at any time. The app clears displayed measurements on stop. SDK diagnostic telemetry is disabled; authentication and service requests may still involve Presage. See [consent and data handling](CONSENT_AND_DATA_HANDLING.md). Settings, including an entered API key, are stored in Android DataStore.

## Build

```bash
./gradlew assembleDebug        # debug APK -> app/build/outputs/apk/debug/
./gradlew assembleRelease      # release APK
```

Or just push to `main` — GitHub Actions builds the debug APK and uploads it as an artifact.

## Project layout

```
app/src/main/java/com/bynarycoder/storyliberty/
├── app/navigation/        Navigation and application wiring
├── core/design/           Shared Compose theme
└── feature/
    ├── story/domain/      Story models, engine, repository contract
    ├── story/data/        JSON asset repository
    ├── reader/            Expression-to-lantern logic and reader UI
    ├── library/           Library UI
    ├── sensing/           Signal models and SmartSpectra adapter
    ├── settings/          DataStore adapter and settings UI
    └── onboarding/        Welcome UI
```
This is a feature-first refactor in a single Android module, not a complete
multi-module clean-architecture implementation. Some UI still depends directly
on Android and data-layer classes; further interface and ViewModel extraction
is needed. Unit tests cover story navigation and expression mapping.


## Adding a story

Drop a JSON file into `app/src/main/assets/stories/` following the shape of
`the-lantern-keeper.json`: an `id` (the JSON filename), `title`, `genre`, `startNode`, and a `nodes` list
where each node has `text` and `choices` (`text` + `next`). A node with no
choices is an ending.

## Disclaimer

Estimates may be inaccurate or unavailable. This prototype must not be used for medical diagnosis, treatment, or decisions.
