#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
tmp="$(mktemp -d)"; trap 'rm -rf "$tmp"' EXIT
src=app/src/main/java/com/nyx/bot
javac -encoding UTF-8 -d "$tmp" "$src/Catalog.java" "$src/RoomGate.java" "$src/Engine.java" tests/CoreTest.java
java -ea -cp "$tmp" com.nyx.bot.CoreTest
