# Journal

Newest entries first. Durable findings belong in their own documents; this file records what
was done, what was decided and what is still open.

## Documents

- [Project review](project-review.md): architecture, findings and recommended order of work.
- [2024 release history](release-history-2024.md): timeline of 600 to 604, the data wipe and the target change.
- [Testing](testing.md): how to run the tests, what they cover, and device testing.
- [Release checklist](release.md): what to do before and during a Play release.

## 2026-11-01: Release preparation

Merged into local `master`. Not pushed. See the [release checklist](release.md).

**Done**

- Turned on R8 and resource shrinking, with names kept. The release APK went from 2.3 MB to 0.56 MB.
- Replaced the exported `FileProvider` with the AndroidX provider and per-share read grants (M7).
- Added a manifest `<queries>` entry. Without it, Send feedback silently did nothing at target 30 or
  later, which probably includes the shipped 604.

**Found by testing**

- R8 stripped AChartEngine classes that it creates by reflection, so Statistics crashed. All unit
  tests still passed. AChartEngine is now kept whole.

**Verified on the Pixel 5 (Android 14)** using R8 builds, with no crashes after that fix: all three
Settings screens, Archive, Statistics with rotation, share action, share links, and the production
build. Send feedback reached Gmail with both attachments, and the draft was discarded unsent. A
shell read of the provider was refused.

## 2026-11-01: Targeting API 36

Merged into local `master`. Not pushed. The maintainer played it on the Pixel 10 and it looked good.

**Done**

- Raised compile and target SDK to 36. It built with no code changes, so problems only show at
  runtime on Android 15 or later. Platform 36 was installed automatically by Gradle.
- At target 36 the content started at the top of the screen and ran under the action bar. New
  `WindowInsetsPadding`, used by both base activities, fixes every screen. It only runs on Android 15+,
  and the insets it receives already include the action bar.
- Moved Back from `onBackPressed`, which is not called at target 36, to `OnBackPressedCallback`.
  It also closes the drawer, which relied on a key event that no longer arrives.

**Verified on the Pixel 10 (Android 17)**, with no crashes: finished game view, drawer, Back with the
drawer open, Statistics, Statistics settings, Archive, new game dialog, and landscape.

**Verified on the Pixel 5 (Android 14)**, with no crashes: at target 36 the layout is unchanged, with
no doubled gap. Back undid a real move at a narrow-screen density, and left the app in swipe-only
mode, as the condition intends.

**Not yet tested**

- Playing a game at target 36 on the Pixel 10, which was left to the maintainer to avoid changing
  their games.
- The predictive back gesture itself. Testing used key events.

## 2026-11-01: AndroidX migration

Merged into local `master`. Not pushed. Also run on the Pixel 10 (Android 17) by the maintainer, who
reported it looks good.

**Done**

- Replaced `android-support-v4.jar` with pinned AndroidX libraries chosen for compileSdk 34.
  Jetifier is not needed, because AChartEngine does not use the support library.
- `addDrawerListener` adds rather than replaces, so `setNavigationDrawer` now removes the old
  toggle first.
- Added the Kotlin BOM to resolve a duplicate class conflict from AndroidX.

**Verified on the Pixel 5 (Android 14)**, with no crashes:

- A game in both orientations, and rotating during and cancelling during a deliberately slowed
  generation.
- Drawer, Statistics and its tabs, Archive pager, both in both orientations, and replay from the
  Archive.
- Statistics settings, and Up navigation.
- Returning after the app was killed, on the game, Archive and Statistics screens.
- The production build: starts, generates a game, and has no developer menu.

**Not yet tested**

- Anything on Android 17, and the behaviour at target 36.
- The Puzzle and Archive settings screens, share links and sharing, and Back as undo with the digit
  buttons hidden, on the AndroidX build.

**Learned**

- The APK grew from about 0.6 MB to 2.3 MB. Turning on R8 should win most of that back.

## 2026-10-31: BugSense removed

Merged into local `master` with the build, test and fix work. Not pushed.

- Removed the jar, its API key and the `BUG_SENSE` build mode. A clean build passes, and neither
  APK contains its classes. The lint `NotificationPermission` error went with it.

## 2026-10-31: Replay statistics fix (M9)

Committed on local branch `fix-hidden-operators-and-crashes`.

- `Grid.save` now passes the statistics id. The method is renamed `setIncludedInStatistics`.
- The 605 migration now also repairs grids which have no counted statistics.
- Added 5 tests, two of which failed before the fix. Unit tests only; not tried on a device.

## 2026-10-31: Hidden-operator and crash fixes

**Done** (on local branch `fix-hidden-operators-and-crashes`, committed but not released)

- Fixed M8: `hide_operators` is now read correctly, and a new `DuplicateGridMigration` merges
  existing duplicates when upgrading to 605. Fixing the read alone would have lost progress,
  because the app would go back to the empty statistics rows.
- Fixed M1 (cancelling generation) and M2 (malformed share links).
- Set version 605 / 2.15, which the migration needs. Added 17 tests, written first and seen to fail.

**Verified on the Pixel 5**

- A hidden-operator game started in a real 604 build produced the duplicate grid. After updating
  to 605 there was one grid and one statistics row, and the timer carried on.
