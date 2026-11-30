#!/usr/bin/env node
// S16: one free numbered monthly pattern per run, created/observed/deleted through public Calendar GUI.
import {gui,SetupIncomplete,ProductMismatch,requireSetup,expectPublic,
  allNodes,publicTexts,nodeBounds,pause} from './public-gui.mjs';
import {n} from './f02-public-fixtures.mjs';
import {displayedMonth,navigateMonth,monthIndex,isoMonth,monthStarts,showMonth} from './month-public.mjs';
const rows={
  'jan31-2027':{interval:1,day:31,lower:'2027-01-30',starts:['2027-01-31','2027-02-28','2027-03-31']},
  'jan31-leap':{interval:1,day:31,lower:'2028-01-01',starts:['2028-01-31','2028-02-29','2028-03-31']},
  'day15-every3':{interval:3,day:15,lower:'2027-01-20',starts:['2027-02-15','2027-05-15','2027-08-15']},
  'day30-every2':{interval:2,day:30,lower:'2027-01-31',starts:['2027-02-28','2027-04-30','2027-06-30']},
  'day5':{interval:1,day:5,lower:'2027-01-20',starts:['2027-02-05','2027-03-05','2027-04-05']},
};
const key=process.argv[2],row=rows[key],id=`QA-EVENTS-001-S16-${key}`;
const g=gui(id),{adb,capture:shot,tap,click,swipe}=g;
let saved=false,current=null;
const dayNode=(editor,num)=>allNodes(editor).find(x=>x.includes('class="android.widget.TextView"')&&
  x.includes(`text="${num}"`)&&x.includes('bounds=')&&nodeBounds(x)[1]>1200);
