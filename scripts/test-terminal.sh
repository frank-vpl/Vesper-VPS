#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
java -m jdk.compiler/com.sun.tools.javac.Main -source 17 -target 17 -encoding UTF-8 -d "$out" \
  app/src/main/java/io/vesper/vps/ssh/CommandHistory.java \
  app/src/main/java/io/vesper/vps/ssh/ShellExit.java \
  app/src/main/java/io/vesper/vps/ssh/TerminalBuffer.java \
  app/src/test/java/io/vesper/vps/TerminalChecks.java
java -cp "$out" io.vesper.vps.TerminalChecks
