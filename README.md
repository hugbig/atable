<p align="center"><img src="design/logo.svg" width="112" alt="À Table ! logo: a cloche on its tray"></p>

<h1 align="center">À Table !</h1>

<p align="center">
  <a href="https://github.com/hugbig/atable/actions/workflows/tests.yml"><img src="https://github.com/hugbig/atable/actions/workflows/tests.yml/badge.svg" alt="Tests"></a>
  <a href="https://github.com/hugbig/atable/actions/workflows/build.yml"><img src="https://github.com/hugbig/atable/actions/workflows/build.yml/badge.svg" alt="Build"></a>
  <img src="https://img.shields.io/badge/Android-9%2B-3DDC84" alt="Android 9+">
  <img src="https://img.shields.io/badge/languages-English%20%7C%20Fran%C3%A7ais-F38BA8" alt="Languages: English, Français">
  <a href="LICENSE"><img src="https://img.shields.io/github/license/hugbig/atable" alt="License: MIT"></a>
</p>

An Android app and two home screen widgets that show your next meal, from the weekly menu you plan
with Claude. Everything stays on the phone. There is no account, no server and no network
permission.

> **Project status (December 2026).** Version 1 is feature-complete and in daily use on its test
> phone. It has not been released on a store: see [Install on a phone](#install-on-a-phone).

*À table !* is what you call out in French when the meal is ready.

## The idea

Every week, Claude plans the meals: a table of the week, detailed recipes and a shopping list. To
know what is for dinner tonight, you had to reopen the conversation.

À Table ! receives that menu through the Android share sheet and keeps it on the phone. A widget
shows the meal of the moment, and one tap opens the recipe.

<p align="center"><img src="design/screenshots/widget-large.png" width="440" alt="The large widget on a home screen, here in French: tonight's dish, its date, its cooking time and servings, and the illustration of a sandwich"></p>

## How it works

1. **Claude plans the menu** and delivers a `menu.json` file next to its usual document.
2. **You share that file** from the Claude Android app to À Table !.
3. **The app checks the file** and shows a summary before it replaces the current week.
4. **The widgets show the meal of the moment** and change by themselves during the day.

## What it does

- **Two independent widgets**, 4 × 2 and 2 × 2, usable alone or together. They are declared
  resizable; whether you can resize them depends on your launcher.
- **The meal of the moment:** breakfast from midnight, lunch from 11:00, dinner from 18:00. The
  lunch and dinner times can be changed.
- **Empty slots are skipped:** the widget shows the next planned meal, with its real date.
- **An image for every meal:** an illustration for each of the 31 dish families (pasta, soup,
  gratin…), drawn for this project, or one per meal slot when the menu gives no family.
- **Your own photos:** give a dish a photo from your gallery. It replaces the illustration, in the
  app and on the widgets, every time that dish is on the menu. No permission is asked.
- **The week, the recipes and the shopping list**, readable in the app without a connection. A meal
  that has a recipe opens it; the screen stays on while you cook, and the ticks of the shopping
  list are kept until the next menu.
- **Adjustable look, per widget format:** accent, background and text colours, background opacity,
  image on or off, with a live preview.
- **Catppuccin Mocha look:** the app and the widgets use the Mocha colours, with an accent chosen
  among red, mauve and peach. A widget follows that accent until it is given its own colour.
- **Three ways to bring a menu in:** share the file, paste its content, or pick it from the phone's
  files.
- **English and French.** The app follows the phone's language, and the per-app language setting on
  Android 13 and later. Menu text (dish names, recipes) is shown as written in `menu.json`,
  whatever its language.

## What it does not do

- It does not generate menus: that is Claude's job.
- It does not connect to anything: no account, no sync, no telemetry, no ads.
- It does not read Word documents. The document stays your reading copy.
- It does not promise a meal change to the second. The widgets are redrawn by an inexact alarm,
  which Android may deliver up to ten minutes late, and some manufacturers (ColorOS, OxygenOS…)
  delay background work further. Opening the app always brings the widgets up to date.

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
- Minimum Android version: 9 (API 28)
- Test device: OnePlus 12 (CPH2581) on Android 17, ColorOS 17

## Privacy

- The app declares no Internet permission. The CI fails if one appears.
- Its only permission is to be told when the phone has restarted, to redraw the widgets. No access
  to files, photos, contacts or location: the file picker and the photo picker hand over only what
  you choose.
- Menus, settings and photos stay in the app's private storage. Android cloud backup is turned off
  for this data.
- This repository contains no real menu. The example is fictional.

## Install on a phone

The app is not on Google Play. You install its APK file yourself, in one of two ways. Both need
Android 9 or later.

### Option 1: install a ready-made APK, without a computer build

1. Sign in to GitHub and open the latest successful run of the
   [Build workflow](https://github.com/hugbig/atable/actions/workflows/build.yml). At the bottom of
   the page, under *Artifacts*, download `a-table-debug-apk`. GitHub only offers artifacts to
   signed-in users.
2. Unzip the download: it contains `app-debug.apk`. Get that file onto the phone, for example by
   downloading it from the phone's own browser or by copying it over USB.
3. On the phone, open the file from the file manager. Android asks once to allow that app (the
   browser or the file manager) to install unknown apps: accept, then tap *Install*.
4. If Play Protect warns that it does not know the developer, choose to install anyway. The app is
   not signed by a store.

These APKs are signed with a throwaway key that changes at every build. Android therefore refuses
to install one over a previous install: uninstall À Table ! first, which erases its menu, photos
and settings. To update without losing them, use option 2.

### Option 2: build it and install it with `adb`

This is how the app is updated in place, since every build made on the same computer is signed
with the same key. It works on Linux or WSL, with no Android Studio and no emulator.

**Requirements**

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

**Build**

```sh
./gradlew :app:assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

**Prepare the phone**

1. Open *Settings*, then *About phone* (on some phones, *About device* then *Version*), and tap
   *Build number* seven times. This turns on *Developer options*.
2. In *Developer options*, turn on *USB debugging*, or *Wireless debugging* to work without a
   cable.

**Connect and install**

With a cable, plug the phone in and accept the *Allow USB debugging* prompt on its screen. Without
a cable, the phone and the computer must be on the same Wi-Fi network: in *Wireless debugging*, tap
*Pair device with pairing code*, then run the two commands with the addresses the phone shows (the
pairing port and the connection port are different).

```sh
adb pair 192.168.1.20:37000       # wireless only, once: type the pairing code when asked
adb connect 192.168.1.20:41000    # wireless only
adb devices                       # the phone must be listed as "device"
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

`adb` is in `~/Android/Sdk/platform-tools`. The `-r` option updates the app and keeps its menu,
photos, settings and widgets. Run the same last command after every new build.

### First use

1. Ask Claude for the week's menu (see *Getting Claude to produce the menu*).
2. In the Claude app, tap the `menu.json` file, then *Share*, then *À Table !*. Check the summary
   and confirm.
3. Long-press the home screen, open the widget list and place *Next meal (large)* or
   *Next meal (small)*.

On ColorOS and OxygenOS, if a widget is late by more than a few minutes, open the app's battery
settings and allow background activity. The app never asks for this itself. If the launcher keeps
showing an old icon after an update, restart the phone.

## Development

```sh
./gradlew :app:lintDebug :app:testDebugUnitTest   # lint and unit tests
python3 scripts/check_menu_example.py             # the example menu against the documented format
python3 scripts/svg_to_vector.py                  # the illustrations, after editing a drawing
```

Lint warnings fail the build. See [CONTRIBUTING.md](CONTRIBUTING.md).

The illustrations are drawn as plain SVG in [design/illustrations/](design/illustrations/), one
file per dish family. The script turns them into the Android drawables, and the CI checks that
both stay in sync.

## Roadmap

Automatic menu sync, with no share gesture, is considered for a version 2. It would need network
access and an intermediate storage, which version 1 avoids on purpose.

## License

[MIT](LICENSE)
