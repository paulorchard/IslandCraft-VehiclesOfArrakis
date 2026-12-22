#!/usr/bin/env bash
# Boots a headless Hytale server with a fresh universe, this mod and the probe plugin, waits for the probe's
# report (every vehicle spawned, parked and hurt; items, drops and speeds), then stops the server.
# usage (Git Bash, from hytale\):  ./gradlew build && tools/probe/probe.sh [port]
# output: run-probe/probe.txt and server.log (run-*/ is git-ignored)
set -e
here="$(cd "$(dirname "$0")" && pwd)"; root="$(cd "$here/../.." && pwd)"; port="${1:-5601}"
GAME="$APPDATA/Hytale/install/release/package/game/latest"; JAR="$GAME/Server/HytaleServer.jar"
GAME_JAVA="${GAME_JAVA:-$APPDATA/Hytale/install/release/package/jre/latest/bin/java.exe}"  # the loom EA JDK crashes in the chunk store
JDK_BIN="${JDK_BIN:-$HOME/.jdks/loom-ea-25-loom+1-11/bin}"                                 # javac and jar
run="$root/run-probe"; cls="$run/probe-classes"
rm -rf "$run"; mkdir -p "$run/mods" "$cls"
"$JDK_BIN/javac" -cp "$(cygpath -w "$JAR")" -d "$(cygpath -w "$cls")" "$(cygpath -w "$here/VehiclesProbe.java")"
cp "$here/manifest.json" "$cls/"; (cd "$cls" && "$JDK_BIN/jar" cf "$(cygpath -w "$run/mods/VehiclesProbe.jar")" .)
cp "$root"/build/libs/IslandCraft-VehiclesOfArrakis-*.jar "$run/mods/"
cd "$run"
"$GAME_JAVA" -Xmx4g -Dprobe.out="$(cygpath -w "$run/probe.txt")" -jar "$(cygpath -w "$JAR")" --assets "$(cygpath -w "$GAME/Assets.zip")" \
  --auth-mode offline --bind "127.0.0.1:$port" --disable-sentry --disable-file-watcher --universe "$(cygpath -w "$run/universe")" > server.log 2>&1 &
pid=$!
for i in $(seq 1 60); do [ -f probe.txt ] && break; kill -0 $pid 2>/dev/null || break; sleep 3; done
kill $pid 2>/dev/null; sleep 3; kill -9 $pid 2>/dev/null || true
cat probe.txt 2>/dev/null || { echo "no probe report"; tail -20 server.log; exit 1; }
