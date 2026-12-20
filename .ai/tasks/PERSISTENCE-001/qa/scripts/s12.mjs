// Public Calendar observations before and after the approved S12 fixture damage.
import { execFileSync } from 'node:child_process';
import { mkdirSync, writeFileSync } from 'node:fs';
import { allNodes, publicNode, nodeBounds, pause, expectPublic, requireSetup, ProductMismatch } from '../../../EVENTS-001/qa/scripts/public-gui.mjs';

const serial=process.env.ANDROID_SERIAL;
const phase=process.argv[2];
const out='.ai/tasks/PERSISTENCE-001/qa/evidence/s12';
const app='app.local.calendar';
const adb=(...args)=>execFileSync('adb',['-s',serial,...args],{encoding:'utf8',timeout:15000}).trim();
const sh=(...args)=>adb('shell',...args);
const view=()=>{const xml=adb('exec-out','uiautomator','dump','/dev/tty'); requireSetup(xml.includes('<hierarchy'),'public UI unavailable'); return xml;};
const node=(xml,label,attr='text')=>publicNode(xml,attr,label,app);
function capture(name,xml=view()){ writeFileSync(`${out}/${name}.xml`,xml); return xml; }
function click(label,attr='text',xml=view()){
  const n=node(xml,label,attr); requireSetup(n,`missing ${label}`);
  const [l,t,r,b]=nodeBounds(n); sh('input','tap',String((l+r)>>1),String((t+b)>>1)); pause(650);
}
try {
  requireSetup(['seed','observe'].includes(phase)&&/^emulator-\d+$/.test(serial??''),'expected seed or observe on an emulator');
  requireSetup(adb('emu','avd','name').split(/\r?\n/)[0]==='persistence-s12-qa','wrong AVD');
  requireSetup(sh('getprop','sys.boot_completed')==='1'&&sh('getprop','ro.build.version.sdk')==='35'&&sh('settings','get','global','airplane_mode_on')==='1'&&sh('cmd','wifi','status').startsWith('Wifi is disabled')&&!sh('pm','list','packages','com.google.android.gms'),'offline AOSP API 35 required');
  mkdirSync(out,{recursive:true});
  if(phase==='seed'){
    const initial=capture('initial'); requireSetup(!node(initial,'Existing'),'fixture already contains Existing');
    click('New event','content-desc',initial); click('Add a title','content-desc');
    sh('input','text','Existing'); sh('input','keyevent','BACK'); pause(650);
    click('All day','content-desc'); click('Save');
    requireSetup(node(capture('saved-before-fault'),'Existing'),'synthetic event was not saved');
  }else{
    const xml=capture('launch-with-unreadable-data');
    requireSetup(allNodes(xml,app).length,'Calendar surface not visible');
    expectPublic(node(xml,'Calendar data could not be read. Existing data was not changed.'),'unreadable data error missing');
    expectPublic(!node(xml,'New event','content-desc'),'unreadable data still allows creating events');
    expectPublic(!allNodes(xml,app).some(n=>/content-desc="(?:Monday|Tuesday|Wednesday|Thursday|Friday|Saturday|Sunday), [A-Z][a-z]+ \d+, \d{4}"/.test(n)),'calendar grid shown as authoritative');
    console.log('S12 public observations passed: read error; no calendar grid or create action');
  }
}catch(e){console.error(e);process.exitCode=e instanceof ProductMismatch?1:4;}
