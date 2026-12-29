#!/usr/bin/env bash
# Start on the Livres library with paused Atlas, including the 16-chapter QA fixture.
set -euo pipefail
s=${ANDROID_SERIAL:?}; out=${MUSIC_QA_EVIDENCE:?}
v(){ node "$(dirname "${BASH_SOURCE[0]}")/public-view.mjs" "$@"; }
a(){ adb -s "$s" shell "$@"; }
v assert landscape-preflight Atlas
selected(){ node - "$out/$1.xml" <<'JS'
const text = require('fs').readFileSync(process.argv[2], 'utf8');
const nodes = [...text.matchAll(/<node\b[^>]+>/g)].map(([n]) => n);
const bounds = n => n.match(/bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"/).slice(1).map(Number);
const selected = nodes.filter(n => n.includes('checked="true"'));
if (selected.length !== 1) throw Error('Expected one checked choice');
const [x0,y0,x1,y1] = bounds(selected[0]);
for (const n of nodes) {
  const chapter = n.match(/text="([^"]+) · 00:\d\d:\d\d"/);
  if (!chapter) continue;
  const [l,t,r,b] = bounds(n);
  if (l>=x0 && r<=x1 && t>=y0 && b<=y1) { console.log(chapter[1]); process.exit(0); }
}
throw Error('No visible label for checked choice');
JS
}
scroll(){
  local x t b left start end
  read -r x t b left < <(node - "$out/$1.xml" <<'JS'
const t = require('fs').readFileSync(process.argv[2], 'utf8');
const n = [...t.matchAll(/<node\b[^>]+>/g)].find(([n]) => n.includes('scrollable="true"'))[0];
const [l,y,r,b] = n.match(/bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"/).slice(1).map(Number);
console.log((l+r)>>1,y,b,l);
JS
  )
  start=$((b-8)); end=$((t+8))
  if [[ $2 == first ]]; then start=$((t+8)); end=$((b-8)); fi
  local count=${3:-15}
  local j
  for ((j=0; j<count; j++)); do a input swipe "$x" "$start" "$x" "$end" 150; done
}
reader_choice(){
  # Transport is pinned; chapter text can be below the fold on a short screen.
  local labels
  labels=$(v view "$1-transport")
  grep -Fxq "$3" <<< "$labels"
  if grep -Fxq "Chapitres · $2" <<< "$labels"; then return; fi
  # Swipe once from inside the visible cover, never from a position the timeline may occupy.
  local x start end
  read -r x start end < <(node - "$out/$1-transport.xml" <<'JS'
const text = require('fs').readFileSync(process.argv[2], 'utf8');
const n = [...text.matchAll(/<node\b[^>]+>/g)].find(([n]) => n.includes('content-desc="Couverture du livre"'))[0];
const [l,t,r,b] = n.match(/bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"/).slice(1).map(Number);
console.log((l+r)>>1,b-8,t-16);
JS
  )
  a input swipe "$x" "$start" "$x" "$end" 150
  v assert "$1-name" "Chapitres · $2"
  v assert "$1-state" "$3"
}
for spec in '6 320x640 1.0' '7 360x800 1.3'; do
  read -r i size font <<< "$spec"; k="landscape-$i"
  if [[ $# -gt 0 && " $* " != *" $i "* ]]; then continue; fi
  a wm density 160; a wm size "$size"; a wm user-rotation lock 1; a settings put system font_scale "$font"; sleep 2
  a am get-config; a settings get system font_scale
  v tap "$k-books" Livres
  v tap "$k-entry" Atlas
  v tap "$k-open" Chapitres; v view "$k-scroll-source"
  scroll "$k-scroll-source" last; v view "$k-centered-last"; choice=$(selected "$k-centered-last"); echo "Centered while paused: $choice"
  [[ $choice == '16 - Chapitre final QA' ]]
  v tap "$k-select-paused" Select; reader_choice "$k-selected-paused" "$choice" 'Reprendre le livre'
  v tap "$k-open-cancel" Chapitres; v view "$k-cancel-scroll"; scroll "$k-cancel-scroll" first
  v view "$k-before-cancel"; [[ $(selected "$k-before-cancel") == '01 - Départ' ]]
  v tap "$k-cancel" Cancel; reader_choice "$k-cancel-unchanged" "$choice" 'Reprendre le livre'
  v tap "$k-play" 'Reprendre le livre'; v tap "$k-open-playing" Chapitres; v view "$k-playing-scroll"
  scroll "$k-playing-scroll" first; v view "$k-centered-first"; choice=$(selected "$k-centered-first"); echo "Centered while playing: $choice"
  [[ $choice == '01 - Départ' ]]
  v tap "$k-select-playing" Select; reader_choice "$k-selected-playing" "$choice" 'Pause le livre'
  v tap "$k-pause" 'Pause le livre'; v tap "$k-back" 'Retour à la bibliothèque'
  echo "PASS landscape $i"
done
