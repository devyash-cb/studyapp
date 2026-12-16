# Vigil

**A local-first Android focus and study-planning app.**

Vigil combines app restrictions, website controls, local activity records, a study planner and optional AI-assisted study reviews in a custom Jetpack Compose interface.

## What it includes

- **App tiers:** Free, Tier 1, Tier 2 and Tier 3 restrictions, with YouTube retained in Tier 3 as a whole-app backup.
- **YouTube content filter:** seeded Physics Wallah channel allowlist, gaming/entertainment channel disallowlist, title-based educational-vs-entertainment cues, and Shorts blocking when identifiable. Checks apply to visible feed and search content.
- **Website controls:** built-in blocked domains, user-added domains and an approved study-browser experience.
- **Local tracking:** app and website sessions are stored on-device in SQLite. The AI summary excludes sessions shorter than three minutes.
- **Study planner:** local tasks with subject, chapter, category, date, time, priority, status and optional test marks.
- **Pomodoro:** configurable focus and break timer.
- **AI Studio:** explicit Type 1 provider requests for revision priorities, follow-up practice plans and the AI Weekly Coach. Existing copy-to-clipboard prompt actions remain available.
- **Provider accounts:** up to 10 provider entries per workload type, with API keys encrypted using Android Keystore and omitted from settings exports.
- **Custom interface:** Jetpack Compose Atelier design with Paper and Espresso themes.

## AI workload types

| Type | Intended work |
|---|---|
| Type 1 | Planning, complex reasoning, revision priorities, follow-up practice and AI Weekly Coach |
| Type 2 | Routine summaries |
| Type 3 | Short notifications |

The three study-review features use Type 1. They send a request only after the user explicitly taps Generate. OpenAI-compatible chat-completions and Google Gemini generateContent endpoints are supported. A confirmed HTTP 429 quota/rate-limit response advances to the next configured Type 1 provider. No background AI upload occurs.

## Important limitations

- YouTube filtering reads accessible on-screen text. It is best-effort, not a network-level filter or official YouTube integration.
- If a blocked video appears among other results, Vigil may cover the whole YouTube screen rather than remove only that card.
- Channel matching depends on the channel name being visible; ambiguous titles are not automatically classified as entertainment.
- Restricted PiP/split-screen detection is best-effort and depends on Android/OEM Accessibility behaviour.
- App-open time is not proof of studying or learning. AI reports must distinguish recorded activity from interpretation.
- AI-generated plans are suggestions. They do not silently change restrictions or mark tasks complete.
- Accessibility access is powerful. Enable it only after reviewing the in-app explanation and Android's system disclosure.

## Build

- Android application ID: `com.devyash.studyapp`
- Minimum SDK: 26
- Target SDK: 35
- Java/Kotlin target: 17
- APK workflow: [Build Vigil APK](.github/workflows/build-apk.yml)
- Feature work: [PR #7](https://github.com/devyash-cb/studyapp/pull/7)

The APK is considered verified only when the Actions run for the latest PR head completes successfully and its artifact is available.
