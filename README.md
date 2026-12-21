# Large Map Basement Fix

[![CI](https://github.com/fopwoc/large-map-basement-fix/actions/workflows/ci.yml/badge.svg)](https://github.com/fopwoc/large-map-basement-fix/actions/workflows/ci.yml)
[![Steam Workshop](https://img.shields.io/badge/Workshop-384F6F?logo=steam)](https://steamcommunity.com/sharedfiles/filedetails/?id=3860433846)

<img src="common/poster.png" width="160" align="right" alt="Large Map Basement Fix">

A [ZombieBuddy](https://steamcommunity.com/sharedfiles/filedetails/?id=3619862853) patch for Project Zomboid 42.23.0. It keeps procedural basement rooms in their original locations after a world reload on large maps such as [Real USA](https://steamcommunity.com/sharedfiles/filedetails/?id=3829712469).

The game stores a basement's position in 32 bits but writes the coordinates of each room rectangle in 16 bits. Past tile 32,767 on either axis, the room can reload in a different cell. The patch restores the coordinates from the placement before the game indexes rooms and buildings. The save format stays unchanged.

## Installation

The [latest release](https://github.com/fopwoc/large-map-basement-fix/releases/latest) includes the mod ZIP, signed JAR with its detached ZBS signature, source archive and SHA-256 checksums. The mod ZIP extracts into the Zomboid mods directory. ZombieBuddy 2.3.4 or later must be installed on the machine loading the world. The mod ID is `LargeMapBasementFix`.

A full world backup is needed before the first test. If a previous save has already discarded room or building state, recovery requires a backup from before that reload. The patch cannot reconstruct missing keys, alarm state or other discarded values. Removing it can bring the problem back on the next reload.

## Verification

The server log reports the placement count, building count and number of corrected buildings under `[LargeMapBasementFix]`. An ambiguous or unmatched placement stops coordinate repair before any geometry changes. Such a world needs investigation on a copy before further saves.

Two consecutive offline Linux dedicated server restarts with Real USA 0.9.6 and ZombieBuddy 2.3.4 preserved both map_meta.bin and map_basements.bin byte for byte. The baseline lost 21,665 room IDs and 13,082 building IDs. The patched runs preserved all 882,331 room records and 137,907 building records. Testing covered one world without connected players. Other maps and multi-level procedural basements remain unverified.

## Building the mod

The repository root is the mod directory. The Java project lives in `java/`. A build writes `libs/LargeMapBasementFix.jar` where `42/mod.info` expects it. Build in a separate copy to avoid replacing an installed JAR and its signature.

The game uses JDK 25. To build from a Git checkout, run these commands from the mod root.

```sh
cd java
./gradlew build
```

Alternatively, run `docker compose run --rm --build build` from `java/`. The container uses the parent directory as the mod root.

### Rebuilding from the Workshop download

The download includes the sources, tests, build scripts and wrapper configuration. Only the Git checkout includes the Gradle wrapper JAR. With JDK 25 and Gradle 9.9.4 installed, run the following from a copy of the mod directory.

```sh
cd java
gradle build
```

The build reads `42/identity` when Git history is absent. The resulting JAR is unsigned. The original signature only applies to the exact binary that was signed.

### Tests and packages

- `./gradlew test` runs the coordinate tests. The minimal API doubles in `java/src/test/java` let CI compile the patch without distributing game files.
- `java/build/libs` contains the versioned JAR and source JAR.
- `java/build/distributions` contains the mod and Workshop ZIPs. The upload directory is `java/build/workshop`.
- Both ZIPs preserve the mod layout. The packaging task applies the filename exclusions in `.workshopignore` to the selected source and documentation directories.

With `PZ_JAVA` set, the patch compiles against the installed `projectzomboid.jar` and `ZombieBuddy.jar`. Setting `BASEMENT_SAVE` adds a read-only replay to `check`. The expected count below applies only to the reference Real USA world.

```sh
cd java
PZ_JAVA=/path/to/game BASEMENT_SAVE=/path/to/map_basements.bin EXPECTED_REPAIRS=13555 ./gradlew build
```

From the mod root, `python3 tools/compare_meta.py initial/map_meta.bin first/map_meta.bin second/map_meta.bin` compares room and building records after server restarts, including duplicate IDs. Use `cmp` for the whole file. Python is optional.

### Releases

A clean tagged checkout uses the Git tag as its version. Other builds use the short commit hash and mark uncommitted changes. Starting with 0.2.1, the release job signs the tested JAR with the ZombieBuddy key in the protected GitHub environment. It adds the detached signature to both ZIPs and publishes GitHub build attestations. The Workshop upload uses the signed Workshop ZIP from that release.

To verify a downloaded JAR against its release tag, replace the example version with the one being checked.

```sh
version=0.2.1
gh attestation verify "LargeMapBasementFix-$version.jar" \
  --repo fopwoc/large-map-basement-fix \
  --signer-workflow fopwoc/large-map-basement-fix/.github/workflows/ci.yml \
  --source-ref "refs/tags/$version"
```

The same command works with the installed `libs/LargeMapBasementFix.jar` or the downloaded Workshop ZIP.

[License](LICENSE) · [Third-party material](THIRD_PARTY.md)
