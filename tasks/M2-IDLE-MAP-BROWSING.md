# M2-IDLE-MAP-BROWSING

- Milestone/status: M2 / IN_PROGRESS pending physical-device acceptance.
- Requirements: M2-NAV-001, M2-QA-001.
- Scope: idle map initially follows current position; gestures pause following until existing GPS/recenter action; repeatable cycles; automatic lifecycle/attachment/search restoration respects browsing.
- Files: GoogleMapsController.kt, IdleMapLocationPolicy.kt, IdleMapLocationPolicyTest.kt and reconciled docs/task.
- Dependencies/approval: explicit user flow; existing Navigation SDK and foreground LocationManager. No new dependency, permission, service, schema, setting or architecture owner.
- Decision: ADR-080. Keep follow intent per retained widget controller; new controller follows by default. SDK gesture reason avoids treating application camera moves as browsing.
- Risks: SDK-native gesture delivery, fresh location availability and view lifecycle need real-device confirmation. Stale callbacks must not move the camera after browsing begins.
- Acceptance: initial center/follow; pan/zoom/tilt/rotate pause; location updates do not snap back; GPS centers and follows again; repeated gestures pause again. Browse survives pause/resume, expansion/collapse, search return and retained recreation. Active navigation camera/routes, search/location permissions and other widgets stay unchanged.
- Verification: unit regressions plus full JVM/lint/debug/device-test APK builds, docs validation and diff check. Phone acceptance requires repeated compact/expanded browse/GPS cycles while moving, pause/resume/recreation, permission loss/restoration and active-route regression. No phone tests executed yet.

- Results (2026-11-22 21:35 IST): `JAVA_HOME='/Applications/Android Studio.app/Contents/jbr/Contents/Home' ./gradlew --offline --no-daemon :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleDebugAndroidTest` exit 0, 1m 6s/94 tasks; 66 JVM tests, zero failures/errors/skips, lint and debug/device-test APK builds pass. `bash scripts/verify-docs.sh` exit 0 (24 required files, 27 PRD IDs, 12 types/JSON/links); `git diff --check` exit 0. Device APK compiled only, phone checks NOT VERIFIED; task remains IN_PROGRESS.