const monthBar=(m,iso)=>allNodes(m).find(x=>x.includes(`content-desc="Course, ${iso} through ${iso}"`));
function selectedNumber(popup){
  const list=allNodes(popup).find(x=>x.includes('scrollable="true"'));
  expectPublic(list,'day-number popup scrollable');
  const [l,t,r,b]=nodeBounds(list),center=(t+b)/2;
  const options=allNodes(popup).filter(x=>/text="\d{1,2}"/.test(x))
    .filter(x=>{const [a,y,c,z]=nodeBounds(x);return y>=t&&z<=b;});
  expectPublic(options.length>0,'day popup visible options');
  const chosen=options.reduce((a,x)=>Math.abs((nodeBounds(x)[1]+nodeBounds(x)[3])/2-center)<
    Math.abs((nodeBounds(a)[1]+nodeBounds(a)[3])/2-center)?x:a);
  return Number(chosen.match(/text="(\d+)"/)?.[1]);
}
function setDay(editor,target,defaultDay){
  expectPublic(dayNode(editor,defaultDay),`initial numbered-day choice ${defaultDay}`);
  tap(dayNode(editor,defaultDay));let popup=shot('initial-day-popup');
  expectPublic(n(popup,'text','Cancel')&&n(popup,'text','Select')&&
    selectedNumber(popup)===defaultDay,'day popup must center saved initial day');
  const list=allNodes(popup).find(x=>x.includes('scrollable="true"'));
  const [l,t,r,b]=nodeBounds(list),up=target>defaultDay;
  swipe(540,up?b-80:t+80,540,up?t+80:b-80,550);
  popup=shot('day-popup-scrolled-pending');
  expectPublic(selectedNumber(popup)!==defaultDay,'scroll must change only pending day');
  click(popup,'text','Cancel');editor=shot('day-popup-cancelled');
  expectPublic(dayNode(editor,defaultDay),'Cancel must preserve inline default day');
  tap(dayNode(editor,defaultDay));popup=shot('day-popup-direct-target');
  for(let i=0;i<12&&!n(popup,'text',String(target));i++){
    const current=selectedNumber(popup),direction=target>current;
    swipe(540,direction?b-80:t+80,540,direction?t+80:b-80,550);
    popup=shot(`day-popup-to-${target}-${i}`);
  }
  expectPublic(n(popup,'text',String(target)),`requested day ${target} must be selectable`);
  click(popup,'text',String(target));editor=shot(`selected-day-${target}`);
  expectPublic(dayNode(editor,target)&&!n(editor,'text','Select'),
    `tapping day ${target} must apply and close popup without Select`);
  // Public inline glide changes the draft without opening a popup; restore via the visible popup.
  const [dx,dt,dr,db]=nodeBounds(dayNode(editor,target));
  const center=Math.floor((dt+db)/2),x=Math.floor((dx+dr)/2);
  swipe(x,target===31?center-60:center+60,x,target===31?center+60:center-60,610);
  editor=shot('day-inline-glide');
  const changed=allNodes(editor).find(x=>x.includes('class="android.widget.TextView"')&&
    /text="(?:[1-9]|[12]\d|3[01])"/.test(x)&&nodeBounds(x)[1]>1200);
  const changedDay=Number(changed?.match(/text="(\d+)"/)?.[1]);
  expectPublic(changedDay>=1&&changedDay<=31&&changedDay!==target&&
    !n(editor,'text','Select'),'numbered day must respond inline to glide');
  tap(dayNode(editor,changedDay));popup=shot('day-glide-restore-popup');
  for(let i=0;i<12&&!n(popup,'text',String(target));i++){
    const current=selectedNumber(popup),up=target>current;
    swipe(540,up?b-80:t+80,540,up?t+80:b-80,550);
    popup=shot(`day-glide-restore-${i}`);
  }
  expectPublic(n(popup,'text',String(target)),'original numbered target offered again');
  click(popup,'text',String(target));editor=shot('day-inline-restored');
  expectPublic(dayNode(editor,target),'numbered day restored after inline glide');
  return editor;
}
function cleanup(){
  let c=shot('cleanup-current');
  if(n(c,'text','Select')&&n(c,'text','Cancel')){click(c,'text','Cancel');c=shot('cleanup-cancel-popup');}
  if(n(c,'text','×')){click(c,'text','×');c=shot('cleanup-abandon-editor');}
  if(saved){
    if(!n(c,'content-desc','Delete')){
      c=showMonth(g,c);c=navigateMonth(g,c,row.starts[0].slice(0,7),'cleanup-first',15);
      const bar=monthBar(c,row.starts[0]);expectPublic(bar,'Course first bar for GUI deletion');tap(bar);
      c=shot('cleanup-Course-details');
    }
    click(c,'content-desc','Delete');let p=shot('cleanup-delete-scope');
    const whole=allNodes(p).find(x=>x.includes('text="Entire series"'));
    expectPublic(whole,'public Entire series scope');tap(whole);
    p=shot('cleanup-confirm');expectPublic(n(p,'text','Confirm delete'),'final delete confirmation');
    click(p,'text','Confirm delete');saved=false;c=shot('cleanup-after-delete');
  }
  c=showMonth(g,c);c=navigateMonth(g,c,'2027-01','cleanup-origin',15);
  expectPublic(!publicTexts(c).includes('Course'),'Month January clean after series deletion');
  console.log(`${id}: cleanup PASS: Course series deleted and Month January 2027 restored`);
}
try{requireSetup(Boolean(row),'choose one of five approved S16 Examples');g.preflight();}
catch(e){console.log(`${id}: SETUP_INCOMPLETE ${e.message}`);process.exit(4);}
try{
  let m=shot('initial-Month');requireSetup(displayedMonth(m)==='2027-01'&&
    !publicTexts(m).includes('Course'),'empty Month January 2027 starting state');
  m=navigateMonth(g,m,row.lower.slice(0,7),'lower-month',15);
  click(m,'content-desc','New event');let editor=shot('new-editor');
  const defaultDate=n(editor,'content-desc','Start date');
  expectPublic(defaultDate,'start date picker visible in originating Month');
  if(!defaultDate.includes(`${Number(row.lower.slice(-2))} `)){
    click(editor,'content-desc','Start date');const p=shot('start-date-picker');
    const label=`${row.lower.slice(-2)} ${new Intl.DateTimeFormat('en-US',{timeZone:'UTC',month:'long'})
      .format(new Date(`${row.lower}T12:00:00Z`))} ${row.lower.slice(0,4)}`;
    // Android's date-picker accessibility uses a leading zero only on days 1–9.
    expectPublic(n(p,'content-desc',label),`lower bound ${label} offered publicly`);
    tap(n(p,'content-desc',label));click(p,'text','OK');pause();editor=shot('lower-bound-selected');
  }
  expectPublic(n(editor,'content-desc','Start date')?.includes(`${Number(row.lower.slice(-2))} `),
    'selected lower-bound date retained');
  const [a,b,c,d]=nodeBounds(n(editor,'content-desc','All day'));
  adb(['shell','input','tap',String(c-60),String(Math.floor((b+d)/2))]);
  editor=shot('all-day-enabled');
  expectPublic(!n(editor,'content-desc','Start time')&&!n(editor,'content-desc','End time'),
    'monthly fixture all-day without requested hours');
  click(editor,'text','Does not repeat');editor=shot('repeat-activated');
  click(editor,'text','Day');let popup=shot('unit-popup-Day');
  expectPublic(n(popup,'text','Month')&&n(popup,'text','Cancel'),'unit popup offers Month');
  // Scroll a public unit popup and cancel: the inline Day choice must not change.
  const list=allNodes(popup).find(x=>x.includes('scrollable="true"'));
  const [pl,pt,pr,pb]=nodeBounds(list);
  swipe(540,pb-80,540,pt+80,550);popup=shot('unit-popup-scrolled');
  click(popup,'text','Cancel');editor=shot('unit-popup-cancelled');
  expectPublic(n(editor,'text','Day'),'Cancel preserves inline Day unit');
  click(editor,'text','Day');popup=shot('unit-popup-direct-Month');
  click(popup,'text','Month');editor=shot('monthly-controls');
  expectPublic(n(editor,'text','Month')&&n(editor,'text','On')&&
    n(editor,'text',String(Number(row.lower.slice(-2)))),
    'monthly numbered pattern defaults to lower-bound day');
  const [ux,ut,ur,ub]=nodeBounds(n(editor,'text','Month'));
  const uc=Math.floor((ut+ub)/2),sx=Math.floor((ux+ur)/2);
  swipe(sx,uc-60,sx,uc+60,610);editor=shot('unit-glide-to-Week');
  expectPublic(n(editor,'text','Week')&&!n(editor,'text','Select'),
    'monthly unit control also glides inline without popup');
  const [wx,wt,wr,wb]=nodeBounds(n(editor,'text','Week'));
  const wc=Math.floor((wt+wb)/2),ex=Math.floor((wx+wr)/2);
  swipe(ex,wc+60,ex,wc-60,610);editor=shot('unit-glide-restored-Month');
  expectPublic(n(editor,'text','Month')&&n(editor,'text','On'),
    'unit glide can restore Month and its target controls');
  if(row.interval!==1){
    const input=allNodes(editor).find(x=>x.includes('class="android.widget.EditText"')&&
      x.includes('text="1"')&&nodeBounds(x)[1]>1000&&nodeBounds(x)[1]<1300);
    expectPublic(input,'monthly interval is an unbounded public numeric input');tap(input);
    adb(['shell','input','keyevent','KEYCODE_MOVE_END']);
    adb(['shell','input','keyevent','KEYCODE_DEL']);
    adb(['shell','input','text',String(row.interval)]);
    editor=shot('typed-month-interval');
    expectPublic(allNodes(editor).some(x=>x.includes('class="android.widget.EditText"')&&
      x.includes(`text="${row.interval}"`)),`interval ${row.interval} typed publicly`);
    adb(['shell','input','keyevent','4']);pause();editor=shot('interval-keyboard-closed');
  }
  editor=setDay(editor,row.day,Number(row.lower.slice(-2)));
  expectPublic(!publicTexts(editor).some(x=>/after count|until|ending date/i.test(x)),
    'no ending selector for new monthly series');
  const [tx,ty]=nodeBounds(n(editor,'content-desc','Add a title'));
  adb(['shell','input','tap',String(tx+80),String(ty+30)]);
  adb(['shell','input','text','Course']);editor=shot('typed-Course');
  expectPublic(n(editor,'text','Course'),'Course typed via public form');
  adb(['shell','input','keyevent','4']);pause();editor=shot('ready-to-save');
  click(editor,'text','Save');saved=true;m=shot('returned-originating-Month');
  expectPublic(displayedMonth(m)===row.starts[0].slice(0,7)&&monthBar(m,row.starts[0]),
    'Save returns originating Month on first matching occurrence date');
  const found=new Set(),first=monthIndex(row.lower),last=monthIndex(row.starts[2]);
  for(let k=first;k<=last;k++){
    m=navigateMonth(g,m,isoMonth(k),'observation',15);
    for(const iso of monthStarts(m,'Course',row.lower,row.starts[2]))found.add(iso);
  }
  console.log(`${id}: observed Month starts in finite window ${[...found].sort().join(',')}`);
  expectPublic(JSON.stringify([...found].sort())===JSON.stringify(row.starts),
    'exactly three clamped monthly starts, no drift or extra start in window');
  for(const iso of row.starts){
    m=navigateMonth(g,m,iso.slice(0,7),'details-month',15);
    const bar=monthBar(m,iso);expectPublic(bar,`Course on ${iso} must be openable`);
    tap(bar);let details=shot(`details-${iso}`);
    expectPublic(n(details,'text','Course')&&n(details,'text','All day')&&
      publicTexts(details).some(x=>new RegExp(`day ${row.day}\\b`,'i').test(x)),
      `saved rule still requests day ${row.day} after ${iso}`);
    if(iso!==row.starts[2]){click(details,'content-desc','Back');m=shot(`returned-Month-${iso}`);}
    else current=details;
  }
  console.log(`${id}: PASS: every ${row.interval} month(s) on day ${row.day}, exact starts, clamping/first-match preserved`);
}catch(e){console.log(`${id}: ${e instanceof ProductMismatch?'FAIL':e instanceof SetupIncomplete?'SETUP_INCOMPLETE':'ENVIRONMENT_ERROR'} ${e.message}`);
  process.exitCode=e instanceof ProductMismatch?1:e instanceof SetupIncomplete?4:2;
}finally{try{cleanup();}catch(e){console.log(`${id}: CLEANUP_FAILURE ${e.message}`);process.exitCode=1;}}
