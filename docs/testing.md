# Testing

## Unit tests

```sh
./gradlew testDebugUnitTest
```

The 57 tests take about 15 seconds and run on the JVM with
[Robolectric](https://robolectric.org/), which provides working Android classes and real SQLite.
Plain JUnit is not enough, because `Grid` and `GridCell` build `Paint` objects and use the
database. `TestEnvironment` creates the singletons that the app normally sets up in
`AppFragmentActivity`.

| Test class | Covers |
| --- | --- |
| `GridCageTest` | Cage permutations, cage maths, hidden operators, cage storage strings |
| `GridDefinitionTest` | Solver, grid definitions, rejected definitions, share URLs |
| `GridGeneratorTest` | Puzzle validity at every size and difficulty, and seed reproducibility |
| `GridStorageTest` | Restoring a real game saved by revision 599, its undo history, save round trips |
| `DuplicateGridMigrationTest` | Merging duplicate hidden-operator grids in the 605 upgrade |

### Reference data

Some tests use real output of MathDoku 2.12, recorded on a Pixel 5:

- `GridGeneratorTest` holds two puzzles and their seeds. Today's code rebuilds them exactly.
- `fixtures/game-in-progress-r599.txt` is a hidden-operator game in progress. It was read from
  the database after the upgrade test, so it passed through the upgrade path once.

**A failing seed test means the same seed no longer gives the same puzzle.** Treat that as a
breaking change: do not update the expected values without bumping the generator revision. The
6x6 and 9x9 references came from the current code, not from 2.12.

### Time limit

Gradle stops any test task after 5 minutes. A broken generator can loop forever, and without the
limit it would hang CI instead of failing it.

### Checking that the tests can fail

Each of these deliberate bugs was made in a scratch copy, and each one was caught:

| Bug introduced | Result |
| --- | --- |
| Random number multiplier changed | Seed tests hang, then the time limit fails the build |
| Subtraction operator weight changed by 1 | 3 tests failed |
| Solver accepts puzzles with several solutions | 1 test failed |
| Subtraction permutations wrong | 6 tests failed |
| Two cell fields swapped when loading a save | 3 tests failed |
| Undo pencil marks altered when loading a save | 2 tests failed |
| Cage size limit removed from definitions | Test never finished |

### Not covered

- User interface, statistics queries and charts, and `GameFileConverter`.
- M3, which is not fixed yet.
- M9 on a device. Its replay and statistics repair are covered by unit tests only.

## Device testing

Always select a device with `adb -s`, and use `--user 0` for package commands, because both phones
have a second profile. Never touch the Pixel 10's work profile.

| Device | Serial | Android | Use |
| --- | --- | --- | --- |
| Pixel 5, USB | `13231FDD4004JG` | 14 (API 34) | Default test device |
| Pixel 10, wireless | `adb-55201FDCR007PE-6L0b3K._adb-tls-connect._tcp` | 17 (API 37) | Edge-to-edge and predictive back |

To install a 2013 build, see the method in the [release history](release-history-2024.md).

### Testing R8

R8 only runs on release builds, so test one on a device. To reach the debug menu in a shrunk build,
use a scratch copy with `isDebuggable = true` in the release block, and sign it with the debug key.

### Tips for scripted runs

- Unit tests do not reach activities, fragments, the drawer or the pagers, so changes there need
  a device run. Test rotation and process death as well as normal use.
- To test killing the app, press Home, run `am kill`, and return through Recents. Starting the
  app with `monkey` opens a new puzzle screen on top instead of resuming.
- The debug menu's "Unlock Archive + stats" takes effect after the next launch.
- Back only undoes on screens under 360dp wide, in the default layout which has no undo button. To
  test it on a phone, use `wm density 520` on the Pixel 5, and `wm density reset` afterwards.
- Swipe-only mode runs the animated hint strip, and `uiautomator dump` returns nothing while it moves.
- Screenshots of the PIN screen come back empty, and generating a puzzle is often too quick to
  rotate during it. A scratch build with a `Thread.sleep` in the generator makes that repeatable.
