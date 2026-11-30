#!/usr/bin/env node
// S12: unbounded daily series still visible in January 2030 after 36 public Month swipes.
import {gui,SetupIncomplete,ProductMismatch,requireSetup,expectPublic,
  allNodes,publicTexts,nodeBounds,pause} from './public-gui.mjs';
import {n} from './f02-public-fixtures.mjs';
const id='QA-EVENTS-001-S12',g=gui(id);
const {adb,capture:shot,tap,click,swipe,selectClock,chooseRepeat}=g;
let created=false,current=null;
const chip=(xml,iso)=>allNodes(xml).find(x=>x.includes(`content-desc="Course at ${iso} 09:00"`));
function displayedMonth(m){
  const dates=allNodes(m).map(x=>x.match(/content-desc="((?:Monday|Tuesday|Wednesday|Thursday|Friday|Saturday|Sunday), [A-Za-z]+ \d+, \d{4})"/)?.[1]).filter(Boolean);
  expectPublic(dates.length>=28,'Month public grid must expose dates');
  return new Date(Date.parse(dates[14])).toISOString().slice(0,7);
}
function toMonth(xml){
  if(n(xml,'content-desc','Back')&&n(xml,'text','Course')){
    click(xml,'content-desc','Back');xml=shot('back-from-details');
  }
  click(xml,'content-desc','Calendar views');const drawer=shot('drawer-Month');
  click(drawer,'text','Month');return shot('selected-Month');
}
function pageTo(month,target,expected){
  for(let i=0;i<expected;i++){
    swipe(...(target==='2030-01'?[920,930,210,930]:[210,930,920,930]));
    month=shot(`${target}-public-page-${i+1}`);
  }
  expectPublic(displayedMonth(month)===target,`exactly ${expected} public Month pages must reach ${target}`);
  return month;
}
function openDate(month,iso){
  const date=new Intl.DateTimeFormat('en-US',{timeZone:'UTC',weekday:'long',month:'long',day:'numeric',year:'numeric'})
    .format(new Date(`${iso}T12:00:00Z`));
  const cell=n(month,'content-desc',date);
  expectPublic(cell,`Month ${displayedMonth(month)} must show ${date}`);
  const [l,t,r]=nodeBounds(cell),number=String(Number(iso.slice(-2)));
  const digit=allNodes(month).find(x=>x.includes(`text="${number}"`)&&
    nodeBounds(x)[0]>=l&&nodeBounds(x)[2]<=r&&nodeBounds(x)[3]>t+10&&nodeBounds(x)[1]<t+90);
  expectPublic(digit,`public ${iso} date number accessible`);
  const [a,b,c,d]=nodeBounds(digit),y=Math.min(d-4,t+25);
  expectPublic(y>t,`public ${iso} date hit inside cell`);
  adb(['shell','input','tap',String(Math.floor((a+c)/2)),String(y)]);
  const day=shot(`Day-${iso}`);
  expectPublic(n(day,'text',number),`Day ${iso} visible`);return day;
}
function details(day,iso){
  for(let i=0;i<5&&!chip(day,iso);i++){
    swipe(540,1520,540,780,420);day=shot(`scroll-${iso}-${i}`);
  }
  expectPublic(chip(day,iso),`Course at 09:00 on ${iso} must be reachable`);
  tap(chip(day,iso));const d=shot(`details-${iso}`);
  expectPublic(n(d,'text','Course')&&n(d,'text','09:00 – 10:00')&&
    publicTexts(d).some(t=>/Every day/i.test(t))&&
    !publicTexts(d).some(t=>/ending date|until|after count/i.test(t)),
    `Course ${iso}: 09:00–10:00, Every day without an ending`);
  return d;
}
function cleanup(){
  let c=shot('cleanup-current');
  if(n(c,'text','×')){click(c,'text','×');c=shot('cleanup-abandoned-editor');}
  if(created){
    if(!n(c,'content-desc','Delete')){
      c=toMonth(c);
      const from=displayedMonth(c);
      const monthsBack=(Number(from.slice(0,4))-2027)*12+Number(from.slice(5,7))-1;
      expectPublic(monthsBack>=0&&monthsBack<=36,'cleanup Month within Jan 2027–Jan 2030');
      c=pageTo(c,'2027-01',monthsBack);
      const bar=allNodes(c).find(x=>/text="Course"/.test(x));
      expectPublic(bar,'Course occurrence must be publicly reachable for deletion');
      tap(bar);c=shot('cleanup-details');
    }
    click(c,'content-desc','Delete');let prompt=shot('cleanup-delete-scope');
    const whole=allNodes(prompt).find(x=>x.includes('text="Entire series"'));
    expectPublic(whole,'public Entire series delete scope');tap(whole);
    prompt=shot('cleanup-confirm');
    expectPublic(n(prompt,'text','Confirm delete'),'whole-series confirmation');
    click(prompt,'text','Confirm delete');created=false;c=shot('cleanup-after-delete');
  }
  c=toMonth(c);
  const currentMonth=displayedMonth(c);
  const monthsBack=(Number(currentMonth.slice(0,4))-2027)*12+Number(currentMonth.slice(5,7))-1;
  expectPublic(monthsBack>=0&&monthsBack<=36,`cleanup Month within Jan 2027–Jan 2030, found ${currentMonth}`);
  c=pageTo(c,'2027-01',monthsBack);
  expectPublic(!publicTexts(c).includes('Course'),'January 2027 empty after series deletion');
  console.log(`${id}: cleanup PASS: entire Course series deleted, Month January 2027`);
}
try{g.preflight();}catch(e){console.log(`${id}: SETUP_INCOMPLETE ${e.message}`);process.exit(4);}
try{
  let m=shot('initial-Month');requireSetup(displayedMonth(m)==='2027-01'&&
    !publicTexts(m).includes('Course'),'empty Month January 2027 starting state');
  let day=openDate(m,'2027-01-01');
  click(day,'content-desc','New event');let editor=shot('new-editor');
  expectPublic(n(editor,'content-desc','Start date')?.includes('1 January'),
    'new series lower bound Jan 1');
  editor=selectClock(editor,'Start time','09','00','Course-start');
  editor=chooseRepeat(editor,'Day',1,'Course-rule');
  const [x,y]=nodeBounds(n(editor,'content-desc','Add a title'));
  adb(['shell','input','tap',String(x+80),String(y+30)]);
  adb(['shell','input','text','Course']);editor=shot('typed-Course');
  expectPublic(n(editor,'text','Course'),'Course entered in public form');
  adb(['shell','input','keyevent','4']);pause();editor=shot('ready-to-save');
  click(editor,'text','Save');created=true;day=shot('saved-Day-Jan-1');
  m=toMonth(day);expectPublic(displayedMonth(m)==='2027-01','first Month January 2027');
  m=pageTo(m,'2030-01',36);
  for(const iso of ['2030-01-01','2030-01-02','2030-01-03']){
    day=openDate(m,iso);const d=details(day,iso);
    if(iso!=='2030-01-03'){
      click(d,'content-desc','Back');day=shot(`returned-Day-${iso}`);
      m=toMonth(day);expectPublic(displayedMonth(m)==='2030-01','Month remains January 2030');
    }else current=d;
  }
  console.log(`${id}: PASS: January 2030 still has Jan 1/2/3 starts at 09:00, Every day without a finite end`);
}catch(e){console.log(`${id}: ${e instanceof ProductMismatch?'FAIL':e instanceof SetupIncomplete?'SETUP_INCOMPLETE':'ENVIRONMENT_ERROR'} ${e.message}`);
  process.exitCode=e instanceof ProductMismatch?1:e instanceof SetupIncomplete?4:2;
}finally{try{cleanup();}catch(e){console.log(`${id}: CLEANUP_FAILURE ${e.message}`);process.exitCode=1;}}
