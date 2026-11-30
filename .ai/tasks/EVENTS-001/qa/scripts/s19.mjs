#!/usr/bin/env node
// S19: public monthly day-31 rule clamps and resumes without a newly selected ending.
import {gui,SetupIncomplete,ProductMismatch,requireSetup,expectPublic,
  allNodes,publicTexts,nodeBounds,pause} from './public-gui.mjs';
import {n} from './f02-public-fixtures.mjs';
const id='QA-EVENTS-001-S19',g=gui(id);
const {adb,capture:shot,tap,click,swipe}=g;
let saved=false,current=null;
const dates=['2027-01-31','2027-02-28','2027-03-31','2027-04-30','2027-05-31','2027-06-30'];
function displayedMonth(m){
  const c=allNodes(m).map(x=>x.match(/content-desc="((?:Monday|Tuesday|Wednesday|Thursday|Friday|Saturday|Sunday), [A-Za-z]+ \d+, \d{4})"/)?.[1]).filter(Boolean);
  expectPublic(c.length>=28,'public Month grid with dates');
  return new Date(Date.parse(c[14])).toISOString().slice(0,7);
}
function month(xml){
  if(n(xml,'content-desc','Back')&&n(xml,'text','Course')){
    click(xml,'content-desc','Back');xml=shot('back-from-details');
  }
  click(xml,'content-desc','Calendar views');const d=shot('drawer-Month');
  click(d,'text','Month');return shot('selected-Month');
}
function toMonth(m,target){
  const i=iso=>Number(iso.slice(0,4))*12+Number(iso.slice(5,7))-1;
  let delta=i(target)-i(displayedMonth(m));
  expectPublic(Math.abs(delta)<=8,'finite Month navigation Jan–Jun 2027');
  for(let j=0;j<Math.abs(delta);j++){
    swipe(...(delta>0?[920,930,210,930]:[210,930,920,930]));
    m=shot(`${target}-page-${j}`);
  }
  expectPublic(displayedMonth(m)===target,`Month ${target} via public swipes`);
  return m;
}
function openDate(monthXml,iso){
  const label=new Intl.DateTimeFormat('en-US',{timeZone:'UTC',weekday:'long',month:'long',day:'numeric',year:'numeric'})
    .format(new Date(`${iso}T12:00:00Z`));
  const cell=n(monthXml,'content-desc',label);
  expectPublic(cell,`${label} public Month cell`);
  const [l,t,r]=nodeBounds(cell);
  const digit=allNodes(monthXml).find(x=>x.includes(`text="${Number(iso.slice(-2))}"`)&&
    nodeBounds(x)[0]>=l&&nodeBounds(x)[2]<=r&&nodeBounds(x)[3]>t+10&&nodeBounds(x)[1]<t+90);
  expectPublic(digit,`${label} date number visible`);
  const [a,b,c,d]=nodeBounds(digit),y=Math.min(d-4,t+25);
  adb(['shell','input','tap',String(Math.floor((a+c)/2)),String(y)]);
  const day=shot(`Day-${iso}`);
  expectPublic(n(day,'text',String(Number(iso.slice(-2)))),`Day ${iso}`);return day;
}
function cleanup(){
  let c=shot('cleanup-current');
  if(n(c,'text','Select')&&n(c,'text','Cancel')){click(c,'text','Cancel');c=shot('cleanup-cancel-popup');}
  if(n(c,'text','×')){click(c,'text','×');c=shot('cleanup-abandoned-editor');}
  if(saved){
    if(!n(c,'content-desc','Delete')){
      c=month(c);c=toMonth(c,'2027-01');
      const bar=allNodes(c).find(x=>/text="Course"/.test(x));
      expectPublic(bar,'Course January bar for public deletion');tap(bar);
      c=shot('cleanup-Course-details');
    }
    click(c,'content-desc','Delete');let p=shot('cleanup-delete-scope');
    const whole=allNodes(p).find(x=>x.includes('text="Entire series"'));
    expectPublic(whole,'public Entire series scope');tap(whole);
    p=shot('cleanup-confirm');
    expectPublic(n(p,'text','Confirm delete'),'whole-series final confirmation');
    click(p,'text','Confirm delete');saved=false;c=shot('cleanup-after-delete');
  }
  c=month(c);c=toMonth(c,'2027-01');
  expectPublic(!publicTexts(c).includes('Course'),'Month January empty after public series deletion');
  console.log(`${id}: cleanup PASS: whole Course series deleted and Month January restored`);
}
try{g.preflight();}catch(e){console.log(`${id}: SETUP_INCOMPLETE ${e.message}`);process.exit(4);}
try{
  let m=shot('initial-Month');requireSetup(displayedMonth(m)==='2027-01'&&
    !publicTexts(m).includes('Course'),'empty Month January 2027');
  const day=openDate(m,'2027-01-30');
  click(day,'content-desc','New event');let editor=shot('initial-editor');
  const [l,t,r,b]=nodeBounds(n(editor,'content-desc','All day'));
  adb(['shell','input','tap',String(r-60),String(Math.floor((t+b)/2))]);
  editor=shot('all-day-enabled');
  expectPublic(n(editor,'content-desc','Start date')?.includes('30 January')&&
    !n(editor,'content-desc','Start time'),'all-day lower bound January 30');
  click(editor,'text','Does not repeat');editor=shot('daily-repeat');
  click(editor,'text','Day');let popup=shot('unit-popup');
  expectPublic(n(popup,'text','Month')&&n(popup,'text','Select'),
    'unit popup offers calendar Month');
  click(popup,'text','Month');editor=shot('monthly-controls');
  expectPublic(n(editor,'text','Every')&&n(editor,'text','Month')&&n(editor,'text','On')&&
    n(editor,'text','Day')&&n(editor,'text','30'),
    'free monthly rule initially On Day 30');
  click(editor,'text','30');popup=shot('target-day-popup');
  expectPublic(n(popup,'text','Select')&&n(popup,'text','30'),
    'numbered-day popup centered on day 30');
  const list=allNodes(popup).find(x=>x.includes('scrollable="true"'));
  const [a,y,c,z]=nodeBounds(list);
  swipe(540,z-80,540,y+80,500);popup=shot('target-day-scrolled-to-31');
  expectPublic(n(popup,'text','31'),'day 31 offered even if lower bound is 30');
  click(popup,'text','31');editor=shot('monthly-Day-31');
  expectPublic(n(editor,'text','31')&&!publicTexts(editor).some(x=>/ending count|after count|until/i.test(x)),
    'requested rule remains day 31 with no new-series ending choice');
  const [tx,ty]=nodeBounds(n(editor,'content-desc','Add a title'));
  adb(['shell','input','tap',String(tx+80),String(ty+30)]);
  adb(['shell','input','text','Course']);editor=shot('typed-Course');
  expectPublic(n(editor,'text','Course'),'title entered publicly');
  adb(['shell','input','keyevent','4']);pause();editor=shot('ready-to-save');
  click(editor,'text','Save');saved=true;current=shot('saved-Day-first-Jan-31');
  expectPublic(n(current,'text','31')&&n(current,'text','January'),
    'Save returns to first matching occurrence January 31');
  m=month(current);
  const observed=new Set();
  for(let monthNumber=1;monthNumber<=6;monthNumber++){
    const label=`2027-${String(monthNumber).padStart(2,'0')}`;
    m=toMonth(m,label);
    for(const x of allNodes(m)){
      const iso=x.match(/content-desc="Course, (\d{4}-\d\d-\d\d) through \d{4}-\d\d-\d\d"/)?.[1];
      if(iso&&iso>='2027-01-30'&&iso<='2027-06-30')observed.add(iso);
    }
  }
  console.log(`${id}: public Month starts Jan30–Jun30: ${[...observed].sort().join(',')}`);
  expectPublic(JSON.stringify([...observed].sort())===JSON.stringify(dates),
    'day 31 clamps Feb/Apr/Jun but returns to March/May 31, exactly six starts');
  for(const iso of ['2027-02-28','2027-03-31','2027-04-30','2027-05-31','2027-06-30']){
    m=toMonth(m,iso.slice(0,7));
    const bar=allNodes(m).find(x=>x.includes(`content-desc="Course, ${iso} through ${iso}"`));
    expectPublic(bar,`clamped monthly bar ${iso} visible`);
    tap(bar);const details=shot(`details-${iso}`);
    expectPublic(n(details,'text','Course')&&
      publicTexts(details).some(x=>/day 31/i.test(x)),
      `saved rule still requests day 31 after ${iso}`);
    if(iso!=='2027-06-30'){
      click(details,'content-desc','Back');m=shot(`returned-Month-${iso}`);
    }else current=details;
  }
  console.log(`${id}: PASS: Jan31 Feb28 Mar31 Apr30 May31 Jun30, saved monthly target day 31, unbounded`);
}catch(e){console.log(`${id}: ${e instanceof ProductMismatch?'FAIL':e instanceof SetupIncomplete?'SETUP_INCOMPLETE':'ENVIRONMENT_ERROR'} ${e.message}`);
  process.exitCode=e instanceof ProductMismatch?1:e instanceof SetupIncomplete?4:2;
}finally{try{cleanup();}catch(e){console.log(`${id}: CLEANUP_FAILURE ${e.message}`);process.exitCode=1;}}
