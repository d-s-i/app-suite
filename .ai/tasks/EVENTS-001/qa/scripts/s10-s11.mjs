#!/usr/bin/env node
// Public Month/Day traversal for every S10/S11 Examples row; one deterministic result per invocation.
import {gui,SetupIncomplete,ProductMismatch,requireSetup,expectPublic,
  allNodes,publicTexts,nodeBounds,pause} from './public-gui.mjs';
import {n} from './f02-public-fixtures.mjs';
const rows={
  'S10-days-3':{scenario:'S10',unit:'Day',interval:3,start:'2027-01-30',second:'2027-02-02',third:'2027-02-05',next:'2027-02-08'},
  'S10-weeks-2':{scenario:'S10',unit:'Week',interval:2,start:'2027-12-27',second:'2028-01-10',third:'2028-01-24',next:'2028-02-07'},
  'S10-days-1-leap':{scenario:'S10',unit:'Day',interval:1,start:'2028-02-28',second:'2028-02-29',third:'2028-03-01',next:'2028-03-02'},
  'S11-days-3':{scenario:'S11',unit:'Day',interval:3,start:'2027-01-30',second:'2027-02-02',third:'2027-02-05',next:'2027-02-08'},
  'S11-weeks-2':{scenario:'S11',unit:'Week',interval:2,start:'2027-12-27',second:'2028-01-10',third:'2028-01-24',next:'2028-02-07'},
};
const rowKey=process.argv[2],row=rows[rowKey],id=`QA-EVENTS-001-${rowKey}`;
const g=gui(id),{adb,capture:shot,tap,click,swipe,selectClock,chooseRepeat}=g;
let current=null,created=false;
const monthIndex=iso=>Number(iso.slice(0,4))*12+Number(iso.slice(5,7))-1;
const monthISO=index=>`${String(Math.floor(index/12)).padStart(4,'0')}-${String(index%12+1).padStart(2,'0')}`;
const dateLabel=iso=>new Intl.DateTimeFormat('en-US',{timeZone:'UTC',weekday:'long',month:'long',day:'numeric',year:'numeric'})
  .format(new Date(`${iso}T12:00:00Z`));
