#!/bin/sh
# Compiles ParcelHub and builds ParcelHub.jar (needs a JDK 11+, not only a JRE)
cd "$(dirname "$0")"

# Locate the JDK "jar" tool: PATH, then JAVA_HOME, then next to the real javac
JARTOOL=""
if command -v jar >/dev/null 2>&1; then JARTOOL=jar
elif [ -n "$JAVA_HOME" ] && [ -x "$JAVA_HOME/bin/jar" ]; then JARTOOL="$JAVA_HOME/bin/jar"
elif command -v javac >/dev/null 2>&1; then
  d=$(dirname "$(readlink -f "$(command -v javac)" 2>/dev/null || command -v javac)")
  [ -x "$d/jar" ] && JARTOOL="$d/jar"
fi
if [ -z "$JARTOOL" ]; then echo 'Could not find the JDK "jar" tool. Install a JDK 11+ or set JAVA_HOME.'; exit 1; fi

rm -rf out && mkdir out
javac --release 11 -encoding UTF-8 -d out $(find src -name "*.java") || exit 1
printf "Main-Class: com.parcelhub.app.Main\n" > out/MANIFEST.MF
"$JARTOOL" cfm ParcelHub.jar out/MANIFEST.MF -C out com || exit 1
rm -rf out
echo "Built ParcelHub.jar"
