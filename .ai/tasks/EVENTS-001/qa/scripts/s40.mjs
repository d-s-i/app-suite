#!/usr/bin/env node
// S40 Examples: five other structural fields must warn; rejecting reset preserves fixture.
import {gui,SetupIncomplete,ProductMismatch,requireSetup,expectPublic,
  allNodes,publicTexts,nodeBounds,pause} from './public-gui.mjs';
import {n} from './f02-public-fixtures.mjs';
import {showMonth,navigateMonth} from './month-public.mjs';
import {createDailyCourse,createExceptionFixture,openEvent,visitDay,
  eventBar,removeCourseSeries} from './f05-public-fixtures.mjs';
const field=process.argv[2],fields=new Set(['start-date','end-date','end-time','mode','interval']);
const id=`QA-EVENTS-001-S40-${field}`,g=gui(id),{adb,capture:shot,click,tap,selectClock}=g;
let created=false;
const resetCancel=xml=>allNodes(xml).find(x=>x.includes('text="Cancel"')&&
  nodeBounds(x)[1]<1300);
function cleanup(){
  let c=shot('cleanup-current');
  if(n(c,'text','Confirm reset')&&resetCancel(c)){tap(resetCancel(c));c=shot('cleanup-cancel-warning');}
  if(n(c,'text','×')){click(c,'text','×');c=shot('cleanup-abandon-editor');}
  if(created)removeCourseSeries(g,c);
  else{const m=showMonth(g,c);navigateMonth(g,m,'2027-01','cleanup-origin',12);}
}
try{requireSetup(fields.has(field),'choose approved S40 field row');g.preflight();}
catch(e){console.log(`${id}: SETUP_INCOMPLETE ${e.message}`);process.exit(4);}
try{
  let current=createDailyCourse(g);created=true;
  current=createExceptionFixture(g,current);
  let details=openEvent(g,current,'2027-06-03','Course','11:00','edit-June3');
  click(details,'content-desc','Edit');let scope=shot('edit-scope');
  expectPublic(n(scope,'text','Entire series'),'public whole-series scope');
  click(scope,'text','Entire series');let editor=shot('structural-editor');
  if(field==='start-date'||field==='end-date'){
    const control=field==='start-date'?'Start date':'End date';
    const date=field==='start-date'?'02 June 2027':'04 June 2027';
    click(editor,'content-desc',control);const picker=shot(`${field}-picker`);
    expectPublic(n(picker,'content-desc',date),`public picker offers ${date}`);
    tap(n(picker,'content-desc',date));click(picker,'text','OK');pause();
    editor=shot(`${field}-selected`);
    expectPublic(n(editor,'content-desc',control)?.includes(`${Number(date.slice(0,2))} June`),
      `${control} changed in visible draft`);
  }else if(field==='end-time'){
    editor=selectClock(editor,'End time','12','00','end-noon');
    expectPublic(n(editor,'content-desc','End time')?.includes('12:00'),
      '12:00 end selected publicly');
  }else if(field==='mode'){
    const [l,t,r,b]=nodeBounds(n(editor,'content-desc','All day'));
    adb(['shell','input','tap',String(r-60),String(Math.floor((t+b)/2))]);
    editor=shot('all-day-selected');
    expectPublic(!n(editor,'content-desc','Start time')&&
      n(editor,'content-desc','End date'),'whole series all-day draft visible');
  }else{
    expectPublic(n(editor,'text','Day')&&n(editor,'text','1'),
      'public daily interval wheel initially 1');
    click(editor,'text','1');const popup=shot('interval-popup');
    expectPublic(n(popup,'text','2'),'interval 2 offered publicly');
    click(popup,'text','2');editor=shot('interval-two-selected');
    expectPublic(n(editor,'text','2')&&!n(editor,'text','Select'),
      'daily interval two applied directly in public editor');
  }
  click(editor,'text','Save');let warning=shot('reset-warning');
  expectPublic(publicTexts(warning).some(t=>/reset affected individual modifications/i.test(t)&&
    /deleted occurrences may return/i.test(t))&&
    n(warning,'text','Confirm reset')&&resetCancel(warning),
    `${field} structural change warns about resets and restored cancellations`);
  tap(resetCancel(warning));editor=shot('reset-cancelled');
  expectPublic(n(editor,'text','Save')&&n(editor,'text','×'),
    'warning Cancel preserves draft and returns to editor');
  click(editor,'text','×');current=shot('editor-abandoned');
  expectPublic(!n(current,'text','Save'),'X discards structural draft');
  let month=showMonth(g,current);month=navigateMonth(g,month,'2027-06','inspect-June',12);
  const baseline=[['01','Course','Base','09:00'],['02','Custom','Local','09:00'],
    ['03','Course','Base','11:00'],['05','Course','Base','09:00'],
    ['06','Course','Base','09:00'],['07','Course','Base','09:00']];
  for(const [d,title,description,time] of baseline){
    const iso=`2027-06-${d}`;
    expectPublic(eventBar(month,title,iso),`baseline ${title} ${iso} Month bar`);
    details=openEvent(g,month,iso,title,time,`inspect-${d}`);
    const end=time==='11:00'?'12:00':'10:00';
    expectPublic(n(details,'text',description)&&n(details,'text',`${time} – ${end}`),
      `baseline ${title} ${iso} ${description} ${time}–${end} unchanged`);
    month=showMonth(g,details);month=navigateMonth(g,month,'2027-06',`return-${d}`,12);
  }
  const cancelled=visitDay(g,month,'2027-06-04','inspect-cancellation');
  expectPublic(!allNodes(cancelled).some(x=>/Course|Custom|Renamed/.test(x)),
    'June 4 still deleted after rejected structural change');
  console.log(`${id}: PASS: ${field} warns, cancellation+X leave all exception fields intact`);
}catch(e){console.log(`${id}: ${e instanceof ProductMismatch?'FAIL':e instanceof SetupIncomplete?'SETUP_INCOMPLETE':'ENVIRONMENT_ERROR'} ${e.message}`);
  process.exitCode=e instanceof ProductMismatch?1:e instanceof SetupIncomplete?4:2;
}finally{try{cleanup();}catch(e){console.log(`${id}: CLEANUP_FAILURE ${e.message}`);process.exitCode=1;}}
