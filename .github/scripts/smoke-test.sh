#!/usr/bin/env bash
# Startet ein gebautes Paket im Batch-Modus und prüft Version, JRE und Ergebnis.
# Aufruf: smoke-test.sh <Startdatei> <Datei "release" der mitgelieferten JRE>
set -euo pipefail

launcher="$1"
release="$2"
prop() { sed -n "s/^$1=//p" nbproject/project.properties | tr -d '\r'; }
version="$(prop elamxversion)"
minimum="$(prop elamxjdk.minversion)"

java="$(sed -n 's/^JAVA_VERSION="\(.*\)".*/\1/p' "$release")"
echo "JRE im Paket: $java (mindestens $minimum)"
if [ -z "$java" ] || [ "$(printf '%s\n%s\n' "$minimum" "$java" | sort -V | head -n 1)" != "$minimum" ]; then
  echo "::error::JRE $java ist älter als $minimum"
  exit 1
fi

work="$(mktemp -d)"
input="$PWD/Example_Files/batchexample1.elamx"
sandwich="$PWD/Example_Files/sandwichexample1.elamx"
if command -v cygpath > /dev/null; then
  work="$(cygpath -m "$work")"
  input="$(cygpath -m "$input")"
  sandwich="$(cygpath -m "$sandwich")"
fi
"$launcher" --userdir "$work/userdir" --nosplash --nogui -J-Djava.awt.headless=true \
  "-i$input" "-o$work/result.txt" "-h$work/result.h5" < /dev/null

grep -F "eLamX $version" "$work/result.txt" || { echo "::error::Version $version fehlt in der Ausgabe"; head -n 5 "$work/result.txt"; exit 1; }
lines="$(wc -l < "$work/result.txt")"
if [ "$lines" -lt 1000 ]; then
  echo "::error::Unvollständiges Ergebnis ($lines Zeilen)"
  exit 1
fi
# Eine vollständige HDF5-Datei beginnt mit ihrer Kennung
if [ "$(head -c 4 "$work/result.h5" | tail -c 3)" != "HDF" ]; then
  echo "::error::HDF5-Ausgabe fehlt oder ist unvollständig"
  exit 1
fi
echo "Start und Berechnung in Ordnung ($lines Zeilen)"

# Der FE-Kern ist eine eigene Bibliothek je Betriebssystem
"$launcher" --userdir "$work/userdir" --nosplash --nogui -J-Djava.awt.headless=true \
  "-i$sandwich" "-o$work/sandwich.txt" < /dev/null
if [ "$(grep -c '^  deflection ' "$work/sandwich.txt")" -ne 2 ]; then
  echo "::error::Der FE-Kern für Sandwichstrukturen rechnet nicht"
  exit 1
fi
echo "FE-Kern in Ordnung"
