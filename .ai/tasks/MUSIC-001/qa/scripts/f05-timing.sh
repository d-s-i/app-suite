#!/usr/bin/env bash
# Public S23 evidence capture. Start in Atlas's paused reader with the selector closed.
set -euo pipefail
s=${ANDROID_SERIAL:?Specify the test serial}
out=${MUSIC_QA_EVIDENCE:?Specify the evidence directory}
p=$(dirname "$0")/public-view.mjs
[[ $s =~ ^emulator-[0-9]+$ && $(adb -s "$s" emu avd name | tr -d '\r' | head -1) == monorepo-001-test ]]
a() { adb -s "$s" shell "$@"; }
v() { node "$p" "$@"; }
[[ $(a settings get global airplane_mode_on | tr -d '\r') == 1 && $(a settings get global wifi_on | tr -d '\r') == 0 ]]
current=${START_SPEED:-1×}
for rate in "${@:-0}"; do
  [[ $rate != 0 ]] || { echo 'Pass the speed labels as arguments' >&2; exit 4; }
  key="s23-${rate//[^0-9]/}"
  v tap "$key-open-chapter" Chapitres
  v tap "$key-start-chapter" '01 - Départ · 00:00:40'
  v assert "$key-zero" 00:00:00
  v tap "$key-open-speed" "$current"
  labels=$(v view "$key-options")
  if ! grep -Fxq "$rate" <<< "$labels"; then
    read -r x top bottom < <(node -e 'const s=require("fs").readFileSync(process.argv[1],"utf8"); const n=[...s.matchAll(/<node\b[^>]+>/g)].map(x=>x[0]).find(t=>t.includes("scrollable=\"true\"")); if (!n) process.exit(4); const b=n.match(/bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"/).slice(1).map(Number);console.log((b[0]+b[2])>>1,b[1]+24,b[3]-24)' "$out/$key-options.xml")
    if [[ $rate == 0.25× ]]; then a input swipe "$x" "$top" "$x" "$bottom" 350
    else a input swipe "$x" "$bottom" "$x" "$top" 350; fi
  fi
  v tap "$key-choose" "$rate"
  v assert "$key-rate" "$rate"
  v tap "$key-play" 'Reprendre le livre'
  node --input-type=module - "$s" "$out/$key" <<'JS'
import {execFileSync} from 'node:child_process';
import {writeFileSync} from 'node:fs';
import {setTimeout as wait} from 'node:timers/promises';
const [serial,prefix]=process.argv.slice(2);
const now=()=>Number(process.hrtime.bigint())/1e6;
function capture(name){const start=now();const png=execFileSync('adb',['-s',serial,'exec-out','screencap','-p'],{timeout:8000,maxBuffer:8*1024*1024});const end=now();writeFileSync(`${prefix}-${name}.png`,png);return {start,end};}
const start=capture('start');
const nominalMs=60000+(start.start+start.end)/2;
await wait(Math.max(0,nominalMs-550-now()));
const before=capture('before-60');
await wait(Math.max(0,nominalMs+250-now()));
const after=capture('after-60');
const bounds=end=>({elapsedLowerMs:end.start-start.end,elapsedUpperMs:end.end-start.start});
const result={before:bounds(before),after:bounds(after)};
writeFileSync(`${prefix}-clock.json`,JSON.stringify(result,null,2)+'\n');
console.log(prefix,result);
JS
  v tap "$key-pause" 'Pause le livre'
  current=$rate
done
