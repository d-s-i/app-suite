// Public Android UI on the approved dedicated AVD. Run from repository root.
import { execFileSync } from 'node:child_process';
import { mkdirSync, writeFileSync } from 'node:fs';
import { resolve } from 'node:path';
import { allNodes, publicNode, nodeBounds, pause, expectPublic, requireSetup, SetupIncomplete, ProductMismatch } from '../../../EVENTS-001/qa/scripts/public-gui.mjs';

const scenario = process.argv[2];
const serial = process.env.ANDROID_SERIAL;
const dir = resolve(process.env.QA_EVIDENCE ?? `.ai/tasks/PERSISTENCE-001/qa/evidence/${scenario}`);
const remote = '/sdcard/persistence-qa-relaunch.xml';
const adb = (args, encoding = 'utf8') => execFileSync('adb', ['-s',serial,...args], {encoding, timeout:20000});
const shell = (...args) => adb(['shell',...args]).trim();
const input = (...args) => shell('input',...args.map(String));
const xml = () => { shell('uiautomator','dump',remote); return adb(['exec-out','cat',remote]); };
function snap(label) {
  const tree = xml();
  writeFileSync(resolve(dir,`${label}.xml`),tree);
  writeFileSync(resolve(dir,`${label}.png`),adb(['exec-out','screencap','-p'],null));
  return tree;
}
function tap(node) {
  const [a,b,c,d] = nodeBounds(node);
  input('tap',Math.floor((a+c)/2),Math.floor((b+d)/2)); pause();
}
function click(tree, text, attr='text', pkg) {
  const node = publicNode(tree,attr,text,pkg);
  expectPublic(node,`Missing control: ${text}`); tap(node);
}
function field(tree, hint, value) {
  click(tree,hint,'content-desc');
  input('text',value); input('keyevent','KEYCODE_BACK'); pause();
}
function february(label) {
  let tree = xml();
  for(let i=0; i<16 && !publicNode(tree,'text','February 2028'); i++) {
    input('swipe',890,1200,230,1200,310); pause(350); tree=xml();
  }
  requireSetup(publicNode(tree,'text','February 2028'), 'February 2028 Month not reached');
  const [left,top,right] = nodeBounds(publicNode(tree,'content-desc','Tuesday, February 15, 2028'));
  input('tap',Math.floor((left+right)/2),top+30); pause();
  return snap(label);
}
function create(name, allDay) {
  click(xml(),'New event','content-desc');
  field(xml(),'Add a title',name);
  if (allDay) click(xml(),'All day','content-desc');
  else {
    click(xml(),'Start time','content-desc');
    const hours=snap('dentist-hour-dial');
    click(hours,'9');
    const minutes=snap('dentist-minute-dial');
    const zero=allNodes(minutes).find(n=>n.includes('text="00"') && !n.includes('class="android.widget.EditText"'));
    tap(zero); click(xml(),'OK');
    field(xml(),'Description','Checkup');
    const before=snap('dentist-editor');
    for (const [label,time] of [['Start time','09:00'],['End time','10:00']]) {
      expectPublic(publicNode(before,'content-desc',label)?.includes(`text="${time}"`),`${label}: expected ${time}`);
    }
  }
  click(xml(),'Save');
  expectPublic(!publicNode(xml(),'text','Save'),'Save left the editor open');
}
function details(name,label) {
  const row=allNodes(xml()).filter(n=> n.includes(`text="All day  ${name}"`) || n.includes(`text="09:00  ${name}"`));
  expectPublic(row.length===1,`Expected exactly one visible event: ${name}, found ${row.length}`);
  tap(row[0]);
  const tree=snap(label);
  expectPublic(publicNode(tree,'text',name) && publicNode(tree,'text','Tuesday 15 February 2028'),`Missing title or date: ${name}`);
  return tree;
}
function dentist(label) { verifyDentist(details('Dentist',label)); }
function verifyDentist(tree) {
  expectPublic(publicNode(tree,'text','Tuesday 15 February 2028') && publicNode(tree,'text','Checkup'),'Date or description Checkup missing');
  expectPublic(allNodes(tree).some(n=>/text="(?:09:00\s+[–-]\s+10:00|9:00 AM\s+[–-]\s+10:00 AM)"/.test(n)), 'Expected automatic 09:00–10:00 interval');
}
function remove(tree) {
  click(tree,'Delete','content-desc'); click(xml(),'Confirm delete');
  expectPublic(!publicNode(xml(),'content-desc','Delete'),'Delete left the details open');
}
function absent(tree,name) {
  expectPublic(!allNodes(tree).some(n => n.includes(`text="All day  ${name}"`) || n.includes(`text="09:00  ${name}"`)),`${name} is still present`);
}
function relaunch() {
  input('keyevent','KEYCODE_APP_SWITCH'); pause();
  const recent=snap('system-recents');
  const card = publicNode(recent,'content-desc','Calendar','com.android.launcher3');
  requireSetup(card?.includes('resource-id="com.android.launcher3:id/task"'), 'Calendar task card missing in Recents');
  const [left,top,right,bottom] = nodeBounds(card);
  const x = Math.floor((left+right)/2);
  input('swipe',x,Math.floor(top+(bottom-top)*0.28),x,Math.max(0,top-14),170); pause();
  const dismissed = snap('system-recents-after-dismiss');
  requireSetup(!allNodes(dismissed,'com.android.launcher3').some(n=>n.includes('resource-id="com.android.launcher3:id/task"') && n.includes('content-desc="Calendar"')), 'Calendar task card was not dismissed');
  input('keyevent','KEYCODE_HOME'); pause();
  input('swipe',530,2220,530,650,350); pause();
  const launcher=snap('launcher');
  requireSetup(publicNode(launcher,'text','Calendar','com.android.launcher3'), 'Calendar missing from launcher');
  click(launcher,'Calendar','text','com.android.launcher3');
  const tree=snap('relaunched');
  expectPublic(publicNode(tree,'content-desc','Calendar views'),'Calendar not visible after launch');
  offline();
}
function offline() {
  requireSetup(shell('settings','get','global','airplane_mode_on')==='1' && /^Wi-Fi is disabled/m.test(shell('dumpsys','wifi')), 'expected offline AOSP');
  requireSetup(!shell('pm','list','packages','com.google.android.gms'),'Play services must be absent');
}
try {
  requireSetup(['s01','s04','s03-before','s03-after'].includes(scenario) && serial,'select s01, s04, s03-before or s03-after and set ANDROID_SERIAL');
  const upgrade = scenario.startsWith('s03-');
  requireSetup(adb(['emu','avd','name']).split(/\r?\n/)[0] === (upgrade ? 'persistence-upgrade-qa' : 'persistence-public-qa'),'wrong AVD');
  requireSetup(shell('getprop','sys.boot_completed')==='1','fixture not booted');
  offline(); mkdirSync(dir,{recursive:true});
  if (upgrade) {
    const code = scenario === 's03-before' ? 2 : 3;
    const metadata = shell('dumpsys','package','app.local.calendar');
    requireSetup(new RegExp(`versionCode=${code}\\b`).test(metadata), `expected installed versionCode ${code}`);
    console.log(metadata.split('\n').filter(line => /versionCode=|firstInstallTime=|lastUpdateTime=/.test(line)).join('\n'));
    const initial = february('upgrade-day');
    if (code === 2) { absent(initial,'Picnic'); create('Picnic',true); }
    const picnic = details('Picnic','picnic-details');
    expectPublic(publicNode(picnic,'text','All day'),'Picnic must remain all-day');
    if (code === 3) { remove(picnic); absent(snap('upgrade-cleanup'),'Picnic'); }
  } else {
  if (scenario==='s01' && process.env.QA_S01_SAVED === '1') {
    const tree = xml();
    requireSetup(publicNode(tree,'text','Dentist') && publicNode(tree,'text','Checkup'), 'resume from the saved Dentist details');
    verifyDentist(snap('before-details'));
  } else {
    const initial=february('initial-day');
    for (const name of ['Dentist','Keep','Remove','Course','Custom']) requireSetup(!allNodes(initial).some(n=>n.includes(`  ${name}"`)),`existing test event: ${name}`);
    if(scenario==='s01') { create('Dentist',false); dentist('before-details'); }
  }
  if(scenario==='s01') {
    relaunch(); february('after-day'); dentist('after-details');
    remove(xml()); absent(snap('cleanup'),'Dentist');
  } else {
    create('Keep',true); create('Remove',true);
    click(details('Keep','keep-original'),'Edit','content-desc');
    field(xml(),'Description','Updated'); click(xml(),'Save');
    const updated=details('Keep','keep-updated');
    expectPublic(publicNode(updated,'text','Updated'),'Updated description not visible');
    click(updated,'Back','content-desc');
    remove(details('Remove','remove-before-delete')); absent(snap('after-delete'),'Remove');
    relaunch(); absent(february('after-day'),'Remove');
    const after=details('Keep','keep-after-relaunch');
    expectPublic(publicNode(after,'text','Updated'),'Updated description did not survive');
    remove(after); absent(snap('cleanup'),'Keep');
  }
  }
  shell('rm',remote); console.log(`QA-PERSISTENCE-001-${scenario.toUpperCase()} observations PASS`);
} catch(error) {
  console.error(error);
  process.exitCode = error instanceof ProductMismatch ? 1 : error instanceof SetupIncomplete ? 4 : 2;
}
