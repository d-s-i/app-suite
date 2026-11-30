#!/usr/bin/env node
// S36: spring-gap daily recurrence keeps nominal 02:30 while first Paris start adjusts to 03:30.
import {gui,SetupIncomplete,ProductMismatch,requireSetup,expectPublic,
  allNodes,publicTexts} from './public-gui.mjs';
import {n} from './f02-public-fixtures.mjs';
import {showMonth,navigateMonth,tapMonthDate} from './month-public.mjs';
import {fillText,openEvent,eventBar,visitDay,eventChip,findChip} from './f05-public-fixtures.mjs';
import {changePhoneZone} from './settings-public.mjs';
const id='QA-EVENTS-001-S36',g=gui(id),{adb,capture:shot,click,tap,selectClock,chooseRepeat}=g;
let created=false;
function cleanup(){
  let c=shot('cleanup-current');
  if(n(c,'text','×')){click(c,'text','×');c=shot('cleanup-abandon-editor');}
  if(created){
    let month=showMonth(g,c);month=navigateMonth(g,month,'2027-03','cleanup-March',12);
    const first=eventBar(month,'Course','2027-03-28');
    expectPublic(first,'public first Course March 28 bar for deletion');tap(first);
    let details=shot('cleanup-Course-details');click(details,'content-desc','Delete');
    let prompt=shot('cleanup-delete-scope');
    const entire=allNodes(prompt).find(x=>x.includes('text="Entire series"'));
    expectPublic(entire,'public entire-series scope');tap(entire);
    prompt=shot('cleanup-confirm');
    expectPublic(n(prompt,'text','Confirm delete'),'public series confirmation');
    click(prompt,'text','Confirm delete');c=shot('cleanup-deleted');created=false;
  }
  if(adb(['shell','getprop','persist.sys.timezone']).trim()!=='Europe/Paris')
    c=changePhoneZone(g,'Europe/Paris','restore-Paris');
  let month=showMonth(g,c);month=navigateMonth(g,month,'2027-01','cleanup-origin',12);
  expectPublic(!allNodes(month).some(x=>x.includes('Course')),
    'Month January restored after full series deletion');
  console.log(`${id}: cleanup PASS: Course GUI-deleted and Paris restored`);
}
try{g.preflight({zone:'Europe/Paris'});}catch(e){console.log(`${id}: SETUP_INCOMPLETE ${e.message}`);process.exit(4);}
try{
  let month=shot('initial-Month');requireSetup(n(month,'text','January')&&
    !allNodes(month).some(x=>x.includes('Course')),'empty Month January in Paris');
  month=navigateMonth(g,month,'2027-03','March',12);
  const day=tapMonthDate(g,month,'2027-03-28');
  click(day,'content-desc','New event');let editor=shot('new-Course-editor');
  expectPublic(n(editor,'content-desc','Start date')?.includes('28 March'),
    'spring-gap lower bound March 28');
  editor=selectClock(editor,'Start time','02','30','nominal-start');
  editor=chooseRepeat(editor,'Day',1,'daily-rule');
  expectPublic(n(editor,'content-desc','Start time')?.includes('02:30')&&
    publicTexts(editor).some(x=>/Start adjusted to 03:30 in Europe\/Paris/i.test(x)&&
      /02:30/.test(x)),
    'first resolved start 03:30 visible while requested repeat clock remains 02:30');
  expectPublic(!publicTexts(editor).some(x=>/after count|until date|ending choice/i.test(x)),
    'no new-series ending selector');
  editor=fillText(g,editor,'Add a title','Course','Course-title');
  click(editor,'text','Save');created=true;let current=shot('saved-Paris-first');
  const paris=[['2027-03-28','03:30','04:30'],['2027-03-29','02:30','03:30']];
  for(let i=0;i<paris.length;i++){
    const [iso,start,end]=paris[i];
    const details=openEvent(g,current,iso,'Course',start,`Paris-${i}`);
    expectPublic(n(details,'text',`${start} – ${end}`)&&
      publicTexts(details).some(x=>/every day/i.test(x)),
      `${iso} Paris resolved ${start}–${end}, no drift of daily rule`);
    current=details;
  }
  current=changePhoneZone(g,'Etc/UTC','display-UTC');
  month=showMonth(g,current);month=navigateMonth(g,month,'2027-03','UTC-March',12);
  const starts=['28','29','30','31'];
  for(const d of starts)expectPublic(eventBar(month,'Course',`2027-03-${d}`),
    `UTC Month Course March ${d}, including fourth checkpoint`);
  const observed=new Set(allNodes(month).map(x=>x.match(/content-desc="Course, (2027-03-\d\d) through 2027-03-\d\d"/)?.[1])
    .filter(x=>x&&x>='2027-03-28'&&x<='2027-03-30'));
  expectPublic(JSON.stringify([...observed].sort())===JSON.stringify(starts.slice(0,3).map(x=>`2027-03-${x}`)),
    'exactly three starts March 28–30, no finite third-occurrence stop');
  for(const d of starts){
    const iso=`2027-03-${d}`,start=d==='28'?'01:30':'00:30',end=d==='28'?'02:30':'01:30';
    const details=openEvent(g,month,iso,'Course',start,`UTC-${d}`);
    expectPublic(n(details,'text',`${start} – ${end}`),
      `${iso} UTC ${start}–${end}, sixty elapsed minutes`);
    month=showMonth(g,details);month=navigateMonth(g,month,'2027-03',`return-${d}`,12);
  }
  console.log(`${id}: PASS: Paris gap shifts first start only; UTC March28–31 four distinct daily starts`);
}catch(e){console.log(`${id}: ${e instanceof ProductMismatch?'FAIL':e instanceof SetupIncomplete?'SETUP_INCOMPLETE':'ENVIRONMENT_ERROR'} ${e.message}`);
  process.exitCode=e instanceof ProductMismatch?1:e instanceof SetupIncomplete?4:2;
}finally{try{cleanup();}catch(e){console.log(`${id}: CLEANUP_FAILURE ${e.message}`);process.exitCode=1;}}
