// Public Launcher3 QA. Run in nix develop .#android with ANDROID_SERIAL set.
import { execFileSync } from 'node:child_process';
import { mkdirSync, writeFileSync } from 'node:fs';
import { resolve } from 'node:path';
import { pause, publicNode, nodeBounds } from '../../../EVENTS-001/qa/scripts/public-gui.mjs';

const serial = process.env.ANDROID_SERIAL;
const dir = resolve(process.env.QA_EVIDENCE ?? '.ai/tasks/AUDIOBOOK-001/qa/evidence');
const adb = (args, encoding = 'utf8') => execFileSync('adb', ['-s', serial, ...args], { encoding, timeout: 20_000, maxBuffer: 8 * 1024 * 1024 });
const shell = (...args) => adb(['shell', ...args]);
const remote = '/sdcard/audiobook-qa-s19.xml';
const launcher = 'com.android.launcher3';
function capture(name) {
  shell('uiautomator', 'dump', remote);
  const xml = adb(['exec-out', 'cat', remote]);
  writeFileSync(resolve(dir, `s19-${name}.xml`), xml);
  writeFileSync(resolve(dir, `s19-${name}.png`), adb(['exec-out', 'screencap', '-p'], null));
  return xml;
}
function requireSetup(condition, detail) { if (!condition) throw Error(`SETUP INCOMPLETE: ${detail}`); }
requireSetup(serial && adb(['emu', 'avd', 'name']).split(/\r?\n/)[0] === 'monorepo-001-test', 'expected dedicated AVD');
requireSetup(shell('getprop', 'sys.boot_completed').trim() === '1', 'device not booted');
requireSetup(shell('settings', 'get', 'global', 'airplane_mode_on').trim() === '1' &&
  shell('settings', 'get', 'global', 'wifi_on').trim() === '0', 'device must be offline');
requireSetup(shell('pm', 'path', 'app.local.audiobook').startsWith('package:'), 'install candidate first');
mkdirSync(dir, { recursive: true });
try {
  shell('input', 'keyevent', 'KEYCODE_HOME');
  pause(1_000);
  const home = capture('home');
  const size = shell('wm', 'size').trim().match(/(\d+)x(\d+)$/);
  requireSetup(size && home.includes(`package="${launcher}"`), 'Launcher3 home or display size unavailable');
  const [, w, h] = size.map(Number);
  const x = Math.floor(w / 2);
  shell('input', 'swipe', x, Math.floor(h * .8), x, Math.floor(h * .2), 350);
  pause(800);
  const drawer = capture('drawer');
  requireSetup(publicNode(drawer, 'resource-id', `${launcher}:id/apps_list_view`, launcher), 'app drawer not observable');
  const entry = publicNode(drawer, 'text', 'Audiobooks', launcher);
  if (!entry) throw Error('FAIL: Audiobooks label missing in the app drawer');
  const [x1, y1, x2, y2] = nodeBounds(entry);
  console.log(`Audiobooks launcher bounds: ${[x1, y1, x2, y2]}`);
  shell('input', 'tap', Math.floor((x1 + x2) / 2), Math.floor((y1 + y2) / 2));
  pause(800);
  const library = capture('library');
  if (!publicNode(library, 'text', 'Bibliothèque', 'app.local.audiobook') ||
      !publicNode(library, 'text', 'Ajouter un fichier', 'app.local.audiobook')) {
    throw Error('FAIL: tapping the launcher entry did not open the library');
  }
  console.log('Label and library verified; inspect s19-drawer.png to finish the book-icon oracle.');
} finally {
  shell('input', 'keyevent', 'KEYCODE_HOME');
  shell('rm', '-f', remote);
}
