# Syllabus Progress JSON v1
Return a JSON object with:
{"schema":"vigil.syllabus-progress.v1","chapters":[{"subject":"...","chapter":"...","status":"learning"}],"topics":[{"subject":"...","chapter":"...","topic":"...","progress":{"lecture":"done","notes":"backlog","practice":"not_started","chapter_test":"not_started","revision":"not_started","mastery":"not_started"}}]}
Chapter status: not_started, learning, revision, mastered.
Each progress component: not_started, done, backlog.
Root arrays optional; max 300 chapters and 5,000 topics. Match by exact subject + chapter + topic. Never mark done without explicit user evidence. Missing component fields default to not_started during app validation. This is a proposed update and requires preview and explicit user application.
