#!/bin/sh
# Build and run the robot arm controller and simulator using plain javac.
# Usage: ./run.sh [main class] [args...]
#   main class defaults to org.nanosite.robotarm.examples.RobotArmApplication;
#   arguments without a dot are passed to the default main class, e.g.
#   ./run.sh direct | ./run.sh simu | ./run.sh both | ./run.sh both first
set -e
cd "$(dirname "$0")"
MAIN=org.nanosite.robotarm.examples.RobotArmApplication
case "$1" in *.*) MAIN="$1"; shift;; esac
CP=lib/jSerialComm-2.11.0.jar:$(ls lib/sim/*.jar | tr '\n' ':')
OUT=build/classes
rm -rf "$OUT" && mkdir -p "$OUT"
find plugins/org.nanosite.robotarm.common/src \
     plugins/org.nanosite.robotarm.controller/src \
     plugins/org.nanosite.robotarm.simulator/src \
     plugins/org.nanosite.robotarm.examples/src \
     -name '*.java' -not -path '*/test/*' > build/sources.txt
javac -nowarn -d "$OUT" -cp "$CP" @build/sources.txt
# --add-opens: Java3D/JOGL access AWT internals on macOS
java $JAVA_OPTS --add-opens java.desktop/sun.awt=ALL-UNNAMED --add-opens java.desktop/sun.lwawt=ALL-UNNAMED \
     --add-opens java.desktop/sun.lwawt.macosx=ALL-UNNAMED -cp "$OUT:$CP" "$MAIN" "$@"
