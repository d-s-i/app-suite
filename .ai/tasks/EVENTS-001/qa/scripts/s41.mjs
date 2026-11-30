#!/usr/bin/env node
// Public Android UI QA for EVENTS-001-S41. Run from the app-suite root.
// No injected clocks, Compose tags, database access, Android settings writes or test APIs.
import { execFileSync } from 'node:child_process';
import { mkdirSync, writeFileSync } from 'node:fs';
import { dirname, resolve } from 'node:path';

const id = 'QA-EVENTS-001-S41';
const serial = process.env.ANDROID_SERIAL;
const evidence = resolve('.ai/tasks/EVENTS-001/qa/evidence');
const devicePath = '/sdcard/events-qa-s41.xml';
const out = (message) => console.log(`${id}: ${message}`);
const command = (args, options = {}) => execFileSync('adb', ['-s', serial, ...args], {
  encoding: 'utf8', timeout: 20000, ...options,
});
const readSetting = (args) => command(args).trim();
function setup(ok, reason) {
  if (!ok) { out(`SETUP_INCOMPLETE ${reason}`); process.exit(4); }
}
function assert(ok, reason) {
  if (!ok) throw new Error(`PRODUCT_MISMATCH ${reason}`);
}
function bounds(node) {
  const match = node?.match(/bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"/);
  assert(match, `no visible bounds for ${node?.slice(0, 100)}`);
  return match.slice(1).map(Number);
}
function element(xml, attribute, value) {
  const nodes = [...xml.matchAll(/<node\b[^>]*>/g)].map((m) => m[0]);
  return nodes.find((node) => node.includes(`package="app.local.calendar"`) &&
    node.includes(`${attribute}="${value}"`));
}
function tap(node) {
  const [left, top, right, bottom] = bounds(node);
  command(['shell', 'input', 'tap', String(Math.floor((left + right) / 2)),
    String(Math.floor((top + bottom) / 2))]);
}
function snapshot(name) {
  command(['shell', 'uiautomator', 'dump', devicePath]);
  const xml = command(['exec-out', 'cat', devicePath]);
  writeFileSync(resolve(evidence, `${id}-${name}.xml`), xml);
  writeFileSync(resolve(evidence, `${id}-${name}.png`), command(['exec-out', 'screencap', '-p'], {encoding: null}));
  out(`evidence: ${id}-${name}.xml/.png`);
  return xml;
}
function appTexts(xml) {
  return [...xml.matchAll(/<node\b[^>]*>/g)].map((m) => m[0])
    .filter((node) => node.includes('package="app.local.calendar"'))
    .map((node) => node.match(/text="([^"]*)"/)?.[1] ?? '')
    .filter(Boolean);
}

try {
setup(Boolean(serial), 'ANDROID_SERIAL must identify the dedicated fixture AVD');
setup(command(['emu', 'avd', 'name']).split(/\r?\n/)[0] === 'events-001-f07-test', 'wrong AVD');
setup((execFileSync('adb', ['devices'], {encoding: 'utf8'}).match(/^emulator-\d+\s+device/gm) ?? []).length === 1,
  'one dedicated fixture AVD only');
setup(readSetting(['shell', 'getprop', 'sys.boot_completed']) === '1', 'device not booted');
setup(readSetting(['shell', 'getprop', 'persist.sys.timezone']) === 'Etc/UTC', 'set UTC via visible Settings');
setup(readSetting(['shell', 'date', '+%Y-%m-%d']) === '2027-01-20', 'set January 20, 2027 via visible Settings');
setup(readSetting(['shell', 'settings', 'get', 'system', 'time_12_24']) === '24', 'set 24h via visible Settings');
setup(readSetting(['shell', 'am', 'get-config']).includes('en-rUS'), 'set English United States via visible Settings');
setup(readSetting(['shell', 'settings', 'get', 'global', 'airplane_mode_on']) === '1' &&
  readSetting(['shell', 'settings', 'get', 'global', 'wifi_on']) === '0', 'offline fixture required');
setup(readSetting(['shell', 'getprop', 'ro.build.version.sdk']) === '35', 'recorded API-35 AOSP fixture required');
setup(readSetting(['shell', 'pm', 'path', 'app.local.calendar']).includes('package:'), 'install candidate APK first');
setup(!readSetting(['shell', 'pm', 'list', 'packages', 'com.google.android.gms']).includes('com.google.android.gms'), 'no Play services');
} catch (error) { out(`SETUP_INCOMPLETE ${error.message}`); process.exit(4); }
mkdirSync(evidence, {recursive: true});
out('preflight PASS: only events-001-f07-test; Android 35; UTC 2027-01-20; en-US/24h; offline, no GMS');
let editorOpen = false;
try {
  const before = snapshot('before');
  const today = element(before, 'content-desc', 'Today');
  const add = element(before, 'content-desc', 'New event');
  assert(element(before, 'text', 'January') && today && add, 'Month January / Today / New event not visible');
  assert(bounds(add)[0] >= bounds(today)[2], '+ must be to the right of Today');
  const beforeTexts = appTexts(before);
  assert(beforeTexts.every((text) => /^(January|[0-9]{1,2}|[MTWFS])$/.test(text)),
    'January must contain no pre-existing event title before this scenario');
  tap(add);
  editorOpen = true;
  const editor = snapshot('editor');
  const close = element(editor, 'text', '×');
  assert(close && element(editor, 'text', 'New event') && element(editor, 'text', 'Save'),
    'editor must show X / heading / Save');
  tap(close);
  editorOpen = false;
  const after = snapshot('after');
  assert(element(after, 'text', 'January') && !element(after, 'text', 'Add a title'),
    'X must close the editor and preserve Month January');
  assert(JSON.stringify(appTexts(after)) === JSON.stringify(beforeTexts),
    'X must not create an event or change the Month contents');
  out('PASS: + right of Today; X visible, closes without saving; unchanged empty January Month');
} catch (error) {
  out(error.message?.startsWith('PRODUCT_MISMATCH') ? `FAIL ${error.message}` :
    `ENVIRONMENT_ERROR ${error.message}`);
  process.exitCode = error.message?.startsWith('PRODUCT_MISMATCH') ? 1 : 2;
} finally {
  if (editorOpen) {
    try { command(['shell', 'input', 'keyevent', '4']); out('cleanup: system Back requested for unsaved editor'); }
    catch (error) { out(`cleanup failed: ${error.message}`); }
  }
}
