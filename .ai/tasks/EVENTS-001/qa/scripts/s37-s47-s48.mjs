#!/usr/bin/env node
// S37/S47/S48: public spring-gap/autumn-fold end choices and invalid reversed end.
import {gui,SetupIncomplete,ProductMismatch,requireSetup,expectPublic,
  allNodes,publicTexts} from './public-gui.mjs';
import {n} from './f02-public-fixtures.mjs';
import {showMonth,navigateMonth,tapMonthDate} from './month-public.mjs';
import {fillText,eventChip,visitDay} from './f05-public-fixtures.mjs';
import {changePhoneZone} from './settings-public.mjs';
const rows={
  'S37':{date:'2026-10-25',start:'02:30',end:null},
  'S47-spring':{date:'2027-03-28',start:'01:30',end:'02:30',hint:/End adjusted to 03:30 after the spring gap in Europe\/Paris/},
  'S47-autumn':{date:'2026-10-25',start:'02:30',end:'02:30',hint:/End uses the second 02:30 after the first 02:30 start in Europe\/Paris/},
  'S48':{date:'2026-10-25',start:'03:00',end:'02:30',reject:true},
};
const key=process.argv[2],row=rows[key],id=`QA-EVENTS-001-${key}`;
const g=gui(id),{adb,capture:shot,click,tap,selectClock}=g;let saved=false;
function cleanup(){
  let c=shot('cleanup-current');
  if(n(c,'text','Cancel')&&n(c,'text','OK')){click(c,'text','Cancel');c=shot('cleanup-cancel-dial');}
  if(n(c,'text','×')){click(c,'text','×');c=shot('cleanup-abandon-editor');}
  if(saved){
    if(!n(c,'content-desc','Delete')){
      let m=showMonth(g,c);m=navigateMonth(g,m,row.date.slice(0,7),'cleanup-Night',12);
      const bar=allNodes(m).find(x=>x.includes(`content-desc="Night, ${row.date} through ${row.date}"`));
      expectPublic(bar,'single public Night Month bar for deletion');tap(bar);
      c=shot('cleanup-Night-details');
    }
    click(c,'content-desc','Delete');let prompt=shot('cleanup-confirm');
    expectPublic(n(prompt,'text','Confirm delete'),'public one-time Night confirmation');
    click(prompt,'text','Confirm delete');c=shot('cleanup-after-delete');saved=false;
  }
  if(adb(['shell','getprop','persist.sys.timezone']).trim()!=='Europe/Paris')
    c=changePhoneZone(g,'Europe/Paris','restore-Paris');
  let month=showMonth(g,c);month=navigateMonth(g,month,'2027-01','cleanup-origin',12);
  expectPublic(!allNodes(month).some(x=>x.includes('Night')),
    'Month January restored and no Night fixture remains');
  console.log(`${id}: cleanup PASS: Night ${row.reject?'never saved':'GUI-deleted'}, Paris restored`);
}
try{requireSetup(Boolean(row),'choose S37/S47 spring/autumn or S48');g.preflight({zone:'Europe/Paris'});}
catch(e){console.log(`${id}: SETUP_INCOMPLETE ${e.message}`);process.exit(4);}
try{
  let month=shot('initial-Month');requireSetup(n(month,'text','January')&&
    !allNodes(month).some(x=>x.includes('Night')),'empty Month January in Paris');
  month=navigateMonth(g,month,row.date.slice(0,7),'origin-month',12);
  const day=tapMonthDate(g,month,row.date);
  click(day,'content-desc','New event');let editor=shot('new-Night-editor');
  expectPublic(n(editor,'content-desc','Start date')?.includes(`${Number(row.date.slice(-2))} `),
    `${row.date} contextual start`);
  const [hour,minute]=row.start.split(':');
  editor=selectClock(editor,'Start time',hour,minute,'Night-start');
  if(row.end){
    const [eh,em]=row.end.split(':');
    editor=selectClock(editor,'End time',eh,em,'Night-end');
    expectPublic(n(editor,'content-desc','End time')?.includes(row.end),
      `end ${row.end} explicitly selected in platform-visible dial`);
  }
  if(row.hint)expectPublic(publicTexts(editor).some(x=>row.hint.test(x)),
    `visible ${key} end resolution hint before Save`);
  editor=fillText(g,editor,'Add a title','Night','Night-title');
  if(row.reject){
    click(editor,'text','Save');editor=shot('invalid-end-rejected');
    expectPublic(publicTexts(editor).some(x=>/End must follow start/i.test(x))&&
      n(editor,'text','Night'),'nonpositive autumn repeated end rejected with draft retained');
    click(editor,'text','×');const after=shot('abandoned-invalid-draft');
    month=showMonth(g,after);month=navigateMonth(g,month,row.date.slice(0,7),'inspect-absent',12);
    expectPublic(!allNodes(month).some(x=>x.includes('Night')),
      'no Night saved on October 25 after invalid end');
    console.log(`${id}: PASS: 03:00 start rejects either earlier 02:30 autumn fold end`);
  }else{
    click(editor,'text','Save');saved=true;let current=shot('Night-saved-Paris');
    month=showMonth(g,current);month=navigateMonth(g,month,row.date.slice(0,7),'inspect-Paris',12);
    expectPublic(allNodes(month).filter(x=>x.includes(`content-desc="Night, ${row.date} through ${row.date}"`)).length===1,
      'one Night on origin date, no duplicate at repeated local hour');
    current=changePhoneZone(g,'Etc/UTC','display-UTC');
    let utcDay=visitDay(g,current,row.date,'UTC-Day');
    const first=eventChip(utcDay,'Night',row.date,'00:30');
    expectPublic(first&&allNodes(utcDay).filter(x=>x.includes('content-desc="Night at ')).length===1&&
      !eventChip(utcDay,'Night',row.date,'01:30'),
      'one UTC Night at 00:30 and no duplicate 01:30 start');
    tap(first);const details=shot('Night-UTC-details');
    expectPublic(n(details,'text','Night')&&n(details,'text','00:30 – 01:30')&&
      publicTexts(details).some(x=>x.includes(`${Number(row.date.slice(-2))} `)),
      'saved interval 00:30–01:30 UTC, 60 elapsed minutes, one identity');
    console.log(`${id}: PASS: ${row.date} fold/gap resolves exactly once to UTC 00:30–01:30`);
  }
}catch(e){console.log(`${id}: ${e instanceof ProductMismatch?'FAIL':e instanceof SetupIncomplete?'SETUP_INCOMPLETE':'ENVIRONMENT_ERROR'} ${e.message}`);
  process.exitCode=e instanceof ProductMismatch?1:e instanceof SetupIncomplete?4:2;
}finally{try{cleanup();}catch(e){console.log(`${id}: CLEANUP_FAILURE ${e.message}`);process.exitCode=1;}}
