#!/usr/bin/env node
// One S01 Examples row per invocation; public Calendar GUI and Android Settings read-only preflight.
// Usage (from root in Android Nix environment): ANDROID_SERIAL=... node .../s01.mjs day-feb6|month-jan|month-feb|week-jan|week-feb
import { execFileSync } from 'node:child_process';
import { mkdirSync, writeFileSync } from 'node:fs';
import { resolve } from 'node:path';

const id = 'QA-EVENTS-001-S01';
const rows = {
  'day-feb6': {view:'Day', date:'Saturday, February 6, 2027', month:'February', expected:'Saturday, 6 February'},
  'month-jan': {view:'Month', date:null, month:'January', expected:'Wednesday, 20 January'},
  'month-feb': {view:'Month', date:null, month:'February', expected:'Monday, 1 February'},
  'week-jan': {view:'Week', date:'Wednesday, January 20, 2027', month:'January', expected:'Wednesday, 20 January'},
  'week-feb': {view:'Week', date:'Monday, February 1, 2027', month:'February', expected:'Monday, 1 February'},
};
const key = process.argv[2];
const row = rows[key];
const serial = process.env.ANDROID_SERIAL;
const evidence = resolve('.ai/tasks/EVENTS-001/qa/evidence');
const remote = '/sdcard/events-qa-s01.xml';
const out = (message) => console.log(`${id} [${key}]: ${message}`);
const adb = (args, options={}) => execFileSync('adb', ['-s',serial,...args],
  {encoding:'utf8',timeout:20000,...options});
