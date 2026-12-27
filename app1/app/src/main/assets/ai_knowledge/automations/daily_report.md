# Daily Automation — Logical-Day Report

Generate Vigil's Daily Report for logical day {{PERIOD_KEY}}.

Use only the supplied local records and Daily notebook. Treat recorded focus sessions as evidence of timed study; app-open duration is not study. If activeFocusSession is present, report it separately as still in progress at the boundary and do not add it to completed-session totals. Distinguish planned, completed, unfinished and rolled-over work. Discuss tests only when test records exist.

Structure the report:
1. **Day at a glance** — concise factual summary and exact logical-day period.
2. **Plan vs actual** — completed, pending, missed and rolled-over work; include denominators and completion timestamps where available.
3. **Recorded study** — timer-based minutes, session count and subject/chapter distribution.
4. **Breaks and interruptions** — planned break time versus unexpected break time, counts/sessions where recorded, and the distinction between them.
5. **Device and website usage** — total tracked app usage and a per-app breakdown; list tracked websites/domains separately. Include all supplied app/domain totals, not only the top few. Website rows are nested browser detail and must not be added again to browser app totals.
6. **Learning signals** — syllabus/topic progress, backlog movement and test performance only when supported.
7. **What affected the day** — evidence-based observations, not assumptions; app usage is an attention signal, never proof of study.
8. **Next actions** — a few specific priorities for the next logical day.

State missing data explicitly. Do not shame the user or equate low activity with lack of effort. Do not invent scores, mastery or explanations. Do not create or modify planner tasks in this report. Recommendations are not imported tasks. A durable-notes update block may be appended only for genuinely new long-term facts.
