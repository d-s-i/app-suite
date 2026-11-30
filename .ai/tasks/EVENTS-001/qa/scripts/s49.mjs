#!/usr/bin/env node
// S49: chosen two-hour daily recurrence, four distinct public occurrences, whole-series GUI deletion.
import {gui,SetupIncomplete,ProductMismatch,requireSetup,expectPublic,
  allNodes,publicTexts,nodeBounds,pause} from './public-gui.mjs';
import {n,returnMonthJanuary} from './f02-public-fixtures.mjs';
const id='QA-EVENTS-001-S49',g=gui(id);
const {adb,capture:shot,tap,click,swipe,selectClock}=g;
let created=false,current=null;
const chip=(xml,date)=>allNodes(xml).find(x=>x.includes(`content-desc="Course at ${date} 09:00"`));
function month(xml){
  if(!n(xml,'content-desc','Calendar views')){
    if(n(xml,'content-desc','Back')){click(xml,'content-desc','Back');xml=shot('back-from-details');}
  }
  click(xml,'content-desc','Calendar views');const d=shot('drawer-Month');
  click(d,'text','Month');return shot('selected-Month');
}
function dayFor(monthXml,date,label){
  let cell=n(monthXml,'content-desc',label);
  if(!cell){swipe(920,930,210,930);monthXml=shot(`paged-to-${date}`);cell=n(monthXml,'content-desc',label);}
  expectPublic(cell,`public Month must expose ${label}`);
  const [l,t,r]=nodeBounds(cell);
  const number=allNodes(monthXml).find(x=>x.includes(`text="${Number(date.slice(-2))}"`)&&
    nodeBounds(x)[0]>=l&&nodeBounds(x)[2]<=r&&nodeBounds(x)[3]>t+10&&nodeBounds(x)[1]<t+90);
  expectPublic(number,`public date number for ${label}`);
  const [a,b,c,d]=nodeBounds(number),y=Math.min(d-4,t+25);
  expectPublic(y>t&&y<d,`date ${label} hit region inside cell`);
  adb(['shell','input','tap',String(Math.floor((a+c)/2)),String(y)]);
  const day=shot(`Day-${date}`);
  expectPublic(n(day,'text',String(Number(date.slice(-2)))),`Day ${date} selected`);
  return day;
}
function inspect(day,date,fullDate){
  for(let i=0;i<5&&!chip(day,date);i++){
    swipe(540,1520,540,780,420);day=shot(`scroll-${date}-${i}`);
  }
  expectPublic(chip(day,date),`Course at ${date} 09:00 must be reachable`);
  tap(chip(day,date));const details=shot(`details-${date}`);
  expectPublic(n(details,'text','Course')&&n(details,'text',fullDate)&&
    n(details,'text','09:00 – 11:00')&&publicTexts(details).some(t=>/Every day/i.test(t)),
    `${date} must retain 09:00–11:00 UTC, 120 elapsed minutes and unbounded daily rule`);
  return details;
}
function cleanup(){
  let xml=shot('cleanup-current');
  if(n(xml,'text','×')){click(xml,'text','×');xml=shot('cleanup-abandoned-editor');}
  if(created){
    if(!n(xml,'content-desc','Delete')){
      xml=month(xml);
      let bar=allNodes(xml).find(x=>/text="Course"/.test(x));
      expectPublic(bar,'known remaining Course bar for public cleanup');
      tap(bar);xml=shot('cleanup-details');
    }
    click(xml,'content-desc','Delete');let prompt=shot('cleanup-scope');
    const whole=allNodes(prompt).find(x=>x.includes('text="Entire series"'));
    expectPublic(whole,'Delete offers public Entire series scope');tap(whole);
    prompt=shot('cleanup-confirm');
    expectPublic(n(prompt,'text','Confirm delete'),'whole-series deletion must ask final confirmation');
    click(prompt,'text','Confirm delete');created=false;xml=shot('cleanup-after-delete');
  }
  current=returnMonthJanuary(g,xml);
  expectPublic(!publicTexts(current).includes('Course'),'Month January clean after whole-series deletion');
  console.log(`${id}: cleanup PASS: whole Course series deleted via public scope/confirmation`);
}
try{g.preflight();}catch(e){console.log(`${id}: SETUP_INCOMPLETE ${e.message}`);process.exit(4);}
try{
  let m=shot('Month-January');requireSetup(n(m,'text','January')&&
    n(m,'content-desc','Wednesday, January 20, 2027')&&
    !publicTexts(m).includes('Course'),'empty Month January starting state');
  let day=dayFor(m,'2027-01-30','Saturday, January 30, 2027');
  click(day,'content-desc','New event');let editor=shot('new-editor');
  expectPublic(n(editor,'content-desc','Start date')?.includes('30 January'),'contextual Jan 30');
  editor=selectClock(editor,'Start time','09','00','Course-start');
  editor=selectClock(editor,'End time','11','00','Course-end');
  expectPublic(n(editor,'content-desc','End date')?.includes('30 January')&&
    n(editor,'content-desc','End time')?.includes('11:00'),'chosen same-day two-hour end');
  click(editor,'text','Does not repeat');editor=shot('daily-no-ending');
  expectPublic(n(editor,'text','Every')&&n(editor,'text','1')&&n(editor,'text','Day')&&
    !publicTexts(editor).some(t=>/after count|until|ending/i.test(t)),
    'new daily series has no ending control');
  const [x,y]=nodeBounds(n(editor,'content-desc','Add a title'));
  adb(['shell','input','tap',String(x+80),String(y+30)]);
  adb(['shell','input','text','Course']);editor=shot('typed-title');
  expectPublic(n(editor,'text','Course'),'title entered publicly');
  adb(['shell','input','keyevent','4']);pause();editor=shot('ready-to-save');
  click(editor,'text','Save');created=true;day=shot('saved-Day-Jan-30');
  const visits=[['2027-01-30','Saturday, January 30, 2027','Saturday 30 January 2027'],
    ['2027-01-31','Sunday, January 31, 2027','Sunday 31 January 2027'],
    ['2027-02-01','Monday, February 1, 2027','Monday 1 February 2027'],
    ['2027-02-02','Tuesday, February 2, 2027','Tuesday 2 February 2027']];
  for(const [date,label,written] of visits){
    if(date!=='2027-01-30'){
      m=month(day);
      day=dayFor(m,date,label);
    }
    const details=inspect(day,date,written);
    if(date!=='2027-02-02'){
      click(details,'content-desc','Back');day=shot(`returned-Day-${date}`);
    }else current=details;
  }
  console.log(`${id}: PASS: Jan 30/31, Feb 1/2 all have chosen 09:00–11:00 UTC 120-minute duration, no finite ending`);
}catch(e){console.log(`${id}: ${e instanceof ProductMismatch?'FAIL':e instanceof SetupIncomplete?'SETUP_INCOMPLETE':'ENVIRONMENT_ERROR'} ${e.message}`);
  process.exitCode=e instanceof ProductMismatch?1:e instanceof SetupIncomplete?4:2;
}finally{try{cleanup();}catch(e){console.log(`${id}: CLEANUP_FAILURE ${e.message}`);process.exitCode=1;}}
