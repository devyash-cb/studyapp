# Vigil Settings JSON — Version 1

Settings export/import is local and versioned. API keys are never exported.

```json
{
  "version": 1,
  "profile": { "name": "Student" },
  "providers": [
    { "type": 1, "endpoint": "https://api.openai.com/v1", "model": "provider-model-id" },
    { "type": 2, "endpoint": "https://generativelanguage.googleapis.com/v1beta", "model": "provider-model-id" },
    { "type": 3, "endpoint": "https://api.groq.com/openai/v1", "model": "provider-model-id" }
  ],
  "tierWindows": { "tier1Minutes": 10, "tier2Minutes": 10 },
  "focusTimer": { "focusMinutes": 25, "shortBreakMinutes": 5, "longBreakMinutes": 15 },
  "appTiers": [
    { "package": "com.example.app", "label": "Example", "tier": 1 }
  ],
  "theme": "paper"
}
```

## Rules

- `version` must be `1`.
- Provider `type` is 1, 2 or 3. Provider endpoints and model IDs are configurable.
- Up to 10 API keys per provider type are stored in user-defined fallback order and encrypted individually with Android Keystore. API keys are intentionally omitted from exports/imports.
- The request-routing helper advances to the next key only when a provider executor reports a confirmed quota/rate-limit failure. Live provider requests are still disabled in this stage, so automatic network retries are not active until that executor is connected.
- Tier windows accept 5, 10, 30 or 60 minutes.
- Focus duration accepts 1–180 minutes; short break 1–60; long break 1–90.
- App tiers accept 0 (Free), 1, 2 or 3. YouTube remains Tier 3.
- Theme is `paper` or `espresso`.
- Planner/backlog tasks use the separate version 1 schema in `AI_BACKLOG_SCHEMA.md`.
