#!/usr/bin/env node
// S17 Examples and S18: free ordinal-weekday recurrence using public Calendar and Settings only.
import {gui,SetupIncomplete,ProductMismatch,requireSetup,expectPublic,
  allNodes,publicTexts,nodeBounds,pause} from './public-gui.mjs';
import {n} from './f02-public-fixtures.mjs';
import {displayedMonth,navigateMonth,isoMonth,monthIndex,monthStarts,showMonth} from './month-public.mjs';
const rows={
  'first-Monday':{ordinal:'First',weekday:'Monday',interval:1,lower:'2027-01-20',starts:['2027-02-01','2027-03-01','2027-04-05']},
  'first-Monday-every2':{ordinal:'First',weekday:'Monday',interval:2,lower:'2027-01-20',starts:['2027-02-01','2027-04-05','2027-06-07']},
  'second-Tuesday':{ordinal:'Second',weekday:'Tuesday',interval:1,lower:'2027-01-01',starts:['2027-01-12','2027-02-09','2027-03-09']},
  'third-Thursday':{ordinal:'Third',weekday:'Thursday',interval:1,lower:'2027-01-01',starts:['2027-01-21','2027-02-18','2027-03-18']},
  'fourth-Monday':{ordinal:'Fourth',weekday:'Monday',interval:1,lower:'2027-02-01',starts:['2027-02-22','2027-03-22','2027-04-26']},
  'fifth-Monday':{ordinal:'Fifth',weekday:'Monday',interval:1,lower:'2027-02-01',starts:['2027-02-22','2027-03-29','2027-04-26']},
  'last-Friday':{ordinal:'Last',weekday:'Friday',interval:1,lower:'2027-01-01',starts:['2027-01-29','2027-02-26','2027-03-26']},
  's18':{ordinal:'First',weekday:'Monday',interval:2,lower:'2027-01-20',starts:['2027-02-01','2027-04-05','2027-06-07']},
};
const key=process.argv[2],row=rows[key],id=`QA-EVENTS-001-${key==='s18'?'S18':`S17-${key}`}`;
const g=gui(id),{adb,capture:shot,tap,click,swipe}=g;
let saved=false;
const ranks=['First','Second','Third','Fourth','Fifth','Last'];
const weekdays=['Monday','Tuesday','Wednesday','Thursday','Friday','Saturday','Sunday'];
const bar=(m,iso)=>allNodes(m).find(x=>x.includes(`content-desc="Course, ${iso} through ${iso}"`));
function centered(popup,options){
  const list=allNodes(popup).find(x=>x.includes('scrollable="true"'));
  expectPublic(list,'public choice popup has scrollable options');
  const [l,t,r,b]=nodeBounds(list),center=(t+b)/2;
  const nodes=allNodes(popup).filter(x=>options.some(o=>x.includes(`text="${o}"`)))
    .filter(x=>{const [a,y,c,z]=nodeBounds(x);return y>=t&&z<=b;});
  expectPublic(nodes.length>0,'choice list includes a visible option');
  return nodes.reduce((a,x)=>Math.abs((nodeBounds(x)[1]+nodeBounds(x)[3])/2-center)<
    Math.abs((nodeBounds(a)[1]+nodeBounds(a)[3])/2-center)?x:a)
    .match(/text="([^"]+)"/)?.[1];
}
function selectChoice(editor,from,target,options,label){
  expectPublic(n(editor,'text',from),`${label} default ${from} visible`);
  click(editor,'text',from);let p=shot(`${label}-initial-popup`);
  expectPublic(n(p,'text','Cancel')&&n(p,'text','Select')&&centered(p,options)===from,
    `${label} popup opens centered on ${from}`);
  const list=allNodes(p).find(x=>x.includes('scrollable="true"'));
  const [l,t,r,b]=nodeBounds(list),up=options.indexOf(from)<options.length-1;
  swipe(540,up?b-80:t+80,540,up?t+80:b-80,550);
  p=shot(`${label}-scrolled-pending`);
  expectPublic(centered(p,options)!==from,`${label} pending choice changed on scroll`);
  click(p,'text','Cancel');editor=shot(`${label}-cancelled`);
  expectPublic(n(editor,'text',from),`${label} Cancel preserves ${from}`);
  click(editor,'text',from);p=shot(`${label}-reopened`);
  for(let i=0;i<10&&!n(p,'text',target);i++){
    const current=centered(p,options),higher=options.indexOf(target)>options.indexOf(current);
    swipe(540,higher?b-80:t+80,540,higher?t+80:b-80,550);
    p=shot(`${label}-to-${target}-${i}`);
  }
  expectPublic(n(p,'text',target),`${label} ${target} offered publicly`);
  click(p,'text',target);editor=shot(`${label}-selected-${target}`);
  expectPublic(n(editor,'text',target)&&!n(editor,'text','Select'),
    `${label} direct tap applies ${target} and closes popup`);
  return editor;
}
function inlineGlide(editor,from,options,label){
  const node=n(editor,'text',from);expectPublic(node,`${label} inline value visible`);
  const [l,t,r,b]=nodeBounds(node),x=Math.floor((l+r)/2),center=Math.floor((t+b)/2);
  const up=options.indexOf(from)<options.length-1;
  swipe(x,up?center+60:center-60,x,up?center-60:center+60,610);
  editor=shot(`${label}-inline-glide`);
  const changed=options.find(o=>o!==from&&n(editor,'text',o));
  expectPublic(changed&&!n(editor,'text','Select'),
    `${label} glides inline without opening popup`);
  // Restore only through public tap popup; no test-only Compose tags or draft writes.
  click(editor,'text',changed);let p=shot(`${label}-restore-popup`);
  const list=allNodes(p).find(x=>x.includes('scrollable="true"'));
  const [a,y,c,z]=nodeBounds(list);
  for(let i=0;i<10&&!n(p,'text',from);i++){
    const current=centered(p,options),higher=options.indexOf(from)>options.indexOf(current);
    swipe(540,higher?z-80:y+80,540,higher?y+80:z-80,550);
    p=shot(`${label}-restore-scroll-${i}`);
  }
  expectPublic(n(p,'text',from),`${label} original value reachable`);
  click(p,'text',from);editor=shot(`${label}-inline-restored`);
  expectPublic(n(editor,'text',from),`${label} initial value restored`);
  return editor;
}
function cleanup(){
  let c=shot('cleanup-current');
  if(n(c,'text','Select')&&n(c,'text','Cancel')){click(c,'text','Cancel');c=shot('cleanup-cancel-popup');}
  if(n(c,'text','×')){click(c,'text','×');c=shot('cleanup-abandon-editor');}
  if(saved){
    if(!n(c,'content-desc','Delete')){
      c=showMonth(g,c);c=navigateMonth(g,c,row.starts[0].slice(0,7),'cleanup-first',15);
      expectPublic(bar(c,row.starts[0]),'first Course bar for public deletion');tap(bar(c,row.starts[0]));
      c=shot('cleanup-Course-details');
    }
    click(c,'content-desc','Delete');let p=shot('cleanup-delete-scope');
    const whole=allNodes(p).find(x=>x.includes('text="Entire series"'));
    expectPublic(whole,'public whole-series deletion scope');tap(whole);
    p=shot('cleanup-confirm');expectPublic(n(p,'text','Confirm delete'),'final confirmation visible');
    click(p,'text','Confirm delete');saved=false;c=shot('cleanup-after-delete');
  }
  c=showMonth(g,c);c=navigateMonth(g,c,'2027-01','cleanup-origin',15);
  expectPublic(!publicTexts(c).includes('Course'),'Month January empty after public cleanup');
  console.log(`${id}: cleanup PASS: Entire series deleted and Month January restored`);
}
try{requireSetup(Boolean(row),'choose approved S17 Examples or s18');g.preflight();}
catch(e){console.log(`${id}: SETUP_INCOMPLETE ${e.message}`);process.exit(4);}
try{
  let m=shot('initial-Month');requireSetup(displayedMonth(m)==='2027-01'&&
    !publicTexts(m).includes('Course'),'empty Month January starting state');
  m=navigateMonth(g,m,row.lower.slice(0,7),'lower-month',15);
  click(m,'content-desc','New event');let editor=shot('new-editor');
  const start=n(editor,'content-desc','Start date');expectPublic(start,'public start date available');
  if(!start.includes(`${Number(row.lower.slice(-2))} `)){
    click(editor,'content-desc','Start date');let p=shot('start-date-picker');
    const month=new Intl.DateTimeFormat('en-US',{timeZone:'UTC',month:'long'})
      .format(new Date(`${row.lower}T12:00:00Z`));
    const label=`${row.lower.slice(-2)} ${month} ${row.lower.slice(0,4)}`;
    expectPublic(n(p,'content-desc',label),`lower date ${label} offered in picker`);
    tap(n(p,'content-desc',label));click(p,'text','OK');pause();editor=shot('lower-bound-selected');
  }
  expectPublic(n(editor,'content-desc','Start date')?.includes(`${Number(row.lower.slice(-2))} `),
    'lower-bound date selected publicly');
  const [a,b,c,d]=nodeBounds(n(editor,'content-desc','All day'));
  adb(['shell','input','tap',String(c-60),String(Math.floor((b+d)/2))]);
  editor=shot('all-day-enabled');
  expectPublic(!n(editor,'content-desc','Start time'),'all-day Course');
  click(editor,'text','Does not repeat');editor=shot('repeat-activated');
  click(editor,'text','Day');let p=shot('unit-popup');
  click(p,'text','Month');editor=shot('monthly-controls');
  expectPublic(n(editor,'text','Month')&&n(editor,'text','On')&&n(editor,'text','Day'),
    'monthly rule exposes free pattern');
  click(editor,'text','Day');p=shot('pattern-popup');
  expectPublic(centered(p,['Day','Weekday'])==='Day','pattern popup centered on Day');
  click(p,'text','Weekday');editor=shot('weekday-controls');
  expectPublic(n(editor,'text','First')&&n(editor,'text','Weekday'),
    'ordinal and weekday inline controls visible');
  editor=inlineGlide(editor,'Weekday',['Day','Weekday'],'pattern');
  const defaultWeekday=new Intl.DateTimeFormat('en-US',{timeZone:'UTC',weekday:'long'})
    .format(new Date(`${row.lower}T12:00:00Z`));
  expectPublic(n(editor,'text','First')&&n(editor,'text',defaultWeekday),
    'pattern glide restores default ordinal and lower-bound weekday');
  editor=inlineGlide(editor,'First',ranks,'ordinal');
  editor=inlineGlide(editor,defaultWeekday,weekdays,'weekday');
  if(row.interval!==1){
    const input=allNodes(editor).find(x=>x.includes('class="android.widget.EditText"')&&
      x.includes('text="1"')&&nodeBounds(x)[1]>1000&&nodeBounds(x)[1]<1300);
    expectPublic(input,'public monthly numeric interval input');tap(input);
    adb(['shell','input','keyevent','KEYCODE_MOVE_END']);
    adb(['shell','input','keyevent','KEYCODE_DEL']);
    adb(['shell','input','text',String(row.interval)]);editor=shot('typed-month-interval');
    expectPublic(allNodes(editor).some(x=>x.includes('class="android.widget.EditText"')&&
      x.includes(`text="${row.interval}"`)),`interval ${row.interval} typed`);
    adb(['shell','input','keyevent','4']);pause();editor=shot('interval-keyboard-closed');
  }
  editor=selectChoice(editor,'First',row.ordinal,ranks,'ordinal');
  editor=selectChoice(editor,defaultWeekday,row.weekday,weekdays,'weekday');
  expectPublic(!publicTexts(editor).some(x=>/after count|until|ending date/i.test(x)),
    'no ending selector on new monthly rule');
  const [tx,ty]=nodeBounds(n(editor,'content-desc','Add a title'));
  adb(['shell','input','tap',String(tx+80),String(ty+30)]);
  adb(['shell','input','text','Course']);editor=shot('typed-Course');
  adb(['shell','input','keyevent','4']);pause();editor=shot('ready-to-save');
  click(editor,'text','Save');saved=true;m=shot('returned-originating-Month');
  expectPublic(displayedMonth(m)===row.starts[0].slice(0,7)&&bar(m,row.starts[0]),
    'Save returns on first matching monthly occurrence');
  const found=new Set(),first=monthIndex(row.lower),last=monthIndex(row.starts[2]);
  for(let k=first;k<=last;k++){
    m=navigateMonth(g,m,isoMonth(k),'observation',15);
    for(const iso of monthStarts(m,'Course',row.lower,row.starts[2]))found.add(iso);
  }
  console.log(`${id}: observed bounded Month starts ${[...found].sort().join(',')}`);
  expectPublic(JSON.stringify([...found].sort())===JSON.stringify(row.starts),
    'exactly three ordinal weekday starts in inclusive window, no extra starts');
  if(key==='s18')expectPublic(![...found].some(iso=>iso<='2027-01-31'),
    'S18 skips rest of January and anchors in February');
  for(const iso of row.starts){
    m=navigateMonth(g,m,iso.slice(0,7),'details-month',15);
    expectPublic(bar(m,iso),`Course ${iso} public bar openable`);tap(bar(m,iso));
    const details=shot(`details-${iso}`);
    expectPublic(n(details,'text','Course')&&n(details,'text','All day')&&
      publicTexts(details).some(t=>new RegExp(`${row.ordinal} ${row.weekday}`,'i').test(t)),
      `saved rule still requests ${row.ordinal} ${row.weekday} on ${iso}`);
    if(iso!==row.starts[2]){click(details,'content-desc','Back');m=shot(`returned-Month-${iso}`);}
  }
  console.log(`${id}: PASS: every ${row.interval} months, ${row.ordinal} ${row.weekday}, exact starts and saved rule`);
}catch(e){console.log(`${id}: ${e instanceof ProductMismatch?'FAIL':e instanceof SetupIncomplete?'SETUP_INCOMPLETE':'ENVIRONMENT_ERROR'} ${e.message}`);
  process.exitCode=e instanceof ProductMismatch?1:e instanceof SetupIncomplete?4:2;
}finally{try{cleanup();}catch(e){console.log(`${id}: CLEANUP_FAILURE ${e.message}`);process.exitCode=1;}}
