#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
v=8.13
base="https://services.gradle.org/distributions/gradle-$v-bin.zip"
tmp=$(mktemp -d); trap 'rm -rf "$tmp"' EXIT
curl -fL "$base" -o "$tmp/gradle.zip"
sha=$(curl -fsSL "$base.sha256")
printf '%s  %s\n' "$sha" "$tmp/gradle.zip" | sha256sum -c -
unzip -q "$tmp/gradle.zip" -d "$tmp"
"$tmp/gradle-$v/bin/gradle" wrapper --gradle-version "$v" --distribution-type bin
printf '\ndistributionSha256Sum=%s\n' "$sha" >> gradle/wrapper/gradle-wrapper.properties
