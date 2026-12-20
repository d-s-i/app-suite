// Audit of the retained public captures, not a live replay.
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { publicNode } from '../../../EVENTS-001/qa/scripts/public-gui.mjs';

const read = file => readFileSync(new URL(`../evidence/storage/${file}`, import.meta.url), 'utf8');
const app = 'app.local.calendar';
const has = (xml, text) => Boolean(publicNode(xml, 'text', text, app));
function contains(file, ...texts) {
  const xml = read(file);
  for (const text of texts) assert.ok(has(xml, text), `${file}: missing ${text}`);
}
function enospc(file) {
  const log = read(file);
  assert.match(log, /\s0\s+100%\s+\/data\/user\/0/);
  assert.match(log, /fallocate: \/sdcard\/Download\/qa-storage-failure-check\.bin: No space left on device/);
}
function failedSave(file) {
  contains(file, 'Existing', 'Revised', 'Save', 'Could not save event. Please retry.');
  assert.ok(!has(read(file), 'Original'), `${file}: expected the Revised draft`);
}

enospc('s09.log'); enospc('s09-second.log');
failedSave('save-first.xml'); failedSave('save-full.xml');
contains('retry-success.xml', 'Existing', 'Revised');
contains('discard-original-reopened.xml', 'Existing', 'Original');
assert.ok(!has(read('retry-success.xml'), 'Original'));
assert.ok(!has(read('discard-original-reopened.xml'), 'Revised'));
console.log('S09 evidence: ENOSPC, error and retained draft, successful retry, Original retained on independent discard/relaunch');

contains('back-warning.xml', 'Your changes were not saved. Discard them or continue editing?', 'Continue editing', 'Discard changes');
failedSave('continue-editing.xml');
console.log('S10 evidence: Back warning, retained Revised, Original after discard/relaunch');

enospc('s11-enospc.log');
contains('delete-full.xml', 'Existing', 'Original', 'Could not delete event. Please retry.');
for (const file of ['delete-retry.xml', 'delete-closed-reopened.xml']) {
  const xml = read(file);
  assert.ok(publicNode(xml, 'content-desc', 'Calendar views', app));
  assert.ok(publicNode(xml, 'content-desc', 'New event', app));
  assert.ok(!xml.includes('Existing') && !xml.includes('Could not delete event'), `${file}: event or error still visible`);
}
console.log('S11 evidence: ENOSPC and intact original details, event absent after retry and relaunch');
