# Contributing

Thanks for your interest. Bug reports, results from other phones and launchers, translations and
pull requests are welcome.

## Reporting a bug

Open an [issue](../../issues/new/choose) with the phone model, the Android version, the launcher,
the app version and what you expected to see. For an import problem, attach a `menu.json` that
reproduces it, with anything private removed.

## Making a change

1. Open an issue first for anything larger than a small fix, so we can agree on the approach.
2. Create a branch from `main`.
3. Add or update tests for any behaviour you change, and run the lint and the tests:

   ```sh
   ./gradlew :app:lintDebug :app:testDebugUnitTest
   ```

4. The rule that picks the meal to show, the `menu.json` parser and the labels live in the
   `domain` and `data` packages and are covered by unit tests that run without a phone. Widgets and
   screens have to be checked on a real device: say which one in the pull request.
5. Every text shown to the user goes in `app/src/main/res/values/strings.xml` (English) and
   `values-fr/strings.xml` (French). Do not hard-code text in Kotlin.
6. Write commit messages in the [Conventional Commits](https://www.conventionalcommits.org) style
   (`feat:`, `fix:`, `docs:`, `test:`…) and add a line to [CHANGELOG.md](CHANGELOG.md) for
   user-visible changes.

## Adding a language

Copy `app/src/main/res/values/strings.xml` to `values-<code>/strings.xml`, translate it and add the
language to `app/src/main/res/xml/locales_config.xml`.

## Privacy

Never commit a real menu, a real shopping list or anything else personal. The example in
`claude-menus/` is fictional and must stay so.

## License

By contributing, you agree that your contributions are released under the [MIT license](LICENSE).
