"""Schreibt die Lizenztexte aller Rust-Pakete im FE-Kern nach licenses/Rust-crates.txt.

Nach jeder Änderung an Cargo.lock aufrufen: python third_party_licenses.py
"""
import json
import pathlib
import subprocess

TARGETS = ["x86_64-pc-windows-msvc", "x86_64-unknown-linux-gnu", "aarch64-apple-darwin"]
KERNEL = pathlib.Path(__file__).resolve().parent
OUTPUT = KERNEL.parent.parent / "licenses" / "Rust-crates.txt"


def cargo(*arguments):
    return subprocess.run(["cargo", *arguments, "--locked"], cwd=KERNEL, check=True, capture_output=True, encoding="utf-8").stdout


MIT = """Copyright (c) {}

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE."""

used = set()
for target in TARGETS:
    for line in cargo("tree", "-e", "normal,no-proc-macro", "--target", target, "--prefix", "none", "-f", "{p}").splitlines():
        name, version = line.split()[:2]
        used.add((name, version.removeprefix("v")))

# Die Standardbibliothek ist kein Paket, steckt aber auch in der Bibliothek
texts = {MIT.format("The Rust Project Contributors"): ["Rust standard library   MIT OR Apache-2.0   https://github.com/rust-lang/rust"]}
for package in json.loads(cargo("metadata", "--format-version", "1"))["packages"]:
    if (package["name"], package["version"]) not in used or package["source"] is None:
        continue
    folder = pathlib.Path(package["manifest_path"]).parent
    files = sorted(f for f in folder.iterdir() if f.is_file() and f.name.upper().startswith(("LICENSE", "LICENCE", "COPYING", "NOTICE", "UNLICENSE")))
    # Bei einer Wahl zwischen mehreren Lizenzen gilt MIT
    chosen = [f for f in files if "MIT" in f.name.upper()] if "MIT" in package["license"] else []
    text = "\n\n".join(f.read_text(encoding="utf-8").replace("\r\n", "\n").strip("\n") for f in chosen or files)
    if not text:
        if "MIT" not in package["license"]:
            raise SystemExit(f"{package['name']}: kein Lizenztext")
        # Im Paket fehlt der Text, die Angabe der Lizenz gilt trotzdem
        authors = ", ".join(a.split("<")[0].strip() for a in package["authors"])
        text = MIT.format(authors or f"the authors of {package['name']}")
    header = f"{package['name']} {package['version']}   {package['license']}   {package['repository'] or ''}".rstrip()
    texts.setdefault(text, []).append(header)

line = "=" * 80
with open(OUTPUT, "w", encoding="utf-8", newline="\n") as out:
    out.write("Rust packages in the finite element kernel for sandwich structures\n(library elamx_sandwich)\n\n"
              "Written by Sandwich/kernel/third_party_licenses.py. Where a package offers a\n"
              "choice of licenses, eLamX2 uses it under the MIT license.\n")
    for text, headers in sorted(texts.items(), key=lambda item: item[1]):
        out.write(f"\n{line}\n" + "\n".join(sorted(headers)) + f"\n{line}\n\n{text}\n")
print(sum(map(len, texts.values())), "Pakete,", len(texts), "Texte")
