// Public-interface S05 (source stage) and S06–S08 on the approved persistence-public-qa AVD.
import { execFileSync } from 'node:child_process';
import { mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { resolve } from 'node:path';
import { allNodes, publicNode, nodeBounds, pause, expectPublic, requireSetup, SetupIncomplete, ProductMismatch } from '../../../EVENTS-001/qa/scripts/public-gui.mjs';

const serial = process.env.ANDROID_SERIAL;
const id = process.argv[2];
const out = resolve(process.env.QA_EVIDENCE ?? `.ai/tasks/PERSISTENCE-001/qa/evidence/${id}`);
const remote = '/sdcard/persistence-qa-transfer.xml';
const docs = 'com.android.documentsui';
const adb = (args, encoding = 'utf8') => execFileSync('adb', ['-s',serial,...args], {encoding,timeout:20000});
const sh = (...args) => adb(['shell',...args]).trim();
const input = (...args) => sh('input',...args.map(String));
function tree() { sh('uiautomator','dump',remote); return adb(['exec-out','cat',remote]); }
function snap(label) {
  const xml=tree();
  writeFileSync(resolve(out,`${label}.xml`),xml);
  writeFileSync(resolve(out,`${label}.png`),adb(['exec-out','screencap','-p'],null));
  return xml;
}
function coords(node) { const [a,b,c,d]=nodeBounds(node); return [Math.floor((a+c)/2),Math.floor((b+d)/2)]; }
function tap(node) { input('tap',...coords(node)); pause(); }
function click(xml,value,attr='text',pkg) {
  const node=publicNode(xml,attr,value,pkg);
  expectPublic(node,`Missing control: ${value}`); tap(node);
}
function field(hint,value) {
  click(tree(),hint,'content-desc'); input('text',value); input('keyevent','KEYCODE_BACK'); pause();
}
function february() {
  let xml=tree();
  if (!allNodes(xml).some(n=>/content-desc="(?:Monday|Tuesday|Wednesday|Thursday|Friday|Saturday|Sunday), [A-Z][a-z]+ \d+, \d{4}"/.test(n)) && publicNode(xml,'content-desc','Calendar views')) {
    input('keyevent','KEYCODE_BACK'); pause(); xml=tree();
  }
  for(let i=0;i<16&&!publicNode(xml,'text','February 2028');i++) {
    input('swipe',890,1200,230,1200,310); pause(350); xml=tree();
  }
  const cell=publicNode(xml,'content-desc','Tuesday, February 15, 2028');
  requireSetup(cell,'open Month February 2028 before proceeding');
  const [a,b,c]=nodeBounds(cell); input('tap',Math.floor((a+c)/2),b+30); pause();
}
function create(name,description) {
  click(tree(),'New event','content-desc'); field('Add a title',name);
  click(tree(),'All day','content-desc'); field('Description',description); click(tree(),'Save');
  expectPublic(!publicNode(tree(),'text','Save'),'Save left the editor open');
}
function rows(xml,name) { return allNodes(xml).filter(n=>n.includes(`text="All day  ${name}"`)); }
function details(name,description,label) {
  const row=rows(tree(),name);
  expectPublic(row.length===1,`Expected exactly one ${name}, found ${row.length}`);
  tap(row[0]); const xml=snap(label);
  for(const value of [name,description,'Tuesday 15 February 2028','All day']) expectPublic(publicNode(xml,'text',value),`${name}: missing ${value}`);
  return xml;
}
function remove(xml) { click(xml,'Delete','content-desc'); click(tree(),'Confirm delete'); }
function menu(action) { click(tree(),'Calendar views','content-desc'); click(tree(),action); }
const name = kind => `qa-${id}-${kind}.calbackup`;
function saveFile(kind) {
  const xml=snap(`${kind}-create-picker`);
  requireSetup(publicNode(xml,'text','Downloads',docs),'expected local Downloads picker');
  const title=allNodes(xml,docs).find(n=>n.includes('resource-id="android:id/title"') && n.includes('class="android.widget.EditText"'));
  expectPublic(title,'filename control missing'); tap(title);
  input('keyevent','KEYCODE_MOVE_END');
  const count=title.match(/text="([^"]*)"/)?.[1].length ?? 0;
  if(count) input('keyevent',...Array(count).fill('KEYCODE_DEL'));
  input('text',name(kind)); pause();
  const typed=snap(`${kind}-named`);
  expectPublic(publicNode(typed,'text',name(kind),docs),'filename did not stick');
  click(typed,'SAVE','text',docs);
}
function exportFile(kind) {
  menu('Export Calendar data'); saveFile(kind);
  const result=snap(`${kind}-export-result`);
  expectPublic(publicNode(result,'text','Calendar data exported'),'export not reported successful'); click(result,'OK');
}
function openImport(kind) {
  menu('Import Calendar data');
  let xml=snap(`${kind}-import-picker`);
  const filename=kind === 's05-incoming' ? 'qa-s05-source-source.calbackup' : kind==='s13-incoming' ? 'qa-s13-source-reminders.calbackup' : name(kind);
  if (!publicNode(xml,'text',filename,docs) && publicNode(xml,'content-desc','Show roots',docs)) {
    click(xml,'Show roots','content-desc',docs);
    click(tree(),'Downloads','text',docs);
    xml=snap(`${kind}-downloads`);
  }
  requireSetup(publicNode(xml,'text',filename,docs),`fixture not selectable: ${filename}`);
  click(xml,filename,'text',docs);
  const warning=snap(`${kind}-warning`);
  expectPublic(publicNode(warning,'text','Import will replace all existing Calendar data, not merge it. Save a recovery copy before replacing.'),'missing replacement rather than merge warning');
  expectPublic(!publicNode(warning,'text','Replace Calendar data'),'replacement enabled without recovery copy');
  return warning;
}
function invalidImport(kind, filename) {
  menu('Import Calendar data');
  const picker = snap(`${kind}-picker`);
  requireSetup(publicNode(picker,'text',filename,docs),`fixture not selectable: ${filename}`);
  click(picker,filename,'text',docs);
  const rejected = snap(`${kind}-rejected`);
  expectPublic(publicNode(rejected,'text','This file cannot be imported'),'invalid file was not reported');
  for(const action of ['Replace Calendar data','Save recovery copy']) expectPublic(!publicNode(rejected,'text',action),`${action} exposed for invalid file`);
  click(rejected,'OK');
  const day = snap(`${kind}-day`);
  expectPublic(allNodes(day).filter(n=>/text="All day  [^"]+"/.test(n)).length===1 && rows(day,'Existing').length===1,'invalid import changed event list');
  remove(details('Existing','Original details',`${kind}-existing-details`));
  expectPublic(!rows(snap(`${kind}-event-cleanup`),'Existing').length,'synthetic event not removed');
  console.log(`QA-PERSISTENCE-001-S08 ${kind} observations PASS`);
}
function invalidRows() {
  // SDK file transfer only to shared Downloads, never Calendar's private storage.
  const shared = '/sdcard/Download/';
  const plain = 'qa-s08-plain.txt';
  writeFileSync(resolve(out,plain),'This is an ordinary Calendar QA text file.\n');
  adb(['push',resolve(out,plain),shared+plain]);
  create('Existing','Original%sdetails');
  invalidImport('plain-text',plain);
  create('Existing','Original%sdetails');
  exportFile('valid');
  const validPath = resolve(out,name('valid'));
  adb(['pull',shared+name('valid'),validPath]);
  const valid = readFileSync(validPath);
  requireSetup(valid.length>1,'valid export was not transferred');
  const shortened = name('truncated');
  writeFileSync(resolve(out,shortened),valid.subarray(0,valid.length-1));
  console.log(`Truncated shared export: ${valid.length} → ${valid.length-1} bytes`);
  adb(['push',resolve(out,shortened),shared+shortened]);
  invalidImport('truncated',shortened);
}
function prepareS05Source(initial) {
  requireSetup(!allNodes(initial).some(n=>/text="(?:All day|\d\d:\d\d)  [^"]+"/.test(n)), 'source day must start empty');
  click(tree(),'New event','content-desc');
  field('Add a title','Dentist');
  click(tree(),'Start time','content-desc'); click(tree(),'9');
  tap(allNodes(tree()).find(n=>n.includes('text="00"') && !n.includes('class="android.widget.EditText"')));
  click(tree(),'OK'); field('Description','Checkup'); click(tree(),'Save');
  const dentist=allNodes(tree()).filter(n=>n.includes('text="09:00  Dentist"'));
  expectPublic(dentist.length===1,'expected one Dentist at 09:00'); tap(dentist[0]);
  const timed=snap('source-dentist');
  for(const value of ['Dentist','Tuesday 15 February 2028','Checkup']) expectPublic(publicNode(timed,'text',value),`Dentist: missing ${value}`);
  click(timed,'Back','content-desc');
  click(tree(),'New event','content-desc'); field('Add a title','Course');
  click(tree(),'All day','content-desc'); click(tree(),'Does not repeat');
  const editor=snap('source-daily-editor');
  for(const value of ['Every','1','Day']) expectPublic(publicNode(editor,'text',value),`daily rule: missing ${value}`);
  click(editor,'Save');
  const course=rows(tree(),'Course'); expectPublic(course.length===1,'expected one Course on February 15'); tap(course[0]);
  const base=snap('source-course');
  for(const value of ['Course','Tuesday 15 February 2028','All day','Every day']) expectPublic(publicNode(base,'text',value),`Course: missing ${value}`);
  click(base,'Back','content-desc');
  input('swipe',890,1200,230,1200,310); pause();
  const next=rows(tree(),'Course'); expectPublic(next.length===1,'expected one Course to edit'); tap(next[0]);
  const nextDetails=snap('source-before-edit');
  expectPublic(publicNode(nextDetails,'text','Wednesday 16 February 2028'),'edit must target February 16');
  click(nextDetails,'Edit','content-desc'); click(tree(),'This occurrence');
  const title=allNodes(tree()).find(n=>n.includes('class="android.widget.EditText"') && n.includes('text="Course"'));
  tap(title); input('keyevent','KEYCODE_MOVE_END'); input('keyevent',...Array(6).fill('KEYCODE_DEL'));
  input('text','Custom'); input('keyevent','KEYCODE_BACK'); pause(); click(tree(),'Save');
  const edited=tree(), custom=rows(edited,'Custom');
  expectPublic(custom.length===1 && !rows(edited,'Course').length,'expected Custom instead of Course on February 16'); tap(custom[0]);
  const exception=snap('source-custom');
  for(const value of ['Custom','Wednesday 16 February 2028','All day','Every day']) expectPublic(publicNode(exception,'text',value),`Custom: missing ${value}`);
  click(exception,'Back','content-desc');
  exportFile('source');
  menu('Import Calendar data');
  requireSetup(publicNode(snap('source-file-selectable'),'text',name('source'),docs),'source export is not selectable');
  input('keyevent','KEYCODE_BACK'); pause();
  sh('rm',remote);
  console.log('S05 SOURCE READY — export is selectable; destination is not tested');
}
function verifyS05(label) {
  const day = snap(`${label}-day`);
  const dentist = allNodes(day).filter(n=>n.includes('text="09:00  Dentist"'));
  expectPublic(dentist.length===1 && rows(day,'Course').length===1 && !rows(day,'Custom').length, 'February 15 must have one Dentist and one Course');
  tap(dentist[0]);
  const timed = snap(`${label}-dentist`);
  for(const value of ['Dentist','Tuesday 15 February 2028','Checkup']) expectPublic(publicNode(timed,'text',value),`Dentist: missing ${value}`);
  expectPublic(allNodes(timed).some(n=>/text="(?:09:00\s+[–-]\s+10:00|9:00 AM\s+[–-]\s+10:00 AM)"/.test(n)), 'Dentist range changed');
  click(timed,'Back','content-desc');
  tap(rows(tree(),'Course')[0]);
  const series = snap(`${label}-course`);
  for(const value of ['Course','Tuesday 15 February 2028','All day','Every day']) expectPublic(publicNode(series,'text',value),`Course: missing ${value}`);
  click(series,'Back','content-desc');
  input('swipe',890,1200,230,1200,310); pause();
  const next = snap(`${label}-exception-day`);
  expectPublic(rows(next,'Custom').length===1 && !rows(next,'Course').length, 'February 16 must have only the renamed occurrence');
  tap(rows(next,'Custom')[0]);
  const custom = snap(`${label}-custom`);
  for(const value of ['Custom','Wednesday 16 February 2028','All day','Every day']) expectPublic(publicNode(custom,'text',value),`Custom: missing ${value}`);
  click(custom,'Delete','content-desc'); click(tree(),'Entire series'); click(tree(),'Confirm delete');
  expectPublic(!rows(tree(),'Custom').length,'synthetic series was not deleted');
  input('swipe',230,1200,890,1200,310); pause();
  const originalDay = tree();
  expectPublic(!rows(originalDay,'Course').length,'synthetic series root remains');
  tap(allNodes(originalDay).find(n=>n.includes('text="09:00  Dentist"')));
  remove(tree());
  expectPublic(!allNodes(snap(`${label}-event-cleanup`)).some(n=>n.includes('text="09:00  Dentist"')), 'synthetic Dentist remains');
}
function confirm(warning,kind) {
  click(warning,'Save recovery copy'); saveFile(kind);
  const ready=snap(`${kind}-ready`); click(ready,'Replace Calendar data');
  const result=snap(`${kind}-result`);
  expectPublic(publicNode(result,'text','Calendar data imported'),'import not reported successful'); click(result,'OK');
}
function reminderChoices(label, selected) {
  const xml=snap(label);
  const choices=allNodes(xml,'app.local.calendar').filter(n=>n.includes('checkable="true"'));
  expectPublic(choices.length===7 && choices.filter(n=>n.includes('checked="true"')).length===selected.length,'incorrect number of reminder selections');
  for(const name of selected){
    const [l,t,r,b]=nodeBounds(publicNode(xml,'text',name));
    expectPublic(choices.some(n=>{const [a,c,d,e]=nodeBounds(n);return a<=l&&c<=t&&d>=r&&e>=b&&n.includes('checked="true"');}),`not selected: ${name}`);
  }
}
function inspectReminders(label){
  click(tree(),'Dentist'); click(tree(),'Edit','content-desc'); click(tree(),'Add reminder');
  reminderChoices(label,['1 hour before','1 day before']);
  click(tree(),'Done'); click(tree(),'Cancel');
}
function s13(){
  const initial=snap('initial-month');
  requireSetup(publicNode(initial,'content-desc','New event')&&!publicNode(initial,'text','Dentist'),'fresh Month required');
  if(id==='s13-source'){
    click(initial,'New event','content-desc'); field('Add a title','Dentist'); click(tree(),'All day','content-desc');
    click(tree(),'Add reminder'); reminderChoices('before-selection',[]);
    click(tree(),'1 hour before'); click(tree(),'1 day before'); reminderChoices('selected',['1 hour before','1 day before']);
    click(tree(),'Done'); click(tree(),'Save');
    input('keyevent','KEYCODE_APP_SWITCH'); pause();
    const card=publicNode(snap('recents'),'content-desc','Calendar','com.android.launcher3');
    requireSetup(card?.includes('id/task'),'Calendar task missing');
    const [l,t,r,b]=nodeBounds(card), x=(l+r)>>1;
    input('swipe',x,Math.round(t+(b-t)*.56),x,10,250); pause(900);
    requireSetup(!publicNode(snap('recents-dismissed'),'content-desc','Calendar','com.android.launcher3')?.includes('id/task'),'Calendar task not dismissed');
    sh('am','start','-a','android.intent.action.MAIN','-c','android.intent.category.LAUNCHER','-n','app.local.calendar/.MainActivity'); pause();
    inspectReminders('after-relaunch'); exportFile('reminders');
  }else{
    confirm(openImport('s13-incoming'),'empty-recovery');
    inspectReminders('after-import');
  }
  click(tree(),'Dentist'); remove(tree());
  expectPublic(!publicNode(snap('event-cleanup'),'text','Dentist'),'test event not removed');
  console.log(`${id}: public observations passed`);
}
try {
  requireSetup(['s13-source','s13-destination','s05-source','s05-destination','s05-source-cleanup','s06','s07','s08'].includes(id) && serial,'select an S05 stage, s06, s07 or s08 and set ANDROID_SERIAL');
  const avd = id.startsWith('s13-') ? `persistence-${id}-qa` : id==='s05-destination' ? 'persistence-destination-qa' : 'persistence-public-qa';
  requireSetup(adb(['emu','avd','name']).split(/\r?\n/)[0]===avd,'wrong AVD');
  requireSetup(sh('getprop','sys.boot_completed')==='1' && sh('settings','get','global','airplane_mode_on')==='1' && /^Wi-Fi is disabled/m.test(sh('dumpsys','wifi')),'expected booted offline AVD');
  requireSetup(!sh('pm','list','packages','com.google.android.gms'),'Play services must be absent');
  mkdirSync(out,{recursive:true});
  if(id.startsWith('s13-')) { s13(); process.exit(0); }
  february(); const initial=snap('initial-day');
  if (id==='s05-source') {
    prepareS05Source(initial);
  } else if (id==='s05-destination') {
    requireSetup(!allNodes(initial).some(n=>/text="(?:All day|\d\d:\d\d)  [^"]+"/.test(n)), 'destination day must start empty');
    confirm(openImport('s05-incoming'),'empty-recovery');
    verifyS05('destination'); sh('rm',remote);
    console.log('S05 destination observations PASS');
  } else if (id==='s05-source-cleanup') {
    verifyS05('source'); sh('rm',remote);
    console.log('S05 source event cleanup verified');
  } else {
  if (id==='s08') {
    requireSetup(!rows(initial,'Existing').length && !rows(initial,'Imported').length,'fixture contains old transfer events');
    invalidRows();
  } else {
  if (process.env.QA_TRANSFER_PREPARED === '1') {
    requireSetup(rows(initial,'Existing').length === 1 && !rows(initial,'Imported').length,'resume with only Existing and the previously exported Imported file');
  } else {
    requireSetup(!rows(initial,'Existing').length && !rows(initial,'Imported').length,'fixture contains old transfer events');
    create('Imported','Imported%sdetails'); exportFile('imported'); remove(details('Imported','Imported details','imported-baseline'));
    create('Existing','Original%sdetails');
  }
  exportFile('existing');
  const warning=openImport('imported');
  if(id==='s07') click(warning,'Cancel');
  else {
    confirm(warning,'recovery');
    const replaced=snap('replaced-day');
    expectPublic(rows(replaced,'Imported').length===1 && !rows(replaced,'Existing').length,'replacement merged or lost records');
    click(details('Imported','Imported details','replaced-details'),'Back','content-desc');
    confirm(openImport('recovery'),'restore-copy');
  }
  const restored=snap('final-day');
  expectPublic(!rows(restored,'Imported').length,'Imported appears despite cancel or restoration');
  remove(details('Existing','Original details','final-existing-details'));
  expectPublic(!rows(snap('event-cleanup'),'Existing').length,'synthetic event not removed');
  }
  sh('rm',remote);
  console.log(`QA-PERSISTENCE-001-${id.toUpperCase()} observations PASS; delete the synthetic qa-${id}-*.calbackup files through Downloads`);
  }
} catch(error) {
  console.error(error);
  process.exitCode = error instanceof ProductMismatch ? 1 : error instanceof SetupIncomplete ? 4 : 2;
}
