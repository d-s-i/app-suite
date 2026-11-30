#!/usr/bin/env node
// S24/S25: explicit consent or rejection of scoped structural reset, public GUI only.
import {gui,SetupIncomplete,ProductMismatch,requireSetup,expectPublic,
  allNodes,publicTexts,nodeBounds} from './public-gui.mjs';
import {n} from './f02-public-fixtures.mjs';
import {showMonth,navigateMonth} from './month-public.mjs';
import {createDailyCourse,createExceptionFixture,openEvent,visitDay,
  eventBar,removeCourseSeries} from './f05-public-fixtures.mjs';
const key=process.argv[2],match=/^(S24|S25)-(whole|future)$/.exec(key||'');
const id=`QA-EVENTS-001-${key}`,g=gui(id),{capture:shot,click,tap,selectClock}=g;
const resetCancel=xml=>allNodes(xml).find(x=>x.includes('text="Cancel"')&&
  nodeBounds(x)[1]<1300);
let created=false;
function cleanup(){
  let c=shot('cleanup-current');
  if(n(c,'text','Confirm reset')&&resetCancel(c)){tap(resetCancel(c));c=shot('cleanup-cancel-warning');}
  if(n(c,'text','×')){click(c,'text','×');c=shot('cleanup-abandon-editor');}
  if(created)removeCourseSeries(g,c);
  else {let m=showMonth(g,c);navigateMonth(g,m,'2027-01','cleanup-initial',12);}
}
try{requireSetup(Boolean(match),'choose approved S24/S25 whole/future row');g.preflight();}
catch(e){console.log(`${id}: SETUP_INCOMPLETE ${e.message}`);process.exit(4);}
try{
  const scenario=match[1],future=match[2]==='future';
  let current=createDailyCourse(g);created=true;
  current=createExceptionFixture(g,current);
  let details=openEvent(g,current,'2027-06-03','Course','11:00','edit-June3');
  click(details,'content-desc','Edit');let prompt=shot('edit-scope');
  const scope=future?'This and future':'Entire series';
  expectPublic(n(prompt,'text',scope),`scope ${scope} offered publicly`);
  click(prompt,'text',scope);let editor=shot('structural-editor');
  editor=selectClock(editor,'Start time','10','00','series-start');
  expectPublic(n(editor,'content-desc','Start time')?.includes('10:00')&&
    n(editor,'content-desc','End time')?.includes('11:00'),
    'structural draft proposes 10:00–11:00 only');
  click(editor,'text','Save');let warning=shot('reset-warning');
  expectPublic(publicTexts(warning).some(t=>/reset affected individual modifications/i.test(t)&&
    /deleted occurrences may return/i.test(t))&&n(warning,'text','Confirm reset')&&
    n(warning,'text','Cancel'),
    'explicit warning mentions affected overrides and possible restored deletions');
  if(scenario==='S24'){
    click(warning,'text','Confirm reset');current=shot('reset-confirmed');
    expectPublic(!n(current,'text','Confirm reset'),'consent closes warning');
  }else{
    expectPublic(resetCancel(warning),'reset-warning Cancel distinct from editor Cancel');
    tap(resetCancel(warning));editor=shot('warning-cancelled');
    expectPublic(n(editor,'text','Save')&&n(editor,'text','×'),
      'Cancel returns to intact draft editor');
    click(editor,'text','×');current=shot('editor-abandoned');
    expectPublic(!n(current,'text','Save'),'X discards unconfirmed structural draft');
  }
  let month=showMonth(g,current);month=navigateMonth(g,month,'2027-06','inspect-June',12);
  const expected=scenario==='S24' ?
    [
      ['01','Course','Base',future?'09:00':'10:00'],
      ['02',future?'Custom':'Course',future?'Local':'Base',future?'09:00':'10:00'],
      ['03','Course','Base','10:00'],
      ['04','Course','Base','10:00'],
      ['05','Course','Base','10:00'],
      ['06','Course','Base','10:00'],
      ['07','Course','Base','10:00'],
    ] : [
      ['01','Course','Base','09:00'],
      ['02','Custom','Local','09:00'],
      ['03','Course','Base','11:00'],
      ['05','Course','Base','09:00'],
      ['06','Course','Base','09:00'],
      ['07','Course','Base','09:00'],
    ];
  for(const [day,title,description,time] of expected){
    const iso=`2027-06-${day}`;
    expectPublic(eventBar(month,title,iso),`${title} ${iso} Month bar`);
    details=openEvent(g,month,iso,title,time,`inspect-${day}`);
    const end=time==='09:00'?'10:00':time==='10:00'?'11:00':'12:00';
    expectPublic(n(details,'text',description)&&n(details,'text',`${time} – ${end}`),
      `${title} ${iso} keeps ${description} at ${time}–${end}`);
    month=showMonth(g,details);month=navigateMonth(g,month,'2027-06',`return-${day}`,12);
  }
  if(scenario==='S25'){
    const day=visitDay(g,month,'2027-06-04','cancelled-June4');
    expectPublic(!allNodes(day).some(x=>/Course|Custom|Renamed/.test(x)),
      'cancelled June 4 remains absent after rejected reset');
  }else{
    expectPublic(eventBar(month,'Course','2027-06-04')&&
      !allNodes(month).some(x=>x.includes('content-desc="Course at 2027-06-03 11:00"')),
      'consent restores June 4 and resets affected June 3 11:00 exception');
  }
  console.log(`${id}: PASS: ${scenario==='S24'?'confirmed reset scoped correctly':'cancelled reset preserved full fixture'}, ${scope}`);
}catch(e){console.log(`${id}: ${e instanceof ProductMismatch?'FAIL':e instanceof SetupIncomplete?'SETUP_INCOMPLETE':'ENVIRONMENT_ERROR'} ${e.message}`);
  process.exitCode=e instanceof ProductMismatch?1:e instanceof SetupIncomplete?4:2;
}finally{try{cleanup();}catch(e){console.log(`${id}: CLEANUP_FAILURE ${e.message}`);process.exitCode=1;}}
