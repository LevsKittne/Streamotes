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
jar --create --file out/oxean-streamotes-1.1.0.jar -C "$classes" .
