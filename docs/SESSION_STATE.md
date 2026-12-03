# Session state

- Timestamp: 2026-12-01 18:56 IST (Asia/Kolkata).
- Current task/milestone: M2-INCOMING-LOCATION / M2; IN_PROGRESS; implementation and build/device intake checks pass; provider setup and remaining source-app acceptance open.
- Git branch/head: main / ba65a50. Existing uncommitted source/docs/tests and baseline profiles preserved; no commit/push.
- Scope/requirements: M2-NAV-001, M2-QA-001, M1-RIDE-001, M1-RIDE-002. Implement the approved full incoming-location plan; ADR-084 accepts/refines ADR-082 without rewriting its proposal.
- Changed files this run: AndroidManifest.xml; IncomingLocationActivity.kt, IncomingLocationParser.kt, IncomingLocationResolver.kt, IncomingPlaces.kt, IncomingLocationUi.kt; RideActivity.kt, RideNavigationViewModel.kt, RideViewModel.kt, RideDashboard.kt, GoogleMapsController.kt; strings.xml; IncomingLocationParserTest.kt, IncomingLocationResolverTest.kt, IncomingLocationIntegrationTest.kt; tasks/M2-INCOMING-LOCATION.md; README and affected docs below.
- Implemented behavior: bounded VIEW/SEND boundary, allowlisted HTTPS redirects, explicit address/place selection, cold/warm retained delivery, UUID/generation stale suppression, safe pending-draft restoration, existing Start-only destination confirmation, timed active-route replacement, temporary registered Maps page without saved-layout writes. Wait for initial Room layout emission before choosing Maps, including empty layouts. Incoming intake wakes/suspends saver and skips intro. No new permission/dependency/service/schema/config/widget type.
- Build verification: sandbox Gradle exit 1 (external cache lock denied), authorized compile exit 0. Final `JAVA_HOME='/Applications/Android Studio.app/Contents/jbr/Contents/Home' ./gradlew --offline --no-daemon --max-workers=1 :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug` exit 0, 1m4s/94 tasks; 85 JVM tests, zero failures/errors; lint/debug/test APK pass. Intermediate timeout-guard/test-lifecycle compile errors were corrected. Parallel lint/Kapt runs failed on missing generated stubs; sequential worker verification passes. No dependency/toolchain changes. Existing SDK/deprecation/kapt warnings remain.
- Static/docs checks: `git diff --check` exit 0; `bash scripts/verify-docs.sh` exit 0 (24 files, 27 IDs, 12 types, JSON/links). Initial supplemental traceability-table shape was corrected into canonical rows. Final rerun follows documentation completion.
- Device setup: sandbox adb exit 1 (daemon socket denied); authorized adb devices/install -r commands exit 0, connected Pixel 8a; app and test APK updates preserved data. No uninstall, reset or permission grant. First wireless run interrupted exit 255 and test intent matching corrected; subsequent seven-test intake suite passed, 6.383s; three existing native-map/recreation tests passed, 16.821s. Task-reuse combined 11-test run passed in 22.164s; final 12-test suite adds address failure recovery and passes, 22.311s, `OK (12 tests)`, exit 0. Exact device command: `adb shell am instrument -w -e class com.kapav.ridemode.IncomingLocationIntegrationTest,com.kapav.ridemode.IdleMapStartupTest,com.kapav.ridemode.RideNavigationRecreationTest -e incomingLink <user-supplied Maps short link> com.kapav.ridemode.test/androidx.test.runner.AndroidJUnitRunner`. Actual URL kept in private temporary test log, not repeated in docs.
- Real-device behavior: supplied WhatsApp short link resolved successfully on phone to an explicit coordinate review with no route; cold/warm SEND/VIEW and recreation, pending-draft restoration, duplicate/stale/cancel handling, hidden/disabled Maps fallback and manifest eligibility passed. Visual review readable in existing theme. Explicit Start successfully created live SDK guidance after user personally acknowledged Google Navigation's first-use data notice. Distinct incoming geo intent showed five-second replacement confirmation; timeout preserved current guidance; confirmed replacement stopped old guidance and returned to SELECTED review without requesting another route. Test guidance is stopped. Location-bearing screenshots/logs stay in /private/tmp, not repository.
- Provider finding: explicit shared public-landmark address lookup returns Places REQUEST_DENIED, status 9011 (sanitized log only; both key config entries are nonempty). IncomingPlaces now distinguishes authorization/setup, quota/billing, network and lookup failures without exposing keys or raw payloads. No Google Cloud settings, keys or permissions were changed. Candidate/Place-ID success remains blocked on checking API enablement/key restrictions; the app offers retry/search/cancel and never guesses a destination.
- Limitations/next action: check Google Cloud Places API (New) enablement and Android key restrictions for the installed signing certificate; then verify successful address/Place-ID selection. Actual WhatsApp/Messages tap/Share chooser/default UI, denied/approximate/offline/PiP intake and physical arrival remain NOT VERIFIED. Complete these acceptance gates before DONE; task stays IN_PROGRESS. Final installed state is destination review with test guidance stopped.

## Latest mutating run: 2026-12-01 Incoming location implementation

- README.md: supported incoming flow, prerequisites, network use, chooser/device limitations and latest successful build reconciled.
- docs/DECISIONS.md: ADR-084 records user approval and implementation details; prior ADR-082 proposal retained unchanged.
- docs/ROADMAP.md: M2-INCOMING-LOCATION IN_PROGRESS with approval fulfilled and device gates open.
- docs/SESSION_STATE.md: scope, changes, checks, limitations and next action recorded; prior history retained below.
- docs/TRACEABILITY.md: canonical M2-NAV-001/M2-QA-001/M1-RIDE-001/M1-RIDE-002 rows map intake code and tests.
- Other docs/config: PRD, ARCHITECTURE, ANDROID_CAPABILITIES, DESIGN_SYSTEM and WIDGET_CATALOG reconciled. config/ride-defaults.json, design-tokens.json, widget-catalog.json and feature-flags.json checked 2026-12-01, unchanged this run; permissions, dependencies, schema and registry unchanged.


## Prior session snapshot (preserved 2026-12-01)

- Timestamp: 2026-11-23 10:36 IST (Asia/Kolkata).
- Current task/milestone: M2-IDLE-MAP-STARTUP / M2; IN_PROGRESS; native SDK device regression passed, actual dashboard page-switch checks pending device availability.
- Git branch/head: main / ba65a50. Prior source/docs/tests and release baseline-profile edits preserved; no commit/push.
- Scope/requirements: M2-NAV-001, M2-QA-001, M1-RIDE-002; user authorizes fixing fresh-idle native-map presentation/driving notification and verification. Incoming-location ADR-082 remains Proposed, unimplemented.
- Changed files this run: GoogleMapsWidget.kt, GoogleMapsController.kt, new IdleMapStartupTest.kt, tasks/M2-IDLE-MAP-STARTUP.md, README.md, docs/DECISIONS.md, PRD.md, ARCHITECTURE.md, ANDROID_CAPABILITIES.md, WIDGET_CATALOG.md, ROADMAP.md, TRACEABILITY.md and SESSION_STATE.md.
- Finding/fix: SDK 6.3.3 distinguishes pre-ready property from a queued mode request. Explicitly attach/queue desired mode before onCreate, always submit it, reconcile at readiness and guarded asynchronous UI callbacks. Preserve camera/browsing and Start-only routes; do not acquire a Navigator just for idle cleanup. ADR-083 records the delegated lifecycle correction.
- Build checks: sandbox attempt exit 1 (Gradle cache lock denied); authorized `JAVA_HOME='/Applications/Android Studio.app/Contents/jbr/Contents/Home' ./gradlew --offline --no-daemon :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleDebugAndroidTest` exit 0, 59s/94 tasks; final callback-hardening recheck exit 0, 52s/94 tasks, 70 JVM tests with zero failures/errors; lint, debug and device-test APKs pass. Final test-only stale-view isolation APK rebuild exit 0, 13s/57 tasks. Existing SDK/deprecation/kapt warnings remain.
- Device evidence: initial sandbox adb exit 1 (daemon socket denied); authorized adb devices exit 0, connected Pixel 8a. Baseline idle screenshot inspected locally and filtered Ridemode notification dump confirms Driving with Google Maps, category navigation/channel 1_foreground_1/id 1001. This id collides with Ride's status id. No active route was visible. Captures contain local location data and remain in /private/tmp only.
- Device setup: initial debug update exit 1 INSTALL_FAILED_UPDATE_INCOMPATIBLE. User then explicitly authorized uninstall/fresh install; uninstall and fixed debug/test APK installations exit 0. Existing app data reset with that authorization. Precise foreground location and notifications are enabled; no new manifest permission introduced.
- Device checks: `adb shell am instrument -w -e class com.kapav.ridemode.IdleMapStartupTest,com.kapav.ridemode.RideNavigationRecreationTest com.kapav.ridemode.test/androidx.test.runner.AndroidJUnitRunner` exit 0, OK (3 tests), 13.812s on Pixel 8a. Three native initialization/retained-view recreation cycles never enabled navigation UI, never posted category=navigation notifications, and retained active_ride notification; stale-view callbacks ignored. Existing Activity recreation and background notification-End cases passed. No destination/route started by these tests.
- Next action: finish actual fresh Ride/dashboard page-switch and active-guidance checks when the phone is free. Device switched away from app during manual checking; coordination requested, further UI interaction paused. `bash scripts/verify-docs.sh` exit 0 (24 files, 27 IDs, 12 types, JSON/links); `git diff --check` exit 0.

