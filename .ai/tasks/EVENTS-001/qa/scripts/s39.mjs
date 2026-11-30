#!/usr/bin/env node
// EVENTS-001-S39: public GUI only. From an empty Day February 6, 2027, verify default hours,
// save and open Dentist, then delete the synthetic event through the app's confirmation UI.
import { execFileSync } from 'node:child_process';
import { mkdirSync, writeFileSync } from 'node:fs';
import { resolve } from 'node:path';

const id = 'QA-EVENTS-001-S39';
const serial = process.env.ANDROID_SERIAL;
const evidence = resolve('.ai/tasks/EVENTS-001/qa/evidence');
const remote = '/sdcard/events-qa-s39.xml';
const log = (message) => console.log(`${id}: ${message}`);
const adb = (args, options = {}) => execFileSync('adb', ['-s', serial, ...args],
  {encoding: 'utf8', timeout: 20000, ...options});
function setup(ok, message) { if (!ok) { log(`SETUP_INCOMPLETE ${message}`); process.exit(4); } }
function expect(ok, message) { if (!ok) throw new Error(`PRODUCT_MISMATCH ${message}`); }
function node(xml, attr, value) {
  return [...xml.matchAll(/<node\b[^>]*>/g)].map(m => m[0])
    .find(n => n.includes('package="app.local.calendar"') && n.includes(`${attr}="${value}"`));
}
function box(n) {
  const m = n?.match(/bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"/);
  expect(m, `missing public element bounds: ${n?.slice(0, 120)}`);
  return m.slice(1).map(Number);
}
function tap(n) {
  const [x1, y1, x2, y2] = box(n);
  adb(['shell', 'input', 'tap', String(Math.floor((x1+x2)/2)), String(Math.floor((y1+y2)/2))]);
}
function wait(ms = 600) { Atomics.wait(new Int32Array(new SharedArrayBuffer(4)), 0, 0, ms); }
function snap(label) {
  adb(['shell', 'uiautomator', 'dump', remote]);
  const xml = adb(['exec-out', 'cat', remote]);
  writeFileSync(resolve(evidence, `${id}-${label}.xml`), xml);
  writeFileSync(resolve(evidence, `${id}-${label}.png`), adb(['exec-out', 'screencap', '-p'], {encoding: null}));
  log(`evidence: ${id}-${label}.xml/.png`);
  return xml;
}

try {
  setup(Boolean(serial), 'ANDROID_SERIAL required');
  setup(adb(['emu', 'avd', 'name']).split(/\r?\n/)[0] === 'events-001-f07-test', 'wrong AVD');
  setup((execFileSync('adb', ['devices'], {encoding:'utf8'}).match(/^emulator-\d+\s+device/gm) ?? []).length === 1,
    'test AVD must be the only running emulator');
  setup(adb(['shell','getprop','sys.boot_completed']).trim() === '1', 'fixture not booted');
  setup(adb(['shell','getprop','persist.sys.timezone']).trim() === 'Etc/UTC', 'set UTC using visible Settings');
  setup(adb(['shell','date','+%Y-%m-%d']).trim() === '2027-01-20', 'set Jan 20 via visible Settings');
  setup(adb(['shell','settings','get','system','time_12_24']).trim() === '24', 'set 24h via visible Settings');
  setup(adb(['shell','am','get-config']).includes('en-rUS'), 'English United States locale required');
  setup(adb(['shell','settings','get','global','airplane_mode_on']).trim() === '1' &&
    adb(['shell','settings','get','global','wifi_on']).trim() === '0', 'offline fixture required');
  setup(!adb(['shell','pm','list','packages','com.google.android.gms']).includes('com.google.android.gms'),
    'no Play services');
  setup(adb(['shell','pm','path','app.local.calendar']).includes('package:'), 'candidate APK missing');
} catch (error) { log(`SETUP_INCOMPLETE ${error.message}`); process.exit(4); }
mkdirSync(evidence, {recursive:true});
log('preflight PASS: isolated offline AOSP API-35; en-US, 24h, 2027-01-20 UTC; installed Calendar');
let editorOpen = false;
let saved = false;
let detailsOpen = false;
try {
  const day = snap('before');
  setup(node(day,'text','February') && node(day,'text','Sat') && node(day,'text','6') &&
    !day.includes('Dentist'), 'open empty Day 2027-02-06 via the Calendar GUI first');
  tap(node(day,'content-desc','New event'));
  editorOpen = true;
  let editor = snap('initial-editor');
  expect(node(editor,'text','New event') && node(editor,'content-desc','Start date')?.includes('6 February') &&
    node(editor,'content-desc','End date')?.includes('6 February'), 'default February 6 timed draft');
  expect(node(editor,'content-desc','Start time')?.includes('text="08:00"') &&
    node(editor,'content-desc','End time')?.includes('text="09:00"'), 'initial 08:00–09:00 not displayed');
  for (const [field, time] of [['Start time','08:00'],['End time','09:00']]) {
    tap(node(editor,'content-desc',field));
    const picker = snap(field === 'Start time' ? 'start-picker' : 'end-picker');
    expect(node(picker,'text','24') && node(picker,'text','OK') && node(picker,'text','Cancel'),
      `${field} must open its real public time picker`);
    tap(node(picker,'text','Cancel'));
    wait();
    editor = snap(field === 'Start time' ? 'after-start-cancel' : 'after-end-cancel');
    expect(node(editor,'content-desc',field)?.includes(`text="${time}"`),
      `canceling ${field} picker changed the default`);
  }
  tap(node(editor,'content-desc','Add a title'));
  adb(['shell','input','text','Dentist']);
  const typed = snap('typed-title');
  expect(node(typed,'text','Dentist'), 'typed title not shown in the editor');
  adb(['shell','input','keyevent','4']); // close soft keyboard only
  wait();
  tap(node(typed,'text','Save'));
  editorOpen = false;
  saved = true;
  wait();
  const afterSave = snap('saved-day');
  expect(node(afterSave,'text','February') && node(afterSave,'text','Sat') && node(afterSave,'text','6') &&
    !node(afterSave,'text','New event'), 'Save must return to Day February 6 immediately');
  expect(node(afterSave,'content-desc','Dentist at 2027-02-06 08:00'),
    'saved Dentist is not represented in Day at 08:00');
  tap(node(afterSave,'content-desc','Dentist at 2027-02-06 08:00'));
  detailsOpen = true;
  const details = snap('details');
  expect(node(details,'text','Dentist') && node(details,'text','Saturday 6 February 2027') &&
    node(details,'text','08:00 – 09:00'), 'saved details differ from the 08:00–09:00 UTC interval');
  log('PASS: both 08:00/09:00 pickers selectable, unchanged save, Day Feb 6, Dentist details 08:00–09:00');
} catch (error) {
  log(error.message?.startsWith('PRODUCT_MISMATCH') ? `FAIL ${error.message}` :
    `ENVIRONMENT_ERROR ${error.message}`);
  process.exitCode = error.message?.startsWith('PRODUCT_MISMATCH') ? 1 : 2;
} finally {
  try {
    if (editorOpen) {
      const xml = snap('cleanup-editor');
      if (node(xml,'text','×')) tap(node(xml,'text','×'));
    }
    if (saved) {
      if (!detailsOpen) {
        const xml = snap('cleanup-day');
        const dentist = node(xml,'content-desc','Dentist at 2027-02-06 08:00');
        if (dentist) { tap(dentist); detailsOpen = true; }
      }
      if (detailsOpen) {
        const xml = snap('cleanup-details');
        tap(node(xml,'content-desc','Delete'));
        const confirmation = snap('cleanup-confirmation');
        expect(node(confirmation,'text','Confirm delete'), 'public deletion confirmation missing');
        tap(node(confirmation,'text','Confirm delete'));
        const clean = snap('after-cleanup');
        expect(!clean.includes('Dentist') && node(clean,'text','Sat') && node(clean,'text','6'),
          'Dentist was not removed through the GUI');
        log('cleanup PASS: synthetic Dentist deleted with public confirmation; Day Feb 6 is empty');
      } else { throw new Error('cannot reach synthetic Dentist to clean it through the GUI'); }
    }
  } catch (error) { log(`CLEANUP_FAILURE ${error.message}`); process.exitCode = 1; }
}
