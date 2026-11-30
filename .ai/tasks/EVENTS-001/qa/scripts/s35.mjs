#!/usr/bin/env node
// S35: all-day-to-timed conversion captures Tokyo origin, displays midnight in UTC.
import {gui,SetupIncomplete,ProductMismatch,requireSetup,expectPublic,
  allNodes,publicTexts,nodeBounds} from './public-gui.mjs';
import {n,allDayChip} from './f02-public-fixtures.mjs';
import {showMonth,navigateMonth,tapMonthDate} from './month-public.mjs';
import {fillText,visitDay,findChip,eventChip} from './f05-public-fixtures.mjs';
import {changePhoneZone} from './settings-public.mjs';
const id='QA-EVENTS-001-S35',g=gui(id),{adb,capture:shot,tap,click,selectClock}=g;
let created=false;
function cleanup(){
  let c=shot('cleanup-current');
  if(n(c,'text','×')){click(c,'text','×');c=shot('cleanup-abandon-editor');}
  if(created){
    let month=showMonth(g,c);month=navigateMonth(g,month,'2027-01','cleanup-January',4);
    const bar=allNodes(month).find(x=>x.includes('content-desc="Picnic, 2027-01-15 through 2027-01-15"'));
    expectPublic(bar,'original Picnic bar for GUI deletion');tap(bar);
    let details=shot('cleanup-Picnic-details');click(details,'content-desc','Delete');
    const warning=shot('cleanup-confirm');
    expectPublic(n(warning,'text','Confirm delete'),'public one-time deletion confirmation');
    click(warning,'text','Confirm delete');c=shot('cleanup-deleted');created=false;
  }
  if(adb(['shell','getprop','persist.sys.timezone']).trim()!=='Europe/Paris')
    c=changePhoneZone(g,'Europe/Paris','restore-Paris');
  const m=showMonth(g,c),j=navigateMonth(g,m,'2027-01','cleanup-origin',4);
  expectPublic(!allNodes(j).some(x=>x.includes('Picnic')),
    'original Paris Month January empty');
  console.log(`${id}: cleanup PASS: Picnic GUI-deleted, original Paris zone restored`);
}
try{g.preflight({zone:'Europe/Paris'});}catch(e){console.log(`${id}: SETUP_INCOMPLETE ${e.message}`);process.exit(4);}
try{
  let month=shot('initial-Month');requireSetup(n(month,'text','January')&&
    !allNodes(month).some(x=>x.includes('Picnic')),'empty Month January in Paris');
  let day=tapMonthDate(g,month,'2027-01-15');
  click(day,'content-desc','New event');let editor=shot('new-Picnic-editor');
  const [l,t,r,b]=nodeBounds(n(editor,'content-desc','All day'));
  adb(['shell','input','tap',String(r-60),String(Math.floor((t+b)/2))]);
  editor=shot('all-day-enabled');
  editor=fillText(g,editor,'Add a title','Picnic','Picnic-title');
  editor=fillText(g,editor,'Description','Outside','Picnic-description');
  click(editor,'text','Save');created=true;let current=shot('Picnic-all-day-saved');
  current=changePhoneZone(g,'Asia/Tokyo','display-Tokyo');
  day=visitDay(g,current,'2027-01-15','Tokyo-Jan15');
  expectPublic(allDayChip(day,'Picnic'),'literal Picnic all-day before conversion');
  tap(allDayChip(day,'Picnic'));let details=shot('Tokyo-all-day-details');
  click(details,'content-desc','Edit');editor=shot('Tokyo-edit-all-day');
  const [a,y,c,z]=nodeBounds(n(editor,'content-desc','All day'));
  adb(['shell','input','tap',String(c-60),String(Math.floor((y+z)/2))]);
  editor=shot('Tokyo-converted-to-timed');
  editor=selectClock(editor,'Start time','09','00','Tokyo-start');
  expectPublic(publicTexts(editor).some(x=>x.includes('Asia/Tokyo'))&&
    n(editor,'content-desc','End time')?.includes('10:00'),
    'new timed draft captures Tokyo and proposes one-hour end');
  click(editor,'text','Save');current=shot('Tokyo-timed-saved');
  details=null;day=visitDay(g,current,'2027-01-15','Tokyo-timed');
  day=findChip(g,day,'Picnic','2027-01-15','09:00','Tokyo-Picnic');
  tap(eventChip(day,'Picnic','2027-01-15','09:00'));details=shot('Tokyo-timed-details');
  click(details,'content-desc','Edit');editor=shot('Tokyo-origin-editor');
  expectPublic(n(editor,'content-desc','Start date')?.includes('15 January')&&
    n(editor,'content-desc','Start time')?.includes('09:00')&&
    publicTexts(editor).some(x=>x.includes('Asia/Tokyo')),
    'saved timed event edits in Tokyo at 09:00');
  click(editor,'text','×');current=shot('Tokyo-editor-abandoned');
  current=changePhoneZone(g,'Etc/UTC','display-UTC');
  day=visitDay(g,current,'2027-01-15','UTC-Jan15');
  day=findChip(g,day,'Picnic','2027-01-15','00:00','UTC-Picnic');
  tap(eventChip(day,'Picnic','2027-01-15','00:00'));details=shot('UTC-Picnic-details');
  expectPublic(n(details,'text','Picnic')&&n(details,'text','Outside')&&
    n(details,'text','00:00 – 01:00'),
    'one Tokyo 09:00 Picnic projects as UTC 00:00–01:00');
  month=showMonth(g,details);month=navigateMonth(g,month,'2027-01','UTC-Month',4);
  expectPublic(allNodes(month).filter(x=>x.includes('content-desc="Picnic, 2027-01-15 through 2027-01-15"')).length===1,
    'exactly one Picnic remains saved');
  console.log(`${id}: PASS: all-day to timed captures Tokyo origin; UTC displays one Picnic 00:00`);
}catch(e){console.log(`${id}: ${e instanceof ProductMismatch?'FAIL':e instanceof SetupIncomplete?'SETUP_INCOMPLETE':'ENVIRONMENT_ERROR'} ${e.message}`);
  process.exitCode=e instanceof ProductMismatch?1:e instanceof SetupIncomplete?4:2;
}finally{try{cleanup();}catch(e){console.log(`${id}: CLEANUP_FAILURE ${e.message}`);process.exitCode=1;}}
