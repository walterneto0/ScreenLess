# Contributing

Issues and pull requests are welcome. Please write them in English.

## Before you start

For anything larger than a fix, open an issue first. Behavior is described in [`docs/specs`](docs/specs); a change in behavior starts with a change in its spec.

## Guidelines

- Keep blocking rules pure and tested. `Rules.reason` makes the decision; `Policy` only gathers data.
- When a screen cannot be recognized with certainty, do not block it.
- Never block the phone app or emergency calls.
- Never store or send what is read from the screen.
- Keep view ids of third-party apps in one file per app, with the version they were verified on.
- Add UI text to `values/strings.xml` and to every `values-<code>/strings.xml`; a test checks that none is missing.

## Checks

```bash
./gradlew testDebugUnitTest assembleDebug
```

Blocking depends on the manufacturer, so test it on a physical device and mention the model in the pull request.

## License

By contributing, you agree that your contribution is licensed under the [project license](LICENSE.md).
