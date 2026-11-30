#!/usr/bin/env node
// S46: only the one-time end moves to the following day; all actions via public GUI.
import {gui,SetupIncomplete,ProductMismatch,requireSetup,expectPublic,
  allNodes,publicTexts,pause} from './public-gui.mjs';
import {n,openDayFebruary6,createF02Event,scrollToTimed,openDetails,
  deleteFromDetails,returnMonthJanuary} from './f02-public-fixtures.mjs';
import {showMonth,navigateMonth,tapMonthDate} from './month-public.mjs';
const id='QA-EVENTS-001-S46',g=gui(id),{capture:shot,tap,click,selectClock,swipe}=g;
let created=false;
const span=xml=>allNodes(xml).find(x=>x.includes('content-desc="Dentist, 2027-02-06 through 2027-02-07"'));
function cleanup(){
  let xml=shot('cleanup-current');
  if(n(xml,'text','×')){click(xml,'text','×');xml=shot('cleanup-abandon-editor');}
  if(created){
    if(!n(xml,'content-desc','Delete')){
      let m=showMonth(g,xml);m=navigateMonth(g,m,'2027-02','cleanup-February',3);
      const bar=span(m)||allNodes(m).find(x=>x.includes('content-desc="Dentist, 2027-02-06 through 2027-02-06"'));
      expectPublic(bar,'public Dentist Month bar available for deletion');tap(bar);
      xml=shot('cleanup-Dentist-details');
    }
    xml=deleteFromDetails(g,xml,'Dentist');created=false;
  }
  returnMonthJanuary(g,xml);
  console.log(`${id}: cleanup PASS: saved Dentist GUI-deleted, Month January restored`);
}
try{g.preflight();}catch(e){console.log(`${id}: SETUP_INCOMPLETE ${e.message}`);process.exit(4);}
try{
  let day=openDayFebruary6(g,'fixture');
  requireSetup(!allNodes(day).some(x=>x.includes('Dentist')),'empty Day February 6');
  day=createF02Event(g,day,{title:'Dentist',description:'Checkup',time:'09:30'});created=true;
  day=scrollToTimed(g,day,'Dentist');let details=openDetails(g,day,{title:'Dentist'});
  click(details,'content-desc','Edit');let editor=shot('edit-Dentist');
  expectPublic(n(editor,'content-desc','Start date')?.includes('6 February')&&
    n(editor,'content-desc','Start time')?.includes('09:30'),
    'unchanged original start February 6 at 09:30');
  click(editor,'content-desc','End date');let picker=shot('end-date-picker');
  expectPublic(n(picker,'content-desc','07 February 2027'),'public date picker offers February 7');
  tap(n(picker,'content-desc','07 February 2027'));click(picker,'text','OK');pause();
  editor=shot('end-February-7');
  editor=selectClock(editor,'End time','08','45','Dentist-end');
  expectPublic(n(editor,'content-desc','Start date')?.includes('6 February')&&
    n(editor,'content-desc','Start time')?.includes('09:30')&&
    n(editor,'content-desc','End date')?.includes('7 February')&&
    n(editor,'content-desc','End time')?.includes('08:45')&&n(editor,'text','Checkup'),
    'only end edited; 09:30 Feb6→08:45 Feb7, original description kept');
  click(editor,'text','Save');let current=shot('after-edit-save');
  expectPublic(!n(current,'text','Save'),'edit committed and form closed');
  let m=showMonth(g,current);m=navigateMonth(g,m,'2027-02','inspect-February',3);
  const bars=allNodes(m).filter(x=>x.includes('content-desc="Dentist, 2027-02-06 through 2027-02-07"'));
  expectPublic(bars.length===1&&allNodes(m).filter(x=>x.includes('text="Dentist"')).length===1,
    'exactly one public Dentist bar spans both days, not a duplicate');
  tap(span(m));details=shot('Dentist-span-details');
  expectPublic(n(details,'text','Dentist')&&n(details,'text','Checkup')&&
    n(details,'text','09:30 – 08:45')&&
    publicTexts(details).some(x=>x.includes('6 February 2027')&&x.includes('7 February 2027')),
    'saved details preserve one Dentist, Checkup and exact Feb6→Feb7 UTC interval');
  click(details,'content-desc','Back');m=shot('returned-Month');
  for(const iso of ['2027-02-06','2027-02-07']){
    day=tapMonthDate(g,m,iso);
    for(let i=0;i<6&&!allNodes(day).some(x=>x.includes('Dentist'));i++){
      swipe(540,1510,540,780,420);day=shot(`Day-${iso}-scroll-${i}`);
    }
    expectPublic(allNodes(day).some(x=>x.includes('Dentist')),
      `single saved Dentist publicly represented on ${iso}`);
    m=showMonth(g,day);m=navigateMonth(g,m,'2027-02',`return-${iso}`,3);
  }
  console.log(`${id}: PASS: end alone moved to next day 08:45; one Dentist spans both Days`);
}catch(e){console.log(`${id}: ${e instanceof ProductMismatch?'FAIL':e instanceof SetupIncomplete?'SETUP_INCOMPLETE':'ENVIRONMENT_ERROR'} ${e.message}`);
  process.exitCode=e instanceof ProductMismatch?1:e instanceof SetupIncomplete?4:2;
}finally{try{cleanup();}catch(e){console.log(`${id}: CLEANUP_FAILURE ${e.message}`);process.exitCode=1;}}
