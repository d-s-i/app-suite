#!/usr/bin/env node
// S22: move and customize only nominal June 3, preserve original daily series.
import {gui,SetupIncomplete,ProductMismatch,requireSetup,expectPublic,
  allNodes,publicTexts,pause} from './public-gui.mjs';
import {n} from './f02-public-fixtures.mjs';
import {showMonth,navigateMonth} from './month-public.mjs';
import {createDailyCourse,openEvent,replaceText,visitDay,findChip,eventChip,eventBar,
  removeCourseSeries} from './f05-public-fixtures.mjs';
const id='QA-EVENTS-001-S22',g=gui(id),{capture:shot,click,tap,selectClock}=g;
let saved=false;
function cleanup(){
  let c=shot('cleanup-current');
  if(n(c,'text','Select')&&n(c,'text','Cancel')){click(c,'text','Cancel');c=shot('cleanup-cancel-popup');}
  if(n(c,'text','×')){click(c,'text','×');c=shot('cleanup-abandon-editor');}
  if(saved)removeCourseSeries(g,c);
  else {
    let m=showMonth(g,c);m=navigateMonth(g,m,'2027-01','cleanup-initial',12);
    console.log(`${id}: cleanup PASS: unsaved draft abandoned, Month January restored`);
  }
}
try{g.preflight();}catch(e){console.log(`${id}: SETUP_INCOMPLETE ${e.message}`);process.exit(4);}
try{
  let current=createDailyCourse(g,'Base');saved=true;
  let details=openEvent(g,current,'2027-06-03','Course','09:00','nominal');
  click(details,'content-desc','Edit');let prompt=shot('edit-scope');
  expectPublic(n(prompt,'text','Edit recurring event')&&
    n(prompt,'text','This occurrence')&&n(prompt,'text','Entire series')&&
    n(prompt,'text','This and future'),'public edit scope offers selected occurrence');
  click(prompt,'text','This occurrence');let editor=shot('single-occurrence-editor');
  editor=replaceText(g,editor,'Add a title','Course','Custom','title');
  editor=replaceText(g,editor,'Description','Base','Local','description');
  click(editor,'content-desc','Start date');let picker=shot('June-4-picker');
  expectPublic(n(picker,'content-desc','04 June 2027'),'June 4 selectable via date picker');
  tap(n(picker,'content-desc','04 June 2027'));click(picker,'text','OK');pause();
  editor=shot('moved-date-draft');
  editor=selectClock(editor,'Start time','11','00','moved-start');
  expectPublic(n(editor,'content-desc','Start date')?.includes('4 June')&&
    n(editor,'content-desc','Start time')?.includes('11:00')&&
    n(editor,'content-desc','End time')?.includes('12:00'),
    'local Custom draft moved June 4 at 11:00 with one-hour end');
  click(editor,'text','Save');current=shot('saved-individual-edit');
  let month=showMonth(g,current);month=navigateMonth(g,month,'2027-06','inspect-June',12);
  const course=['01','02','04','05','06','07'].map(day=>`2027-06-${day}`);
  for(const iso of course)expectPublic(eventBar(month,'Course',iso),`original Course ${iso} present`);
  expectPublic(!eventBar(month,'Course','2027-06-03')&&eventBar(month,'Custom','2027-06-04')&&
    !allNodes(month).some(x=>x.includes('content-desc="Custom, 2027-06-03')),
    'June 3 original position absent; June 4 has Course plus moved Custom');
  for(const iso of ['2027-06-01','2027-06-02','2027-06-04','2027-06-05','2027-06-06','2027-06-07']){
    let day=visitDay(g,month,iso,'inspect-original');
    day=findChip(g,day,'Course',iso,'09:00',`Course-${iso}`);
    expectPublic(eventChip(day,'Course',iso,'09:00'),`Course starts at 09:00 on ${iso}`);
    month=showMonth(g,day);month=navigateMonth(g,month,'2027-06',`return-${iso}`,12);
  }
  let day=visitDay(g,month,'2027-06-03','inspect-removed');
  expectPublic(!allNodes(day).some(x=>x.includes('Course')||x.includes('Custom')),
    'nominal June 3 now empty');
  details=openEvent(g,day,'2027-06-04','Custom','11:00','moved');
  expectPublic(n(details,'text','Custom')&&n(details,'text','Local')&&
    n(details,'text','11:00 – 12:00')&&
    publicTexts(details).some(x=>x.includes('4 June 2027')),
    'moved June 4 Custom keeps Local description at 11:00–12:00');
  console.log(`${id}: PASS: only June 3 moved to Custom June 4 11:00; daily Course continues June 7`);
}catch(e){console.log(`${id}: ${e instanceof ProductMismatch?'FAIL':e instanceof SetupIncomplete?'SETUP_INCOMPLETE':'ENVIRONMENT_ERROR'} ${e.message}`);
  process.exitCode=e instanceof ProductMismatch?1:e instanceof SetupIncomplete?4:2;
}finally{try{cleanup();}catch(e){console.log(`${id}: CLEANUP_FAILURE ${e.message}`);process.exitCode=1;}}
