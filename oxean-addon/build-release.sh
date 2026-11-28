#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

dependencies=$(mktemp -d)
trap 'rm -rf -- "$dependencies"' EXIT
while read -r digest filename url; do
    curl --proto '=https' --proto-redir '=https' --fail --silent --show-error --location \
        --retry 3 --max-time 120 --output "$dependencies/$filename" "$url"
    (cd "$dependencies" && printf '%s  %s\n' "$digest" "$filename" | sha256sum --check)
done < dependencies.txt

unzip -q "$dependencies/fabric-api.jar" \
    'META-INF/jars/fabric-api-base-*.jar' \
    'META-INF/jars/fabric-networking-api-v1-*.jar' \
    'META-INF/jars/fabric-resource-loader-v1-*.jar' -d "$dependencies"

classpath=
for dependency in "$dependencies/"*.jar "$dependencies/META-INF/jars/"*.jar; do
    if command -v cygpath >/dev/null; then
        classpath="${classpath:+$classpath;}$(cygpath -w "$dependency")"
    else
        classpath="${classpath:+$classpath:}$dependency"
    fi
done
OXEAN_CLIENT_CLASSPATH="$classpath" bash build.sh
