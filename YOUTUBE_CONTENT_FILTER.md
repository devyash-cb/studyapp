# YouTube Content Filter

## Purpose
Keep YouTube in Tier 3 as a whole-app backup while applying a second, content-aware policy whenever YouTube is accessible.

## Rules
1. Shorts are blocked when visible accessibility content provides a strong Shorts signal (for example a Shorts URL, hashtag or identifiable Shorts player metadata).
2. An explicitly disallowed channel takes precedence over an allowed channel.
3. Seeded Physics Wallah ecosystem channels are allowlisted, including JEE Wallah, NEET Wallah, PW Foundation, PW Skills and regional/exam-specific PW channels.
4. Seeded gaming channels are disallowed. Users can add channel names in Settings.
5. Clear entertainment cues in visible titles are blocked unless educational cues are also present.
6. Unknown or ambiguous titles are not guessed to be entertainment.

## Matching and limitations
- The Accessibility service inspects accessible text, content descriptions and scroll/content-change events inside the YouTube package.
- The same visible-text policy is evaluated on feeds and search results.
- Channel matching requires the channel name to be exposed in accessible text. It is a name-based heuristic, not a verified YouTube channel-ID lookup.
- If a blocked title is present, the current blocker may cover the entire screen. Vigil cannot reliably remove individual cards from YouTube's private interface.
- Content can appear before the Accessibility service receives the corresponding event. This is not guaranteed pre-render filtering.
- YouTube UI changes, hidden labels, language differences and ambiguous titles can cause misses or false positives.
- The whole-app Tier 3 restriction remains the fallback if selective checks are bypassed or inaccessible.

## Privacy
The filter reads accessible on-screen text for a local blocking decision. Raw YouTube page text is not added to the usage database or sent to an AI provider.
