#!/usr/bin/env node
// S06, one Examples row per run: tap an empty 09:30 slot in public Day/Week UI.
// Only Settings read-only preflight; never change calendar data via private APIs.
import { execFileSync } from 'node:child_process';
import { mkdirSync, writeFileSync } from 'node:fs';
import { resolve } from 'node:path';
const id='QA-EVENTS-001-S06', view=process.argv[2], serial=process.env.ANDROID_SERIAL;
const evidence=resolve('.ai/tasks/EVENTS-001/qa/evidence'), remote='/sdcard/events-qa-s06.xml';
const out=m=>console.log(`${id} [${view}]: ${m}`);
const adb=(args,o={})=>execFileSync('adb',['-s',serial,...args],{encoding:'utf8',timeout:20000,...o});
const setup=(yes,m)=>{if(!yes){out(`SETUP_INCOMPLETE ${m}`);process.exit(4);}};
const expect=(yes,m)=>{if(!yes)throw new Error(`PRODUCT_MISMATCH ${m}`);};
function find(xml,attr,value){return [...xml.matchAll(/<node\b[^>]*>/g)].map(m=>m[0])
  .find(n=>n.includes('package="app.local.calendar"')&&n.includes(`${attr}="${value}"`));}
function bounds(n){const m=n?.match(/bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"/);
  expect(m,`visible public node absent: ${n?.slice(0,100)}`);return m.slice(1).map(Number);}
function tap(n){const [a,b,c,d]=bounds(n);adb(['shell','input','tap',String(Math.floor((a+c)/2)),String(Math.floor((b+d)/2))]);}
function snap(label){adb(['shell','uiautomator','dump',remote]);const xml=adb(['exec-out','cat',remote]);
  writeFileSync(resolve(evidence,`${id}-${view}-${label}.xml`),xml);
  writeFileSync(resolve(evidence,`${id}-${view}-${label}.png`),adb(['exec-out','screencap','-p'],{encoding:null}));
  out(`evidence ${id}-${view}-${label}.xml/.png`);return xml;}
function choose(xml,name){tap(find(xml,'content-desc','Calendar views'));
  const d=snap(`drawer-${name}`);tap(find(d,'text',name));return snap(`selected-${name}`);}
function weekHeader(xml){const text=[...xml.matchAll(/<node\b[^>]*>/g)].map(m=>m[0])
  .filter(n=>n.includes('package="app.local.calendar"'))
  .map(n=>n.match(/text="([^"]+)"/)?.[1]).filter(Boolean).join('|');
  expect(text.includes('Mon|1|Tue|2|Wed|3|Thu|4|Fri|5|Sat|6|Sun|7'),
    'Week must show Feb 1–7 with Feb 6 in the Saturday column');}
try {
  setup(view==='Day'||view==='Week','select approved Day or Week row');
  setup(Boolean(serial),'ANDROID_SERIAL required');
  setup(adb(['emu','avd','name']).split(/\r?\n/)[0]==='events-001-f07-test','wrong AVD');
  setup((execFileSync('adb',['devices'],{encoding:'utf8'}).match(/^emulator-\d+\s+device/gm)??[]).length===1,'single fixture AVD only');
  setup(adb(['shell','getprop','persist.sys.timezone']).trim()==='Etc/UTC','UTC via Settings');
  setup(adb(['shell','date','+%Y-%m-%d']).trim()==='2027-01-20','date via Settings');
  setup(adb(['shell','settings','get','system','time_12_24']).trim()==='24','24h via Settings');
  setup(adb(['shell','am','get-config']).includes('en-rUS'),'English United States');
  setup(adb(['shell','settings','get','global','airplane_mode_on']).trim()==='1'&&
    adb(['shell','settings','get','global','wifi_on']).trim()==='0','offline');
  setup(!adb(['shell','pm','list','packages','com.google.android.gms']).includes('com.google.android.gms'),'no Play services');
  setup(adb(['shell','pm','path','app.local.calendar']).includes('package:'),'candidate APK installed');
} catch(e){out(`SETUP_INCOMPLETE ${e.message}`);process.exit(4);}
mkdirSync(evidence,{recursive:true});
out('preflight PASS: isolated AOSP, Jan 20 UTC, en-US/24h offline without Play services');
try {
  let xml=snap('before');
  setup(find(xml,'text','January')&&find(xml,'content-desc','Wednesday, January 20, 2027'),
    'empty Month January initial state required');
  adb(['shell','input','swipe','920','930','210','930','430']);
  xml=snap('month-February');
  expect(find(xml,'text','February')&&find(xml,'content-desc','Saturday, February 6, 2027'),
    'public Month navigation to February 6');
  tap(find(xml,'content-desc','Saturday, February 6, 2027'));
  xml=snap('day-February-6');
  expect(find(xml,'text','Sat')&&find(xml,'text','6'),'selected Day February 6');
  if(view==='Week'){xml=choose(xml,'Week');weekHeader(xml);}
  let time9=find(xml,'text','09:00'),time10=find(xml,'text','10:00');
  for(let attempts=0;(!time9||!time10)&&attempts<6;attempts++){
    // Scroll the visible hour grid towards earlier or later hours, never tap a private date jump.
    const hour=find(xml,'text','08:00')||find(xml,'text','16:00');
    const earlier=hour&&Number(hour.match(/text="(\d\d):00"/)?.[1])>10;
    const [a,b,c,d]=earlier?[540,650,540,1560]:[540,1540,540,650];
    adb(['shell','input','swipe',...([a,b,c,d,420].map(String))]);
    xml=snap(`scrolled-${attempts}`);time9=find(xml,'text','09:00');time10=find(xml,'text','10:00');
  }
  expect(time9&&time10,'public 09:00 and 10:00 axis labels visible');
  const y9=bounds(time9)[1],y10=bounds(time10)[1];
  expect(y10>y9+40&&y10<1780,'09:30 lies in visible timed grid');
  const x=view==='Week'?865:470,y=Math.floor((y9+y10)/2);
  adb(['shell','input','tap',String(x),String(y)]);
  const after=snap('after-empty-slot-tap');
  expect(find(after,'text','February')&&find(after,'content-desc','New event')&&
    !find(after,'text','New event')&&!find(after,'text','Add a title'),
    'empty timed slot must not open event creation');
  if(view==='Day')expect(find(after,'text','Sat')&&find(after,'text','6'),'Day remains active');
  else weekHeader(after);
  expect(!after.includes('Dentist')&&!after.includes('Course'), 'no synthetic event created');
  out(`PASS: tapped empty ${view} grid at 09:30 (${x},${y}); same period, no editor/event`);
} catch(e){out(e.message?.startsWith('PRODUCT_MISMATCH')?`FAIL ${e.message}`:`ENVIRONMENT_ERROR ${e.message}`);
  process.exitCode=e.message?.startsWith('PRODUCT_MISMATCH')?1:2;
} finally {
  try {
    let xml=snap('cleanup-view');
    if(find(xml,'text','New event')&&find(xml,'text','×')){tap(find(xml,'text','×'));xml=snap('cleanup-abandoned-editor');}
    if(!find(xml,'content-desc','Wednesday, January 20, 2027'))xml=choose(xml,'Month');
    if(!find(xml,'text','January')){
      adb(['shell','input','swipe','210','930','920','930','430']);xml=snap('cleanup-month-January');
    }
    expect(find(xml,'content-desc','Wednesday, January 20, 2027')&&
      !find(xml,'text','New event'),'cleanup must return Month January without a draft');
    out('cleanup PASS: Month January, no saved event');
  } catch(e){out(`CLEANUP_FAILURE ${e.message}`);process.exitCode=1;}
}
