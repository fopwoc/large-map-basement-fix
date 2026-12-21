#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

version=$(git describe --exact-match --tags --match '[0-9]*.[0-9]*.[0-9]*' HEAD 2>/dev/null || git log -1 --format=%cd-%h --date=format-local:%Y%m%d --abbrev=8)
count=$(git rev-list --count HEAD)
mkdir -p build
out=$(mktemp -d build/run.XXXXXXXX)
printf '%s\n' "$version" >build/version
printf 'version=%s\nbuild=%s\ncommit=%s\n' "$version" "$count" "$(git rev-parse HEAD)" >"$out/identity"
sources=(java/src/fopwoc/basements/*.java)
javac --release 25 -d "$out/check" java/fixtures/{me/zed_0xff/zombie_buddy,zombie/basements,zombie/iso}/*.java "${sources[@]}" java/tests/Geometry.java
java -ea -cp "$out/check" fopwoc.basements.Geometry
classes="$out/check"
if [[ -n ${PZ_JAVA:-} ]]; then
    cp="$PZ_JAVA/projectzomboid.jar:$PZ_JAVA/ZombieBuddy.jar"
    javac --release 25 -cp "$cp" -d "$out/game" "${sources[@]}"
    diff -qr "$out/check/fopwoc/basements/Coordinates.class" "$out/game/fopwoc/basements/Coordinates.class"
    diff -qr "$out/check/fopwoc/basements/Registration.class" "$out/game/fopwoc/basements/Registration.class"
    classes="$out/game"
fi
mkdir -p "$out/mod/LargeMapBasementFix/42/media/java"
mod="$out/mod/LargeMapBasementFix"
cp -R 42 common "$mod/"
cp -R java/src "$mod/42/"
cp COPYRIGHT LICENSE THIRD_PARTY.md "$out/identity" "$mod/42/"
printf 'modversion=%s\n' "$version" >>"$mod/42/mod.info"
target="$mod/42/media/java/LargeMapBasementFix.jar"
if [[ -n ${TESTED_JAR:-} ]]; then
    # Retain the tested archive and its signature only if the entire class set matches.
    python3 tools/verify_jar.py "$TESTED_JAR" "$classes"
    cp "$TESTED_JAR" "$target"
    if [[ -f "$TESTED_JAR.zbs" ]]; then cp "$TESTED_JAR.zbs" "$target.zbs"; fi
else
    jar --create --file "$target" --date=2026-01-01T00:00:00Z -C "$classes" fopwoc/basements/Registration.class -C "$classes" fopwoc/basements/Coordinates.class
fi
if [[ -n ${BASEMENT_SAVE:-} ]]; then
    : "${PZ_JAVA:?Game libraries are needed for replay}"
    javac --release 25 -cp "$cp:$target" -d "$out/test" java/tests/Replay.java
    java -Duser.home="$PWD/$out" -cp "$cp:$target:$out/test" fopwoc.basements.Replay "$BASEMENT_SAVE" "${EXPECTED_REPAIRS:?Missing expected number of repairs}"
fi
dist="$PWD/$out/dist"
mkdir -p "$dist" "$out/workshop/Contents/mods"
prefix="LargeMapBasementFix-$version"
cp "$target" "$dist/$prefix.jar"
if [[ -f "$target.zbs" ]]; then cp "$target.zbs" "$dist/$prefix.jar.zbs"; fi
cp -R "$mod" "$out/workshop/Contents/mods/"
cp common/poster.png "$out/workshop/preview.png"
cp workshop.txt "$out/workshop/"
(cd "$out/mod" && zip -qXr "$dist/$prefix-mod.zip" .)
(cd "$out/workshop" && zip -qXr "$dist/$prefix-workshop.zip" .)
git archive --prefix="$prefix/" --format=zip -o "$dist/$prefix-sources.zip" HEAD
(cd "$dist" && shasum -a 256 ./* >SHA256SUMS)
printf '%s\n' "$dist" >build/latest
echo "$dist"
