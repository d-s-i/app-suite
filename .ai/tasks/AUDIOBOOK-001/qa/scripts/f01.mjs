// Public-interface checks only. The operator approved resets on monorepo-001-test.
import { execFileSync } from 'node:child_process';
import { writeFileSync } from 'node:fs';
import { allNodes, publicNode, nodeBounds, pause } from '../../../EVENTS-001/qa/scripts/public-gui.mjs';
const serial = process.env.ANDROID_SERIAL;
const id = process.argv[2];
if (!serial || !['s01','s02','s03','reset'].includes(id)) throw Error('Provide dedicated serial and scenario ID');
const adb = (args, encoding = 'utf8') => execFileSync('adb', ['-s',serial,...args], {encoding,maxBuffer:8*1024*1024,timeout:20_000});
const shell = (...args) => adb(['shell',...args]);
if (adb(['emu','avd','name']).split(/\r?\n/)[0] !== 'monorepo-001-test' || shell('settings','get','global','airplane_mode_on').trim() !== '1' || shell('settings','get','global','wifi_on').trim() !== '0') throw Error('Dedicated offline AVD required');
const app = 'app.local.audiobook', settings = 'com.android.settings', files = 'com.android.documentsui';
const evidence = '.ai/tasks/AUDIOBOOK-001/qa/evidence';
const remote = '/sdcard/audiobook-qa-f01.xml';
function view(label) {
  shell('uiautomator','dump',remote);
  const xml = adb(['exec-out','cat',remote]);
  writeFileSync(`${evidence}/${id}-${label}.xml`,xml);
  writeFileSync(`${evidence}/${id}-${label}.png`,adb(['exec-out','screencap','-p'],null));
  return xml;
}
function press(xml, text, pkg, attr = 'text') {
  const n = publicNode(xml,attr,text,pkg);
  if (!n) throw Error(`Missing visible ${pkg} ${attr}=${text}`);
  const [a,b,c,d] = nodeBounds(n);
  shell('input','tap',Math.floor((a+c)/2),Math.floor((b+d)/2));
  pause(600);
}
function has(xml,text,pkg=app) { return Boolean(publicNode(xml,'text',text,pkg)); }
function expect(ok, reason) { if (!ok) throw Error(reason); }
try {
  const append = process.argv[3] === 'append-voyage';
  expect(!append || id === 's02', 'Append only supports Voyage for two-book QA');
  if (!append) {
  shell('am','start','-W','-f','0x10008000','-a','android.settings.APPLICATION_DETAILS_SETTINGS','-d',`package:${app}`);
  const info = view('settings');
  expect(has(info,'Audiobooks',settings), 'Settings target is not Audiobooks');
  if (!has(info,'CLEAR STORAGE',settings)) press(info,'Storage &amp; cache',settings);
  press(view('storage'),'CLEAR STORAGE',settings);
  const confirmation = view('confirm-reset');
  expect(has(confirmation,'Delete app data?',settings), 'Expected Android reset confirmation');
  press(confirmation,'DELETE',settings);
  }
  shell('am','start','-W','-n',`${app}/.MainActivity`);
  const initial = view('empty');
  expect(append ? has(initial,'1 livre sur cet appareil') && has(initial,'Atlas') : has(initial,'0 livres sur cet appareil'), 'Unexpected initial library');
  if (id === 'reset') process.stdout.write('Approved Settings reset verified: empty library\n');
  else {
  press(initial,id==='s03' ? 'Ajouter un dossier' : 'Ajouter un fichier',app);
  let picker = view('picker');
  if (!has(picker,'AudiobookQA',files)) {
    if (has(picker,'Download',files)) press(picker,'Download',files);
    else {
      press(picker,'Show roots',files,'content-desc');
      press(view('roots'),'Downloads',files);
    }
    picker = view('downloads');
  }
  press(picker,'AudiobookQA',files);
  const publicMedia = view('media');
  press(publicMedia,({s01:'Atlas.mp3',s02:'Voyage.m4a',s03:'Récit'})[id],files);
  if (id==='s03') {
    press(view('folder'),'USE THIS FOLDER',files);
    press(view('grant'),'ALLOW',files);
  }
  const library = view('imported');
  expect(has(library,append?'2 livres sur cet appareil':'1 livre sur cet appareil'), 'Unexpected library count');
  if (id==='s01') expect(['Atlas','Alice Martin','02:00:00'].every(t=>has(library,t)), 'Expected Atlas title, author and duration');
  else expect(has(library,'Auteur inconnu') && has(library,id==='s02'?'Voyage.m4a':'Récit'), 'Expected fallback author and filename');
  if (id==='s03') {
    press(library,'Récit',app);
    press(view('player'),'Chapitres · 01.mp3',app);
    const chapters = allNodes(view('chapters'),app).map(n=>n.match(/text="([^"]*)"/)?.[1]).filter(x=>x && /\.(mp3|m4a|txt)$/.test(x) && !x.startsWith('Chapitres'));
    expect(JSON.stringify(chapters)===JSON.stringify(['01.mp3','02.m4a','03.mp3']),`Chapters were: ${chapters.join(', ')}`);
  }
  console.log(`${id}: text and count observations passed; inspect screenshot for visual cover oracle`);
  }
} finally { shell('input','keyevent','KEYCODE_HOME'); shell('rm','-f',remote); }