## Latest mutating run: 2026-11-23 10:36 IST Idle native-map startup repair

- README.md: idle initialization description reconciled; last build/device result being updated for this run.
- docs/DECISIONS.md: ADR-083 appended/indexed; prior entries and pending ADR-082 retained.
- docs/ROADMAP.md: M2-IDLE-MAP-STARTUP IN_PROGRESS with device gate.
- docs/SESSION_STATE.md: authorization, branch/head, changes, cause, build and baseline device evidence, signing blocker and next action recorded.
- docs/TRACEABILITY.md: M2-NAV-001/M2-QA-001/M1-RIDE-002 mapped to implementation and passing real-SDK device regression; full dashboard/active-route acceptance remains open.
- Other docs/config: PRD/ARCHITECTURE/ANDROID_CAPABILITIES/WIDGET_CATALOG reconciled; DESIGN_SYSTEM, config/design-tokens.json, config/widget-catalog.json, config/ride-defaults.json, feature flags, registry, permissions/manifest, dependencies, schema and key ownership checked 2026-11-23, unchanged this run.

## Prior session snapshot (preserved 2026-11-23)

- Timestamp: 2026-11-23 10:18 IST (Asia/Kolkata).
- Current task/milestone: M2-INCOMING-LOCATION / M2; TODO pending proposed ADR-082 approval.
- Git branch/head: main / ba65a50. All prior uncommitted source/docs/tests and release baseline profile changes preserved; no commit/push.
- Scope/requirements: M2-NAV-001, M2-QA-001, M1-RIDE-001, M1-RIDE-002; review external location intake and prepare bounded implementation proposal.
- Changed files this run: tasks/M2-INCOMING-LOCATION.md, docs/DECISIONS.md, docs/ROADMAP.md, docs/SESSION_STATE.md. Application code unchanged this run.
- Verified findings: current manifest has no incoming location/share filters; private singleTask RideActivity has no onNewIntent handler; GoogleMapsController separates selected destination and explicit Start route request. Proposed intake reuses that flow. Official Android/Google contracts checked for map intents, Maps URL parameters and Android 12+ web-link defaults.
- Decision/blocker: ADR-082 remains Proposed. Repository rule 2 requires approval of the new exported entry point and transient Maps presentation before implementation.
- Checks: `bash scripts/verify-docs.sh` exit 0 (24 required files, 27 requirement IDs, 12 widget types, JSON and links); `git diff --check` exit 0. Application/build/device feature checks NOT VERIFIED; no feature code implemented.
- Next action: approve ADR-082, implement tasks/M2-INCOMING-LOCATION.md, then run JVM/lint/APK/docs checks and physical-device source-app/navigation acceptance.

## Latest mutating run: 2026-11-23 10:18 IST Incoming location proposal

- README.md: checked 2026-11-23, unchanged; feature remains unimplemented, existing build evidence retained.
- docs/DECISIONS.md: ADR-082 appended/indexed as Proposed; accepted entries unchanged.
- docs/ROADMAP.md: M2-INCOMING-LOCATION added TODO with approval dependency and verification gate.
- docs/SESSION_STATE.md: proposal scope, Git state, findings, approval dependency and next action recorded.
- docs/TRACEABILITY.md: checked 2026-11-23, unchanged; no relevant code changed and no implementation evidence to map. Proposed existing requirement IDs listed in task/ADR.
- Other docs/config: PRD request captured in bounded task pending ADR approval; architecture/capabilities/catalog/design/config contracts unchanged by this documentation-only proposal.

## Prior session snapshot (preserved 2026-11-23)

- Timestamp: 2026-11-22 21:46 IST (Asia/Kolkata)
- Current task/milestone: M1-CALL-END-PIP / M1 continuity repair, related M2-QA-001; IN_PROGRESS pending physical-device acceptance.
- Git branch/head: main / ba65a50. Prior uncommitted theme/map/permission/widget/docs and release baseline profiles preserved; no commit/push.
- Scope/requirements: M1-RIDE-002, M1-QA-001, M2-QA-001. Stop broad system PiP requests from manually minimizing Ride; preserve intentional Home minimization. Existing platform APIs only; no permission, dependency, manifest, phone-state observer, service, storage, widget/navigation logic or architecture owner change.
- Changed files this run: RideActivity.kt, new RidePipPolicy.kt and RidePipPolicyTest.kt, tasks/M1-CALL-END-PIP.md, README.md, docs/DECISIONS.md, PRD.md, ARCHITECTURE.md, ANDROID_CAPABILITIES.md, DESIGN_SYSTEM.md, ROADMAP.md, TRACEABILITY.md and SESSION_STATE.md. Duplicate SideEffect import removed mechanically in the touched Activity.
- Finding/behavior: Ride previously manually entered PiP unconditionally on generic system requests, independent of foreground/lifecycle state. API 31+ now uses platform automatic entry at create/resume, disables eligibility onStop, and acknowledges generic requests without manual entry. API 26–30 explicit user-leave entry requires active/resumed/focused, non-PiP/non-finishing/non-recreating Ride and a capable device. Legacy entry failure is logged. Existing 16:9/non-seamless-resize, notification and native call ownership retained.
- Decision: ADR-081 records delegated lifecycle/PiP correction, refining ADR-007. Exact real call-end callback sequence remains unconfirmed.
- Checks: `JAVA_HOME='/Applications/Android Studio.app/Contents/jbr/Contents/Home' ./gradlew --offline --no-daemon :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleDebugAndroidTest` initial exit 1: unit tests/APKs passed, lint reported four NewApi errors because custom capability helper did not expose the API guard; corrected with explicit lexical SDK guards. Final verification: exit 0, 1m 2s/94 tasks; 70 JVM tests with zero failures/errors/skips, lint and debug/device-test APK builds pass. `bash scripts/verify-docs.sh` and `git diff --check` exit 0.
- Device diagnostics: initial sandbox adb devices attempt exit 1 (daemon listener permission); authorized retry exit 0, empty device list. No phone connected, no call made, no install/route/session manipulation. Phone call-end behavior and Home/Recents regressions NOT VERIFIED; instrumentation APK compiled only.
- Limitations: modern platform/OEM PiP transitions and legacy focus ordering need actual devices. The change removes app-driven broad-request shrink; it does not suppress native call UI or forcibly bring Ride foreground.
- Next action: real-device local/remote background call-end, Home/Recents during/after a call, existing PiP/background Ride, notification Open/End, denied PiP and active-route regression from tasks/M1-CALL-END-PIP.md.

## Latest mutating run: 2026-11-22 21:46 IST Call-end PiP entry correction

- README.md: implemented PiP entry behavior/current verification and phone limitations reconciled.
- docs/DECISIONS.md: ADR-081 appended/indexed, prior accepted bodies immutable.
- docs/ROADMAP.md: new M1-CALL-END-PIP IN_PROGRESS; physical acceptance remains open.
- docs/SESSION_STATE.md: branch/head/files/results/diagnostics/limitations/next action recorded.
- docs/TRACEABILITY.md: M1-RIDE-002/M1-QA-001/M2-QA-001 mapped to Activity/policy/tests/task. M1-RIDE-002 reopened IN_PROGRESS for regression acceptance; earlier PiP evidence retained.
- Other docs/config: PRD, ARCHITECTURE, ANDROID_CAPABILITIES and DESIGN_SYSTEM reconciled. WIDGET_CATALOG, widget registry/catalog, design tokens, ride defaults, feature flags, permissions/manifest/dependencies, Room schema and key ownership checked 2026-11-22, unchanged this run.

