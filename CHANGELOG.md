# Changelog

All notable changes to this project are documented in this file. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and versions follow
[Semantic Versioning](https://semver.org/).

## [Unreleased]

### Added

- Project documentation, the `menu.json` format and the Claude skill that produces it
  (`claude-menus/`).
- Android project skeleton: an empty app in English and French that builds, with no network
  permission and cloud backup turned off.
- Reading and validation of `menu.json`: a menu wrapped in chat prose or a code fence is accepted,
  an invalid one is refused with a precise reason, and tolerated oddities are reported as warnings.
  Hostile content (a megabyte of code fences, very deep nesting, dates in the year 999999999) is
  refused quickly instead of freezing or crashing the app.
- The rule that picks the meal to show: breakfast from midnight, lunch from 11:00, dinner from
  18:00, empty slots skipped, with the next change computed across daylight saving changes.
- Local storage: the active menu in one file replaced atomically, and the settings (meal change
  times, widget styles, shopping ticks). A damaged file is treated as no menu.
- Importing a menu: from the share sheet, the clipboard or the file picker, with a review screen
  before the current menu is replaced and a precise message when the content is refused.
- Home and Menus screens, in English and French: the meal of the moment, today's three meals, the
  active menu and its deletion.
- Import hardening: over-long titles and texts are shortened when a menu is read, a read that
  ends after Cancel or after another import is ignored, only the menu shown on the review screen
  can be confirmed, a failing source app is reported as an unreadable file, and a copied link is
  read with the same size limit as a shared file.
- Two home-screen widgets, 4 × 2 and 2 × 2, resizable: the meal of the moment with its date, plus
  the recipe's time and servings and an image on the large one. A tap opens the app; without a
  menu it opens the Menus tab. They follow the app's language and refresh when the menu changes
  and when the app is opened.
- The widgets change meal on time: an inexact alarm (no special permission) redraws them a few
  seconds after each change, and they are also redrawn after a restart, an app update, and a
  change of clock, time zone or language.
- Week tab: every day of the menu, three meals a day. A meal that has a recipe is
  marked "Recipe", on Home too, and opens it (ingredients to tick, steps, notes; the screen stays
  on while cooking). A tap on a widget opens the recipe of the meal shown, or Home when it has
  none.
- Shopping list, from the Menus tab, with ticks that are kept until the next menu.
- Settings tab: the times at which lunch and dinner take over, and for each widget format its
  accent, background and text colours (a palette or a typed code), the opacity of the background
  and whether the image is shown, with a live preview and a warning when the text would be hard
  to read. Changes apply to the placed widgets at once.
- Personal photos: from the Menus tab, give a dish a photo of your own, picked with the system
  photo picker (no permission). It replaces the illustration in the app and on the widgets and is
  kept for later menus that have the same dish.
- An illustration for each of the 31 dish families, and one for each meal slot when the menu
  gives no family. Drawn for this project (`design/illustrations/`).
- An adaptive launcher icon showing the logo of the app, a cloche on its tray
  (`design/logo.svg`), and a workflow that builds the APK of `main`.
- Six more dish families: `seafood`, `asian`, `tacos_wraps`, `barbecue`, `legumes` and
  `eating_out`, 31 in all.

### Changed

- The app and the widgets now use the Catppuccin Mocha colours, with an accent chosen in the
  settings among red (the default), mauve and peach. A widget follows the accent of the app until
  it is given its own colour; widgets still on the former black, red and white defaults take the
  new ones. The colour palette of the settings offers the Mocha colours, pure black and white.

- The minimum Android version is now 9 (API 28), so that every photo follows the orientation
  recorded by the camera.

### Fixed

- A saved menu whose texts contain code fences is read back instead of being lost at the next
  start.
- Confirming an import leaves the review at once: a second tap no longer saves the menu twice, and
  a save that ends after Cancel no longer reports over the closed screen.
