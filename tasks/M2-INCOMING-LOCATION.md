# M2-INCOMING-LOCATION

- Milestone/status: M2 / IN_PROGRESS; implementation approved 2026-12-01 under ADR-084 (accepts/refines ADR-082); device/source-app acceptance pending.
- Objective: open an externally selected location directly in the embedded Google Maps widget's From → To confirmation; From is Current location, To is the resolved destination, and only Start requests a route and begins guidance after successful routing.
- Requirements: M2-NAV-001, M2-QA-001, M1-RIDE-001, M1-RIDE-002. User request dated 2026-11-23; incoming destination handling extends M2-NAV-001, rather than the outgoing Maps shortcut.
- Scope: Android ACTION_VIEW location intents and ACTION_SEND text shares; validated destination normalization; cold/warm Ride delivery; automatic Maps expansion; explicit Start; failure and active-route handling. Reuse registered google_maps renderer/controller and current location permission flow.
- Expected files: AndroidManifest.xml; new feature/ride/IncomingLocationActivity.kt and destination parser/resolver; RideActivity.kt, RideNavigationViewModel.kt, RideDashboard.kt, GoogleMapsController.kt; relevant strings/tests and reconciled PRD, architecture, capabilities, catalog, README, roadmap, traceability and session docs.
- Dependencies/approval: approved ADR-084 external entry point and transient Maps presentation; existing Navigation/Places SDK credentials, billing/network and precise foreground location. No new library, runtime permission, service or persisted layout/schema change proposed.
- Risks: Android defaults/package-targeted intents can bypass a chooser; Google-owned HTTPS links cannot be verified by Ridemode. Short links require bounded network resolution and some URLs do not identify a unique destination. Reject unsupported/ambiguous input instead of selecting the wrong place. Source-app/Android combinations require physical-device acceptance.

## Acceptance criteria

1. Ridemode is eligible for implicit supported geo/location Open with intents and text/plain Share; do not promise chooser visibility when the sender explicitly targets another app or Android defaults resolve the link elsewhere.
2. Validate action, payload length, encoding, coordinates and destination identity. Support geo coordinates/query, google.navigation destination and supported Google Maps search/directions URLs. Prefer explicit destination coordinates/Place ID; map viewport/route origin must never become To. Resolve address-only input to a unique place, or ask the user to select a result.
3. Common maps.app.goo.gl and legacy goo.gl/maps shares resolve through bounded HTTPS redirects restricted to recognized Maps hosts. Validate every hop; do not fetch arbitrary shared URLs. Offline/unresolvable/ambiguous inputs show actionable feedback and never start guidance.
4. Cold launch enters Ride directly and skips its decorative startup sequence. Existing Ride comes forward and receives the new request through onNewIntent. Select/expand an enabled visible Maps widget; if none exists, show the same widget as a session-only full-grid surface without changing saved pages. Returning to Grid before Start discards the transient draft; during guidance it collapses but preserves the temporary page for return until end/arrival and dismissal.
5. The confirmation shows Current location → resolved destination and Start. Imported route origins never override Current location. No route request, guidance start or fabricated location occurs before Start; normal SDK/permission/location/terms failures remain explicit.
6. A new destination never silently cancels active guidance. Confirm replacing the current trip before clearing it and presenting the new destination; dismissing preserves guidance. Deliveries and asynchronous callbacks cannot overwrite a newer request or duplicate a consumed request after recreation.
7. JVM tests cover supported/malformed/ambiguous inputs, coordinate boundaries, destination versus origin/viewport, redirect restrictions and stale results. Instrumentation covers cold/warm intent delivery, recreation and manifest eligibility. Physical-device checks cover WhatsApp/location apps, Share/Open with, defaults, no saved map, existing navigation, denied location, offline, PiP and successful Start/arrival/end.

## Verification plan

- `JAVA_HOME='/Applications/Android Studio.app/Contents/jbr/Contents/Home' ./gradlew --offline --no-daemon --max-workers=1 :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug`
- `bash scripts/verify-docs.sh` and `git diff --check`.
- Real-device source-app and SDK navigation acceptance is mandatory; APK compilation alone does not complete the task.
- Proposal run (2026-11-23): application implementation and feature/device behavior NOT VERIFIED. Existing uncommitted work preserved.

## Implementation — 2026-12-01

- Added exported validating entry with map-specific VIEW filters and text/plain SEND; private Ride receives cold/warm requests and skips intro. Android/source defaults still decide chooser visibility.
- Pure parser rejects invalid/ambiguous coordinates, duplicate parameters, multiple links and unsupported hosts; explicit destination wins over origin/viewport. Bounded HTTPS redirect resolver never fetches arbitrary hosts or parses arbitrary HTML.
- Retained ViewModel resolves Places before modifying an active route; address shares require candidate selection using existing India filtering. Saved input restores only a draft; cancellation/generation and UUID checks suppress stale/duplicate delivery. Timeouts produce retry/search feedback.
- Reuse existing Maps confirmation/controller and Start-only route entry. Active navigation needs timed replacement confirmation; failed cleanup prevents import. Session-only virtual Maps page preserves saved layouts and remains available during guidance.
- Verification results are recorded in SESSION_STATE. Actual WhatsApp/Messages chooser/default behavior, live short links/Places, active-route replacement, PiP and successful Start/arrival/end remain acceptance gates until exercised on a real device.

## Verification update — 2026-12-01

- User-supplied WhatsApp short link resolves to path-encoded search coordinates. Added this format and a JVM regression; real phone resolver reaches SELECTED without requesting a route.
- First successful full build: 84 JVM tests/lint/APKs. Later 85 JVM tests plus lint/APKs pass with --max-workers=1, avoiding a lint/Kapt generated-stub race. Seven real-device intake tests pass, plus three existing native startup/recreation regressions.
- Visual ACTION_VIEW import opens the correct Current location → coordinates → Start review. User personally acknowledged the SDK first-use data notice. Explicit Start successfully created a live route; timed replacement prompt and confirmed replacement back to review were inspected. No second route auto-started; test guidance was stopped.
- Task-reused original-action intake additionally hardened; final rebuilt test results recorded in SESSION_STATE. Captures stay in /private/tmp because they contain local location data.
- Remaining device matrix: actual WhatsApp/Messages chooser/default UI, broad live address/place formats, denied/approximate/offline intake, incoming delivery from PiP, and physical arrival. Task remains IN_PROGRESS until these acceptance gates are complete.

- Final provider check: explicit address share returns Places REQUEST_DENIED (9011). Authorization/setup feedback is implemented and exercised; successful address/Place-ID lookup needs Google Cloud API enablement/key-restriction review. No cloud settings or credentials changed. Coordinate links and the supplied short link work independently of Places lookup.

- Final checks: 85 JVM tests/lint/debug and test APKs pass, exit 0; final 12-test Pixel 8a suite passes in 22.311s, exit 0. Docs validator and diff whitespace check pass. Final app installed with data preserved, no active test guidance.
