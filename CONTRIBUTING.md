# Contributing to DoIt Reminder

Thank you for checking out **DoIt Reminder**! Contributions, bug reports, OEM device compatibility improvements, and pull requests are welcome.

## Mandatory Attribution & Credits Policy

This project is open source under the **Apache License 2.0** (see [`LICENSE`](LICENSE) and [`NOTICE`](NOTICE)).

When you fork, modify, redistribute, or build upon this repository:
1. **Always preserve creator credits** for **Vaibhav Seth** (`@VaibhavSeth1`, `@_zenron_`, `vaibhav2001seth@gmail.com`) in [`NOTICE`](NOTICE), [`LICENSE`](LICENSE), `README.md`, and the in-app **About** screen.
2. **State your changes clearly** in modified files and commit/release notes (Apache-2.0 Section 4b), without removing or replacing original author attribution.
3. **Preserve 100% offline privacy**: Do not add `INTERNET`, `ACCESS_NETWORK_STATE`, analytics SDKs, ads, or cloud telemetry.

## Development Checklist
- Minimum SDK: Android 8.0 (API 26)
- Target / Compile SDK: Android 16 / API 36 (tested through Android 17)
- Run tests before submitting a PR:
  ```bash
  ./gradlew testDebugUnitTest assembleDebug
  ```
- Never commit `*.jks`, `keystore.properties`, or `local.properties`. Use [`keystore.properties.example`](keystore.properties.example) as a template for local release builds.
