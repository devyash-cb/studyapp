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
        { "name": "Provider A", "endpoint": "https://provider.example/v1", "model": "model-id" },
        { "name": "Another provider", "endpoint": "https://provider.example/v1", "model": "model-id" }
      ]
    },
    { "type": 2, "accounts": [] }
  ],
  "tierWindows": { "tier1Minutes": 10, "tier2Minutes": 10 },
  "focusTimer": { "focusMinutes": 25, "shortBreakMinutes": 5, "longBreakMinutes": 15 },
  "appTiers": [
    { "package": "com.example.app", "label": "Example", "tier": 1 }
  ],
  "frictionGate": { "layers": 3, "pauseSeconds": 10 },
  "dayConcludeMinute": 1350,
  "theme": "paper"
}
```

## Rules

- `version` must be `1`.
- Provider `type` is 1 (High) or 2 (Low). Each active tier supports up to 10 independent provider accounts. Every account has its own name, HTTPS endpoint, model ID and encrypted API key. Legacy imported type 3 entries are mapped into spare Low-tier slots.
- Up to 10 independent provider accounts per type are stored in fallback order. Each API key is encrypted individually with Android Keystore. Provider names, endpoints and model IDs are exported; API keys are intentionally omitted from exports/imports.
- AI Studio uses explicit, user-triggered HTTPS requests. High-tier requests use High accounts; Low-tier requests use Low accounts. Only confirmed HTTP 429 quota/rate-limit responses trigger fallback, and fallback never crosses tiers. No request is sent automatically or in the background. Imports restore provider metadata but require API keys to be entered again.
- Tier windows accept 5, 10, 30 or 60 minutes.
- Focus duration accepts 1–180 minutes; short break 1–60; long break 1–90.
- App tiers accept 0 (Free), 1, 2 or 3. YouTube remains Tier 3.
- Theme is `paper` or `espresso`.
- Planner/backlog tasks use the separate version 1 schema in `AI_BACKLOG_SCHEMA.md`.


## Workload routing for current AI features

- High (type 1): AI Study Planner, full AI Performance Analyst, AI Test Analyst, Weekly Coach, revision priorities, follow-up practice, deep Study Assistant mode and complex reasoning.
- Low (type 2): quick Study Assistant replies, Smart Focus Notifications, short tasks, daily summaries and chat summaries.
- Each tier supports up to 10 independent provider entries. Legacy type 3 entries are retained and mapped to spare Low-tier fallback slots.
- Use only providers whose terms permit this app and its intended age group. Other proprietary request formats are not assumed.
