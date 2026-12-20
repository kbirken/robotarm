#!/bin/sh
# Keep a camera open and write its current picture to one file about five times a second,
# so that taking a snapshot is just copying that file (no camera start-up per picture).
# Usage: tools/camera.sh <camera name pattern> [output file]     (stop with Ctrl-C)
#   the camera is selected by name, because avfoundation device indices change
NAME=${1:?camera name pattern, e.g. iPhone}
OUT=${2:-build/camera/latest.jpg}
DEV=$(ffmpeg -hide_banner -f avfoundation -list_devices true -i "" 2>&1 \
      | sed -n '/video devices/,/audio devices/p' | grep "$NAME" | sed -n 's/.*\[\([0-9]*\)\] .*/\1/p' | head -1)
[ -z "$DEV" ] && { echo "camera matching '$NAME' not found"; exit 1; }
mkdir -p "$(dirname "$OUT")"
exec ffmpeg -hide_banner -loglevel error -f avfoundation -pixel_format uyvy422 -framerate 30 \
     -video_size 1920x1080 -i "$DEV" -vf fps=5 -q:v 3 -update 1 -atomic_writing 1 -y "$OUT"
