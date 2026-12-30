# Trash Alert

A small, offline Android app that reminds you **the evening before** your trash is collected, and tells you whether the bin actually has to be put out.

Waste companies publish a calendar once a year. You enter (or import) those dates once, and the app notifies you at a time you choose on the evening before each pickup. Everything stays on the device: no account, no server, no network access.

Built as a personal app, sideloaded onto a single phone. It is not published on any app store.

## Features

- **Evening-before reminders**: a local notification fires at a configurable time (default 19:00) on the day before each pickup. It survives phone reboots.
- **Put-out aware**: each trash type is marked as "needs to be put out" or not. The notification wording differs accordingly ("Put it out tonight!" vs. "No need to put it out."), and only pickups that need action show a *Put out* badge in the list.
- **Trash types with colors**: create your own types (e.g. general waste, organic, recyclables, two different paper collectors) and give each a color. Every pickup card is tinted with its type's color.
- **Upcoming list**: pickups grouped by month, starting from today. A switch shows past entries too.
- **CSV import**: load a whole year of dates at once (see below). Re-importing the same file is safe; existing entries are skipped.
- **One pickup per type and day**: enforced by a unique constraint in the database.
- **Languages**: English (default), German, Swedish, selectable in the settings and remembered across restarts.
- **Dark mode** and Material You dynamic colors.

## CSV import

Tap the upload icon on the *Upcoming* screen and choose a file. One line per pickup:

```csv
Datum,Art
26.08.2026,Restmüll
2026-08-27,Biomüll
```

- Columns: `date,type`. The first line may be a header (a first line whose date can't be parsed is skipped).
- Dates: `dd.MM.yyyy` (e.g. `26.8.2026`) or ISO `yyyy-MM-dd`.
- The type must match the name of a trash type you **already created** in the app (case-insensitive). Rows with an unknown type or an unreadable date are listed in the result dialog and not imported.
- Entries that already exist (same type, same day) are skipped and counted separately.

### Generating the import file from the Berlin PDF calendars (Claude skill)

Typing a year of dates is tedious, so the repo ships a [Claude Code](https://claude.com/claude-code) skill, `berlin-abfuhrkalender`, in `.claude/skills/`. It is picked up automatically when you open this repository in Claude Code.

It turns the pdf calendars generated on the trash collection companies' websites into one import-ready CSV.
For example:

- the **ALBA** "Abfallkalender" (Wertstoffe / Papier, text codes `WT` / `PT`)
- the **BSR** "Abfuhrkalender" (Hausmüll / Biogut, read from the colored icons; shifted days marked with a warning triangle are taken as printed)
- optionally a **rule-based pickup** that is on no calendar, e.g. a private paper collector on the 3rd Thursday of every month

Usage: open the repo in Claude Code and ask, for example:

> Here are this year's calendars `alba.pdf` and `bsr.pdf`. Create the import CSV for 2027. My types are called Wertstoffe, Papier - ALBA, Restmüll and Biomüll, and I have a paper collector on the 3rd Thursday of every month named "Papier - Example".

The skill asks for your trash type names (they must match the types you created in the app), extracts the dates, merges them with `merge_and_sort.py` and reports every shifted pickup so you can double-check it. Then copy the CSV to the phone (`adb push file.csv /sdcard/Download/`) and import it.

`merge_and_sort.py` also works standalone: `python3 .claude/skills/berlin-abfuhrkalender/scripts/merge_and_sort.py --help`. The skill is specific to the layout of the ALBA and BSR calendars; for other cities you would adapt its extraction steps.

## Tech stack

| Area | Choice |
|---|---|
| Language / UI | Kotlin, Jetpack Compose, Material 3 |
| Persistence | Room (pickups, types), DataStore (reminder time), SharedPreferences (language) |
| Scheduling | `AlarmManager.setExactAndAllowWhileIdle` + a boot receiver that reschedules all future alarms |
| Navigation | Navigation Compose |
| Tests | JUnit, Robolectric (JVM, no device needed), kotlinx-coroutines-test |

Primary keys are UUID strings. The package is `app.trashalert`; `minSdk` 28, `compileSdk`/`targetSdk` 37.

## Building

**Requirements**

- Android Studio (recent enough for AGP 9) or the Android command-line SDK, with the **Android 17 (API 37)** platform installed
- A JDK 25. The daemon toolchain is pinned in `gradle/gradle-daemon-jvm.properties`; the JDK bundled with Android Studio works
- The Gradle wrapper (9.7.0) downloads itself on first use

**Setup**

Create `local.properties` in the project root (it is git-ignored) pointing at your SDK, unless Android Studio already did this for you:

```properties
sdk.dir=/path/to/Android/sdk
```

**Build and test from the command line**

```bash
# macOS example: use Android Studio's bundled JDK
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"

./gradlew assembleDebug        # APK: app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest    # unit + Robolectric tests, no emulator required
```

Or just open the folder in Android Studio and press *Run*.

**Install on a phone**

Enable *Developer options → USB debugging* on the device, connect it, then:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

On first start the app asks for notification permission. For punctual reminders, also allow **exact alarms** for the app; the settings screen shows a hint with a shortcut if either permission is missing.

## Project layout

```
app/src/main/java/app/trashalert/
├── data/            Room entities/DAOs, repository, CSV parser, settings
├── notifications/   alarm scheduling, receivers (alarm + boot), notification builder
└── ui/              Compose screens, navigation, theme
app/src/main/res/    strings in values/ (en), values-de/, values-sv/
app/schemas/         exported Room schema
.claude/skills/      Claude skill that builds the import CSV from the Berlin PDF calendars
```

## Notes

- The database schema is still at version 1 with no migrations. If the schema changes, existing local data is wiped (`fallbackToDestructiveMigration`). Add proper migrations before relying on long-lived data across schema changes.
- Robolectric 4.16.1 does not support API 37 yet, so the DAO tests are pinned to API 34 with `@Config(sdk = [34])`. This only affects the simulated framework in tests, not the app.

## License

[MIT](LICENSE)
