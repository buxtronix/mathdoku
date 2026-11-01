# Release checklist

For version 2.15 (versionCode 605). Google Play requires target API 36 for updates, which this
version meets.

## Before uploading

1. Merge the work into `master`, and let CI run on GitHub. It has not run since the toolchain changed.
2. Build a signed release in Android Studio: Build > Generate Signed App Bundle or APK, using the
   existing keystore. Past releases were APKs, and Play will also accept a bundle.
   Use the same key, or Play will refuse the update.
3. Install that signed build on a phone and repeat the checks below. R8 only runs on release builds,
   so debug builds do not prove them.
4. Upload to the internal test track first. This is the first real test of updating through Play.
5. Roll out in stages, and watch for crashes in Play Console.

## Checks for a release build

Unit tests do not cover these. A crash in Statistics caused by R8 passed every unit test.

- New game at several sizes, with visible and hidden operators
- Statistics, and the tabs on it
- Archive, once unlocked, and replay
- All three Settings screens
- Send feedback, up to the email composer with both attachments
- Share from a finished game
- A valid and an invalid share link
- Rotation, and returning after the app is killed

## Play Console

- Release notes. The changelog says: updated for current versions of Android, hidden operator
  games counted correctly in the statistics, and crash fixes.
- Check the Data safety form against `PRIVACY.txt`. The app has no permissions or analytics, and
  feedback goes through the user's own email app.

## Known limits of this release

- The 605 migration has only been tested with small databases.
- Data wiped by the 604 update cannot be recovered.
- Share links open in the browser on Android 12 and later (M6). Fixing that needs an `https` intent
  filter with `autoVerify`, and a Digital Asset Links file on `mathdoku.net`.
- Shared hidden-operator puzzles do not flag wrong cage maths (M3).
- Puzzle solving for share links runs on the UI thread.