- The game was finished under 605 and counted as solved. A cold restart made no new duplicate.
- Four malformed share links showed the invalid link dialog, and a valid one opened its preview.
  There were no crashes. The test app was removed afterwards.

**Learned**

- M9: finished replays compare a solving attempt id with a statistics id. Found by reading, not fixed.
- The migration can rescue existing rows, but games already wiped in 2024 cannot be recovered.

## 2026-10-31: Build modernised and unit tests added

**Done** (committed on local branch `build-and-tests`; the maintainer asked that nothing is pushed
unless they explicitly say so)

- Merged the baseline into `master` and pushed it.
- Upgraded to Gradle 8.14.3 and AGP 8.13.2, build-tools 35.0.0, and pinned the build to JDK 21.
  Target and compile SDK stay at 34 for now.
- `DevelopmentHelper.mMode` now follows the build type. Checked in the APKs: debug is
  `DEVELOPMENT`, release is `PRODUCTION`.
- Added 34 Robolectric unit tests. `./gradlew build` passes, and a debug build ran on the Pixel 5
  without a crash. The test app was removed afterwards.

**Learned**

- Today's generator rebuilds exactly the puzzles that 2.12 made from the same seeds, so generation
  has not changed since 2013.
- A broken random generator makes puzzle generation loop forever, so test tasks now have a 5-minute
  limit. The release app has no such limit, although the user can cancel generation.

## 2026-10-31: Baseline committed

- Committed the 604 source unchanged on branch `baseline-604`, followed by these docs. Not pushed
  or merged to `master`.
- Next: build mode from build type, unit tests, M8, then AndroidX and API 36.

## 2026-10-31: Upgrade test finished

- Upgraded a real 2.12 database to the 604 source with the old thresholds on the USB Pixel 5, in
  `PRODUCTION` then `DEVELOPMENT` mode. No crash, no data loss. Undo, finishing a game, and statistics
  all worked, so the 2024 failure was not reproduced. Details are in
  [release-history-2024.md](release-history-2024.md).
- Found bug M8: `hide_operators` is read back wrongly, so hidden-operator games are duplicated and
  never count as solved. It exists in 2.12 as well. Not fixed yet.
- Decided to leave the thresholds at 604.
- Removed the test app from the device. No repo source was changed; the test builds lived in the
  scratch directory.

## 2026-10-31: Upgrade test started; API 36 confirmed as a goal

- The maintainer confirmed that API 36 work matters: a goal is to update the app for modern devices.
- The full Play history shows 2.12 (599) was live from 2013 to 2024, with 2.13K installs.
- Test device: USB Pixel 5, serial `13231FDD4004JG`, Android 14, Mathdoku not previously
  installed. The wireless Pixel 10 must not be used.
- Prepared 2.12 re-signed with the debug key, and a PRODUCTION debug build of the 604 source
  with the old upgrade thresholds. Both are scratch files; the repo is unchanged.
- Blocked: Play Protect rejected the 2.12 install. Nothing was installed and no settings were changed.

## 2026-10-31: Reconstructing the 2024 releases

**Done**

- Matched the maintainer's Play Console list against Studio's log, file timestamps and old APKs on
  this machine (read-only), and wrote [release-history-2024.md](release-history-2024.md).
- Corrected the review. No source files were changed.

**Decided**

- Withdrew the advice to restore the old upgrade thresholds. They stay at 604 until the
  2.12 upgrade failure has been reproduced.
- The working tree is the exact 604 source, so it should be committed unchanged as the baseline.

**Learned**

- The schema has been identical since 2.0.0, so the wipe was not caused by a schema change.
  The maintainer recalls an incompatibility, and the timeline fits, but the real fault is unknown.
- A `CellChange` format difference looked promising but was compiler output.
- The target drop to 34 came minutes after uploading 601, with no device test in between.
- 600 to 603 probably shipped in `DEVELOPMENT` mode.

**Open, for the maintainer**

- Any memory of the actual 2.12 upgrade failure, and any Play Console message about 601.
- Current Play policy status. Whether to commit the baseline, and whether to run the upgrade test.

## 2026-10-31: Initial project review

**Done**

- Reviewed the repo and wrote [project-review.md](project-review.md).
- Built and linted a scratch copy of the working tree: `assembleDebug` and `lintDebug` pass with
  `~/.jdks/jbr-21.0.11`, with 185 lint issues.
- Disassembled the shipped 2.14 (604) APK to compare it with the source.
- No source files were changed. The app was not run on a device, and `docs/` is not yet committed.

**Learned**

- Android Studio's bundled JBR is Java 25, which Gradle 8.10 cannot run. Use JBR 21.
- The uncommitted working tree appears to be the 604 release; `master` is not what shipped.
- The shipped APK wipes all user data when upgrading from below 604.
- Play now requires target API 36 for updates; the app targets 34.
- A suspected crash in `GridCage.showBadCageMath` on shared puzzles is not real, because the method
  has no callers. The related loss of behaviour is recorded as M3.

**Open, for the maintainer**

- Reason for the `oldVersion < 604` change, and whether to restore the old thresholds.
- Reason for dropping the target from 35 to 34.
- Play Console status of the app, and ownership of `mathdoku.net` and `mathdoku.org`.
