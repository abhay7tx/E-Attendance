#!/usr/bin/env bash
set -e
DIR="$(cd "$(dirname "$0")" && pwd)"
LIB="$DIR/lib"
OUT="$DIR/out"
SRC="$DIR/src"
mkdir -p "$LIB" "$OUT"

SQLITE="$LIB/sqlite-jdbc-3.43.0.0.jar"
ZXING="$LIB/zxing-core-3.5.2.jar"

# Download JARs only if missing
if [ ! -f "$SQLITE" ]; then
  echo "Downloading sqlite-jdbc (first time only)..."
  curl -L -o "$SQLITE" "https://repo1.maven.org/maven2/org/xerial/sqlite-jdbc/3.43.0.0/sqlite-jdbc-3.43.0.0.jar"
fi

if [ ! -f "$ZXING" ]; then
  echo "Downloading zxing (first time only)..."
  curl -L -o "$ZXING" "https://repo1.maven.org/maven2/com/google/zxing/core/3.5.2/core-3.5.2.jar"
fi

# Compile only if App.class is missing or any .java file is newer than App.class
if [ ! -f "$OUT/App.class" ] || find "$SRC" -name "*.java" -newer "$OUT/App.class" | grep -q .; then
  echo "Compiling..."
  javac -cp "$SQLITE:$ZXING" -d "$OUT" "$SRC"/*.java
  echo "Done."
else
  echo "Already compiled, skipping..."
fi

# Allow through firewall silently (Mac only)
sudo /usr/libexec/ApplicationFirewall/socketfilterfw --add "$(which java)" >/dev/null 2>&1 || true
sudo /usr/libexec/ApplicationFirewall/socketfilterfw --unblockapp "$(which java)" >/dev/null 2>&1 || true

echo "Launching..."
java -cp "$OUT:$SQLITE:$ZXING" App
