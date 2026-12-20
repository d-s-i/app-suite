import { execFileSync } from 'node:child_process';
import { mkdirSync, writeFileSync } from 'node:fs';
import { allNodes, nodeBounds, publicNode, pause, expectPublic, requireSetup, ProductMismatch } from '../../../EVENTS-001/qa/scripts/public-gui.mjs';

const serial = process.env.ANDROID_SERIAL;
const scenario = process.argv[2] ?? 'S01';
const dir = '.ai/tasks/REMINDERS-001/qa/evidence';
const labels = ['1 hour', '4 hours', '1 day', '3 days', '1 week', '2 weeks', '1 month'].map(x => `${x} before`);
function adb(...args) { return execFileSync('adb', ['-s', serial, ...args], {encoding:'utf8',timeout:20000}).trim(); }
function view(label) {
  const xml = adb('exec-out', 'uiautomator', 'dump', '/dev/tty');
  requireSetup(xml.includes('<hierarchy'), 'UI hierarchy unavailable');
  if (label) writeFileSync(`${dir}/${scenario}-${label}.xml`, xml);
  return xml;
}
function click(attr, value, xml = view()) {
  const [x,y,r,b] = nodeBounds(publicNode(xml, attr, value));
  adb('shell','input','tap',String((x+r)>>1),String((y+b)>>1)); pause(400);
}
const text = (value, xml) => click('text', value, xml);
const desc = (value, xml) => click('content-desc', value, xml);
function choices(expected, label) {
  const xml = view(label);
  const rows = allNodes(xml).filter(n => n.includes('checkable="true"'));
  expectPublic(rows.length === labels.length, 'Expected exactly seven checkable choices');
  expectPublic(labels.every(l => allNodes(xml).filter(n => n.includes(`text="${l}"`)).length === 1), 'Wrong reminder choices');
  expectPublic(labels.every(l => {
    const [x,y,r,b] = nodeBounds(publicNode(xml,'text',l));
    const matches = rows.filter(n => { const [a,c,d,e] = nodeBounds(n); return a <= x && c <= y && d >= r && e >= b; });
    return matches.length === 1 && matches[0].includes(`checked="${expected.includes(l)}"`);
  }), `Wrong checked choices; expected ${expected.join(', ')}`);
  return xml;
}
try {
  requireSetup(['S01','S02'].includes(scenario), 'Expected S01 or S02');
  requireSetup(/^emulator-\d+$/.test(serial ?? ''), 'Set ANDROID_SERIAL to the fixture');
  requireSetup(adb('emu','avd','name').split(/\r?\n/)[0] === 'events-001-f07-test', 'wrong AVD');
  requireSetup(execFileSync('adb',['devices'],{encoding:'utf8'}).trim().split('\n').length === 2, 'Only the disposable AVD may be connected');
  requireSetup(adb('shell','getprop','sys.boot_completed') === '1' && adb('shell','getprop','ro.build.version.sdk') === '35', 'Booted API-35 fixture required');
  requireSetup(adb('shell','settings','get','global','airplane_mode_on') === '1' && adb('shell','cmd','wifi','status').startsWith('Wifi is disabled'), 'Set airplane mode and turn Wi-Fi off through Settings');
  requireSetup(!adb('shell','pm','list','packages','com.google.android.gms'), 'Play services present');
  const tomorrow = new Date(Number(adb('shell','date','+%s'))*1000 + 86400000);
  // The documented en-US fixture needs a tomorrow in the same month, showing on the current grid.
  const today = adb('shell','date','+%Y-%m-%d');
  const iso = tomorrow.toISOString().slice(0,10);
  requireSetup(today.slice(0,7) === iso.slice(0,7) && today !== iso, 'Use a fixture with tomorrow visible in the current month');
  requireSetup(adb('shell','am','get-config').includes('en-rUS'), 'English US display required');
  mkdirSync(dir,{recursive:true});
  console.log('fixture', adb('shell','getprop','ro.build.fingerprint'), today, adb('shell','getprop','persist.sys.timezone'), adb('shell','date','+%T%z'));
  const month = view('preflight');
  requireSetup(publicNode(month,'content-desc','New event') &&
    ['Dentist','Course','Custom'].every(t => !publicNode(month,'text',t)), 'Open a clean Month fixture');
  desc('New event',month);
  desc('Start date');
  desc(new Intl.DateTimeFormat('en-GB',{day:'2-digit',month:'long',year:'numeric',timeZone:'UTC'}).format(tomorrow));
  text('OK');
  desc('Add a title'); adb('shell','input','text',scenario === 'S01' ? 'Dentist' : 'Course');
  adb('shell','input','keyevent','BACK'); pause();
  if (scenario === 'S02') text('Does not repeat');
  text('Add reminder'); choices([], 'default');
  if (scenario === 'S02') {
    text(labels[0]); text('Done'); text('Save');
    const edit = (name, index = 0) => {
      const candidates = allNodes(view()).filter(n => n.includes(`text="${name}"`) && n.includes('clickable="true"'));
      expectPublic(candidates.length > index, `Occurrence absent: ${name} #${index+1}`);
      const [x,y,r,b] = nodeBounds(candidates[index]);
      adb('shell','input','tap',String((x+r)>>1),String((y+b)>>1)); pause();
      desc('Edit'); text('This occurrence');
    };
    edit('Course',1);
    desc('Add a title'); adb('shell','input','keyevent','KEYCODE_MOVE_END');
    for (let i=0;i<6;i++) adb('shell','input','keyevent','KEYCODE_DEL');
    adb('shell','input','text','Custom'); adb('shell','input','keyevent','BACK'); pause();
    text('Save');
    edit('Custom'); text('Add reminder');
    const edited = choices([labels[0]], 'custom-initial');
    expectPublic(publicNode(edited,'text','Reminders for the entire series'), 'Reminder scope notice is missing');
    text(labels[0]); text(labels[1]); text(labels[4]); text('Done'); text('Save');
    for (const title of ['Course','Custom']) {
      edit(title); text('Add reminder'); choices([labels[1],labels[4]], `verified-${title}`);
      text('Done'); text('Cancel');
      const next = view(); if (publicNode(next,'content-desc','Back') && !publicNode(next,'content-desc','New event')) desc('Back',next);
    }
    let cleanup = view();
    if (!publicNode(cleanup,'content-desc','Delete')) { text('Custom',cleanup); cleanup = view(); }
    desc('Delete',cleanup); text('Entire series'); text('Confirm delete');
    const final = view('cleanup');
    expectPublic(!publicNode(final,'text','Course') && !publicNode(final,'text','Custom'), 'Series still visible after cleanup');
    console.log('QA-REMINDERS-001-S02 PASS');
    process.exit(0);
  }
  text(labels[0]); text(labels[2]); choices([labels[0],labels[2]], 'selected');
  text('Done'); text('Save');
  const reopen = () => { text('Dentist'); desc('Edit'); text('Add reminder'); };
  reopen(); choices([labels[0],labels[2]], 'reopened');
  text(labels[0]); text('Done'); text('Save');
  reopen(); choices([labels[2]], 'reopened-after-removal');
  text('Done'); text('Cancel');
  let result = view();
  if (!publicNode(result,'content-desc','Delete')) { text('Dentist',result); result=view(); }
  desc('Delete',result); text('Confirm delete');
  expectPublic(!publicNode(view('cleanup'),'text','Dentist'),'Dentist still visible after cleanup');
  console.log('QA-REMINDERS-001-S01 PASS');
} catch (error) {
  console.error(error);
  // Setup errors deliberately have no scenario verdict until preflight and replay are valid.
  process.exitCode = error instanceof ProductMismatch ? 1 : 4;
}
