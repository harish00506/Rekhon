#!/usr/bin/env bash
# Why:    the animation's look is a function of time, so a video is just that page photographed at
#         12 fps. This script does the photographing and the encoding, so it is repeatable.
# What:   captures 108 frames of w06b-asks-answers.html at ?t=<n/12>, encodes an MP4 and a GIF.
# Result: w06b-asks-answers.mp4 (post this) and w06b-asks-answers.gif (fallback), here in posters/.
# Changed: 2026-11-22 - created.
# Usage:  ./record_w06b_animation.sh   (run from docs/design/posters/, after build_w06b_animation.py)
set -euo pipefail
HERE="$PWD"; FPS=12; LOOP=9; N=$((FPS*LOOP))
WORK="$(mktemp -d)"
for i in $(seq 0 $((N-1))); do
  T=$(python3 -c "print($i/$FPS)")
  google-chrome --headless=new --no-sandbox --disable-gpu --hide-scrollbars --window-size=1200,1280 \
    --virtual-time-budget=3000 --screenshot="$WORK/f$(printf %03d "$i").png" \
    "file://$HERE/w06b-asks-answers.html?t=$T" >/dev/null 2>&1
done
ffmpeg -y -loglevel error -framerate $FPS -i "$WORK/f%03d.png" -c:v libx264 -pix_fmt yuv420p -crf 17 \
  -movflags +faststart "$HERE/w06b-asks-answers.mp4"
ffmpeg -y -loglevel error -framerate $FPS -i "$WORK/f%03d.png" \
  -vf "fps=8,scale=480:-1:flags=lanczos,split[a][b];[a]palettegen=max_colors=48:stats_mode=diff[p];[b][p]paletteuse=dither=none:diff_mode=rectangle" \
  "$HERE/w06b-asks-answers.gif"
echo "frames in $WORK"; ls -la "$HERE"/w06b-asks-answers.{mp4,gif}
