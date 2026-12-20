# YouTube study-content policy

## Product intent

The in-app Study Browser is a focused YouTube study-video surface, not a replacement for Chrome. Chrome or another normal browser remains the user's general-purpose browser. Vigil's browser exposes approved study destinations and supports direct YouTube video links.

## Browser policy

- Built-in study domains are available in the site selector.
- Users may add or remove custom approved domains.
- The browser URL/navigation is checked against the site policy.
- Direct YouTube watch links are supported.
- Shorts paths and obvious non-study/entertainment content are targeted by URL and visible-text heuristics.
- The browser can show a loading state while a page is being requested; the actual video page is the content area.

## YouTube content classification

The Accessibility service and browser page script use visible URL, title, labels and accessible text when available:
- Recognized Shorts surfaces are targeted for blocking/removal.
- Explicitly disallowed channel cues take precedence over allowlisted channels.
- Seeded Physics Wallah ecosystem channels are allowlisted, including JEE Wallah, NEET Wallah, PW Foundation, PW Skills and regional/exam-specific channels.
- Seeded gaming/entertainment channel cues are disallowed; user-configured channel names may extend the policy.
- Educational title cues are used to identify likely study videos.
- Strong entertainment/game cues are used to reject likely distractions.
- Unknown or ambiguous titles are not guaranteed to be classified correctly.

## Important limitations

This is best-effort UI filtering, not a network-level content filter or a verified semantic classifier:
- YouTube's internal interface changes frequently.
- Page scripts and Android Accessibility may see different content.
- Channel matching is name/text-based, not verified channel-ID matching.
- A video card may render before an accessibility event is received.
- The app cannot guarantee removal of every Shorts entry or non-educational recommendation.
- Some legitimate lessons may be hidden if their titles lack recognizable educational cues.
- PiP, autoplay and playback behaviour depend on YouTube and Android versions.
- Keep the Tier 3 YouTube app restriction as the separate whole-app fallback; browser filtering does not replace it.

## Privacy

Visible text is used locally for policy decisions. Raw YouTube page text is not intended to be saved in the usage database or included in AI prompts. Aggregated app/site session information follows the app's separate usage-reporting policy.