## Prior session snapshot (preserved 2026-11-22)

- Timestamp: 2026-11-22 21:35 IST (Asia/Kolkata)
- Current task/milestone: M2-IDLE-MAP-BROWSING / M2; IN_PROGRESS pending physical-device acceptance.
- Git branch/head: main / ba65a50. Prior uncommitted feature/theme/docs/release baseline-profile work preserved. No commit/push.
- Scope/requirements: M2-NAV-001, M2-QA-001. Idle launch follows; camera gestures pause; explicit GPS/recenter resumes; lifecycle/search/attachment restoration respects browsing. Existing native SDK/LocationManager only; no dependency, permission, service, architecture owner, schema or setting change.
- Changed files this run: GoogleMapsController.kt, IdleMapLocationPolicy.kt, IdleMapLocationPolicyTest.kt, new tasks/M2-IDLE-MAP-BROWSING.md, tasks/M2-RIDE-FIELD-FEEDBACK.md, README.md; docs/DECISIONS.md, PRD.md, ROADMAP.md, ARCHITECTURE.md, DESIGN_SYSTEM.md, WIDGET_CATALOG.md, ANDROID_CAPABILITIES.md, TRACEABILITY.md and SESSION_STATE.md.
- Behavior: controller-owned IdleMapTracking initially follows; current-map IDLE REASON_GESTURE callback switches to browsing and cancels/invalidate location callbacks/timeouts without moving the camera. Only public GPS/recenter reenables following. Internal attach/resume/search/return-to-idle uses startIdleFollowing with the retained choice; every fix also checks that choice plus existing generation/lifecycle/map/permission guards. Detach clears the camera listener. Active navigation and other widgets unchanged.
- Decision: user-delegated ADR-080 supersedes unconditional idle follow restoration from ADR-074. Prior ADR bodies preserved. Fresh controller follows; same-controller browsing survives ordinary view/lifecycle changes without a new persisted preference.
- Checks: `JAVA_HOME='/Applications/Android Studio.app/Contents/jbr/Contents/Home' ./gradlew --offline --no-daemon :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleDebugAndroidTest` exit 0, 1m 6s, 94 tasks; 66 JVM tests, zero failures/errors/skips, lint, debug/device-test APK builds pass. Existing SDK namespace, deprecated NETWORK_ERROR and processor warnings remain. `bash scripts/verify-docs.sh` exit 0 (24 files, 27 PRD IDs, 12 widget types/JSON/links); `git diff --check` exit 0.
- Limitations: device tests compiled only; phone gesture delivery, live movement, pause/resume/recreation, permission recovery and active-route regression NOT VERIFIED. No installation, real calls or route/session manipulation this run. Task stays IN_PROGRESS.
- Next action: phone acceptance from tasks/M2-IDLE-MAP-BROWSING.md, including repeated compact/expanded browse → GPS → browse cycles and lifecycle/active-navigation regression.

## Latest mutating run: 2026-11-22 21:35 IST Idle-map browse and GPS follow

- README.md: implemented idle browse/GPS behavior, last build and device limitations reconciled.
- docs/DECISIONS.md: ADR-080 appended/indexed for delegated follow-intent/camera-listener choice; earlier entries immutable.
- docs/ROADMAP.md: M2-IDLE-MAP-BROWSING IN_PROGRESS with full automated evidence and open physical gate.
- docs/SESSION_STATE.md: branch/head/files/results/limitations/next action reconciled.
- docs/TRACEABILITY.md: M2-NAV-001/M2-QA-001 mapped to controller/policy/tests/task and open phone acceptance.
- Other docs/config: PRD, ARCHITECTURE, DESIGN_SYSTEM, WIDGET_CATALOG, ANDROID_CAPABILITIES and prior field-feedback task reconciled. config widget catalog/registry, design tokens, ride defaults, feature flags, manifest/dependencies, Room schema and key ownership checked 2026-11-22 and unchanged this run; only existing idle camera interaction changes.

## Prior session snapshot (preserved 2026-11-22)

- Timestamp: 2026-11-22 12:18 IST (Asia/Kolkata)
- Current task/milestone: M1-RIDE-THEME / M1; IN_PROGRESS pending physical-device acceptance.
- Git branch/head: main / ba65a50. All prior uncommitted source/docs/release baseline profile work preserved; no commit/push.
- Scope/requirements: Persist Light/Dark/System Ride appearance with existing Material 3 Expressive controls; dashboard/editor palette only. M1-APP-001, M1-RIDE-001, M1-PERSIST-001, M1-WIDGET-001, M1-DESIGN-001, M1-QA-001. No dependency, permission, service, architecture, Room schema, widget action/source or placement changes.
- Changed files this run: new data/RideThemeMode.kt and RideThemeModeTest.kt; RideRepository.kt, RideViewModel.kt, RideTheme.kt, RideActivity.kt, PageEditorActivity.kt, SettingsScreen.kt, strings.xml, config/ride-defaults.json, tasks/M1-RIDE-THEME.md; README and docs PRD/ARCHITECTURE/DESIGN_SYSTEM/WIDGET_CATALOG/DECISIONS/ROADMAP/TRACEABILITY/SESSION_STATE.
- Behavior: saved ride_theme_mode, missing/unknown values default DARK. Explicit LIGHT/DARK override Android; SYSTEM follows current configuration. Ride and landscape editor share existing dynamic/fallback Expressive palettes and revealed-bar icon contrast. Home/Settings remain system-themed. OLED black, confirmation scrims, native Maps styling/ownership and widget data/actions unchanged.
- Decision: user-delegated ADR-079 records appearance/persistence choices; prior ADR bodies unchanged.
- Checks: `JAVA_HOME='/Applications/Android Studio.app/Contents/jbr/Contents/Home' ./gradlew --offline --no-daemon :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleDebugAndroidTest` exit 0, 1m 27s, 94 tasks; 64 JVM tests, zero failures/errors/skips; lint and debug/device-test APK builds pass. Initial sandbox attempt exit 1 on Gradle cache lock access; approved cache-access retry passed. Existing SDK resource/namespace and processor warnings remain. `bash scripts/verify-docs.sh` exit 0 (24 required files, 27 requirement IDs, 12 widget types/JSON/links); `git diff --check` exit 0.
- Limitations: physical-device theme readability, large text, saved-choice restart, system-theme changes, saver/wake and active-route continuity NOT VERIFIED. Device tests compiled only; no phone install/call/route/session manipulation. Native SDK styling remains independent of Compose selection.
- Next action: physical-device theme acceptance using tasks/M1-RIDE-THEME.md; keep existing native integration gates open.

## Latest mutating run: 2026-11-22 12:18 IST Selectable Ride appearance

- README.md: implemented selector/scope/default/limitations and latest successful build reconciled.
- docs/DECISIONS.md: ADR-079 appended/indexed for user-delegated choices; earlier ADR bodies immutable.
- docs/ROADMAP.md: M1-RIDE-THEME IN_PROGRESS with automated evidence and open device gate.
- docs/SESSION_STATE.md: branch/head/files/results/limitations/next action reconciled.
- docs/TRACEABILITY.md: six related M1 requirements map to theme/preference/settings code, policy tests and device gate.
- Other docs/config: PRD, ARCHITECTURE, DESIGN_SYSTEM, WIDGET_CATALOG and proposed ride defaults reconciled. ANDROID_CAPABILITIES, widget registry/catalog, design token values, feature flags, manifest permissions, dependencies, Room schema and key ownership checked 2026-11-22; unchanged by this task. No new widget type/token needed.

## Prior current-state snapshot (preserved 2026-11-22)

