# Report Metrics Reference

- Task completion percentage = completed tasks / eligible planned tasks only when the denominator is non-zero. Use completion timestamps when present; if a completion timestamp is missing, state that the exact completion day is unknown.
- Overdue tasks are unfinished tasks whose planned date has passed under the app's logical-day rules.
- Rollovers count unfinished tasks copied into a later logical day; rollover is not task completion.
- Study time comes from recorded focus sessions and explicit logged minutes, not app-open duration.
- Break metrics are separate: total recorded break seconds, planned break seconds, unplanned excess break seconds and unexpected break seconds. Do not add unexpected seconds again to total break seconds.
- App usage totals are grouped by launchable app. Website/domain totals are a nested browser breakdown; never add website totals to browser app totals.
- Usage records describe device activity, not study or attention quality. Correlation with task completion or test performance is not proof of causation.
- Question accuracy = correct / (correct + incorrect), when attempted-question counts are supplied and denominator is non-zero. Skipped questions remain separate from incorrect questions.
- Syllabus chapter status, topic component progress and explicit backlog items are separate measures. Backlog is unfinished work, not completed syllabus.
- Always state the logical period and denominators where available. Distinguish measured values, interpretations, missing data and recommendations.
