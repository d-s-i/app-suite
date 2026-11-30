#!/usr/bin/env node
// S50: three-date recurring ranges, checked through the public Month/Day GUI only.
import {gui,SetupIncomplete,ProductMismatch,requireSetup,expectPublic,
  allNodes,publicTexts,nodeBounds,pause} from './public-gui.mjs';
import {n} from './f02-public-fixtures.mjs';
import {displayedMonth,navigateMonth,monthIndex,isoMonth,dateLabel,tapMonthDate,showMonth} from './month-public.mjs';
const id='QA-EVENTS-001-S50',g=gui(id),{adb,capture:shot,tap,click}=g;
const ranges=[['2027-02-01','2027-02-03','2027-02-04'],
  ['2027-04-05','2027-04-07','2027-04-08'],
  ['2027-06-07','2027-06-09','2027-06-10'],
  ['2027-08-02','2027-08-04','2027-08-05']];
let saved=false;
const bar=(xml,first,last)=>allNodes(xml).find(x=>
  x.includes(`content-desc="Course, ${first} through ${last}"`));
const allBars=xml=>allNodes(xml).map(x=>x.match(/content-desc="Course, (\d{4}-\d\d-\d\d) through (\d{4}-\d\d-\d\d)"/)?.slice(1))
  .filter(Boolean);