- Timestamp: 2026-11-22 04:21 IST (Asia/Kolkata)
- Current task/milestone: M1-RAIL-REFINEMENT elastic labels/charging/actions / M1; IN_PROGRESS pending physical-device acceptance.
- Git branch/head: main / ba65a50; prior uncommitted feature/font/docs work, user date separator (DD MON) and two user-modified release baselineProfiles app-release.dm files preserved. No commit/push.
- Scope/requirements: fill unused width with page capsule, no name ellipsis, stable smooth switching; smaller battery icon/charging Lightning; shared supplied font for Maps/End. M1-RIDE-001, M1-DESIGN-001, M1-QA-001. Existing Compose/broadcast/font only; no dependency, permission, service, schema or integration-owner change.
- Changed files this run: RideDashboard.kt, new RidePageIndicators.kt, RideRailStatus.kt, RideUiTokens.kt; config/design-tokens.json; README.md, docs/{PRD,ARCHITECTURE,DESIGN_SYSTEM,DECISIONS,ROADMAP,TRACEABILITY,SESSION_STATE}.md and tasks/M1-RAIL-REFINEMENT.md.
- Behavior: controls measure at natural width first; capsule uses all remaining width minus 16 dp gap, with a 56 dp minimum and whole-bar overflow on constrained widths. One stable-key LazyRow holds all enabled pages; each full label reserves larger current/adjacent text width plus padding and has no ellipsis/fixed slot. Capsule scrolls to settledPage with smooth list motion and 220 ms opacity emphasis, immediate with Reduce motion; no whole-row replacement. Oversized selected names align at start and remain scrollable. Right status/actions stay transparent. Battery/Lightning use a smaller font-scaled 20 sp box; plugged power replaces rotated battery with upright Lightning and charging semantics. Maps uses shared 26 sp/30 sp status style, Latest user clarification changes the label to single-line End using the exact clock style at 26 sp/30 sp; temporary smaller End-specific tokens removed. Existing inline date space retained.
- Checks: `JAVA_HOME='/Applications/Android Studio.app/Contents/jbr/Contents/Home' ./gradlew --offline --no-daemon :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` final exit 0 after latest End clarification; 57 JVM tests/0 failures/errors/skipped, lint pass, debug APK assembled. Earlier full checks also passed (1m 8s and 1m 40s) before the later End-label clarification. `bash scripts/verify-docs.sh` exit 0 (24 files/27 IDs/12 types/JSON/links); `git diff --check` exit 0. No new tests for this reversible presentation change.
- Decision: accepted user-delegated ADR-076 supersedes ADR-075 page slots/whole-row transition presentation; earlier accepted ADR bodies unchanged. Later explicit End-label/size clarification is mechanical, recorded here/PRD/design/task without inventing another ADR.
- Limitations: physical-device label/scroll/animation/charging/Maps/End/font-scale/touch acceptance NOT VERIFIED. No installation, real calls, route or Ride-session manipulation this run. Labels wider than the capsule require scrolling; trailing-control overflow retains whole-bar scroll. Native integration acceptance gates remain open.
- Next action: review the new debug APK on the phone with long page names, first/middle/last pages, rapid swipes/taps, Reduce motion, Maps/expanded states and charger plug/unplug.

## Latest mutating run: 2026-11-22 04:18 IST Elastic page capsule, stable page labels and charging/action typography

- README.md: full-width capsule/no ellipsis/settled-page scroll, smaller charging icon and matching action font reconciled; latest unit/lint/debug APK build all PASS, including single-line End at exact clock size.
- docs/DECISIONS.md: ADR-076 appended for delegated natural-width/stable-key/settled-page presentation and charging/action typography; old ADR bodies immutable.
- docs/ROADMAP.md: M1-RAIL-REFINEMENT reflects ADR-076, remains IN_PROGRESS for real-device acceptance.
- docs/SESSION_STATE.md: Git/dirty state, files, checks, limitations and next action recorded.
- docs/TRACEABILITY.md: M1 Ride/design/QA mapped to actual measurement, list, battery/action style and config changes.
- Other docs/config: PRD, ARCHITECTURE, DESIGN_SYSTEM, proposed design tokens and task reconciled. WIDGET_CATALOG, ANDROID_CAPABILITIES, widget catalog/registry, defaults/flags, manifest permissions, dependencies/build config, schema and key ownership checked 2026-11-22, unchanged this run; rail charging reads the already used sticky battery broadcast.

## Latest mutating run: 2026-11-22 04:02 IST Capsule page group and right-aligned transparent status/controls

- README.md: bar grouping, 26 sp status and transparent control containers reconciled; current unit/lint/debug APK result PASS on 2026-11-22.
- docs/DECISIONS.md: checked 2026-11-22, unchanged this run; explicit user correction is mechanical within existing presentation ownership, no new ADR warranted.
- docs/ROADMAP.md: M1-RAIL-REFINEMENT description updated with capsule/right grouping/transparency, remains IN_PROGRESS for device acceptance.
- docs/SESSION_STATE.md: Git/dirty state, changed files, exact commands/results, limitations and next action updated.
- docs/TRACEABILITY.md: M1 Ride/design/QA linked to capsule/spacer/transparent controls and reduced tokens.
- Other docs/config: PRD, ARCHITECTURE, DESIGN_SYSTEM, task and proposed design tokens reconciled. WIDGET_CATALOG, ANDROID_CAPABILITIES, widget catalog/registry, defaults/flags, dependency/build configuration, manifest permissions, schema and key ownership checked 2026-11-22, unchanged this run.

## Latest mutating run: 2026-11-22 03:39 IST Bottom-bar spacing and supplied Roboto Flex correction

- README.md: status-bar description reconciled to inline subdued date and matching condensed font; current debug unit/lint/APK checks pass on 2026-11-22.
- docs/DECISIONS.md: ADR-075 appended for delegated page grouping, intrinsic width, status specimen and icon orientation; older decision bodies unchanged.
- docs/ROADMAP.md: M1-RAIL-REFINEMENT IN_PROGRESS with local check evidence and physical-device gate.
- docs/SESSION_STATE.md: scope, Git/dirty state, changed files, verified commands/results, limitations and next action recorded.
- docs/TRACEABILITY.md: M1 Ride/design/QA mapped to actual layout/status/font/token changes and verification evidence.
- Other docs/config: PRD, ARCHITECTURE, DESIGN_SYSTEM, proposed design tokens and task contracts reconciled. WIDGET_CATALOG, ANDROID_CAPABILITIES, catalog/defaults/flags, permissions, dependencies, schema and key ownership checked 2026-11-22, unchanged this run; fixed rail status introduces no widget type or native capability.

## Latest mutating run: 2026-11-22 Ride field feedback

- README.md: idle following/direct SOS/status rail reconciled; last verified build updated to 2026-11-22, 57 tests/lint/debug and instrumentation APKs PASS; active-device acceptance remains pending.
- docs/DECISIONS.md: ADR-074 records delegated implementation/tradeoffs; old entries unchanged, missing index rows restored.
- docs/ROADMAP.md: M2-RIDE-FIELD-FEEDBACK added IN_PROGRESS with device gate.
- docs/SESSION_STATE.md: current task, clean initial Git state, changed files, verification, active-device limitation and next action recorded.
- docs/TRACEABILITY.md: requirements mapped to camera/call/rail code and unit/device regression evidence.
- Other docs/config: PRD, ARCHITECTURE, DESIGN_SYSTEM, WIDGET_CATALOG, ANDROID_CAPABILITIES, proposed design tokens and SOS catalog settings reconciled; no new widget type. ride-defaults/feature flags, dependency/build configuration, manifest permissions, key ownership, registry sizes and schema checked 2026-11-22, unchanged.

## Latest mutating run: 2026-11-20 20:48 IST Original Home styling and confirmation fades

- README.md: original Home styling/menu-only grid and fading confirmation behavior reconciled; screenshot caption identifies the reference menu geometry.
- docs/DECISIONS.md: ADR-073 appended for explicit Home correction and fade presentation/lifecycle decisions; prior records unchanged.
- docs/ROADMAP.md: existing Home/confirmation rows updated with ADR-073, current behavior and retained IN_PROGRESS device gate.
- docs/SESSION_STATE.md: task, branch/head, dirty release files, changed/restored files, checks, limitations and next action recorded.
- docs/TRACEABILITY.md: M1 app/Ride/design/QA and existing M2 consumers map to actual Home and fade hosts/providers; device acceptance remains open.
- Other docs/config: PRD, DESIGN_SYSTEM, ARCHITECTURE, WIDGET_CATALOG, proposed Home/fade tokens and task contracts reconciled. ANDROID_CAPABILITIES and other configuration checks recorded above. Unrelated user release profile changes preserved.

## Latest mutating run: 2026-11-20 20:34 IST Responsive Home grid makeover

- README.md: implemented Home grid/active copy documented; old Home screenshot caption explicitly identifies the earlier layout.
- docs/DECISIONS.md: ADR-072 records delegated responsive grid/shared-card/contrast and active presentation choices; previous entries immutable.
- docs/ROADMAP.md: M1-HOME-GRID added IN_PROGRESS with local verification evidence in this session and remaining physical-device gate.
- docs/SESSION_STATE.md: scope, branch/head, prior dirty work, changed files, checks, risks and next action recorded; earlier run history retained.
- docs/TRACEABILITY.md: M1 app/design/QA map to Home, shared cards/tokens, navigation state/strings and previews; device acceptance remains open.
- Other docs/config: PRD, ARCHITECTURE, DESIGN_SYSTEM, proposed Home tokens and task reconciled. WIDGET_CATALOG and ANDROID_CAPABILITIES checked 2026-11-20 20:34 IST, unchanged (no widget/native capability contract change). Registry/catalog, defaults/keys/flags, dependency/build configuration, manifest permissions and schema checked and unchanged. Pre-existing confirmation changes preserved.

