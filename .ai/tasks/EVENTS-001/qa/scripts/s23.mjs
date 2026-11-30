#!/usr/bin/env node
// S23 Examples: common text edits preserve local overrides, cancellation and unbounded tail.
import {gui,SetupIncomplete,ProductMismatch,requireSetup,expectPublic,
  allNodes,publicTexts} from './public-gui.mjs';
import {n} from './f02-public-fixtures.mjs';
import {showMonth,navigateMonth} from './month-public.mjs';
import {createDailyCourse,createExceptionFixture,openEvent,replaceText,visitDay,
  eventBar,removeCourseSeries} from './f05-public-fixtures.mjs';
const scope=process.argv[2],future=scope==='future',id=`QA-EVENTS-001-S23-${scope}`;
const g=gui(id),{capture:shot,click}=g;
let created=false;
function cleanup(){
  let c=shot('cleanup-current');
  if(n(c,'text','×')){click(c,'text','×');c=shot('cleanup-abandon-editor');}
  if(created)removeCourseSeries(g,c);
  else{let m=showMonth(g,c);navigateMonth(g,m,'2027-01','cleanup-initial',12);}
}
try{requireSetup(scope==='whole'||scope==='future','choose whole or future approved S23 row');g.preflight();}
catch(e){console.log(`${id}: SETUP_INCOMPLETE ${e.message}`);process.exit(4);}
try{
  let current=createDailyCourse(g);created=true;
  current=createExceptionFixture(g,current);
  let details=openEvent(g,current,'2027-06-03','Course','11:00','edit-June3');
  click(details,'content-desc','Edit');let prompt=shot('edit-scope');
  const scopeLabel=future?'This and future':'Entire series';
  expectPublic(n(prompt,'text',scopeLabel),'public recurring edit scope offered');
  click(prompt,'text',scopeLabel);let editor=shot('scoped-text-editor');
  editor=replaceText(g,editor,'Add a title','Course','Renamed','common-title');
  editor=replaceText(g,editor,'Description','Base','Shared','common-description');
  click(editor,'text','Save');current=shot('saved-scoped-text');
  expectPublic(!publicTexts(current).some(x=>/reset individual|deleted occurrences may return/i.test(x)),
    'common text-only change requires no structural reset warning');
  let month=showMonth(g,current);month=navigateMonth(g,month,'2027-06','inspect-June',12);
  const expected=[
    ['01',future?'Course':'Renamed',future?'Base':'Shared','09:00'],
    ['02','Custom','Local','09:00'],
    ['03','Renamed','Shared','11:00'],
    ['05','Renamed','Shared','09:00'],
    ['06','Renamed','Shared','09:00'],
    ['07','Renamed','Shared','09:00'],
  ];
  for(const [d,title,description,time] of expected){
    const iso=`2027-06-${d}`;
    expectPublic(eventBar(month,title,iso),`${title} ${iso} Month bar`);
    details=openEvent(g,month,iso,title,time,`inspect-${d}`);
    expectPublic(n(details,'text',description)&&
      n(details,'text',`${time} – ${time==='11:00'?'12:00':'10:00'}`),
      `${title} ${iso} keeps ${description} and ${time}–${time==='11:00'?'12:00':'10:00'}`);
    month=showMonth(g,details);month=navigateMonth(g,month,'2027-06',`return-${d}`,12);
  }
  expectPublic(!eventBar(month,'Course','2027-06-04')&&
    !eventBar(month,'Renamed','2027-06-04'),
    'deleted June 4 stays absent under scoped text edit');
  const deleted=visitDay(g,month,'2027-06-04','inspect-cancellation');
  expectPublic(!allNodes(deleted).some(x=>/Course|Custom|Renamed/.test(x)),
    'public Day June 4 remains empty');
  console.log(`${id}: PASS: ${scopeLabel}, all individual fields/cancellation preserved through June 7`);
}catch(e){console.log(`${id}: ${e instanceof ProductMismatch?'FAIL':e instanceof SetupIncomplete?'SETUP_INCOMPLETE':'ENVIRONMENT_ERROR'} ${e.message}`);
  process.exitCode=e instanceof ProductMismatch?1:e instanceof SetupIncomplete?4:2;
}finally{try{cleanup();}catch(e){console.log(`${id}: CLEANUP_FAILURE ${e.message}`);process.exitCode=1;}}