function cleanup(){
  let c=shot('cleanup-current');
  if(n(c,'text','Select')&&n(c,'text','Cancel')){click(c,'text','Cancel');c=shot('cleanup-cancel-popup');}
  if(n(c,'text','×')){click(c,'text','×');c=shot('cleanup-abandon-editor');}
  if(saved){
    if(!n(c,'content-desc','Delete')){
      c=showMonth(g,c);c=navigateMonth(g,c,'2027-02','cleanup-first',12);
      const first=bar(c,'2027-02-01','2027-02-03');
      expectPublic(first,'first Course span reachable for GUI deletion');tap(first);
      c=shot('cleanup-Course-details');
    }
    click(c,'content-desc','Delete');let p=shot('cleanup-delete-scope');
    const whole=allNodes(p).find(x=>x.includes('text="Entire series"'));
    expectPublic(whole,'public entire-series choice');tap(whole);
    p=shot('cleanup-confirm');expectPublic(n(p,'text','Confirm delete'),'public confirmation');
    click(p,'text','Confirm delete');saved=false;c=shot('cleanup-after-delete');
  }
  c=showMonth(g,c);c=navigateMonth(g,c,'2027-01','cleanup-origin',12);
  expectPublic(!publicTexts(c).includes('Course'),'Month January empty after GUI deletion');
  console.log(`${id}: cleanup PASS: series deleted and Month January restored`);
}
try{g.preflight();}catch(e){console.log(`${id}: SETUP_INCOMPLETE ${e.message}`);process.exit(4);}
try{
  let m=shot('initial-Month');requireSetup(displayedMonth(m)==='2027-01'&&
    !publicTexts(m).includes('Course'),'empty January 2027 Month');
  click(m,'content-desc','New event');let editor=shot('new-editor');
  expectPublic(n(editor,'content-desc','Start date')?.includes('20 January'),
    'public Month January + drafts lower-bound January 20');
  const [x,t,r,b]=nodeBounds(n(editor,'content-desc','All day'));
  adb(['shell','input','tap',String(r-60),String(Math.floor((t+b)/2))]);
  editor=shot('all-day-enabled');
  click(editor,'content-desc','End date');let picker=shot('end-date-picker');
  expectPublic(n(picker,'content-desc','22 January 2027'),'January 22 offered as inclusive end');
  tap(n(picker,'content-desc','22 January 2027'));click(picker,'text','OK');pause();
  editor=shot('three-date-draft');
  expectPublic(n(editor,'content-desc','End date')?.includes('22 January')&&
    !n(editor,'content-desc','End time'),'three-date all-day range with no hours');
  click(editor,'text','Does not repeat');editor=shot('repeat-activated');
  click(editor,'text','Day');picker=shot('unit-popup');
  click(picker,'text','Month');editor=shot('monthly-controls');
  click(editor,'text','Day');picker=shot('pattern-popup');
  click(picker,'text','Weekday');editor=shot('weekday-controls');
  expectPublic(n(editor,'text','First')&&n(editor,'text','Wednesday'),
    'monthly ordinal weekday controls default to first Wednesday');
  click(editor,'text','Wednesday');picker=shot('weekday-popup');
  click(picker,'text','Monday');editor=shot('first-Monday');
  const input=allNodes(editor).find(x=>x.includes('class="android.widget.EditText"')&&
    x.includes('text="1"')&&nodeBounds(x)[1]>1000&&nodeBounds(x)[1]<1300);
  expectPublic(input,'public numeric monthly interval');tap(input);
  adb(['shell','input','keyevent','KEYCODE_MOVE_END']);
  adb(['shell','input','keyevent','KEYCODE_DEL']);
  adb(['shell','input','text','2']);editor=shot('typed-every-two-months');
  expectPublic(allNodes(editor).some(x=>x.includes('class="android.widget.EditText"')&&
    x.includes('text="2"')),'two months typed in public numeric field');
  adb(['shell','input','keyevent','4']);pause();editor=shot('keyboard-closed');
  expectPublic(!publicTexts(editor).some(x=>/after count|until|ending date/i.test(x)),
    'no new series end selector');
  const [tx,ty]=nodeBounds(n(editor,'content-desc','Add a title'));
  adb(['shell','input','tap',String(tx+80),String(ty+30)]);
  adb(['shell','input','text','Course']);editor=shot('typed-Course');
  adb(['shell','input','keyevent','4']);pause();editor=shot('ready-to-save');
  click(editor,'text','Save');saved=true;m=shot('saved-Month');
  expectPublic(displayedMonth(m)==='2027-02'&&bar(m,...ranges[0].slice(0,2)),
    'first eligible February 1–3 span after January 20 lower bound');
  const starts=new Set();
  for(let k=monthIndex('2027-01');k<=monthIndex('2027-08');k++){
    const month=isoMonth(k);
    m=navigateMonth(g,m,month,'observation',12);
    for(const [first,last] of allBars(m)){
      if(first.slice(0,7)===month&&first>='2027-01-20'&&first<='2027-08-04'){
        starts.add(first);
        expectPublic(ranges.some(([a,b])=>a===first&&b===last),
          `no extra/shortened Course range ${first} through ${last}`);
      }
    }
  }
  console.log(`${id}: logical starts in bounded Month window: ${[...starts].sort().join(',')}`);
  expectPublic(JSON.stringify([...starts].sort())===JSON.stringify(ranges.map(x=>x[0])),
    'exactly four starts February–August, none January or intervening months');
  for(const [first,last,absent] of ranges){
    m=navigateMonth(g,m,first.slice(0,7),'range-month',12);
    const span=bar(m,first,last);
    expectPublic(span,`one Month weekly span covers ${first} through ${last}`);
    const [l,y,r,z]=nodeBounds(span);
    const cells=[first, new Date(Date.parse(`${first}T12:00:00Z`)+86400000).toISOString().slice(0,10),last];
    for(const iso of cells){
      const cell=n(m,'content-desc',dateLabel(iso));
      expectPublic(cell,`Month cell ${iso} accessible`);
      const [a,b,c,d]=nodeBounds(cell);
      expectPublic(l<c&&r>a&&y<d&&z>b,`one continuous bar intersects occupied ${iso} cell`);
    }
    const [ax,ay]=nodeBounds(n(m,'content-desc',dateLabel(absent)));
    expectPublic(r<=ax+2,`bar ends before unoccupied ${absent}`);
    const visibleTitles=allNodes(m).filter(x=>x.includes('text="Course"'));
    expectPublic(visibleTitles.length===1,`one visible title on ${first} weekly Month bar`);
    const [, , farRight]=nodeBounds(n(m,'content-desc',dateLabel(last)));
    adb(['shell','input','tap',String(Math.min(r-8,farRight-8)),String(Math.floor((y+z)/2))]);
    const details=shot(`far-end-details-${first}`);
    expectPublic(n(details,'text','Course')&&n(details,'text','All day')&&
      publicTexts(details).some(t=>/first Monday/i.test(t)),
      `far-end ${last} opens same Course with saved First Monday rule`);
    click(details,'content-desc','Back');m=shot(`returned-Month-${first}`);
    for(const [iso,present] of [...cells.map(x=>[x,true]),[absent,false]]){
      const day=tapMonthDate(g,m,iso);
      expectPublic(allNodes(day).some(x=>x.includes('Course'))===present,
        `Day ${iso} ${present?'contains':'excludes'} Course`);
      m=showMonth(g,day);m=navigateMonth(g,m,first.slice(0,7),`return-${iso}`,12);
    }
  }
  console.log(`${id}: PASS: four continuous three-date Month bars, far-end access, all included/absent Days, unbounded rule`);
}catch(e){console.log(`${id}: ${e instanceof ProductMismatch?'FAIL':e instanceof SetupIncomplete?'SETUP_INCOMPLETE':'ENVIRONMENT_ERROR'} ${e.message}`);
  process.exitCode=e instanceof ProductMismatch?1:e instanceof SetupIncomplete?4:2;
}finally{try{cleanup();}catch(e){console.log(`${id}: CLEANUP_FAILURE ${e.message}`);process.exitCode=1;}}