## Latest mutating run: 2026-11-20 20:25 IST Container-free Ride confirmation content

- README.md: implemented confirmation presentation reconciled; latest build remains PASS on 2026-11-20, with 55 tests/lint/debug APK verified in this run.
- docs/DECISIONS.md: ADR-071 records user-delegated presentation and contrast/token choice; previous decisions immutable.
- docs/ROADMAP.md: existing M1-RIDE-CONFIRMATIONS row updated with ADR-071 and dimmed backdrop behavior; retains IN_PROGRESS device gate.
- docs/SESSION_STATE.md: task, branch/head, files, checks, risks, limitations and next action recorded.
- docs/TRACEABILITY.md: mapped M1 Ride/design/QA and existing call/media/guidance/navigation consumers to shared component and inline hosts; verification/device gate recorded.
- Other docs/config: PRD, ARCHITECTURE, DESIGN_SYSTEM, WIDGET_CATALOG, proposed design tokens and task reconciled. ANDROID_CAPABILITIES, registry/catalog, preference defaults/keys, flags, manifest permissions, dependencies and schema checked 2026-11-20 20:25 IST, unchanged.

## Latest mutating run: 2026-11-20 18:35 IST README screenshot assets integration

- Scope/files/acceptance: README.md. Strategically placed all 8 screenshot assets from readme-assets into context-appropriate sections with descriptions and comparison tables.
- README.md: integrated live cockpit hero, safety intro, multi-widget grid, page manager, add widget sheet, active Navigation SDK guidance, and Home/Settings screens.
- docs/DECISIONS.md: checked 2026-11-20 18:35 IST, unchanged; no architectural decision needed for README presentation.
- docs/ROADMAP.md: checked 2026-11-20 18:35 IST, unchanged.
- docs/SESSION_STATE.md: recorded current run, checks, and asset placements.
- docs/TRACEABILITY.md: checked 2026-11-20 18:35 IST, unchanged.
- Other docs/config: checked 2026-11-20 18:35 IST, unchanged.

## Latest mutating run: 2026-11-20 17:46 IST Automatic OLED brightness and extra dim tier

- Scope/files/acceptance: tasks/M1-OLED-BRIGHTNESS.md. Automatically dim both saver styles, make Dim screen significantly darker, restore normal/system brightness on wake/pause/PiP, guard late callbacks. Existing lifecycle/window APIs, no new permission/dependency/schema.
- README.md: automatic/extra dim behavior and final 55-test/lint/debug APK result reconciled.
- docs/DECISIONS.md: accepted user-delegated ADR-070 appended; prior decisions immutable.
- docs/ROADMAP.md: existing OLED styles row includes brightness work and device gate, IN_PROGRESS.
- docs/SESSION_STATE.md: current task/head/files/checks/limitations/next action recorded; prior history retained.
- docs/TRACEABILITY.md: relevant OLED/persistence/design/QA map to policy/window/content/setting and new policy regressions.
- Other docs/config: PRD, DESIGN_SYSTEM, ARCHITECTURE, ANDROID_CAPABILITIES, proposed design tokens and task reconciled. WIDGET_CATALOG checked 2026-11-20 17:46 IST, unchanged (OLED presentation applies across widgets, no type/size/settings-key contract change). Registry/catalog, preference defaults/keys, flags, dependencies, manifest permissions and schema checked 2026-11-20 17:46 IST, unchanged.

## Latest mutating run: 2026-11-20 17:36 IST Playback-only music marquee

- Scope/files/acceptance: MusicWidget and MusicMetadataText under tasks/M2-WIDGET-REFINEMENTS.md. Both song/artist scroll only while playing, reset when paused and restart with the one-second hold when resumed. Depends only on existing playback state; visual timing needs device confirmation.
- README.md: music capability clarified to playback-only scrolling; last build remains PASS with 52 tests/lint/debug APK.
- docs/DECISIONS.md: checked 2026-11-20 17:36 IST, unchanged. This is the user's explicit playback clarification applied mechanically to ADR-069's existing renderer; no new autonomous design/architecture choice or ADR.
- docs/ROADMAP.md: existing marquee task states playback-only and retains IN_PROGRESS for device acceptance.
- docs/SESSION_STATE.md: current task/head/files/checks/limitations/next action reconciled; prior run history retained.
- docs/TRACEABILITY.md: relevant media/widget/design/QA mapping now records playback gate.
- Other docs/config: PRD, DESIGN_SYSTEM, WIDGET_CATALOG and task acceptance reconciled. ARCHITECTURE, ANDROID_CAPABILITIES, Kotlin/proposed tokens, registry/catalog, defaults/flags, dependencies/permissions/schema checked 2026-11-20 17:36 IST, unchanged by this task.

## Latest mutating run: 2026-11-20 17:31 IST Music metadata fixed typography and faded marquee

- Scope/files/acceptance: tasks/M2-WIDGET-REFINEMENTS.md marquee addendum; MusicWidget/MusicMetadataText and music tokens. Retain size-based font sizes for both labels, fade and scroll overflow, pause one second before every pass and restart on metadata changes.
- README.md: music capability, visual acceptance limitation and final 52-test/lint/debug APK build with JBR 21 reconciled.
- docs/DECISIONS.md: accepted ADR-069 appended for the user-delegated behavior; prior entries unchanged.
- docs/ROADMAP.md: existing M2-WIDGET-REFINEMENTS row includes marquee and remains IN_PROGRESS.
- docs/SESSION_STATE.md: current branch/head/files/verification/limits/next action recorded; prior run history retained.
- docs/TRACEABILITY.md: M2-MEDIA-001 and shared M1 widget/design/QA map to dedicated renderer/tokens and pending visual checks.
- Other docs/config: PRD, DESIGN_SYSTEM, WIDGET_CATALOG and proposed design tokens reconciled. ARCHITECTURE and ANDROID_CAPABILITIES checked 2026-11-20, unchanged by this task. Widget registry/catalog, defaults, flags, dependency versions, manifest permissions, schema and config ownership checked 2026-11-20, unchanged by this task.

## Latest mutating run: 2026-11-20 17:20 IST Music player open-with sheet when no music is playing

- Scope/files/acceptance: tasks/M2-WIDGET-REFINEMENTS.md, AndroidManifest.xml, ExternalMusicApp.kt, MusicWidget.kt, MediaSessionStateTest.kt. Clicking album art or song details container when no music is playing launches the system "Open with" chooser for all device music player apps.
- README.md: updated music widget capabilities and latest build verification evidence (52 JVM tests).
- docs/DECISIONS.md: accepted ADR-068 appended; prior accepted entries unchanged.
- docs/ROADMAP.md: M2-WIDGET-REFINEMENTS row updated to include ADR-068 and chooser capability.
- docs/SESSION_STATE.md: branch/head/changed files/checks/limits/next action recorded.
- docs/TRACEABILITY.md: M2-MEDIA-001 requirement mapping updated with openMusicAppChooser and MediaSessionStateTest regressions.
- Other docs: ARCHITECTURE.md and ANDROID_CAPABILITIES.md reconciled. Manifest/permissions updated with targeted <queries>; registry, design tokens, Room schema and defaults checked 2026-11-20 and unchanged.

## Latest mutating run: 2026-11-20 14:52 IST Widget alignment and confirmed music source handoff

- Scope/files/acceptance: tasks/M2-WIDGET-REFINEMENTS.md. Reuse existing widget renderers, tokens and shared confirmation; no registry/size/key changes. New regressions cover separated arrival/combined notification fields and ready-source snapshot policy.
- README.md: implemented behavior and final build evidence reconciled.
- docs/DECISIONS.md: accepted ADR-067 appended; existing entries unchanged.
- docs/ROADMAP.md: new M2-WIDGET-REFINEMENTS row remains IN_PROGRESS for device acceptance; stale assistant prototype row corrected.
- docs/SESSION_STATE.md: branch/head/changed files/checks/limits/next action recorded.
- docs/TRACEABILITY.md: relevant M2 assistant/guidance/media and M1 widget/design/QA mappings extended.
- Other docs: PRD, ARCHITECTURE, DESIGN_SYSTEM, WIDGET_CATALOG, ANDROID_CAPABILITIES reconciled. Registry and config/widget-catalog.json/design-tokens.json/ride-defaults.json/feature-flags.json checked 2026-11-20, unchanged; current token/size/settings contracts still apply. Manifest/permissions, version catalog/build configuration and Room schema unchanged.

