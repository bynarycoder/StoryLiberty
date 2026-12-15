# StoryLiberty

An **accessibility-first interactive storytelling app** powered by human-responsive signals using the [Presage SmartSpectra SDK](https://smartspectra.presagetech.com/).

While you read a branching story, the front camera gently senses your **pulse, breathing, HRV, EDA and facial expression** (on-device, only with your permission). The story responds to your body:

- **Pulse elevated** → pacing slows, a guided **breathing pause** is offered, gentle choices are emphasised.
- **Calm** → the story flows at a natural, slightly brighter pace.
- **No signal** → the story simply reads like a normal book. Sensing is always optional.

## Accessibility first

- Large-text option, high-contrast theme, reduced-motion option.
- Optional **read-aloud** (text-to-speech) for every story page.
- TalkBack-friendly semantics, large touch targets, no time pressure.
- Works fully without the camera — sensing is an enhancement, never a requirement.

## Tech

- **Kotlin + Jetpack Compose** (Material 3), minSdk 28.
- **SmartSpectra SDK 3.5.0** (`com.presagetech:smartspectra`) via CameraX preview.
- DataStore for the API key and accessibility preferences.
- Stories are branching JSON in `app/src/main/assets/stories/`.

## Get a SmartSpectra API key

1. Register at the [Presage Developer Portal](https://physiology.presagetech.com/auth/register).
2. Log in at [physiology.presagetech.com](https://physiology.presagetech.com/auth/login) and copy your API key.
3. Paste it in the app (onboarding or Settings), **or** bake it into the build:
   - Locally: `./gradlew assembleDebug -PSMARTSPECTRA_API_KEY=your_key`
   - CI: add a `SMARTSPECTRA_API_KEY` repository secret (see `.github/workflows/build-apk.yml`).

> Never commit a real API key to git.

## Build

```bash
./gradlew assembleDebug        # debug APK -> app/build/outputs/apk/debug/
./gradlew assembleRelease      # release APK
```

Or just push to `main` — GitHub Actions builds the debug APK and uploads it as an artifact.

## Project layout

```
app/src/main/java/com/bynarycoder/storyliberty/
├── data/        Story models, JSON repository, DataStore settings
├── vitals/      SmartSpectra wrapper (VitalsManager) + VitalsState
├── story/       StoryEngine (branching) + AdaptiveEngine (vitals -> pacing)
└── ui/          Compose screens: onboarding, library, reader, settings, theme
```

## Adding a story

Drop a JSON file into `app/src/main/assets/stories/` following the shape of
`the-lantern-keeper.json`: an `id`, `title`, `startNode`, and a `nodes` list
where each node has `text` and `choices` (`text` + `next`). A node with no
choices is an ending.

## Disclaimer

SmartSpectra metrics are for general wellness and informational purposes only.
They have not been cleared by the FDA and must not be used for medical
diagnosis or treatment.
