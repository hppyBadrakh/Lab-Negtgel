#!/usr/bin/env bash
# Mermaid эх кодоос PNG/SVG зураг үүсгэнэ.
# Шаардлага: npm i -g @mermaid-js/mermaid-cli
set -e
cd "$(dirname "$0")"
mkdir -p img
for name in 01-class-diagram 02-sequence-select-schedule 03-c4-context 04-c4-containers; do
  src="src/$name.mmd"
  [ -f "src/$name.render.mmd" ] && src="src/$name.render.mmd"   # C4: цэвэр layout-тэй flowchart хувилбар
  mmdc -i "$src" -o "img/$name.svg" -b white
  mmdc -i "$src" -o "img/$name.png" -b white -s 2
  echo "✓ $name"
done
