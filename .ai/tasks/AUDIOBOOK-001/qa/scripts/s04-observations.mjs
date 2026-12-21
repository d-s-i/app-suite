// Assert public XML observations from the S04 replay. Audio is a separate oracle.
import { readFileSync } from 'node:fs';
import { publicNode } from '../../../EVENTS-001/qa/scripts/public-gui.mjs';
const dir = process.argv[2] ?? '.ai/tasks/AUDIOBOOK-001/qa/evidence';
const xml = phase => readFileSync(`${dir}/s04-${phase}.xml`, 'utf8');
const app = 'app.local.audiobook', files = 'com.android.documentsui';
const has = (x, text, pkg = app) => Boolean(publicNode(x, 'text', text, pkg));
function check(ok, description) { if (!ok) throw Error(description); console.log(description); }
check(has(xml('before'), '00:01:00'), 'Initial paused UI shows 00:01:00');
check(has(xml('moved'), 'Récit', files) && has(xml('moved'), 'Voyage.m4a', files), 'Files shows Voyage.m4a under Récit');
check(has(xml('library'), 'Voyage.m4a') && has(xml('library'), 'Fichier introuvable'), 'Unavailable book remains listed');
for (const phase of ['unavailable', 'after-gestures']) {
  const x = xml(phase);
  check(has(x,'Fichier introuvable') && has(x,'00:01:00') &&
    !publicNode(x, 'content-desc', 'Lire', app) && !publicNode(x, 'content-desc', 'Pause', app),
    `${phase}: missing warning, no transport control, unchanged 00:01:00`);
}
check(has(xml('restored'), '00:01:00') && publicNode(xml('restored'), 'content-desc', 'Lire', app), 'After restore, Play is available and progress remains 00:01:00');
console.log('Public UI assertions passed; this checker does not verify audible output.');
