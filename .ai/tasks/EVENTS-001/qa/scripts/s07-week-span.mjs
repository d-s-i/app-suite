#!/usr/bin/env node
// Additional public S07 Week observation: a multiday all-day bar spans columns and opens from its far ends.
// Run after the ordinary S07 Week one-time fixture has been deleted; this adds no hidden fixture/API.
import {gui,SetupIncomplete,ProductMismatch,requireSetup,expectPublic,
  allNodes,publicNode,publicTexts,nodeBounds,pause} from './public-gui.mjs';
import {n,openDayFebruary6,returnMonthJanuary} from './f02-public-fixtures.mjs';
const id='QA-EVENTS-001-S07-Week-span';
const g=gui(id),{adb,capture:shot,tap,click,swipe,preflight}=g;
const span=xml=>allNodes(xml).find(x=>x.includes('content-desc="Span, 2027-02-'));
let current=null,saved=false;
function choose(xml,name){click(xml,'content-desc','Calendar views');const d=shot(`drawer-${name}`);
  click(d,'text',name);return shot(`selected-${name}`);}
function written(details){return publicTexts(details).some(t=>t.includes('Saturday 6 February 2027')&&
  t.includes('Monday 8 February 2027'));}
function monthFromCurrent(xml){
  if(n(xml,'content-desc','Delete')){click(xml,'content-desc','Back');xml=shot('cleanup-after-details-back');}
  if(!n(xml,'content-desc','Saturday, February 6, 2027'))xml=choose(xml,'Month');
  expectPublic(n(xml,'text','February')&&n(xml,'content-desc','Saturday, February 6, 2027'),
    'Month February required to recover saved Span');return xml;
}
function cleanup(){
  let c=shot('cleanup-current');
  if(n(c,'text','OK')&&n(c,'text','Cancel')){click(c,'text','Cancel');c=shot('cleanup-dismissed-picker');}
  if(n(c,'text','×')){click(c,'text','×');c=shot('cleanup-abandoned-editor');}
  if(saved){
    let m=monthFromCurrent(c);
    expectPublic(span(m),'saved Span bar must be reachable from Month for deletion');
    tap(span(m));const details=shot('cleanup-Span-details');
    expectPublic(n(details,'text','Span')&&n(details,'content-desc','Delete'),'Span details for GUI deletion');
    click(details,'content-desc','Delete');const confirm=shot('cleanup-Span-confirm');
    expectPublic(n(confirm,'text','Confirm delete'),'Span deletion requires confirmation');
    click(confirm,'text','Confirm delete');c=shot('cleanup-after-delete');saved=false;
  }
  current=returnMonthJanuary(g,c);
  expectPublic(!publicTexts(current).includes('Span'),'no Span after GUI cleanup');
  console.log(`${id}: cleanup PASS: Span deleted through GUI, Month January restored`);
}
try{preflight();}catch(e){console.log(`${id}: SETUP_INCOMPLETE ${e.message}`);process.exit(4);}
try{
  current=openDayFebruary6(g,'fixture');
  requireSetup(!publicTexts(current).some(x=>x.includes('Span')),'Span absent before creating fixture');
  click(current,'content-desc','New event');let editor=shot('timed-default');
  expectPublic(n(editor,'content-desc','Start date')?.includes('6 February'),
    'Day February 6 must default to Feb 6');
  const [l,t,r,b]=nodeBounds(n(editor,'content-desc','All day'));
  adb(['shell','input','tap',String(r-60),String(Math.floor((t+b)/2))]);
  editor=shot('all-day');expectPublic(!n(editor,'content-desc','Start time'),
    'all-day switch must remove time selector');
  click(editor,'content-desc','End date');let picker=shot('end-date-picker');
  expectPublic(n(picker,'content-desc','08 February 2027')&&n(picker,'text','OK'),
    'public all-day inclusive end February 8 selectable');
  tap(n(picker,'content-desc','08 February 2027'));click(picker,'text','OK');pause();
  editor=shot('range-Feb-6-to-8');
  expectPublic(n(editor,'content-desc','End date')?.includes('8 February'),
    'all-day inclusive end retained');
  const [x,y]=nodeBounds(n(editor,'content-desc','Add a title'));
  adb(['shell','input','tap',String(x+80),String(y+30)]);
  adb(['shell','input','text','Span']);editor=shot('typed-Span');
  expectPublic(n(editor,'text','Span'),'Span title typed');
  adb(['shell','input','keyevent','4']);pause();editor=shot('ready-to-save');
  click(editor,'text','Save');saved=true;current=shot('saved-Day-Feb-6');
  current=choose(current,'Week');
  const header=publicTexts(current).join('|');
  expectPublic(header.includes('Mon|1|Tue|2|Wed|3|Thu|4|Fri|5|Sat|6|Sun|7'),
    'Week Feb 1–7 public columns');
  let bar=span(current);
  expectPublic(bar,'first Week bar of Span must be visible');
  let [left,top,right,bottom]=nodeBounds(bar);
  const sun=allNodes(current).find(x=>x.includes('text="Sun"'));
  const sat=allNodes(current).find(x=>x.includes('text="Sat"'));
  const [satLeft,,satRight]=nodeBounds(sat);
  const [sunLeft,,sunRight]=nodeBounds(sun);
  const satCenter=(satLeft+satRight)/2,sunCenter=(sunLeft+sunRight)/2;
  const spacing=sunCenter-satCenter;
  expectPublic(left>=satCenter-spacing/2-3&&left<sunCenter&&
    right>sunCenter&&right<=sunCenter+spacing/2+3,
    'Span must cover both Saturday and Sunday date columns without full-width spill');
  adb(['shell','input','tap',String(Math.floor(sunCenter)),String(Math.floor((top+bottom)/2))]);
  let details=shot('opened-from-Sunday');
  expectPublic(n(details,'text','Span')&&written(details),
    'Sunday far-end of weekly bar must open original Feb 6–8 Span');
  click(details,'content-desc','Back');current=shot('after-Sunday-back');
  current=choose(current,'Month');
  const cell=n(current,'content-desc','Monday, February 8, 2027');
  const [cellLeft,cellTop,cellRight]=nodeBounds(cell);
  const number=allNodes(current).find(x=>x.includes('text="8"')&&
    nodeBounds(x)[0]>=cellLeft&&nodeBounds(x)[2]<=cellRight&&nodeBounds(x)[1]<cellTop+90);
  expectPublic(number,'public February 8 date number above Span bar');
  const [numLeft,numTop,numRight,numBottom]=nodeBounds(number);
  const dateTapY=Math.min(numBottom-4,cellTop+25);
  expectPublic(numBottom>cellTop+10&&dateTapY>cellTop&&dateTapY<numBottom,
    'February 8 number must overlap the occupied cell interior');
  // Its accessibility rectangle crosses the week border; center would tap Feb 1 instead.
  adb(['shell','input','tap',String(Math.floor((numLeft+numRight)/2)),String(dateTapY)]);
  current=shot('Day-Feb-8');
  expectPublic(n(current,'text','Mon')&&n(current,'text','8'),'Day Feb 8 selected');
  current=choose(current,'Week');
  expectPublic(publicTexts(current).join('|').includes('Mon|8|Tue|9|Wed|10|Thu|11|Fri|12|Sat|13|Sun|14'),
    'second Week anchored Feb 8');
  bar=span(current);expectPublic(bar,'Feb 8 final segment visible under Monday');
  [left,top,right,bottom]=nodeBounds(bar);
  expectPublic(left>=138&&right<=273,'final day of Span is in Monday column only');
  tap(bar);details=shot('opened-from-Monday-far-end');
  expectPublic(n(details,'text','Span')&&written(details),
    'February 8 final far-end must open same logical Span');
  console.log(`${id}: CHECK PASS: Feb 6–8 bar spans Sat/Sun then Mon; both far ends open original details`);
}catch(e){console.log(`${id}: ${e instanceof ProductMismatch?'FAIL':e instanceof SetupIncomplete?'SETUP_INCOMPLETE':'ENVIRONMENT_ERROR'} ${e.message}`);
  process.exitCode=e instanceof ProductMismatch?1:e instanceof SetupIncomplete?4:2;
}finally{try{cleanup();}catch(e){console.log(`${id}: CLEANUP_FAILURE ${e.message}`);process.exitCode=1;}}
