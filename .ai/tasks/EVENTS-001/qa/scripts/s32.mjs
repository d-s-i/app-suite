#!/usr/bin/env node
// S32 Examples: displayed phone zone changes, timed origin editing remains Europe/Paris.
import {gui,SetupIncomplete,ProductMismatch,requireSetup,expectPublic,
  allNodes,publicTexts,pause} from './public-gui.mjs';
import {n} from './f02-public-fixtures.mjs';
import {showMonth,navigateMonth,tapMonthDate} from './month-public.mjs';
import {fillText,visitDay,findChip,eventChip} from './f05-public-fixtures.mjs';
import {changePhoneZone} from './settings-public.mjs';
const rows={
  'New-York':{zone:'America/New_York',date:'2027-01-15',hour:'03:00'},
  'Tokyo':{zone:'Asia/Tokyo',date:'2027-01-15',hour:'17:00'},
  'Honolulu':{zone:'Pacific/Honolulu',date:'2027-01-14',hour:'22:00'},
};
const key=process.argv[2],row=rows[key],id=`QA-EVENTS-001-S32-${key}`;
const g=gui(id),{adb,capture:shot,tap,click,selectClock}=g;
let created=false;
function cleanup(){
  let c=shot('cleanup-current');
  if(n(c,'text','×')){click(c,'text','×');c=shot('cleanup-abandon-editor');}
  if(created){
    let month=showMonth(g,c);month=navigateMonth(g,month,row.date.slice(0,7),'cleanup-event',5);
    const bar=allNodes(month).find(x=>x.includes(`content-desc="Dentist, ${row.date} through ${row.date}"`))||
      allNodes(month).find(x=>x.includes('content-desc="Dentist, 2027-01-15 through 2027-01-15"'));
    expectPublic(bar,'public Dentist Month bar for safe cleanup');tap(bar);
    let details=shot('cleanup-Dentist-details');
    click(details,'content-desc','Delete');let warning=shot('cleanup-confirm');
    expectPublic(n(warning,'text','Confirm delete'),'one-time Dentist confirmation');
    click(warning,'text','Confirm delete');created=false;c=shot('cleanup-deleted');
  }
  if(adb(['shell','getprop','persist.sys.timezone']).trim()!=='Europe/Paris')
    c=changePhoneZone(g,'Europe/Paris','restore-Paris');
  let m=showMonth(g,c);m=navigateMonth(g,m,'2027-01','cleanup-origin',5);
  expectPublic(!allNodes(m).some(x=>x.includes('Dentist')),
    'Month January empty after GUI deletion and Paris restored');
  console.log(`${id}: cleanup PASS: Dentist GUI-deleted and Europe/Paris restored via Settings`);
}
try{requireSetup(Boolean(row),'choose approved S32 zone row');g.preflight({zone:'Europe/Paris'});}
catch(e){console.log(`${id}: SETUP_INCOMPLETE ${e.message}`);process.exit(4);}
try{
  let month=shot('initial-Month');requireSetup(n(month,'text','January')&&
    !allNodes(month).some(x=>x.includes('Dentist')),'empty Month January in Europe/Paris');
  const day=tapMonthDate(g,month,'2027-01-15');
  click(day,'content-desc','New event');let editor=shot('new-Dentist-editor');
  editor=selectClock(editor,'Start time','09','00','Dentist-Paris-start');
  expectPublic(n(editor,'content-desc','Start date')?.includes('15 January')&&
    publicTexts(editor).some(x=>x.includes('Europe/Paris')),
    'Dentist 09:00 Jan15 created in Europe/Paris');
  editor=fillText(g,editor,'Add a title','Dentist','Dentist-title');
  editor=fillText(g,editor,'Description','Checkup','Dentist-description');
  click(editor,'text','Save');created=true;let current=shot('saved-Paris-Day');
  current=changePhoneZone(g,row.zone,`display-${key}`);
  let viewed=visitDay(g,current,row.date,`display-${key}`);
  viewed=findChip(g,viewed,'Dentist',row.date,row.hour,`projected-${key}`);
  expectPublic(eventChip(viewed,'Dentist',row.date,row.hour),
    `Dentist projected at ${row.date} ${row.hour} in ${row.zone}`);
  tap(eventChip(viewed,'Dentist',row.date,row.hour));let details=shot('projected-details');
  expectPublic(n(details,'text','Dentist')&&n(details,'text','Checkup'),
    'projected Dentist remains the same saved event');
  click(details,'content-desc','Edit');editor=shot('origin-editor');
  expectPublic(n(editor,'content-desc','Start date')?.includes('15 January')&&
    n(editor,'content-desc','Start time')?.includes('09:00')&&
    publicTexts(editor).some(x=>x.includes('Europe/Paris')),
    'editing retains January 15 09:00 and labelled Europe/Paris origin');
  click(editor,'text','×');current=shot('editor-abandoned');
  viewed=visitDay(g,current,row.date,'after-abandon');
  viewed=findChip(g,viewed,'Dentist',row.date,row.hour,'still-projected');
  expectPublic(eventChip(viewed,'Dentist',row.date,row.hour),
    'abandoning origin editor preserves converted display date/hour');
  console.log(`${id}: PASS: ${row.zone} display ${row.date} ${row.hour}, origin editor Paris 09:00`);
}catch(e){console.log(`${id}: ${e instanceof ProductMismatch?'FAIL':e instanceof SetupIncomplete?'SETUP_INCOMPLETE':'ENVIRONMENT_ERROR'} ${e.message}`);
  process.exitCode=e instanceof ProductMismatch?1:e instanceof SetupIncomplete?4:2;
}finally{try{cleanup();}catch(e){console.log(`${id}: CLEANUP_FAILURE ${e.message}`);process.exitCode=1;}}
