#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")/.."
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
printf '%s\n' 'fun main() { println("Total checks: " + com.stillfocus.core.V240RegressionCases.runAll()) }' > "$tmp/Main.kt"
kotlinc core/src/main/kotlin/com/stillfocus/core/*.kt core/src/test/kotlin/com/stillfocus/core/V240RegressionCases.kt "$tmp/Main.kt" -include-runtime -d "$tmp/smoke.jar"
java -jar "$tmp/smoke.jar"
