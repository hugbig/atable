<h1 align="center">À Table !</h1>

<p align="center">
  <a href="https://github.com/hugbig/atable/actions/workflows/tests.yml"><img src="https://github.com/hugbig/atable/actions/workflows/tests.yml/badge.svg" alt="Tests"></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84" alt="Android 8.0+">
  <img src="https://img.shields.io/badge/languages-English%20%7C%20Fran%C3%A7ais-FF4545" alt="Languages: English, Français">
  <a href="LICENSE"><img src="https://img.shields.io/github/license/hugbig/atable" alt="License: MIT"></a>
</p>

An Android app and two home screen widgets that show your next meal, from the weekly menu you plan
with Claude. Everything stays on the phone. There is no account, no server and no network
permission.

> **Project status (December 2026).** The design and the build plan are done, and the `menu.json`
> format and the Claude skill are ready to try. The Android project builds, but for now
> it is an empty shell: this README describes what version 1 will do.

*À table !* is what you call out in French when the meal is ready.

## The idea

Every week, Claude plans the meals: a table of the week, detailed recipes and a shopping list. To
know what is for dinner tonight, you had to reopen the conversation.

À Table ! receives that menu through the Android share sheet and keeps it on the phone. A widget
shows the meal of the moment, and one tap opens the recipe.

```
┌──────────────────────────────────┐
│ Tonight                 ┌──────┐ │
│ Fondue                  │      │ │
│ savoyarde               │ image│ │
│ Saturday 19 Dec         └──────┘ │
│ 20 min, serves 3                 │
└──────────────────────────────────┘
```

## How it works

1. **Claude plans the menu** and delivers a `menu.json` file next to its usual document.
2. **You share that file** from the Claude Android app to À Table !.
3. **The app checks the file** and shows a summary before it replaces the current week.
4. **The widgets show the meal of the moment** and change by themselves during the day.

## What version 1 does

- **Two independent widgets**, 4 × 2 and 2 × 2, resizable, usable alone or together.
- **The meal of the moment:** breakfast from midnight, lunch from 11:00, dinner from 18:00. The
  lunch and dinner times can be changed.
- **Empty slots are skipped:** the widget shows the next planned meal, with its real date.
- **An image for every meal:** an illustration per dish family (pasta, soup, gratin…), or your own
  photo of the dish.
- **The week, the recipes and the shopping list**, readable in the app without a connection.
- **Adjustable look:** accent colour, background and text colours, background opacity, image on or
  off. AMOLED black and red by default.
- **Three ways to bring a menu in:** share the file, paste its content, or pick it from the phone's
  files.
- **English and French.** The app follows the phone's language, and the per-app language setting on
  Android 13 and later. Menu text (dish names, recipes) is shown as written in `menu.json`,
  whatever its language.

## What it does not do

- It does not generate menus: that is Claude's job.
- It does not connect to anything: no account, no sync, no telemetry, no ads.
- It does not read Word documents. The document stays your reading copy.
- It does not promise a meal change to the second: Android and some manufacturers (ColorOS,
  OxygenOS…) can delay background work by a few minutes.

## Getting Claude to produce the menu

The [claude-menus/](claude-menus/) folder holds everything Claude needs.

| File                                                                                         | Purpose                                                                    |
| -------------------------------------------------------------------------------------------- | -------------------------------------------------------------------------- |
| [weekly-menu-atable/SKILL.md](claude-menus/weekly-menu-atable/SKILL.md)                       | A Claude skill: plan the week, then produce the document and `menu.json` |
| [weekly-menu-atable/menu-json-format.md](claude-menus/weekly-menu-atable/menu-json-format.md) | The file format and the list of dish families                              |
| [weekly-menu-atable/menu-example.json](claude-menus/weekly-menu-atable/menu-example.json)     | A fictional example menu (in French)                                       |
| [project-instructions.md](claude-menus/project-instructions.md)                               | A short version to paste into a Claude project, and the prompts to use     |

