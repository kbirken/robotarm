#!/bin/sh
# Build and run the robot arm controller (without simulator) using plain javac.
# Usage: ./run.sh [main class] [args...]
#   main class defaults to org.nanosite.robotarm.examples.RobotArmApplication;
#   arguments without a dot are passed to the default main class, e.g. ./run.sh direct
set -e
cd "$(dirname "$0")"
MAIN=org.nanosite.robotarm.examples.RobotArmApplication
case "$1" in *.*) MAIN="$1"; shift;; esac
CP=lib/jSerialComm-2.11.0.jar
OUT=build/classes
rm -rf "$OUT" && mkdir -p "$OUT"
find plugins/org.nanosite.robotarm.common/src \
     plugins/org.nanosite.robotarm.controller/src \
     plugins/org.nanosite.robotarm.examples/src \
     -name '*.java' -not -path '*/test/*' > build/sources.txt
javac -nowarn -d "$OUT" -cp "$CP" @build/sources.txt
java -cp "$OUT:$CP" "$MAIN" "$@"