function setup(ok,message) { if (!ok) { out(`SETUP_INCOMPLETE ${message}`); process.exit(4); } }
function verify(ok,message) { if (!ok) throw new Error(`PRODUCT_MISMATCH ${message}`); }
function find(xml, attr, value) {
  return [...xml.matchAll(/<node\b[^>]*>/g)].map(m=>m[0])
    .find(n=>n.includes('package="app.local.calendar"') && n.includes(`${attr}="${value}"`));
}
function bounds(n) {
  const m=n?.match(/bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"/);
  verify(m,`missing visible element: ${n?.slice(0,100)}`);
  return m.slice(1).map(Number);
}
function tap(n) {
  const [a,b,c,d]=bounds(n);
  adb(['shell','input','tap',String(Math.floor((a+c)/2)),String(Math.floor((b+d)/2))]);
}
function pause() { Atomics.wait(new Int32Array(new SharedArrayBuffer(4)),0,0,550); }
function snap(label) {
  adb(['shell','uiautomator','dump',remote]);
  const xml=adb(['exec-out','cat',remote]);
  writeFileSync(resolve(evidence,`${id}-${key}-${label}.xml`),xml);
  writeFileSync(resolve(evidence,`${id}-${key}-${label}.png`),adb(['exec-out','screencap','-p'],{encoding:null}));
  out(`evidence ${id}-${key}-${label}.xml/.png`);
  return xml;
}
function assertView(xml) {
  verify(find(xml,'text',row.month),`expected ${row.month} period not visible`);
  if (row.view==='Week') {
    const text=[...xml.matchAll(/<node\b[^>]*>/g)].map(m=>m[0])
      .filter(n=>n.includes('package="app.local.calendar"'))
      .map(n=>n.match(/text="([^"]+)"/)?.[1]).filter(Boolean).join('|');
    const first=key==='week-jan'?18:1;
    const week=['Mon','Tue','Wed','Thu','Fri','Sat','Sun']
      .flatMap((name,index)=>[name,String(first+index)]).join('|');
    verify(text.includes(week),`Week header must cover Monday–Sunday ${first}–${first+6}`);
  }
  if (row.view==='Day') verify(find(xml,'text','Sat') && find(xml,'text','6'),
    'Day must show Saturday February 6');
}
function choose(xml,view) {
  tap(find(xml,'content-desc','Calendar views'));
  const drawer=snap(`drawer-${view.toLowerCase()}`);
  tap(find(drawer,'text',view));
  return snap(`selected-${view.toLowerCase()}`);
}
function month(xml,target) {
  if (!find(xml,'text',target)) {
    verify(find(xml,'text',target==='January'?'February':'January'),`month not adjacent to ${target}`);
    adb(['shell','input','swipe',...(target==='February'?[920,930,210,930]:[210,930,920,930]).map(String),'430']);
    xml=snap(`month-${target.toLowerCase()}`);
    verify(find(xml,'text',target),`public Month swipe did not reach ${target}`);
  }
  return xml;
}
function reset() {
  let xml=snap('cleanup-view');
  if (row.view!=='Month') xml=choose(xml,'Month');
  if (!find(xml,'text','January') || !find(xml,'content-desc','Wednesday, January 20, 2027'))
    xml=month(xml,'January');
  verify(find(xml,'content-desc','Wednesday, January 20, 2027') && !find(xml,'text','New event'),
    'cleanup must leave empty Month January with editor closed');
  out('cleanup PASS: Month January, no saved event');
}

try {
  setup(Boolean(row),'select one of five approved S01 Examples rows');
  setup(Boolean(serial),'ANDROID_SERIAL required');
  setup(adb(['emu','avd','name']).split(/\r?\n/)[0]==='events-001-f07-test','wrong AVD');
  setup((execFileSync('adb',['devices'],{encoding:'utf8'}).match(/^emulator-\d+\s+device/gm)??[]).length===1,
    'only dedicated fixture AVD may run');
  setup(adb(['shell','getprop','persist.sys.timezone']).trim()==='Etc/UTC','UTC via Settings required');
  setup(adb(['shell','date','+%Y-%m-%d']).trim()==='2027-01-20','date via Settings must be 2027-01-20');
  setup(adb(['shell','settings','get','system','time_12_24']).trim()==='24','24h via Settings required');
  setup(adb(['shell','am','get-config']).includes('en-rUS'),'English United States required');
  setup(adb(['shell','settings','get','global','airplane_mode_on']).trim()==='1' &&
    adb(['shell','settings','get','global','wifi_on']).trim()==='0','offline fixture required');
  setup(!adb(['shell','pm','list','packages','com.google.android.gms']).includes('com.google.android.gms'),
    'Play services must be absent');
  setup(adb(['shell','pm','path','app.local.calendar']).includes('package:'),'candidate APK not installed');
} catch(error) { out(`SETUP_INCOMPLETE ${error.message}`); process.exit(4); }
mkdirSync(evidence,{recursive:true});
out(`preflight PASS; row view=${row.view}, view_date=${row.date??row.month}, expected_date=${row.expected}`);
let editorOpen=false;
try {
  let xml=snap('before');
  setup(find(xml,'text','January') && find(xml,'content-desc','Wednesday, January 20, 2027'),
    'each row starts from empty Month January; navigate back publicly before running');
  if (row.month==='February') xml=month(xml,'February');
  if (row.date) {
    tap(find(xml,'content-desc',row.date));
    xml=snap('selected-day');
    if (row.view==='Week') xml=choose(xml,'Week');
  }
  assertView(xml);
  verify(find(xml,'content-desc','New event'),`+ not publicly available in ${row.view}`);
  tap(find(xml,'content-desc','New event'));
  editorOpen=true;
  const editor=snap('editor');
  verify(find(editor,'text','New event') && find(editor,'content-desc','Add a title') &&
    find(editor,'text','Description'), 'empty title/description form missing');
  verify(find(editor,'content-desc','Start date')?.includes(row.expected) &&
    find(editor,'content-desc','End date')?.includes(row.expected),
    `contextual start/end must both display ${row.expected}`);
  verify(find(editor,'content-desc','Start time')?.includes('text="08:00"') &&
    find(editor,'content-desc','End time')?.includes('text="09:00"') &&
    find(editor,'text','Does not repeat'), 'initial timed 08:00–09:00, no repeat required');
  for (const field of ['Start date','End date']) {
    tap(find(editor,'content-desc',field));
    const picker=snap(field==='Start date'?'start-date-picker':'end-date-picker');
    const iso=key.includes('feb6')?'06 February 2027':key.includes('feb')?'01 February 2027':'20 January 2027';
    verify(find(picker,'content-desc',iso)?.includes('selected="true"') &&
      find(picker,'text','Cancel') && find(picker,'text','OK'),
      `${field} must open a public date picker with ${iso} selected`);
    tap(find(picker,'text','Cancel'));
    pause();
  }
  tap(find(editor,'text','×'));
  editorOpen=false;
  const after=snap('after-X');
  verify(find(after,'content-desc','New event') && !find(after,'text','New event'),
    `X must close the editor in ${row.view}`);
  assertView(after);
  out(`PASS: ${row.view}, contextual ${row.expected}, empty timed 08:00–09:00/no repeat, both date pickers, X`);
} catch(error) {
  out(error.message?.startsWith('PRODUCT_MISMATCH')?`FAIL ${error.message}`:`ENVIRONMENT_ERROR ${error.message}`);
  process.exitCode=error.message?.startsWith('PRODUCT_MISMATCH')?1:2;
} finally {
  try {
    if (editorOpen) {
      let xml=snap('cleanup-editor');
      if (find(xml,'text','OK') && find(xml,'text','Cancel')) {
        tap(find(xml,'text','Cancel')); pause(); xml=snap('cleanup-dismissed-picker');
      }
      if (find(xml,'text','×')) { tap(find(xml,'text','×')); pause(); }
    }
    reset();
  } catch(error) { out(`CLEANUP_FAILURE ${error.message}`); process.exitCode=1; }
}
