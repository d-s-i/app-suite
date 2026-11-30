#!/usr/bin/env node
// S42: save one user-chosen overnight interval and inspect both public Day fragments.
import {gui,SetupIncomplete,ProductMismatch,requireSetup,expectPublic,publicNode,
  publicTexts,allNodes,nodeBounds,pause} from './public-gui.mjs';
const id='QA-EVENTS-001-S42';
const {adb,capture:shot,tap,click,swipe,selectClock,preflight}=gui(id);
const node=(xml,a,v)=>publicNode(xml,a,v);
const night=xml=>allNodes(xml).find(n=>/text="[^"]*Night/.test(n));
function day(m,date,label){click(m,'content-desc',date);const d=shot(`Day-${label}`);
  expectPublic(node(d,'text','February'),`Day ${label} must open`);return d;}
function month(){
  adb(['shell','input','keyevent','4']);const m=shot('returned-Month');
  expectPublic(node(m,'text','February')&&node(m,'content-desc','Saturday, February 6, 2027'),
    'system Back returns Month February');return m;
}
function findNight(day){for(let i=0;i<6&&!night(day);i++){
    swipe(540,1520,540,750,420);day=shot(`scrolled-to-Night-${i}`);
  }expectPublic(night(day),'Night must be accessible in the timed Day grid');return day;}
function detailsFromDay(day){day=findNight(day);tap(night(day));const details=shot('details');
  expectPublic(node(details,'text','Night')&&node(details,'text','23:30 – 01:15')&&
    publicTexts(details).some(t=>/6.*7.*February|6 February.*7 February/.test(t)),
    'details must show Feb 6 23:30 through Feb 7 01:15, one logical event');return details;}
function cleanup(saved){
  let c=shot('cleanup-current');
  if(node(c,'text','×')){click(c,'text','×');c=shot('cleanup-abandoned-editor');}
  if(saved){
    if(!node(c,'content-desc','Delete')){
      if(!night(c))c=findNight(c);
      tap(night(c));c=shot('cleanup-details');
    }
    expectPublic(node(c,'content-desc','Delete'),'Night public Delete action required');
    click(c,'content-desc','Delete');const confirm=shot('cleanup-confirm');
    expectPublic(node(confirm,'text','Confirm delete'),'delete must ask confirmation');
    click(confirm,'text','Confirm delete');c=shot('cleanup-after-delete');
    expectPublic(!night(c),'Night must be absent after GUI deletion');
  }
  if(!node(c,'content-desc','Wednesday, January 20, 2027')){
    if(node(c,'content-desc','Calendar views')){
      click(c,'content-desc','Calendar views');const d=shot('cleanup-drawer');
      click(d,'text','Month');c=shot('cleanup-selected-Month');
    }
  }
  if(!node(c,'text','January')){
    expectPublic(node(c,'text','February'),'Month February required for cleanup');
    swipe(210,930,920,930);c=shot('cleanup-Month-January');
  }
  expectPublic(node(c,'text','January')&&node(c,'content-desc','Wednesday, January 20, 2027')&&
    !publicTexts(c).includes('Night'),'cleanup must restore Month January without Night');
  console.log(`${id}: cleanup PASS: Night deleted once through GUI; Month January`);
}
try{preflight();}catch(e){console.log(`${id}: SETUP_INCOMPLETE ${e.message}`);process.exit(4);}
let saved=false;
try{
  let m=shot('before');requireSetup(node(m,'text','January')&&
    node(m,'content-desc','Wednesday, January 20, 2027'),'empty Month January starting point');
  swipe(920,930,210,930);m=shot('Month-February');
  requireSetup(node(m,'text','February')&&!publicTexts(m).includes('Night'),
    'Month February must be empty of Night');
  let d=day(m,'Saturday, February 6, 2027','initial-Feb-6');
  click(d,'content-desc','New event');let editor=shot('initial-editor');
  expectPublic(node(editor,'content-desc','Start date')?.includes('6 February'),
    'Day Feb 6 contextual creation');
  editor=selectClock(editor,'Start time','23','30','Night-start');
  expectPublic(node(editor,'content-desc','End date')?.includes('7 February')&&
    node(editor,'content-desc','End time')?.includes('00:30'),
    'initial +1h end must cross midnight to Feb 7 00:30');
  click(editor,'content-desc','End date');let picker=shot('end-date-picker');
  expectPublic(node(picker,'content-desc','07 February 2027')?.includes('selected="true"'),
    'editable end date must retain Feb 7');
  click(picker,'text','Cancel');pause();editor=shot('after-end-date-cancel');
  editor=selectClock(editor,'End time','01','15','Night-chosen-end');
  expectPublic(node(editor,'content-desc','End date')?.includes('7 February')&&
    node(editor,'content-desc','Start time')?.includes('23:30'),
    'chosen end must not rewrite start date/hour');
  const [left,top]=nodeBounds(node(editor,'content-desc','Add a title'));
  adb(['shell','input','tap',String(left+80),String(top+30)]);
  adb(['shell','input','text','Night']);editor=shot('typed-title');
  expectPublic(node(editor,'text','Night'),'title Night must be visible');
  adb(['shell','input','keyevent','4']);pause();editor=shot('ready-to-save');
  click(editor,'text','Save');saved=true;d=shot('saved-Day');
  expectPublic(node(d,'text','February')&&node(d,'text','Sat')&&node(d,'text','6')&&
    !node(d,'text','New event'),'Save must first return to Day February 6');
  let details=detailsFromDay(d);
  console.log(`${id}: Feb 6 details: ${publicTexts(details).join(' | ')}`);
  click(details,'content-desc','Back');d=shot('Day-after-details');
  adb(['shell','input','keyevent','4']);m=shot('Month-after-start');
  expectPublic(node(m,'text','February'),'Month February after Day Back');
  d=day(m,'Sunday, February 7, 2027','Feb-7');
  details=detailsFromDay(d);
  expectPublic(node(details,'text','Night'),'next-day fragment must open original Night');
  const time=publicTexts(details).find(t=>t.includes('23:30')&&t.includes('01:15'));
  expectPublic(time,'next-day fragment must retain original saved interval (105 elapsed minutes)');
  console.log(`${id}: PASS: one chosen 105-minute Night on Feb 6 23:30–Feb 7 01:15, accessible from both days`);
}catch(e){console.log(`${id}: ${e instanceof ProductMismatch?'FAIL':e instanceof SetupIncomplete?'SETUP_INCOMPLETE':'ENVIRONMENT_ERROR'} ${e.message}`);
  process.exitCode=e instanceof ProductMismatch?1:e instanceof SetupIncomplete?4:2;
}finally{try{cleanup(saved);}catch(e){console.log(`${id}: CLEANUP_FAILURE ${e.message}`);process.exitCode=1;}}
