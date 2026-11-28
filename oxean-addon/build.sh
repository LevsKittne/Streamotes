#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

: "${OXEAN_CLIENT_CLASSPATH:?Set the classpath for Minecraft 26.3, Fabric, Mixin, and Streamotes 1.2.16.}"
mkdir -p out
classes=$(mktemp -d "$PWD/out/classes.XXXXXX")
trap 'rm -rf -- "$classes"' EXIT
mapfile -d '' sources < <(find src -name '*.java' -print0)
javac -encoding UTF-8 -proc:none --release 25 -cp "$OXEAN_CLIENT_CLASSPATH" -d "$classes" "${sources[@]}"
cp -R resources/. "$classes/"
version=$(sed -n 's/^[[:space:]]*"version": "\([0-9.]*\)",$/\1/p' "$classes/fabric.mod.json")
[[ "$version" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]]
jar --create --date=2020-01-01T00:00:00Z --file "out/oxean-streamotes-$version.jar" -C "$classes" .
