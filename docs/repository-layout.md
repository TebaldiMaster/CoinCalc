# Repository layout and development branches

The `main` branch holds the stable Linux app, the shared core, the common documentation and the site. The code of the other platforms is in `platforms/<system>/v<VERSION>`, even when they are stable. The table describes the full layout of the development branches.

| Path | Contents |
| --- | --- |
| `core/` | Home of the Rust core and versioned C ABI |
| `platforms/linux/` | Python/GTK launcher and application, also used by legacy Windows GTK |
| `platforms/android/` | Kotlin/Compose Gradle project |
| `flutter/` | Shared Dart app. CI generates native runners under this project |
| `platforms/windows/`, `platforms/macos/`, `platforms/ios/` | Platform entry points for native integration and packaging documentation |
| `assets/`, `packaging/`, `tests/`, `docs/`, `site/` | Shared assets, packages, tests, docs and site |

Runtime data and translations stay with their existing consumers during the move. Linux source builds use `python3 main.py`; packaged Linux builds keep their flat launcher layout. Run Python tests with `PYTHONPATH=platforms/linux python3 -m unittest discover -s tests -v`.

## Card tariff catalog

The apps carry a complete copy of the catalog that the separate CoinCalc-Data repository builds. Never edit these copies by hand:

| App | Folder |
| --- | --- |
| Linux | `assets/catalog/` |
| Android | `platforms/android/app/src/main/assets/catalog/` |
| Flutter | `flutter/assets/catalog/` |

To update them, build and validate in CoinCalc-Data, then copy `dist/v1/` to the three folders. The core checks the size and SHA-256 of every file, so the bytes must not change. On the Windows branch, `.gitattributes` keeps Git from converting line endings. Taxes that Wise adds to its fee are the `*.wise_fee` records in `taxes.json`; the apps have no percentages of their own.

After a change in `core/`, apply the same commit to the core and platform branches. Regenerate `core/src/holidays.txt` every year with `core/tools/holidays_table.py`. On Android, `platforms/android/scripts/test-catalog.sh` checks the catalog in an emulator.

A change in what the apps store or send must also update the [privacy policy](privacy.md) in the six languages. The three apps show these same files under Help, below the license: Linux reads `docs/`, and Android and Flutter have links to them in their assets.

The approved decisions about card tariffs, updates and privacy are in [card-tariff-decisions.pt-BR.md](card-tariff-decisions.pt-BR.md) (Portuguese).

Start versioned branches from the approved stable base and apply shared changes through `core/v<VERSION>` and `flutter/v<VERSION>`. Use `platforms/<system>/v<VERSION>` for each system and `site/desenvolvimento` for the independent website. Branches can begin at the same commit. Keep subsequent platform-specific changes on the corresponding branch.

The feature work planned for v0.5.3 remains recoverable at `2e61980866fe88179d822c93c546f0dff63a1989` (Linux and Android) and `3dc423fc7e9ad19715f86dfbd8a9ddafae484a55` (Windows, macOS and iOS). Apply only the relevant changes when that work resumes. Tags and releases are handled separately from this directory migration.

## Release checks

Use a tag such as `linux-v0.5.2.1-r1` for each platform and build revision. Publish experimental builds as pre-releases from the exact tested commit. Record the provenance in `build.json`, publish SHA-256 checksums, and provide installation instructions, known limitations, and a link that fills the feedback form with build details.

Verify the package, channel and tag on GitHub before updating the tables in all six READMEs. Promote a platform only after explicit approval and keep the verified files associated with its tag. The site follows its own development and deployment workflow.
