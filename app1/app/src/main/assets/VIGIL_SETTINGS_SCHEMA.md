# Vigil Settings JSON — version 1

Settings import/export is local and versioned. Provider API keys are never exported and must be entered again after restoring provider metadata.

## Example

```json
{
  "version": 1,
  "profile": { "name": "Student" },
  "providers": [
    { "type": 1, "accounts": [{ "name": "High provider", "endpoint": "https://provider.example/v1", "model": "model-id" }] },
    { "type": 2, "accounts": [{ "name": "Low provider", "endpoint": "https://provider.example/v1", "model": "model-id" }] }
  ],
  "tierWindows": { "tier1Minutes": 10, "tier2Minutes": 10 },
  "focusTimer": { "focusMinutes": 25, "shortBreakMinutes": 5, "longBreakMinutes": 15 },
  "appTiers": [{ "package": "com.example.app", "label": "Example", "tier": 1 }],
  "frictionGate": { "layers": 3, "pauseSeconds": 10 },
  "dayConcludeMinute": 1350,
  "theme": "paper"
}
```

## Fields

- `version`: required integer 1.
- `profile.name`: optional profile display name.
- `providers`: High type 1 and Low type 2. Up to 10 account entries per active tier; each entry has name, HTTPS endpoint and model. API key is deliberately omitted.
- Legacy provider type 3 is accepted on import and mapped to spare Low-tier fallback capacity.
- `tierWindows`: configured Tier 1/Tier 2 duration minutes.
- `focusTimer`: focus, short-break and long-break durations.
- `appTiers`: package, display label and tier 0–3. YouTube remains Tier 3 as a fallback policy.
- `frictionGate`: number of gate layers and pause seconds.
- `dayConcludeMinute`: local minute after midnight, 0–1439; controls the logical day and rollover.
- `theme`: `paper` or `espresso`.

## Security and compatibility

- API keys are encrypted at rest with Android Keystore; exports include provider metadata only.
- Imported provider metadata does not restore credentials. Enter keys locally in Settings.
- High requests use High accounts; Low requests use Low accounts. Quota/rate-limit fallback stays within the same tier.
- Planner task JSON and syllabus progress JSON are separate contracts; see `AI_BACKLOG_SCHEMA.md` and `AI_SYLLABUS_PROGRESS_SCHEMA.md`.
- Use providers whose terms permit this app and its intended audience. Never place credentials in source control.
