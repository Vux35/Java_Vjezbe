#!/bin/sh
# Puts the pages of the village together: scripts in order, then the frozen world.
cd "$(dirname "$0")" || exit 1
mkdir -p site
cat src/[0-9]*.js > site/zanoc.js
cp src/index.html src/zanoc.css site/ 2>/dev/null
WORLD="${1:-../world}"
mkdir -p site/world && cp "$WORLD"/* site/world/ 2>/dev/null
echo "$(wc -c < site/zanoc.js) bytes of script"
