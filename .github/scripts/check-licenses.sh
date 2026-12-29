#!/usr/bin/env bash
# Prüft, ob ein Paket die Lizenztexte aller Bestandteile enthält.
# Aufruf: check-licenses.sh <Ordner der Anwendung> <Ordner der JRE>
set -euo pipefail

for file in "$1"/LICENSE.txt "$1"/licenses/{THIRD-PARTY,LGPL-2.1,Rust-crates,NotoSans-OFL}.txt \
    "$1"/licenses/netbeans/{LICENSE,NOTICE}.txt "$1"/licenses/netbeans/licenses/EPL-v20 "$2"/legal/java.base/LICENSE; do
  if [ ! -s "$file" ]; then
    echo "::error::Lizenztext fehlt im Paket: $file"
    exit 1
  fi
done
echo "Lizenztexte vollständig"