## Latest mutating run: 2026-11-20 14:22 IST Assistant handoffs and premium Turn guidance

- Scope/decision: ADR-066 records user-delegated rail disable, native assistant widget, hidden Maps shortcut and guidance redesign. User clarified width 4..7/min 4 rows/device-bound height. M2-TURN-001, new M2-ASSIST-001 plus M1 assistant/Ride/page/widget/design/QA. No new permission, dependency, service or schema.
- Implementation: public foreground Activity.showAssist, no hard-coded provider or custom assist payload; remove widget mock UI and rail mock interaction. Canonical hiddenFromPicker/pickerWidgets is checked against JSON; legacy Maps type/rendering retained, new/reset Touring omits it. TurnGuidancePresentation rejects absent/stale/invalid cue fields and deduplicates actual values; renderer uses dark surface, Bold maneuver vectors and wide/square/tall layouts with distance/instruction/supporting type floors. AdaptiveWidgetText adds opt-in hard floor/ellipsis while existing defaults remain unchanged. Shared current confirmation handles deadline/late taps/dismiss before strict Maps app handoff; toolbar retains browser fallback. App-not-found/restricted intents show feedback. New constraints register/validate without deleting saved shapes.
- Checks: compile/full unit/lint/APK pass, 49 tests including 6 new meaningful policy tests (stale/invalid, absent metrics, dedupe/numeric boundaries, size and hidden-picker persistence). Final sizing run exit 0 (1m 16s); numeric-boundary dedupe regression then added and final full run exit 0 (1m 11s), 49 tests/0 failures/errors with lint/APK pass. Device/provider visual/handoff acceptance stays open; no manual route/mic initiation.
- README.md: implemented vs planned actions, settings/permissions/config ownership, handoff behavior, visual limits and last build reconciled.
- docs/DECISIONS.md: accepted ADR-066 appended; prior accepted entries immutable.
- docs/ROADMAP.md: M2-TURN/M2-ASSIST-HANDOFF IN_PROGRESS with source/unit/device gates.
- docs/SESSION_STATE.md: current task/head/files/checks/limitations/next action recorded.
- docs/TRACEABILITY.md: Turn guidance/current assistant requirement and M1 rail correction mapped to code/tests/ADR/task.
- Other docs/config reconciled: PRD, ARCHITECTURE, DESIGN_SYSTEM, WIDGET_CATALOG, ANDROID_CAPABILITIES, proposed catalog/tokens/defaults, validator and task. Build dependencies, manifest/permissions, Room schema, feature flags and key ownership checked 2026-11-20 and unchanged.

## Latest mutating run: 2026-11-20 13:32 IST Approved SDK fix and device-verified navigation ownership

- Findings: Activity destruction ended navigation even on palette recreation. Two pre-update Pixel 8a ANRs at 12:03/12:12 show SDK main/sensor/NavInternal lock inversion, with MotionEvent timeouts and no Java fatal stack. Sanitized evidence in docs/verification/M2_NAV_ANR_2026-11-20.md; raw diagnostics remain under /tmp.
- Source repair: retain per-widget controllers in RideNavigationViewModel with app context/weak Activity and transient native map/view bindings. Forward configuration/save/trim lifecycle, initialize actual PiP state on recreation, preserve route/progress/voice without another route request. Singleton ride/route leases reject competing/stale callbacks; late responses cannot poison a newer cache. Stop/arrival/permission loss stops guidance/clears destinations, removes listeners and restores idle once; true End Ride cleans SDK. Remove unsupported LocationSource reset and repeated UI-callback recenter. Native Java handle failures get one view rebuild, then explicit Reload map; no rebuild loop. Theme palettes observe configuration. Notification End Ride directly closes the SDK owner before clearing session, independent of an offscreen Activity.
- Approved dependency change: exactly Navigation SDK 6.3.3 and Kotlin/Compose compiler 2.1.21. Existing AGP 8.13.2, Gradle 8.13, Places 4.3.1, desugar 2.1.5 and Android levels retained. Dependency insight confirms SDK 6.3.3. SDK known stop/input/camera deadlock fixes are documented by Google; actual route stress acceptance remains open.
- Verification history: baseline SDK 6.1 passed 43 tests/lint/APKs after JVM-only resource-policy regressions. SDK Proxy fake initially loaded Android libcore in JVM; replaced with real generic production resource-policy tests. Permission lint required explicit SecurityException handling, corrected. Initial approved-upgrade attempt ran out of temporary disk space; only generated app build outputs cleaned. No global cache/source/user-data deletion. Interrupted resource merge required a clean rebuild, then SDK build/lint/43 tests/APKs passed. Final main run exit 0 (94 tasks, 1m 15s). Native SDK locale-format/namespace and existing deprecation/style warnings are nonfatal.
- Device history: initial recreation test passed. Added forced-CREATED background fixture timed out under automatic PiP, not an app fatal; replaced with no-Activity receiver fixture without production PiP changes. Final real Pixel 8a tests pass (2 tests, 2.851s). Both app/test installs succeed. No new ANR after tests. No billable route or wallpaper mutation performed, and live guidance was not certified by these component tests.
- README.md: current implementation, SDK/compiler/build results, device coverage and remaining route limitations reconciled.
- docs/DECISIONS.md: accepted ADR-063, proposed ADR-064 and user-approved accepted ADR-065 appended; earlier accepted entries immutable.
- docs/ROADMAP.md: M2-NAV remains IN_PROGRESS for route stress acceptance with unit/device evidence.
- docs/SESSION_STATE.md: branch/head/files/approval/checks/device results/limits/next task reconciled.
- docs/TRACEABILITY.md: nav/QA/Ride continuity requirements map to retained ownership, SDK update, 43 unit tests and 2 real-device component tests.
- Other docs reconciled: PRD, ARCHITECTURE, DESIGN_SYSTEM, WIDGET_CATALOG, ANDROID_CAPABILITIES, M2-NAV/lifecycle task and sanitized evidence. Registry/JSON/defaults/feature flags, manifest/permissions, schema and key ownership checked 2026-11-20, unchanged. Only two approved version keys changed in build configuration.

## Latest mutating run: 2026-11-20 13:05 IST Navigation recreation and stop-to-idle repair

- User findings: wallpaper/palette changes in PiP lose guidance without an error message; stop-to-idle then recenter/page interactions freeze and eventually leave Ride. Read-only device traces confirm two actual SDK lock-inversion ANRs, not a Java touch crash.
- Implementation: route controllers retained in RideNavigationViewModel through configuration recreation; context is application-scoped and Activity binding weak. Native view lifecycle save/configuration/trim is forwarded; old map/view callbacks are rejected and handles detached before destroy. Stop/arrival/permission loss removes listeners and stops/clears guidance; final cleanup is deferred to true Ride end to keep idle map SDK alive. UI-change callbacks no longer reset/recenter repeatedly; unsupported LocationSource reset removed. Singleton SDK gate prevents competing widget ownership or stale callbacks stopping newer routes. Runtime map failures get one native view rebuild followed by explicit Reload map; permission races handled. Existing confirmation, loader, routing billing trigger and user changes preserved.
- Verification: initial compile passes. Initial Proxy Navigator unit fake failed because SDK Waypoint initialization loads Android libcore; replaced with actual production generic retained-resource policy and plain JVM fake. Next run passed unit tests but lint required lexical SecurityException handling around map permission APIs; corrected without suppression. Full pass 1m 32s, final pass 1m 13s; 42 unit tests/0 failures, lint and both APKs pass. Android recreation regression compiled only. Read-only phone diagnostics are evidence, not post-fix live-route acceptance.
- README.md: source behavior/current build and unresolved native SDK risk reconciled.
- docs/DECISIONS.md: ADR-063 accepted; ADR-064 Proposed, exact dependency approval boundary documented; earlier accepted entries unchanged.
- docs/ROADMAP.md: M2-NAV retains IN_PROGRESS with lifecycle/evidence/proposed upgrade/device gates.
- docs/SESSION_STATE.md: scope/head/files/real diagnostics/checks/limitations/next action updated.
- docs/TRACEABILITY.md: nav/QA/Ride continuity requirements mapped to retained ownership, tests and ANR evidence.
- Other docs reconciled: PRD, ARCHITECTURE, ANDROID_CAPABILITIES, DESIGN_SYSTEM, WIDGET_CATALOG and tasks/evidence. Registry/JSON/defaults/feature flags, manifest/permissions, schema, key ownership and dependency versions checked 2026-11-20 and unchanged; SDK/Kotlin upgrade is proposal only.

