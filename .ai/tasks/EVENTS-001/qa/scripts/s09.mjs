#!/usr/bin/env node
// S09: 18 synthetic all-day events created/opened/deleted solely through the public Calendar GUI.
import {gui,SetupIncomplete,ProductMismatch,requireSetup,expectPublic,
  allNodes,publicTexts,publicNode,nodeBounds} from './public-gui.mjs';
import {n,createF02Event,openDayFebruary6,returnMonthJanuary} from './f02-public-fixtures.mjs';
const id='QA-EVENTS-001-S09',titles=Array.from({length:18},(_,i)=>`E${String(i+1).padStart(2,'0')}`);
const resume=process.argv[2]==='--resume';
const g=gui(id),{adb,capture:shot,tap,click,swipe}=g;
let created=[],current=null;
const allDayNode=(xml,title)=>allNodes(xml).find(n=>new RegExp(`text="All day\\s+${title}"`).test(n));
function monthFromDay(day){click(day,'content-desc','Calendar views');const drawer=shot('drawer-Month');
  click(drawer,'text','Month');const m=shot('Month-February');
  expectPublic(n(m,'text','February')&&n(m,'content-desc','Saturday, February 6, 2027'),
    'Month February must show February 6 cell');return m;}
function overflow(m){return allNodes(m).find(n=>/text="\+\d+"/.test(n));}
function toFullDay(m){
  const hidden=overflow(m);
  if(hidden)tap(hidden);
  else{
    const [left,top,right]=nodeBounds(n(m,'content-desc','Saturday, February 6, 2027'));
    const dateNumber=allNodes(m).find(x=>x.includes('text="6"')&&
      nodeBounds(x)[0]>=left&&nodeBounds(x)[2]<=right&&nodeBounds(x)[1]<top+90);
    expectPublic(dateNumber,'public February 6 date number');tap(dateNumber);
  }
  const day=shot('Day-from-overflow');
  expectPublic(n(day,'text','February')&&n(day,'text','Sat')&&n(day,'text','6'),
    'overflow/date must open Day February 6');return day;
}
function scrollAllDay(day,title){
  for(let i=0;i<14&&!allDayNode(day,title);i++){
    const scrollable=allNodes(day).filter(n=>n.includes('scrollable="true"'));
    const header=scrollable.map(nodeBounds).find(([l,t,r,b])=>t>=320&&t<1200&&b<=1500);
    // Move only about three entries: a full-height fling skipped E09 between E08 and E10.
    if(header){
      const y=Math.min(header[3]-70,1000);
      swipe(Math.floor((header[0]+header[2])/2),y,
        Math.floor((header[0]+header[2])/2),Math.max(header[1]+70,y-250),500);
    }else swipe(515,850,515,600,500);
    day=shot(`${title}-all-day-scroll-${i}`);
  }
  expectPublic(allDayNode(day,title),`${title} must be reachable by Day's public all-day list`);
  return day;
}
function visit(title){
  current=scrollAllDay(current,title);
  tap(allDayNode(current,title));let details=shot(`${title}-details`);
  expectPublic(n(details,'text',title)&&n(details,'text','All day')&&
    n(details,'text','Saturday 6 February 2027'),
    `${title} details must identify its own single-date all-day event`);
  click(details,'content-desc','Back');current=shot(`${title}-returned-Day`);
}
function deleteTitle(title){
  current=scrollAllDay(current,title);
  tap(allDayNode(current,title));const details=shot(`cleanup-${title}-details`);
  expectPublic(n(details,'text',title)&&n(details,'content-desc','Delete'),
    `public ${title} details needed for deletion`);
  click(details,'content-desc','Delete');const confirm=shot(`cleanup-${title}-confirm`);
  expectPublic(n(confirm,'text','Confirm delete'),`${title} must ask before deletion`);
  click(confirm,'text','Confirm delete');current=shot(`cleanup-${title}-deleted`);
  created=created.filter(x=>x!==title);
}
try{g.preflight();}catch(e){console.log(`${id}: SETUP_INCOMPLETE ${e.message}`);process.exit(4);}
try{
  if(resume){
    current=shot('resume-public-Day');
    requireSetup(n(current,'text','February')&&n(current,'text','Sat')&&n(current,'text','6')&&
      titles.some(title=>allDayNode(current,title)),
      'resume only the publicly created 18-event fixture left by the prior S09 command on Day Feb 6');
    created=titles.slice();
  }else{
    current=openDayFebruary6(g,'fixture');
    requireSetup(!publicTexts(current).some(t=>titles.some(title=>t.includes(title))),
      'no E01–E18 present before the public fixture creation');
    for(const title of titles){
      current=createF02Event(g,current,{title,allDay:true});created.push(title);
      console.log(`${id}: created ${title} through + (count ${created.length}/18)`);
    }
  }
  let m=monthFromDay(current);current=m;
  const [l,t,r,b]=nodeBounds(n(m,'content-desc','Saturday, February 6, 2027'));
  const labels=new Set(allNodes(m).map(x=>x.match(/text="(E\d\d)"/)?.[1]).filter(Boolean));
  const visible=new Set(allNodes(m).filter(x=>/content-desc="E\d\d, 2027-02-06 through 2027-02-06"/.test(x))
    .filter(x=>{const [a,y,c,z]=nodeBounds(x);return a>=l&&c<=r&&y>=t&&z<=b;})
    .map(x=>x.match(/content-desc="(E\d\d),/)?.[1]).filter(x=>labels.has(x)));
  const hidden=overflow(m),N=hidden?Number(hidden.match(/text="\+(\d+)"/)?.[1]):0;
  console.log(`${id}: Month February 6 titles=${[...visible].join(',')} C=${visible.size} overflow=${N}`);
  expectPublic(visible.size>=1&&visible.size+N===18&&
    (visible.size===18||hidden),
    'Month titles plus exact visible +N must account for 18 distinct events');
  current=toFullDay(m);
  for(const title of titles)visit(title);
  console.log(`${id}: PASS: Month C+N=18 and each E01–E18 opened exactly once from Day`);
}catch(e){console.log(`${id}: ${e instanceof ProductMismatch?'FAIL':e instanceof SetupIncomplete?'SETUP_INCOMPLETE':'ENVIRONMENT_ERROR'} ${e.message}`);
  process.exitCode=e instanceof ProductMismatch?1:e instanceof SetupIncomplete?4:2;
}finally{
  try{
    if(current&&n(current,'content-desc','Back')&&n(current,'text','All day')){
      click(current,'content-desc','Back');current=shot('cleanup-back-from-details');
    }
    if(current&&n(current,'content-desc','Saturday, February 6, 2027')){
      let m=current;
      if(n(m,'text','January')){
        swipe(920,930,210,930);m=shot('cleanup-Month-February');
      }
      current=toFullDay(m);
    }
    for(const title of [...created].reverse())deleteTitle(title);
    expectPublic(created.length===0,'all 18 synthetic records must be deleted via public UI');
    current=returnMonthJanuary(g,current);
    expectPublic(!publicTexts(current).some(t=>titles.includes(t)),'Month January clean');
    console.log(`${id}: cleanup PASS: E01–E18 deleted via GUI confirmation; Month January restored`);
  }catch(e){console.log(`${id}: CLEANUP_FAILURE ${e.message}; do not clear app data, preserve fixture for GUI recovery`);
    process.exitCode=1;}
}
