# Large Map Basement Fix

<img src="common/poster.png" width="160" align="right" alt="Large Map Basement Fix">

A [ZombieBuddy](https://steamcommunity.com/sharedfiles/filedetails/?id=3619862853) patch for Project Zomboid 42.23.0. It keeps procedural basement rooms in their original locations after a world reload on large maps such as [Real USA](https://steamcommunity.com/sharedfiles/filedetails/?id=3829712469).

The game stores a basement's position in 32 bits but writes the coordinates of each room rectangle in 16 bits. Past tile 32,767 on either axis, the room can reload in a different cell. The patch restores the coordinates from the placement before the game indexes rooms and buildings. The save format stays unchanged.

## Installation

The [latest release](https://github.com/fopwoc/large-map-basement-fix/releases/latest) includes the mod ZIP, signed JAR with its detached ZBS signature, source archive and SHA-256 checksums. The mod ZIP extracts into the Zomboid mods directory. ZombieBuddy 2.3.4 or later must be installed on the machine loading the world. The mod ID is `LargeMapBasementFix`.

A full world backup is needed before the first test. If a previous save has already discarded room or building state, recovery requires a backup from before that reload. The patch cannot reconstruct missing keys, alarm state or other discarded values. Removing it can bring the problem back on the next reload.

## Verification

The server log reports the placement count, building count and number of corrected buildings under `[LargeMapBasementFix]`. An ambiguous or unmatched placement stops coordinate repair before any geometry changes. Such a world needs investigation on a copy before further saves.

Two consecutive offline Linux dedicated server restarts with Real USA 0.9.6 and ZombieBuddy 2.3.4 preserved both map_meta.bin and map_basements.bin byte for byte. The baseline lost 21,665 room IDs and 13,082 building IDs. The patched runs preserved all 882,331 room records and 137,907 building records. Testing covered one world without connected players. Other maps and multi-level procedural basements remain unverified.

## Development

From a Git checkout, run `docker compose run --rm --build build` or use `./gradlew build` with JDK 25. The wrapper verifies the Gradle distribution checksum. Project Zomboid 42.23 uses Java 25.

- `./gradlew test` runs the coordinate tests. The minimal game and ZombieBuddy API doubles under `src/test/java` also allow CI to compile the patch without distributing either dependency.
- `build/libs` contains the patch JAR and its source JAR.
- `build/distributions` contains the installable mod ZIP and Workshop ZIP. The staging folder is `build/workshop`. Both packages include the patch sources under `42/src`. Tests, build tools and the Gradle wrapper stay out of both packages.
- `.workshopignore` excludes development files when browsing the checkout with ZBetterWorkshopUpload. The Gradle packages use an explicit list of files.

### Local integration test

With `PZ_JAVA` set, the patch compiles against the installed `projectzomboid.jar` and `ZombieBuddy.jar`. Setting `BASEMENT_SAVE` adds the read-only save replay to `check`. The expected count below applies only to the reference Real USA world.

```sh
PZ_JAVA=/path/to/game BASEMENT_SAVE=/path/to/map_basements.bin EXPECTED_REPAIRS=13555 ./gradlew build
```

For a separate comparison after server restarts, `python3 tools/compare_meta.py initial/map_meta.bin first/map_meta.bin second/map_meta.bin` checks room and building records per cell, including duplicate IDs. Use `cmp` to check the entire file. Python is optional.

### Releases

A clean tagged checkout uses the Git tag as its version. Other builds use the short commit hash and mark uncommitted changes. CI produces unsigned artifacts and opens a draft for a release tag.

Signing happens outside CI. With the tested JAR and its matching `.jar.zbs` file stored together outside the build directory, run `TESTED_JAR=/path/to/signed.jar ./gradlew build` with the same JDK and game libraries. Packaging requires a byte-for-byte match. The detached signature needs separate verification before publication.

[License](LICENSE) · [Third-party material](THIRD_PARTY.md)
