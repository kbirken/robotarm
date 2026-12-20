#!/bin/sh
# Send commands to a running ArmServer (start it with: ./run.sh org.nanosite.robotarm.examples.ArmServer).
# Each argument is one command; they are executed in order and stop at the first error.
# Example: tools/arm.sh "move 110 0 60 92 0 800" "grip 31" "wait 500"
PORT=${ARM_PORT:-7654}
for cmd in "$@"; do
  answer=$(printf '%s\n' "$cmd" | nc -w 30 localhost "$PORT")
  echo "$cmd -> $answer"
  case "$answer" in OK*) ;; *) exit 1;; esac
done