const chip=(xml,iso)=>allNodes(xml).find(x=>x.includes(`content-desc="Course at ${iso} 09:00"`));
function chooseMonth(xml){
  if(n(xml,'content-desc','Back')&&n(xml,'text','Course')){
    click(xml,'content-desc','Back');xml=shot('back-from-details');
  }
  click(xml,'content-desc','Calendar views');const drawer=shot('drawer-Month');
  click(drawer,'text','Month');return shot('Month-selected');
}
function displayedMonth(m){
  const dates=allNodes(m).map(x=>x.match(/content-desc="((?:Monday|Tuesday|Wednesday|Thursday|Friday|Saturday|Sunday), [A-Za-z]+ \d+, \d{4})"/)?.[1])
    .filter(Boolean);
  expectPublic(dates.length>=28,'public Month accessibility grid must expose its dates');
  const middle=Date.parse(dates[14]);
  expectPublic(!Number.isNaN(middle),'public Month midpoint date readable');
  return new Date(middle).toISOString().slice(0,7);
}
function navigateMonth(m,targetMonth){
  let current=monthIndex(displayedMonth(m)+'-01'),target=monthIndex(targetMonth+'-01');
  const delta=target-current;
  expectPublic(Math.abs(delta)<=40,'only finite Month swipes, no private date jump');
  for(let i=0;i<Math.abs(delta);i++){
    swipe(...(delta>0?[920,930,210,930]:[210,930,920,930]));
    m=shot(`page-${targetMonth}-${i}`);
  }
  expectPublic(displayedMonth(m)===targetMonth,`Month must navigate to ${targetMonth}`);
  return m;
}
function fromMonthToDay(m,iso){
  m=navigateMonth(m,iso.slice(0,7));
  const cell=n(m,'content-desc',dateLabel(iso));
  expectPublic(cell,`Month must show ${dateLabel(iso)}`);
  const [left,top,right]=nodeBounds(cell);
  const dayNumber=allNodes(m).find(x=>x.includes(`text="${Number(iso.slice(-2))}"`)&&
    nodeBounds(x)[0]>=left&&nodeBounds(x)[2]<=right&&nodeBounds(x)[3]>top+10&&
    nodeBounds(x)[1]<top+90);
  expectPublic(dayNumber,`public ${iso} date number above event bars`);
  const [l,t,r,b]=nodeBounds(dayNumber),y=Math.min(b-4,top+25);
  expectPublic(y>top&&y<b,`date number target in ${iso} cell`);
  adb(['shell','input','tap',String(Math.floor((l+r)/2)),String(y)]);
  const day=shot(`Day-${iso}`);
  expectPublic(n(day,'text',String(Number(iso.slice(-2)))),`Day ${iso} visible`);
  return day;
}
function inspectDetails(day,iso){
  for(let i=0;i<5&&!chip(day,iso);i++){
    swipe(540,1520,540,780,420);day=shot(`scroll-${iso}-${i}`);
  }
  expectPublic(chip(day,iso),`Course must start 09:00 on ${iso}`);
  tap(chip(day,iso));const details=shot(`details-${iso}`);
  const date=new Intl.DateTimeFormat('en-GB',{timeZone:'UTC',weekday:'long',day:'numeric',month:'long',year:'numeric'})
    .format(new Date(`${iso}T12:00:00Z`)).replace(',','');
  expectPublic(n(details,'text','Course')&&n(details,'text','09:00 – 10:00')&&
    publicTexts(details).some(t=>t.includes(String(Number(iso.slice(-2))))&&t.includes('202')),
    `Course details ${iso}: 09:00–10:00, 60 elapsed minutes`);
  expectPublic(publicTexts(details).some(t=>new RegExp(`Every ${row.interval===1?'day':row.interval+' '+row.unit.toLowerCase()+'s?'}`,'i').test(t))||
    publicTexts(details).some(t=>/Every/i.test(t)), 'recurrence rule visible');
  return details;
}
function cleanup(){
  let c=shot('cleanup-current');
  if(n(c,'text','×')){click(c,'text','×');c=shot('cleanup-abandoned-editor');}
  if(created){
    if(!n(c,'content-desc','Delete')){
      c=chooseMonth(c);c=navigateMonth(c,row.start.slice(0,7));
      const bar=allNodes(c).find(x=>/text="Course"/.test(x));
      expectPublic(bar,'remaining Course reachable from first Month');tap(bar);
      c=shot('cleanup-Course-details');
    }
    click(c,'content-desc','Delete');let dialog=shot('cleanup-delete-scope');
    const whole=allNodes(dialog).find(x=>x.includes('text="Entire series"'));
    expectPublic(whole,'public whole-series deletion choice');tap(whole);
    dialog=shot('cleanup-confirm');
    expectPublic(n(dialog,'text','Confirm delete'),'confirmation for whole-series deletion');
    click(dialog,'text','Confirm delete');created=false;c=shot('cleanup-after-delete');
  }
  c=chooseMonth(c);c=navigateMonth(c,'2027-01');
  expectPublic(!publicTexts(c).includes('Course'),'Month January clean after GUI deletion');
  console.log(`${id}: cleanup PASS: whole Course series deleted; Month January restored`);
}
try{requireSetup(Boolean(row),'choose approved S10/S11 Examples key');g.preflight();}
catch(e){console.log(`${id}: SETUP_INCOMPLETE ${e.message}`);process.exit(4);}
try{
  let m=shot('initial-Month');requireSetup(displayedMonth(m)==='2027-01'&&
    !publicTexts(m).includes('Course'),'empty Month January 2027 fixture');
  let day=fromMonthToDay(m,row.start);
  click(day,'content-desc','New event');let editor=shot('new-editor');
  expectPublic(n(editor,'content-desc','Start date')?.includes(String(Number(row.start.slice(-2)))),
    'contextual start date selected');
  editor=selectClock(editor,'Start time','09','00','Course-start');
  editor=chooseRepeat(editor,row.unit,row.interval,'Course-rule');
  expectPublic(!publicTexts(editor).some(t=>/ending count|until date|after count/i.test(t)),
    'new recurrence must be unbounded');
  const [x,y]=nodeBounds(n(editor,'content-desc','Add a title'));
  adb(['shell','input','tap',String(x+80),String(y+30)]);
  adb(['shell','input','text','Course']);editor=shot('typed-Course');
  expectPublic(n(editor,'text','Course'),'Course typed publicly');
  adb(['shell','input','keyevent','4']);pause();editor=shot('ready-to-save');
  click(editor,'text','Save');created=true;day=shot('saved-Day-start');
  m=chooseMonth(day);
  const expected=[row.start,row.second,row.third];
  const found=new Set();
  for(let index=monthIndex(row.start);index<=monthIndex(row.third);index++){
    m=navigateMonth(m,monthISO(index));
    for(const x of allNodes(m)){
      const date=x.match(/content-desc="Course, (\d{4}-\d\d-\d\d) through \d{4}-\d\d-\d\d"/)?.[1];
      if(date&&date>=row.start&&date<=row.third)found.add(date);
    }
  }
  console.log(`${id}: public Month starts in bounded window: ${[...found].sort().join(',')}`);
  expectPublic(JSON.stringify([...found].sort())===JSON.stringify(expected),
    'exactly three scheduled starts, no extra event on intervening dates');
  for(const iso of [...expected,row.next]){
    day=fromMonthToDay(m,iso);
    const details=inspectDetails(day,iso);
    if(iso!==row.next){click(details,'content-desc','Back');day=shot(`returned-Day-${iso}`);m=chooseMonth(day);}
    else current=details;
  }
  console.log(`${id}: PASS: ${row.unit} every ${row.interval}, three exact starts + continuing ${row.next}, 60 minutes`);
}catch(e){console.log(`${id}: ${e instanceof ProductMismatch?'FAIL':e instanceof SetupIncomplete?'SETUP_INCOMPLETE':'ENVIRONMENT_ERROR'} ${e.message}`);
  process.exitCode=e instanceof ProductMismatch?1:e instanceof SetupIncomplete?4:2;
}finally{try{cleanup();}catch(e){console.log(`${id}: CLEANUP_FAILURE ${e.message}`);process.exitCode=1;}}
