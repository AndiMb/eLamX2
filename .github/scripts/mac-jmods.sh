#!/usr/bin/env bash
# Lädt die Java-Module für macOS (Apple-Chips) in genau der Version des laufenden JDK
# und prüft sie gegen die Prüfsumme von Adoptium. Damit baut jlink die JRE des
# Mac-Pakets unter Linux.
# Aufruf: mac-jmods.sh <Zielordner>
set -euo pipefail

target="$1"
version="$(sed -n 's/^SEMANTIC_VERSION="\(.*\)"/\1/p' "$JAVA_HOME/release")"
path="version/jdk-${version/+/%2B}/mac/aarch64/jmods/hotspot/normal/eclipse"
archive="$(mktemp)"
sum="$(curl -fsSL --retry 5 --retry-all-errors "https://api.adoptium.net/v3/checksum/$path" | cut -d ' ' -f 1)"
curl -fsSL --retry 5 --retry-all-errors -o "$archive" "https://api.adoptium.net/v3/binary/$path"
echo "$sum  $archive" | sha256sum -c
mkdir -p "$target"
tar -xzf "$archive" -C "$target" --strip-components=1
rm "$archive"
echo "Java-Module für macOS: $version"
