# Security policy

## Supported versions

Only the [latest release](../../releases/latest) receives security fixes.

## Reporting a vulnerability

Please do not open a public issue. Report it privately through
[GitHub private vulnerability reporting](../../security/advisories/new).

Include the affected version, a description of the problem and, if possible, steps to reproduce.
You should get an answer within a week. This is a hobby project maintained in spare time, so a fix
may take longer.

## Scope

The app has no network permission and stores its data in its private storage. The only untrusted
input is the `menu.json` it is given through the share sheet, the clipboard or the file picker.
Problems in how that input is read, validated or displayed are in scope. Issues in Android, the
launcher or the Claude app should be reported to their vendors.
