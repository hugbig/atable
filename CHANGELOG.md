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
