#!/usr/bin/env bash
# Open paused Atlas (40 + 50 + 60 seconds) in the public reader before running.
set -euo pipefail
s=${ANDROID_SERIAL:?}; out=${MUSIC_QA_EVIDENCE:?}
v(){ node "$(dirname "${BASH_SOURCE[0]}")/public-view.mjs" "$@"; }
seek(){
  local x y
  read -r x y < <(node - "$out/$1.xml" "$2" <<'JS'
const text = require('fs').readFileSync(process.argv[2], 'utf8');
const bar = [...text.matchAll(/<node\b[^>]+>/g)].find(([n]) => n.includes('content-desc="Progression du livre"'))[0];
const [l,t,r,b] = bar.match(/bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"/).slice(1).map(Number);
console.log(Math.round(l+6+(r-l-12)*Number(process.argv[3])/150), (t+b)>>1);
JS
  )
  adb -s "$s" shell input tap "$x" "$y"
}
check(){
  local labels timestamp
  labels=$(v view "$1"); printf '%s\n' "$labels"
  grep -Fxq "$2" <<< "$labels"; grep -Fxq "$3" <<< "$labels"
  timestamp=$(grep -m1 -E '^00:[0-9]{2}:[0-9]{2}$' <<< "$labels")
  local seconds=$((60*10#${timestamp:3:2}+10#${timestamp:6:2}))
  (( seconds >= $4 && seconds <= $5 ))
}
paused='Reprendre le livre'; playing='Pause le livre'; depart='Chapitres · 01 - Départ'; traverse='Chapitres · 02 - Traversée'
v assert s22-timeline 'Progression du livre'; seek s22-timeline 35
check s22-paused-seek "$depart" "$paused" 33 37
v tap s22-forward 'Avancer de 15 secondes'; check s22-plus15 "$traverse" "$paused" 48 52
v tap s22-backward 'Reculer de 15 secondes'; check s22-minus15 "$depart" "$paused" 33 37
v tap s22-play "$paused"; v assert s22-before-live "$playing"; seek s22-before-live 84
check s22-live "$traverse" "$playing" 82 89
v tap s22-stop "$playing"
echo PASS S22
