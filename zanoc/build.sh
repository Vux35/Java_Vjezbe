#!/bin/sh
# Compiles everything with plain javac. No build tool, no libraries.
set -e
cd "$(dirname "$0")"
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
mkdir -p out
javac -Xlint:all -d out $(find src -name '*.java')
