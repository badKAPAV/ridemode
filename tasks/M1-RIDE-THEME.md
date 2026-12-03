# M1-RIDE-THEME — Selectable Ride appearance

- Milestone/status: M1 / IN_PROGRESS.
- Requirements: M1-APP-001, M1-RIDE-001, M1-PERSIST-001, M1-WIDGET-001, M1-DESIGN-001, M1-QA-001.
- Authorization: User requests light support and Light/Dark/System Settings selection with existing Material 3 Expressive components and unchanged widget/ride logic.
- Scope/files: RideThemeMode, existing DataStore preferences/VM, RideTheme, Ride/editor composition roots, SettingsScreen/strings, policy test, proposed defaults and reconciled docs.
- Dependencies: Existing Material 3 Expressive and DataStore; no dependency, architecture, permission or schema change.
- Risks: Dynamic palette contrast and large-font selector wrapping require phone review; native SDK styling is provider-owned. Preserve all prior uncommitted changes.
- Acceptance: Light and Dark override system; System follows Android; choice persists across restart; missing/unknown key preserves Dark. Dashboard and editor share palette. Widget sources/actions/layout, route/session, confirmation timing and OLED/wake behavior stay unchanged.
- Decision: ADR-079, delegated theme/persistence presentation choices.
- Verification: JVM policy tests, lint, debug and device-test APK compilation, docs validator, diff check. Phone acceptance: all three choices plus restart, system change, representative widgets/editor, saver/wake and ongoing navigation. No phone tests run yet.

- Verified 2026-11-22 12:18 IST: `JAVA_HOME='/Applications/Android Studio.app/Contents/jbr/Contents/Home' ./gradlew --offline --no-daemon :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleDebugAndroidTest` exit 0, 1m 27s/94 tasks; 64 JVM tests, zero failures/errors/skips, lint, debug and device-test APK builds pass. Initial sandbox attempt exited 1 on Gradle cache lock access; approved cache access retry passed. `bash scripts/verify-docs.sh` and `git diff --check` exit 0. Device tests were compiled only; all physical acceptance remains NOT VERIFIED, task IN_PROGRESS.