## Latest mutating run: 2026-11-20 12:02 IST Stable intro warning geometry

- Scope/decision: user delegates warning jump fix. ADR-062 records visibility-independent system-bar/cutout reservation and cached explicit fitted text width under M1-RIDE-001/M1-DESIGN-001/M1-QA-001. Existing local 70 sp title edit preserved; no unrelated source changes.
- Implementation: replace visibility-dependent safeDrawingPadding with windowInsetsPadding(systemBarsIgnoringVisibility union displayCutout), using the installed Compose ExperimentalLayoutApi opt-in. Warning row retains its measured fitted text width through word swaps and layer translation. Bars keep reserved space when hidden; actual viewport changes still remeasure.
- Checks/results: first compile failed on missing API opt-in, corrected. Next run compiled but failed writing generated test reports; restored generated folders and retried. Retry full command exit 0 (62 tasks, 1m 31s), 37 tests/0 failures/errors, lint and debug APK pass. Final docs validator and git diff --check exit 0. No new mirror UI tests. Device glitch/pacing/readability NOT VERIFIED; task stays IN_PROGRESS.
- README.md: warning fix and latest build/limitation reconciled.
- docs/DECISIONS.md: ADR-062 appended; prior accepted entries preserved.
- docs/ROADMAP.md: existing intro task records stable warning geometry/device gate.
- docs/SESSION_STATE.md: task/head/files/results/limitations/next action updated.
- docs/TRACEABILITY.md: current intro repair ADR/code/task mapping reconciled.
- Other docs/config reconciled: ARCHITECTURE, DESIGN_SYSTEM, proposed design tokens and intro task. PRD requirements, WIDGET_CATALOG, ANDROID_CAPABILITIES, registry/defaults/feature flags, Room schema, manifest/Gradle and key ownership checked 2026-11-20 with no underlying change.

## Latest mutating run: 2026-11-20 11:56 IST Longer Ride intro reading holds

- Scope/decision: user delegates longer HARD/SAFE holds. ADR-061 records 800/1000 ms with transitions retained and 2400 ms total. Acceptance is longer readable holds plus the existing snappy fade/reveal; risks limited to subjective pacing.
- Checks: debug APK build exit 0 (43 tasks, 36s); docs validator exit 0 (24 files, 26 IDs, 12 widgets), git diff --check exit 0. No new unit tests or broad retesting for this reversible two-token change.
- README.md: nominal timing and latest build reconciled.
- docs/DECISIONS.md: ADR-061 appended; ADR-060 immutable.
- docs/ROADMAP.md: current intro duration/dependency evidence reconciled; acceptance remains open.
- docs/SESSION_STATE.md: task/files/checks/limitations and next action recorded.
- docs/TRACEABILITY.md: intro ADR references and stale motorcycle acceptance wording corrected.
- Other reconciled docs/config: DESIGN_SYSTEM, proposed design tokens and intro task. PRD, ARCHITECTURE, WIDGET_CATALOG, ANDROID_CAPABILITIES, registry, defaults, feature flags and build/key config checked 2026-11-20; no underlying contract changes.

## Latest mutating run: 2026-11-20 11:20 IST Stationary RIDE intro and upward dashboard reveal

- Scope/decision: user delegates new titleLarge intro and snappy reveal under M1-APP-001, M1-RIDE-001, M1-PERSIST-001, M1-DESIGN-001 and M1-QA-001. ADR-060 supersedes previous motorcycle layout/timing; prior accepted ADR text unchanged.
- UI: centered RIDE stays in place; second-word box reserves max(HARD,SAFE) measured width. HARD holds 450 ms, fades out 100 ms; SAFE fades in 140 ms, holds 600 ms; opaque intro slides upward 360 ms with cubic easing (0.2,0,0,1), total nominal 1650 ms. Both words use titleLarge. Bottom-center helmet advice has a leading filled Warning icon, fits one line in safe width, and scales only advice text when necessary. Current phrase has polite live-region semantics.
- Integration: dashboard remains below, pointer shield blocks accidental dashboard taps until completion. Existing RideActivity fresh-start/default-on setting/Reduce motion/reopen/lifecycle/PiP gates untouched. Motorcycle and obsolete tokens/accessibility string removed. No dependencies/permissions/schema/widget/config preference changes.
- Checks/results: initial JDK 17 unit/lint/APK exit 0 (62 tasks, 1m); final resource cleanup run exit 0 (62 tasks, 46s), 37 tests/0 failures/errors; lint and debug APK pass. Docs validator and diff check exit 0. Device behavior NOT VERIFIED; task remains IN_PROGRESS.
- README.md: implemented intro, use/bypass conditions, last build and limitations reconciled.
- docs/DECISIONS.md: ADR-060 appended, prior accepted entries preserved.
- docs/ROADMAP.md: M1-RIDE-INTRO updated to current presentation/timing and task/device acceptance gate.
- docs/SESSION_STATE.md: current task/head/files/checks/limits and next action updated.
- docs/TRACEABILITY.md: app/Ride/design requirements mapped to ADR-060/current intro task.
- Other docs/config reconciled: PRD, ARCHITECTURE, DESIGN_SYSTEM, proposed design tokens and task. WIDGET_CATALOG/ANDROID_CAPABILITIES, registry/catalog, defaults, feature flags, Room schema, manifest/Gradle and key ownership checked 2026-11-20; no contract change for those files.

## Latest mutating run: 2026-11-20 11:03 IST Large timed Ride action confirmations

- Scope/decision: user explicitly delegates larger confirmations and countdown fill inside the dismiss action. M1-RIDE-001/M1-DESIGN-001/M1-QA-001 and M2-CONTACT-001/M2-CALLS-001/M2-NAV-001/M2-QA-001. ADR-059 supersedes presentation only; prior accepted ADR content unchanged.
- UI: shared RideConfirmation/RideConfirmationDialog, 720 dp call-dialog cap, 96 dp wide or 80 dp compact controls, bold titleMedium/icons. Calls use primary/onPrimary, destructive end error/onError. Tinted dismiss fill drains against actual monotonic deadline in both directions with seconds/accessible state; frame updates stay inside the dismiss button and seconds derive at integer boundaries. Compact title/detail cap at two lines. No separate countdown indicator.
- Behavior: expiry cancels after five seconds; late confirm rejects; one-shot latch prevents repeated confirm/dismiss. Existing Ride/controller guards remain. SOS/Recents separate pending permission number from the removed confirmation so a confirmed call can finish permission handling. Default dialer/direct-call/emergency behavior preserved; no native call from timeout. Editor dialogs and mock Assistant stepper unchanged.
- Checks/results: compile exit 0; initial complete unit/lint/APK exit 0 (44s). Final complete command exit 0 (62 tasks, 49s), 37 tests with 0 failures/errors; lint and debug APK pass. Docs validator and diff check exit 0. Existing unrelated lint warnings remain; no new confirmation lint warnings. Device/glove/large-font tests NOT VERIFIED; task remains IN_PROGRESS.
- README.md: current controls, usage, last build and limitations reconciled.
- docs/DECISIONS.md: accepted ADR-059 appended; earlier entries preserved.
- docs/ROADMAP.md: M1-RIDE-CONFIRMATIONS IN_PROGRESS with requirements/dependencies/device gate.
- docs/SESSION_STATE.md: current task/head/files/results/limitations/next task updated.
- docs/TRACEABILITY.md: Ride/design/SOS/Calls/navigation code and ADR/task references updated.
- Other docs/config reconciled: PRD, ARCHITECTURE, DESIGN_SYSTEM, WIDGET_CATALOG, ANDROID_CAPABILITIES and proposed design tokens. Widget registry/catalog, defaults, feature flags, Room schema, manifest/Gradle and key ownership checked 2026-11-20 and unchanged this task.

## Latest mutating run: 2026-11-20 10:40 IST Speedometer and independent SOS integration

