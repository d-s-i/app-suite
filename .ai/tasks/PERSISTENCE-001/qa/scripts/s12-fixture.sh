set -eu
f=$(mktemp -d /tmp/persist-s12-public.XXXXXX)
export ANDROID_AVD_HOME=$f
stop(){ if [[ -n ${ep:-} ]]; then kill "$ep" 2>/dev/null || :; wait "$ep" || :; ep=; fi; }
trap 'stop; rm -rf -- "$f"' EXIT
trap 'exit 4' TERM INT
base=$HOME/.android/avd/events-001-f07-test.avd/config.ini
 n=persistence-s12-qa
 mkdir "$f/$n.avd"
 sed -E 's/^hw.lcd.width=.*/hw.lcd.width=1080/;s/^hw.lcd.height=.*/hw.lcd.height=2400/;s/^hw.lcd.density=.*/hw.lcd.density=440/' "$base" > "$f/$n.avd/config.ini"
 printf 'avd.ini.encoding=UTF-8\npath=%s/%s.avd\ntarget=android-35\n' "$f" "$n" >"$f/$n.ini"
 [[ -z $(adb devices | awk 'NR>1 && NF') ]]
 "$ANDROID_HOME/emulator/emulator" -avd "$n" -port 5582 -cores 2 -memory 1024 -no-snapshot -no-boot-anim -no-window -gpu swiftshader -no-audio >/tmp/$n.emulator.log 2>&1 & ep=$!
 for i in {1..40}; do kill -0 "$ep"; [[ $(adb shell getprop sys.boot_completed 2>/dev/null) != 1 ]] || break; sleep 2; done
 [[ $(adb shell getprop sys.boot_completed) == 1 ]]; [[ $(adb emu avd name | head -1 | tr -d '\r') == "$n" ]]; [[ $(adb devices | awk 'NR>1 && NF{n++} END{print n}') == 1 ]]
 adb shell am start -a android.settings.AIRPLANE_MODE_SETTINGS
 node --input-type=module <<'JS'
import {execFileSync} from 'node:child_process';
import {nodeBounds,publicNode,pause} from './.ai/tasks/EVENTS-001/qa/scripts/public-gui.mjs';
const adb=(...a)=>execFileSync('adb',a,{encoding:'utf8',timeout:15000}).trim();
if(adb('shell','settings','get','global','airplane_mode_on')!=='1'){
 const n=publicNode(adb('exec-out','uiautomator','dump','/dev/tty'),'text','Airplane mode','com.android.settings');
 const [l,t,r,b]=nodeBounds(n);adb('shell','input','tap',String((l+r)>>1),String((t+b)>>1));pause(1500);
}
JS
 [[ $(adb shell settings get global airplane_mode_on) == 1 ]]; [[ $(adb shell cmd wifi status) == 'Wifi is disabled'* ]]; [[ -z $(adb shell pm list packages com.google.android.gms) ]]
 adb shell getprop ro.build.fingerprint
 [[ -z $(adb shell pm path app.local.calendar) ]]
 adb install apps/calendar-app/build/outputs/apk/debug/calendar-debug.apk
 adb shell am start -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n app.local.calendar/.MainActivity
 sleep 3
node .ai/tasks/PERSISTENCE-001/qa/scripts/s12.mjs seed
adb shell am force-stop app.local.calendar
# Owner-approved fault setup on the synthetic fixture only.
file=databases/personal-calendar.db
apk=app.local.calendar
one() { adb shell run-as "$apk" sha256sum "$file" | tr -d '\r'; }
snapshot() { adb shell "run-as $apk sh -c 'sha256sum databases/personal-calendar.db*'" | tr -d '\r'; }
original=$(one)
[[ $original =~ ^[0-9a-f]{64}[[:space:]] ]]; printf 'original: %s\n' "$original"
[[ $(adb shell "run-as $apk head -c 15 $file") == 'SQLite format 3' ]]
printf 'QA BAD HEADER!!!' | adb shell -T "run-as $apk dd of=$file bs=1 count=16 conv=notrunc"
[[ $(adb shell "run-as $apk head -c 16 $file") == 'QA BAD HEADER!!!' ]]
before=$(snapshot); [[ $(one) != "$original" ]]; printf 'Before launch:\n%s\n' "$before"
adb shell am start -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n app.local.calendar/.MainActivity
sleep 3
node .ai/tasks/PERSISTENCE-001/qa/scripts/s12.mjs observe
after=$(snapshot); printf 'After launch:\n%s\n' "$after"
if [[ $before != "$after" ]]; then echo 'FAIL: database files were changed, removed or added'; exit 1; fi
echo 'S12 PASS under approved synthetic fault setup'
