set -eu
f=$(mktemp -d /tmp/persist-s13-public.XXXXXX)
export ANDROID_AVD_HOME=$f
stop(){ if [[ -n ${ep:-} ]]; then kill "$ep" 2>/dev/null || :; wait "$ep" || :; ep=; fi; }
trap 'stop; rm -rf -- "$f"' EXIT
trap 'exit 4' TERM INT
base=$HOME/.android/avd/events-001-f07-test.avd/config.ini
for stage in source destination; do
 n=persistence-s13-$stage-qa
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
 if [[ $stage == destination ]]; then adb push "$f/qa-s13-source-reminders.calbackup" /sdcard/Download/; fi
 node .ai/tasks/PERSISTENCE-001/qa/scripts/transfer.mjs s13-$stage
 if [[ $stage == source ]]; then adb pull /sdcard/Download/qa-s13-source-reminders.calbackup "$f/"; sha256sum "$f/qa-s13-source-reminders.calbackup"; fi
 stop
 sleep 2
done
