#!/usr/bin/env node
// S15: create an unbounded daily series through +, inspect Feb 10/11 and delete whole series publicly.
import {gui,SetupIncomplete,ProductMismatch,requireSetup,expectPublic,
  allNodes,publicNode,publicTexts,nodeBounds,pause} from './public-gui.mjs';
import {n,returnMonthJanuary} from './f02-public-fixtures.mjs';
const id='QA-EVENTS-001-S15',g=gui(id);
const {adb,capture:shot,tap,click,swipe,selectClock}=g;
let current=null,created=false,detailsOpen=false;
const course=(xml,date)=>allNodes(xml).find(x=>x.includes(`content-desc="Course at ${date} 09:00"`));
function findCourse(day,date){
  for(let i=0;i<5&&!course(day,date);i++){
    swipe(540,1520,540,780,420);day=shot(`scroll-${date}-${i}`);
  }
  expectPublic(course(day,date),`Course at 09:00 on ${date} must be publicly reachable`);
  return day;
}
function openDetails(day,date){day=findCourse(day,date);tap(course(day,date));const details=shot(`details-${date}`);
  expectPublic(n(details,'text','Course')&&n(details,'text','09:00 – 10:00')&&
    publicTexts(details).some(t=>/Every day/i.test(t))&&
    !publicTexts(details).some(t=>/until|after count|ending/i.test(t)),
    'each 09:00 Course occurrence must end at 10:00 and show unbounded Every day');
  return details;
}
function monthFebruary(xml){
  if(n(xml,'content-desc','Calendar views')){
    click(xml,'content-desc','Calendar views');const drawer=shot('drawer-Month');
    click(drawer,'text','Month');xml=shot('selected-Month');
  }
  expectPublic(n(xml,'text','February')&&n(xml,'content-desc','Wednesday, February 10, 2027'),
    'public Month February 2027 required');return xml;
}
function cleanup(){
  let c=shot('cleanup-current');
  if(n(c,'text','×')){click(c,'text','×');c=shot('cleanup-abandoned-editor');}
  if(created){
    if(!n(c,'content-desc','Delete')){
      if(n(c,'content-desc','Back')&&n(c,'text','Course')){
        click(c,'content-desc','Back');c=shot('cleanup-back-to-calendar');
      }
      c=monthFebruary(c);
      // Open a known remaining public occurrence, never an internal series ID.
      const label=allNodes(c).find(x=>/text="Course"/.test(x));
      expectPublic(label,'remaining Course bar must be reachable from Month');
      tap(label);c=shot('cleanup-Course-details');
    }
    click(c,'content-desc','Delete');let warning=shot('cleanup-delete-scope');
    console.log(`${id}: public delete choices: ${publicTexts(warning).join('|')}`);
    const whole=allNodes(warning).find(x=>/text="(?:Whole series|Entire series|Delete series)"/i.test(x));
    expectPublic(whole,'public whole-series deletion choice required');tap(whole);
    warning=shot('cleanup-confirm');
    expectPublic(n(warning,'text','Confirm delete'),'whole-series deletion requires final confirmation');
    click(warning,'text','Confirm delete');created=false;c=shot('cleanup-after-deletion');
  }
  current=returnMonthJanuary(g,c);
  expectPublic(!publicTexts(current).includes('Course'),'no Course after GUI cleanup');
  console.log(`${id}: cleanup PASS: whole daily series deleted publicly, Month January`);
}
try{g.preflight();}catch(e){console.log(`${id}: SETUP_INCOMPLETE ${e.message}`);process.exit(4);}
try{
  let m=shot('initial-Month');
  requireSetup(n(m,'text','January')&&n(m,'content-desc','Wednesday, January 20, 2027'),
    'empty Month January 2027 fixture');
  swipe(920,930,210,930);m=shot('Month-February');
  requireSetup(n(m,'text','February')&&!publicTexts(m).includes('Course'),'no prior Course');
  click(m,'content-desc','Wednesday, February 10, 2027');let day=shot('Day-Feb-10');
  expectPublic(n(day,'text','Wed')&&n(day,'text','10'),'Day February 10');
  click(day,'content-desc','New event');let editor=shot('new-editor');
  expectPublic(n(editor,'content-desc','Start date')?.includes('10 February'),
    'Day date must be contextual Feb 10');
  editor=selectClock(editor,'Start time','09','00','Course-start');
  click(editor,'text','Does not repeat');editor=shot('daily-repeat');
  expectPublic(n(editor,'text','Every')&&n(editor,'text','1')&&n(editor,'text','Day')&&
    !publicTexts(editor).some(t=>/after count|ending date|until/i.test(t)),
    'new daily rule must offer no end selector');
  const [x,y]=nodeBounds(n(editor,'content-desc','Add a title'));
  adb(['shell','input','tap',String(x+80),String(y+30)]);
  adb(['shell','input','text','Course']);editor=shot('typed-Course');
  expectPublic(n(editor,'text','Course'),'typed Course visible');
  adb(['shell','input','keyevent','4']);pause();editor=shot('ready-to-save');
  click(editor,'text','Save');created=true;day=shot('saved-Day-Feb-10');
  expectPublic(n(day,'text','Wed')&&n(day,'text','10')&&n(day,'text','February'),
    'Save returns Day Feb 10');
  let details=openDetails(day,'2027-02-10');detailsOpen=true;
  click(details,'content-desc','Back');detailsOpen=false;day=shot('after-Feb-10-details');
  adb(['shell','input','keyevent','4']);m=shot('Month-after-Feb-10');
  expectPublic(n(m,'text','February'),'Month February after Day Back');
  click(m,'content-desc','Thursday, February 11, 2027');day=shot('Day-Feb-11');
  expectPublic(n(day,'text','Thu')&&n(day,'text','11'),'Day February 11');
  details=openDetails(day,'2027-02-11');detailsOpen=true;
  console.log(`${id}: PASS: Course starts 09:00 on Feb 10/11, 60 minutes each, Every day without ending`);
}catch(e){console.log(`${id}: ${e instanceof ProductMismatch?'FAIL':e instanceof SetupIncomplete?'SETUP_INCOMPLETE':'ENVIRONMENT_ERROR'} ${e.message}`);
  process.exitCode=e instanceof ProductMismatch?1:e instanceof SetupIncomplete?4:2;
}finally{try{cleanup();}catch(e){console.log(`${id}: CLEANUP_FAILURE ${e.message}`);process.exitCode=1;}}
