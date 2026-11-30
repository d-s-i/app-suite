#!/usr/bin/env node
// S34 Examples: all-day dates remain literal across extreme display zones via Settings.
import {gui,SetupIncomplete,ProductMismatch,requireSetup,expectPublic,
  allNodes,publicTexts,nodeBounds} from './public-gui.mjs';
import {n,allDayChip} from './f02-public-fixtures.mjs';
import {showMonth,navigateMonth,tapMonthDate} from './month-public.mjs';
import {fillText,visitDay} from './f05-public-fixtures.mjs';
import {changePhoneZone} from './settings-public.mjs';
const zones={'Honolulu':'Pacific/Honolulu','Kiritimati':'Pacific/Kiritimati'};
const key=process.argv[2],zone=zones[key],id=`QA-EVENTS-001-S34-${key}`;
const g=gui(id),{adb,capture:shot,tap,click}=g;let created=false;
function cleanup(){
  let c=shot('cleanup-current');
  if(n(c,'text','×')){click(c,'text','×');c=shot('cleanup-abandon-editor');}
  if(created){
    let m=showMonth(g,c);m=navigateMonth(g,m,'2027-01','cleanup-January',4);
    const bar=allNodes(m).find(x=>x.includes('content-desc="Picnic, 2027-01-15 through 2027-01-15"'));
    expectPublic(bar,'public Picnic Jan15 bar for deletion');tap(bar);
    let details=shot('cleanup-Picnic-details');click(details,'content-desc','Delete');
    const warning=shot('cleanup-confirm');
    expectPublic(n(warning,'text','Confirm delete'),'one-time Picnic deletion confirmation');
    click(warning,'text','Confirm delete');c=shot('cleanup-deleted');created=false;
  }
  if(adb(['shell','getprop','persist.sys.timezone']).trim()!=='Europe/Paris')
    c=changePhoneZone(g,'Europe/Paris','restore-Paris');
  const m=showMonth(g,c),j=navigateMonth(g,m,'2027-01','cleanup-origin',4);
  expectPublic(!allNodes(j).some(x=>x.includes('Picnic')),
    'Month January empty with original Paris zone restored');
  console.log(`${id}: cleanup PASS: Picnic deleted and Europe/Paris restored`);
}
try{requireSetup(Boolean(zone),'choose approved Honolulu/Kiritimati row');g.preflight({zone:'Europe/Paris'});}
catch(e){console.log(`${id}: SETUP_INCOMPLETE ${e.message}`);process.exit(4);}
try{
  let month=shot('initial-Month');requireSetup(n(month,'text','January')&&
    !allNodes(month).some(x=>x.includes('Picnic')),'empty Month January in Paris');
  let day=tapMonthDate(g,month,'2027-01-15');click(day,'content-desc','New event');
  let editor=shot('new-Picnic-editor');
  const [l,t,r,b]=nodeBounds(n(editor,'content-desc','All day'));
  adb(['shell','input','tap',String(r-60),String(Math.floor((t+b)/2))]);
  editor=shot('all-day-enabled');
  expectPublic(n(editor,'content-desc','Start date')?.includes('15 January')&&
    !n(editor,'content-desc','Start time'),'literal January 15 all-day Picnic draft');
  editor=fillText(g,editor,'Add a title','Picnic','Picnic-title');
  editor=fillText(g,editor,'Description','Outside','Picnic-description');
  click(editor,'text','Save');created=true;let current=shot('saved-Paris-Day');
  current=changePhoneZone(g,zone,`display-${key}`);
  month=showMonth(g,current);month=navigateMonth(g,month,'2027-01','inspect-January',4);
  expectPublic(allNodes(month).some(x=>x.includes('content-desc="Picnic, 2027-01-15 through 2027-01-15"'))&&
    !allNodes(month).some(x=>/content-desc="Picnic, 2027-01-(?:14|16) through/.test(x)),
    `Picnic Month bar remains exactly January 15 in ${zone}`);
  for(const iso of ['2027-01-14','2027-01-15','2027-01-16']){
    day=visitDay(g,month,iso,`inspect-${iso}`);
    expectPublic(Boolean(allDayChip(day,'Picnic'))===(iso==='2027-01-15'),
      `public Day ${iso} ${iso==='2027-01-15'?'contains':'excludes'} all-day Picnic`);
    if(iso==='2027-01-15'){
      tap(allDayChip(day,'Picnic'));const details=shot('Picnic-details');
      expectPublic(n(details,'text','All day')&&n(details,'text','Outside')&&
        publicTexts(details).some(x=>x.includes('15 January 2027')),
        'Picnic details retain literal January 15, Outside, All day');
      month=showMonth(g,details);
    }else month=showMonth(g,day);
    month=navigateMonth(g,month,'2027-01',`return-${iso}`,4);
  }
  console.log(`${id}: PASS: ${zone} keeps Picnic all-day January 15 only`);
}catch(e){console.log(`${id}: ${e instanceof ProductMismatch?'FAIL':e instanceof SetupIncomplete?'SETUP_INCOMPLETE':'ENVIRONMENT_ERROR'} ${e.message}`);
  process.exitCode=e instanceof ProductMismatch?1:e instanceof SetupIncomplete?4:2;
}finally{try{cleanup();}catch(e){console.log(`${id}: CLEANUP_FAILURE ${e.message}`);process.exitCode=1;}}
