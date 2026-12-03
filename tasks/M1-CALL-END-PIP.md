# M1-CALL-END-PIP

- Milestone/status: M1 continuity repair / IN_PROGRESS pending physical-device acceptance; related M2 call QA.
- Requirements: M1-RIDE-002, M1-QA-001, M2-QA-001.
- Authorization: user reports background call end minimizes Ride and requests it stay unchanged.
- Scope/files: RideActivity PiP callbacks/params, RidePipPolicy and regression tests, reconciled docs. Preserve existing uncommitted theme/map/widget work.
- Dependencies: existing platform PiP/lifecycle APIs only. No new dependency, permission, manifest, phone-state observer, service, storage or architecture owner.
- Finding/decision: unconditional generic PiP callback manually shrinks Ride without foreground/lifecycle validation. ADR-081 narrows entry. Exact reported callback sequence cannot be reproduced because adb devices reports no connected device.
- Acceptance: a background call ending does not trigger app-requested minimization; Home retains PiP; stopped/unfocused legacy requests do not shrink Ride; active-route/widget actions and notification Open/End remain unchanged.
- Risks: platform/OEM modern auto-entry and legacy Home focus ordering require phone testing. No claim to suppress native incoming-call UI or force an activity foreground.
- Verification: JVM version/lifecycle/focus/PiP/teardown policy matrix, lint, debug/device-test APK compilation, docs and diff checks. Physical acceptance: call answered in background with Ride full-screen, local/remote hangup, Home/Recents during/after calls, already-backgrounded/PiP, reopen, denied PiP and active route. No calls or device-state changes performed this run.

- Results: `JAVA_HOME='/Applications/Android Studio.app/Contents/jbr/Contents/Home' ./gradlew --offline --no-daemon :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleDebugAndroidTest` final exit 0, 1m 2s/94 tasks; 70 tests with zero failures/errors/skips, lint and debug/device-test APKs pass. Initial run exit 1 for four NewApi lint errors, fixed using explicit SDK guards. `bash scripts/verify-docs.sh` and `git diff --check` exit 0. Authorized `adb devices` exit 0 with no devices; real call-end and Home/PiP acceptance NOT VERIFIED, task IN_PROGRESS.
