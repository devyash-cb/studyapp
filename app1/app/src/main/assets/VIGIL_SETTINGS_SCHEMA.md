# Vigil Settings JSON — Version 1

Settings export/import is local and versioned. API keys are never exported.

```json
{
  "version": 1,
  "profile": { "name": "Student" },
  "providers": [
    {
      "type": 1,
      "accounts": [
        { "name": "OpenAI", "endpoint": "https://api.openai.com/v1", "model": "model-id" },
        { "name": "Another provider", "endpoint": "https://provider.example/v1", "model": "model-id" }
      ]
    },
    { "type": 2, "accounts": [] },
    { "type": 3, "accounts": [] }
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
- Provider `type` is 1, 2 or 3. Each type supports up to 10 independent provider accounts. Every account has its own name, endpoint, model ID and encrypted API key.
- Up to 10 independent provider accounts per type are stored in fallback order. Each API key is encrypted individually with Android Keystore. Provider names, endpoints and model IDs are exported; API keys are intentionally omitted from exports/imports.
- AI Studio uses explicit, user-triggered HTTPS requests for supported OpenAI-compatible and Gemini endpoints. Type 1 requests use saved Type 1 accounts in order; only HTTP 429 quota/rate-limit responses trigger fallback. No request is sent automatically or in the background. Imports restore provider metadata but require API keys to be entered again.
- Tier windows accept 5, 10, 30 or 60 minutes.
- Focus duration accepts 1–180 minutes; short break 1–60; long break 1–90.
- App tiers accept 0 (Free), 1, 2 or 3. YouTube remains Tier 3.
- Theme is `paper` or `espresso`.
- Planner/backlog tasks use the separate version 1 schema in `AI_BACKLOG_SCHEMA.md`.


## Workload routing for current AI features

- Type 1: planning, complex reasoning, revision priorities, follow-up practice and AI Weekly Coach.
- Type 2: routine summaries.
- Type 3: short notifications.
- The three new study features use Type 1. Each provider entry must have a name, HTTPS endpoint, model ID and API key.
- Supported request formats: OpenAI-compatible chat-completions endpoints and Google Gemini generateContent endpoints. Other proprietary formats are not assumed.