- Scope/decisions: M2-SPEED-001 and M2-CONTACT-001, related M1 widget/page/persistence/design requirements. User authorized both integrations/settings. ADR-057/058 record actual delegated implementation choices; prior accepted ADR text preserved.
- Speed: shared GPS velocity subscription while resumed Ride has enabled/visible configured speed widgets. No history/background requests; fresh finite nonnegative speed only, ≤5s old, reported error ≤3m/s. Dash/explicit states for unavailable permission/provider/data. Global km/h default/mph and per-tile override/status; registry 1×1 through device axes, responsive number fitting.
- SOS: exact-widget JSON snapshots with selected number/name/thumbnail; system picker without READ_CONTACTS; IO reads/resize and per-widget draft across rotation. Up to six contacts, name/number/photo/initials, ordering/removal and direct-call toggle. Save targets captured ID transactionally; rejected save preserves draft/error. No fake contacts; all contacts reachable by scroll. Default confirmed dialer, opted-in confirmed direct call with permission/denial fallback, emergency/unknown detection always dialer. Copies diverge independently.
- Checks/results: initial full 94-task command exit 0, 36 JVM tests pass, lint/app and device-test APK pass. Final repeat after save-error/identity changes exit 0 (48s); final after legacy GPS callbacks exit 0 (94 tasks, 41s), 36 tests/0 failures, lint/app/device-test APKs pass. Final docs/diff checks exit 0. Lint retains existing warnings plus nonblocking KTX style suggestions in new picker/speed code. Device tests are compiled only, not run; no hardware accuracy or visual claims.
- README.md: current implemented/planned status, prerequisites/use/config/permissions/privacy/limitations and latest build reconciled.
- docs/DECISIONS.md: ADR-057/058 appended; previous accepted decisions immutable.
- docs/ROADMAP.md: M2-SPEED and M2-CONTACTS IN_PROGRESS; device gates remain open.
- docs/SESSION_STATE.md: branch/head, files, checks, risks and next device acceptance task updated.
- docs/TRACEABILITY.md: new speed requirement and SOS implementation/test mapping reconciled.
- Other reconciled docs/config: PRD, ARCHITECTURE, DESIGN_SYSTEM, WIDGET_CATALOG, ANDROID_CAPABILITIES, proposed registry/tokens/defaults and task. Feature flags/manifest/dependencies/Room schema/key ownership checked 2026-11-20 with no changes.

## Latest mutating run: 2026-11-20 10:09 IST Clock/Battery/notification readability

- Scope: M1-WIDGET-001, M1-DESIGN-001, M1-PAGE-001, M1-QA-001 and M2-NOTIFY-001 (existing timestamp UI). No new permission, dependency, Room schema or registered widget type; prior uncommitted map/ride/settings work preserved.
- Decisions: ADR-055 records original three-widget changes. The user's in-task Clock refinement supersedes its weather threshold via ADR-056: hide weather at both one and two rows, enlarge time/date, weather from three rows. Accepted prior ADR text remains unchanged.
- Clock: registry/JSON min 2×1 with unchanged 4×3 default; WidgetCard passes saved row count. Wide one-row cards use side-by-side time/date; compact stacked one/two-row cards use increased time fractions/date scale. Legacy Weather conversion reads registry minimum without moving saved records. Existing editor resizing already reads registry constraints.
- Battery: same N×2/2×N valid sizes (N≥4), common logical fill-axis geometry rotates only the Canvas for portrait. Percentage at start/bottom and power icon at end/top each choose a region with room, accounting for reserved icon space and per-region contrast. Empty/full/near-boundary cases remain inside their segments without overlap. This phone removed; Mock remains explicit if real level is absent. No change to battery source/permission model.
- Notifications: use existing postedAtMs only when positive; formatted date/time can wrap within existing rows. Timestamp is system posting time, not a guaranteed message-send time. Privacy mode still bypasses all rows; notification feed parsing/order/storage untouched, including existing title text.
- Checks: JDK 17 compile exit 0; full unit/lint/APK passes before and after the final Clock refinement (46s, 59s, final 43s). BatteryContentPlacementTest adds four regressions for region bounds/non-overlap, low/mid/full selection, icon space and unpowered space reclamation; existing Clock size test updated for valid one-row placements. Final 32 tests, 0 failures; docs and diff checks exit 0. Device visual behavior NOT VERIFIED.
- New ideas: researched official Android speed/accuracy/motion-sensor/location-power docs and primary motorcycle lean-estimation research. Speedometer is viable with fresh GPS, accuracy/staleness handling and km/h/mph settings; lean should be an experimental calibrated sensor-fusion estimate with validation and session-scoped L/R maxima. These are discussion-only proposals: no source, settings, sensors, permissions, services or registrations were added for either idea.
- README.md: current Clock/Battery/notification behavior and last successful build reconciled.
- docs/DECISIONS.md: ADR-055/056 appended; prior accepted entries preserved.
- docs/ROADMAP.md: M1-WIDGET-READABILITY IN_PROGRESS with related notification timestamp UI; device gate remains open.
- docs/SESSION_STATE.md: current task, files, exact checks, assessment-only boundary and next action updated.
- docs/TRACEABILITY.md: Clock sizing, Battery geometry and notification timestamp evidence reconciled.
- Other docs/config reconciled: PRD, ARCHITECTURE, DESIGN_SYSTEM, WIDGET_CATALOG, readability task and widget/design JSON. ANDROID_CAPABILITIES, ride defaults, feature flags, manifest/Gradle and key ownership checked 2026-11-20 and unchanged because permissions/integrations did not change.

## Latest mutating run: 2026-11-20 09:35 IST Ride quality-of-life and deferred map loading

- Scope/decision: ADR-054 records user-delegated controls/loading/access changes under M1-APP-001, M1-RIDE-001, M1-PERSIST-001, M1-DESIGN-001, M1-QA-001, M2-NAV-001 and toolbar-only M2-MAPS-001. No dependency, manifest permission, Room schema or stored geometry change.
- Map: stable pager IDs and per-composed-page controllers replace currentPage-based native swapping; initial view creation waits for settledPage/non-scrolling plus a frame. Native view visibility is off during swipes and End Ride confirmation; the controller/SDK guidance persists. Loader is the installed Material 3 Expressive CircularWavyProgressIndicator, also shown until getMapAsync readiness. Views may still be disposed when a distant pager page leaves composition; no global native-view cache was added.
- Ride: full-screen five-second End Ride with timely confirmation guard shares monotonic deadline math with navigation confirmation in core/util. Back/Keep/timeout/resume/PiP cancel, leaving the existing Ride/map session alive. Confirmation suspends saver timing and consumes background gestures. Page names retain typography but use transparent 56 dp TextButton targets.
- Settings/access: show_maps_shortcut persists via existing DataStore/VM/Settings, default true without resetting overrides. Toolbar opens package-targeted Google Maps URL with browser/unavailable fallback. Access now uses short implemented-capability cards; Location/Calls go to app details → Permissions, notifications to app notification settings, music/messages to listener detail on API 30+ with list/app-details fallbacks. Android never grants permissions automatically. Separate Maps shortcut widget and known-destination handoff remain later work.
- Checks: JDK 17 compile exit 0; initial complete unit/lint/APK exit 0 (45s), final complete command above exit 0 (47s). Docs validator initially rejected a combined M1/M2 milestone label; corrected to a valid M1 task row with related M2 rows tracked separately. Final docs and diff checks exit 0. Existing warnings remain; no performance/device claims made.
- README.md: implemented behavior, preference/default, Maps fallback, limitations and last build updated.
- docs/DECISIONS.md: accepted ADR-054 appended; prior ADR text unchanged.
- docs/ROADMAP.md: M1-RIDE-QOL added, M2 Maps toolbar partial implementation IN_PROGRESS, M2-NAV updated; gates remain open.
- docs/SESSION_STATE.md: current state/checks/files/next action reconciled; earlier narrative archived verbatim with date.
- docs/TRACEABILITY.md: Ride/app/persistence/Maps requirements mapped to new code/evidence; device acceptance remains open.
- Other docs/config reconciled: PRD, ARCHITECTURE, DESIGN_SYSTEM, ANDROID_CAPABILITIES, WIDGET_CATALOG, M1-RIDE-QOL/M2-NAV tasks and proposed ride defaults. Registry, design-token config, feature flags, manifest/dependencies and environment-key ownership checked 2026-11-20 and unchanged this run.

## Recent history

Prior state and full narrative are preserved in [SESSION_STATE_2026-11-20_before_ride_qol.md](archive/SESSION_STATE_2026-11-20_before_ride_qol.md). Most recent prior runs:

- 2026-11-20 08:57 IST M2-NAV ongoing navigation controls and lifecycle
- 2026-11-20 08:20 IST M2-NAV keep results after keyboard dismissal
- 2026-11-20 08:12 IST M2-NAV keyboard visibility correction
