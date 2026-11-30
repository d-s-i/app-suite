// Small public Android GUI adapter for EVENTS-001 QA. Not a Gherkin parser, fixture injector,
// instrumentation runner or Calendar-internal API. All writes go through visible input/Settings.
import { execFileSync } from 'node:child_process';
import { mkdirSync, writeFileSync } from 'node:fs';
import { resolve } from 'node:path';

export class SetupIncomplete extends Error {}
export class ProductMismatch extends Error {}
export function requireSetup(ok, reason) { if (!ok) throw new SetupIncomplete(reason); }
export function expectPublic(ok, reason) { if (!ok) throw new ProductMismatch(reason); }
export function allNodes(xml, packageName = 'app.local.calendar') {
  return [...xml.matchAll(/<node\b[^>]*>/g)].map(m => m[0])
    .filter(n => n.includes(`package="${packageName}"`));
}
export function publicNode(xml, attribute, value, packageName) {
  return allNodes(xml, packageName).find(n => n.includes(`${attribute}="${value}"`));
}
export function publicTexts(xml) {
  return allNodes(xml).map(n => n.match(/text="([^"]*)"/)?.[1]).filter(Boolean);
}
export function nodeBounds(node) {
  const m = node?.match(/bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"/);
  expectPublic(m, `visible element absent: ${node?.slice(0, 100)}`);
  return m.slice(1).map(Number);
}
export function pause(ms = 550) { Atomics.wait(new Int32Array(new SharedArrayBuffer(4)), 0, 0, ms); }

export function gui(id, serial = process.env.ANDROID_SERIAL) {
  const evidence = resolve('.ai/tasks/EVENTS-001/qa/evidence');
  const remote = `/sdcard/${id.toLowerCase()}.xml`;
  function adb(args, options = {}) {
    return execFileSync('adb', ['-s', serial, ...args], {encoding:'utf8',timeout:20000,...options});
  }
  function capture(label) {
    adb(['shell', 'uiautomator', 'dump', remote]);
    const xml = adb(['exec-out', 'cat', remote]);
    mkdirSync(evidence, {recursive:true});
    writeFileSync(resolve(evidence, `${id}-${label}.xml`), xml);
    writeFileSync(resolve(evidence, `${id}-${label}.png`), adb(['exec-out', 'screencap', '-p'], {encoding:null}));
    console.log(`${id}: evidence ${id}-${label}.xml/.png`);
    return xml;
  }
  function tap(node) {
    const [x1,y1,x2,y2] = nodeBounds(node);
    adb(['shell', 'input', 'tap', String(Math.floor((x1+x2)/2)), String(Math.floor((y1+y2)/2))]);
  }
  function click(xml, attribute, value) { tap(publicNode(xml, attribute, value)); }
  function swipe(x1,y1,x2,y2,ms=430) {
    adb(['shell','input','swipe',...[x1,y1,x2,y2,ms].map(String)]);
  }
  function selectClock(editor, field, hour, minute, label) {
    click(editor, 'content-desc', field);
    const hours = capture(`clock-${label}-hours`);
    const hourNode = publicNode(hours, 'text', String(Number(hour)));
    expectPublic(hourNode && publicNode(hours, 'text', 'Cancel'), `${field} hour dial must offer ${hour}`);
    tap(hourNode);
    const minutes = capture(`clock-${label}-minutes`);
    const minuteNode = allNodes(minutes).find(n => n.includes(`text="${minute}"`) &&
      nodeBounds(n)[1] >= 350 && nodeBounds(n)[3] <= 1200);
    expectPublic(minuteNode && publicNode(minutes, 'text', 'OK'),
      `${field} minute dial must offer ${minute}`);
    tap(minuteNode);
    click(minutes, 'text', 'OK');
    pause();
    const result = capture(`clock-${label}-chosen`);
    expectPublic(publicNode(result, 'content-desc', field)?.includes(`text="${hour}:${minute}"`),
      `${field} must show ${hour}:${minute} after the public dial closes`);
    return result;
  }
  function selectExactMinute(editor, field, hour, minute, label) {
    click(editor, 'content-desc', field);
    const hours = capture(`clock-${label}-hours`);
    tap(publicNode(hours, 'text', String(Number(hour))));
    const face = capture(`clock-${label}-minute-entry`);
    const minuteInput = allNodes(face).find(n => n.includes('class="android.widget.EditText"'));
    expectPublic(minuteInput, `${field} must expose public exact-minute entry`);
    tap(minuteInput);
    adb(['shell','input','keyevent','KEYCODE_MOVE_END']);
    adb(['shell','input','keyevent','KEYCODE_DEL']);
    adb(['shell','input','keyevent','KEYCODE_DEL']);
    adb(['shell','input','text',minute]);
    const typed = capture(`clock-${label}-typed-minute`);
    expectPublic(allNodes(typed).some(n => n.includes('class="android.widget.EditText"') &&
      n.includes(`text="${minute}"`)), `exact minute ${minute} must be visible before confirmation`);
    adb(['shell','input','keyevent','4']);pause();
    const ready = capture(`clock-${label}-keyboard-closed`);
    click(ready,'text','OK');pause();
    const result = capture(`clock-${label}-chosen`);
    expectPublic(publicNode(result,'content-desc',field)?.includes(`text="${hour}:${minute}"`),
      `${field} must show exact ${hour}:${minute}`);
    return result;
  }
  function chooseRepeat(editor, unit='Day', interval=1, label='series') {
    expectPublic(unit==='Day'||unit==='Week', 'public bounded day/week recurrence unit');
    if(publicNode(editor,'text','Does not repeat')){
      click(editor,'text','Does not repeat');editor=capture(`${label}-repeat-activated`);
    }
    expectPublic(publicNode(editor,'text','Every')&&publicNode(editor,'text','Day'),
      'public Repeat row must initially offer Every 1 Day');
    if(unit==='Week'){
      click(editor,'text','Day');const popup=capture(`${label}-unit-popup`);
      expectPublic(publicNode(popup,'text','Week'), 'unit popup must offer Week');
      click(popup,'text','Week');editor=capture(`${label}-unit-Week`);
      expectPublic(publicNode(editor,'text','Week'), 'Week must apply immediately');
    }
    if(interval!==1){
      const currentNumber=publicNode(editor,'text','1');
      expectPublic(currentNumber, 'number control currently shows 1');
      tap(currentNumber);const popup=capture(`${label}-number-popup`);
      expectPublic(publicNode(popup,'text',String(interval)),
        `number popup must offer ${interval} ${unit}`);
      click(popup,'text',String(interval));editor=capture(`${label}-every-${interval}-${unit}`);
      expectPublic(publicNode(editor,'text',String(interval)),
        `number ${interval} must apply to the inline repeat draft`);
    }
    expectPublic(publicNode(editor,'text','Every')&&publicNode(editor,'text',unit)&&
      publicNode(editor,'text',String(interval)), `Every ${interval} ${unit} visible`);
    return editor;
  }
  function preflight({zone='Etc/UTC', date='2027-01-20'}={}) {
    requireSetup(Boolean(serial), 'ANDROID_SERIAL must identify the fixture');
    requireSetup(adb(['emu','avd','name']).split(/\r?\n/)[0] === 'events-001-f07-test', 'wrong AVD');
    requireSetup((execFileSync('adb',['devices'],{encoding:'utf8'})
      .match(/^emulator-\d+\s+device/gm)??[]).length===1, 'only dedicated fixture AVD may run');
    requireSetup(adb(['shell','getprop','sys.boot_completed']).trim()==='1', 'fixture not booted');
    requireSetup(adb(['shell','getprop','ro.build.version.sdk']).trim()==='35', 'API-35 AOSP fixture required');
    requireSetup(adb(['shell','getprop','persist.sys.timezone']).trim()===zone, `set ${zone} using visible Settings`);
    requireSetup(adb(['shell','date','+%Y-%m-%d']).trim()===date, `set ${date} using visible Settings`);
    requireSetup(adb(['shell','settings','get','system','time_12_24']).trim()==='24', 'set 24h via visible Settings');
    requireSetup(adb(['shell','am','get-config']).includes('en-rUS'), 'set English United States via Settings');
    requireSetup(adb(['shell','settings','get','global','airplane_mode_on']).trim()==='1' &&
      adb(['shell','settings','get','global','wifi_on']).trim()==='0', 'offline fixture required');
    requireSetup(!adb(['shell','pm','list','packages','com.google.android.gms'])
      .includes('com.google.android.gms'), 'fixture must not contain Play services');
    requireSetup(adb(['shell','pm','path','app.local.calendar']).includes('package:'), 'install candidate APK first');
    console.log(`${id}: preflight PASS: only events-001-f07-test, API 35, ${zone} ${date}, en-US/24h, offline/no GMS`);
  }
  return {adb,capture,tap,click,swipe,selectClock,selectExactMinute,chooseRepeat,preflight};
}
