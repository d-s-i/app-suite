#!/usr/bin/env bash
# Public S21 capture. Start Flow with a scanned Atlas fixture, a uniquely labelled final chapter, and no active playback.
set -euo pipefail
s=${ANDROID_SERIAL:?Specify the dedicated offline AVD serial}
out=${MUSIC_QA_EVIDENCE:?Specify an evidence directory}
p=$(dirname "$0")/public-view.mjs
[[ $s =~ ^emulator-[0-9]+$ && $(adb -s "$s" emu avd name | tr -d '\r' | head -1) == monorepo-001-test ]]
a() { adb -s "$s" shell "$@"; }
v() { node "$p" "$@"; }
[[ $(a settings get global airplane_mode_on | tr -d '\r') == 1 && $(a settings get global wifi_on | tr -d '\r') == 0 ]]
old_size=$(a wm size | tr -d '\r' | awk '/Override size/{print $3}')
old_density=$(a wm density | tr -d '\r' | awk '/Override density/{print $3}')
old_font=$(a settings get system font_scale | tr -d '\r')
old_rotation=$(a wm user-rotation | tr -d '\r')
restore() {
  a wm size "${old_size:-reset}"; a wm density "${old_density:-reset}"
  if [[ $old_font == null ]]; then a settings delete system font_scale; else a settings put system font_scale "$old_font"; fi
  if [[ $old_rotation == free ]]; then a wm user-rotation free; else a wm user-rotation lock "${old_rotation##* }"; fi
}
trap restore EXIT
a wm density 160
for spec in '1 320 640 1.0 0' '2 320 640 1.5 0' '3 360 800 1.0 0' '4 412 915 1.3 0' '5 480 960 1.5 0' '6 640 320 1.0 1' '7 800 360 1.3 1'; do
  read -r n w h font rotation <<< "$spec"
  if [[ $# -gt 0 && " $* " != *" $n "* ]]; then continue; fi
  pre="matrix-$n"
  (
    echo "$spec"
    if ((rotation)); then a wm size "${h}x${w}"; else a wm size "${w}x${h}"; fi
    a wm user-rotation lock "$rotation"
    a settings put system font_scale "$font"
    sleep 2
    cfg=$(a am get-config | tr -d '\r'); printf '%s\n' "$cfg"
    grep -Fq -- "-w${w}dp-h${h}dp-" <<< "$cfg" || exit 4
    a settings get system font_scale
    if [[ $(a settings get system font_scale | tr -d '\r') != "$font" ]]; then exit 4; fi
    current=$(v view "$pre-entry")
    if grep -Fxq 'Retour à la bibliothèque' <<< "$current"; then v tap "$pre-back" 'Retour à la bibliothèque'; fi
    v tap "$pre-books" Livres
    v view "$pre-library"
    v tap "$pre-open" Atlas
    v view "$pre-reader"
    v tap "$pre-picker" Chapitres
    dialog=$(v view "$pre-dialog")
    printf '%s\n' "$dialog"
    grep -Fxq Cancel <<< "$dialog"
    grep -Fxq Select <<< "$dialog"
    # The dialog's accessible scroll bounds are authoritative at each font scale.
    read -r x top bottom < <(node -e 'const s=require("fs").readFileSync(process.argv[1],"utf8"); const n=[...s.matchAll(/<node\b[^>]+>/g)].map(x=>x[0]).find(t=>t.includes("scrollable=\"true\"")); if (!n) process.exit(4); const b=n.match(/bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"/).slice(1).map(Number);console.log((b[0]+b[2])>>1,b[1]+15,b[3]-15)' "$out/$pre-dialog.xml")
    for i in {1..24}; do a input swipe "$x" "$bottom" "$x" "$top" 170; done
    v assert "$pre-last" '16 - Chapitre final QA · 00:00:50'
    v tap "$pre-cancel" Cancel
    controls=$(v view "$pre-paused")
    ! grep -Fxq Cancel <<< "$controls"
    v tap "$pre-play" 'Reprendre le livre'
    v view "$pre-playing"
    v tap "$pre-pause" 'Pause le livre'
    v tap "$pre-leave" 'Retour à la bibliothèque'
    echo "CAPTURED $n — visual review required"
  )
done