Two ways to use it:

- **With the skill:** add the `weekly-menu-atable` folder to your Claude skills. It triggers when
  you ask for the week's menu.
- **Without the skill:** paste the block from
  [project-instructions.md](claude-menus/project-instructions.md) into your project instructions and
  attach the format and the example.

### The format in short

```json
{
  "schemaVersion": 1,
  "periodStart": "2026-12-17",
  "periodEnd": "2026-12-23",
  "days": [
    {
      "date": "2026-12-19",
      "lunch": { "title": "Steak haché + frites", "family": "meat" },
      "dinner": { "title": "Fondue savoyarde", "family": "fondue", "recipeId": "fondue" }
    }
  ],
  "recipes": [ { "id": "fondue", "title": "Fondue savoyarde", "servings": 3, "prepMinutes": 20 } ],
  "shoppingList": [ { "category": "Crèmerie", "items": ["200 g de comté"] } ]
}
```

A meal that is not planned is simply absent. The full reference is in
[menu-json-format.md](claude-menus/weekly-menu-atable/menu-json-format.md).

## Technical choices

| Topic        | Choice                                                                        | Why                                                                    |
| ------------ | ----------------------------------------------------------------------------- | ---------------------------------------------------------------------- |
| Language     | Kotlin, native Android                                                        | The only way to get a real, customisable home screen widget            |
| Screens      | Jetpack Compose, Material 3                                                   | The current Android standard                                           |
| Widgets      | RemoteViews                                                                   | Text that fits long dish names, predictable behaviour across launchers |
| Menu storage | A local JSON file                                                             | One active menu, no need for a database                                |
| Settings     | DataStore                                                                     | Simple and reliable                                                    |
| Refresh      | An inexact alarm at each meal change, plus a periodic refresh as a safety net | No sensitive permission to ask for                                     |

The code has four parts: `domain` (the rule that picks the meal to show, with no Android dependency
and tested on the build machine), `data` (reading and storage), `ui` (screens) and `widget`.

- Application ID: `fr.atable.menus`
- Minimum Android version: 8.0 (API 26)
- Test device: OnePlus 12 (CPH2581) on Android 17, ColorOS 17

## Privacy

- The app declares no Internet permission. The CI fails if one appears.
- Menus, settings and photos stay in the app's private storage. Android cloud backup is turned off
  for this data.
- This repository contains no real menu. The example is fictional.

## Build and install

The app builds on Linux or WSL with the Android command-line SDK and installs on the phone with
`adb`. It is not distributed on Google Play. No Android Studio and no emulator are needed.

### Requirements

- JDK 17 or later.
- The [Android command-line tools](https://developer.android.com/studio#command-line-tools-only),
  unpacked in `~/Android/Sdk/cmdline-tools/latest`, then:

  ```sh
  export ANDROID_HOME="$HOME/Android/Sdk"
  "$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" --licenses
  "$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" "platform-tools" "platforms;android-37.2" "build-tools;37.0.0"
  ```

- Either `ANDROID_HOME` in your environment, or a `local.properties` file at the root of the
  repository with `sdk.dir=/home/you/Android/Sdk`.

The SDK takes about 650 MB and the Gradle cache about 1.1 GB after the first build.

### Build

```sh
./gradlew :app:assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

### Install

Turn on *Developer options* and *USB debugging* (or *Wireless debugging*) on the phone, connect it,
then:

```sh
adb devices
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Development

```sh
./gradlew :app:lintDebug :app:testDebugUnitTest   # lint and unit tests
python3 scripts/check_menu_example.py             # the example menu against the documented format
```

Lint warnings fail the build. See [CONTRIBUTING.md](CONTRIBUTING.md).

## Roadmap

Automatic menu sync, with no share gesture, is considered for a version 2. It would need network
access and an intermediate storage, which version 1 avoids on purpose.

## License

[MIT](LICENSE)
