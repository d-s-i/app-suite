#!/usr/bin/env node
// S26/S27: scoped, unbounded recurrence interval/unit edits via public Calendar GUI.
import {gui,SetupIncomplete,ProductMismatch,requireSetup,expectPublic,
  allNodes,publicTexts} from './public-gui.mjs';
import {n} from './f02-public-fixtures.mjs';
import {showMonth,navigateMonth} from './month-public.mjs';
import {createDailyCourse,openEvent,visitDay,eventBar,removeCourseSeries} from './f05-public-fixtures.mjs';
const key=process.argv[2],rows={
  'S26-whole':{scope:'Entire series',unit:'Day',value:'2',through:'2027-06-11',
    starts:['01','03','05','07','09','11'],absent:['02']},
  'S26-future':{scope:'This and future',unit:'Day',value:'2',through:'2027-06-11',
    starts:['01','02','03','05','07','09','11'],absent:['04']},
  'S27':{scope:'This and future',unit:'Week',through:'2027-06-24',
    starts:['01','02','03','10','17','24'],absent:['04','11']},
};
const row=rows[key],id=`QA-EVENTS-001-${key}`;
const g=gui(id),{capture:shot,click}=g;let created=false;
function cleanup(){
  let c=shot('cleanup-current');
  if(n(c,'text','Select')&&n(c,'text','Cancel')){click(c,'text','Cancel');c=shot('cleanup-popup-cancelled');}
  if(n(c,'text','×')){click(c,'text','×');c=shot('cleanup-abandon-editor');}
  if(created)removeCourseSeries(g,c);
  else {const m=showMonth(g,c);navigateMonth(g,m,'2027-01','cleanup-initial',12);}
}
try{requireSetup(Boolean(row),'choose approved S26 whole/future or S27');g.preflight();}
catch(e){console.log(`${id}: SETUP_INCOMPLETE ${e.message}`);process.exit(4);}
try{
  let current=createDailyCourse(g);created=true;
  const details=openEvent(g,current,'2027-06-03','Course','09:00','edit-June3');
  click(details,'content-desc','Edit');const prompt=shot('edit-scope');
  expectPublic(n(prompt,'text',row.scope),`public ${row.scope} scope`);
  click(prompt,'text',row.scope);let editor=shot('scoped-rule-editor');
  expectPublic(n(editor,'text','Every')&&n(editor,'text','1')&&n(editor,'text','Day'),
    'daily rule initially every 1 Day');
  if(row.unit==='Day'){
    click(editor,'text','1');const popup=shot('interval-popup');
    expectPublic(n(popup,'text','2'),'two days offered in public interval popup');
    click(popup,'text','2');editor=shot('interval-two-selected');
    expectPublic(n(editor,'text','2')&&n(editor,'text','Day')&&!n(editor,'text','Select'),
      'Every 2 Day draft applied immediately');
  }else{
    click(editor,'text','Day');const popup=shot('unit-popup');
    expectPublic(n(popup,'text','Week'),'Week offered in public unit popup');
    click(popup,'text','Week');editor=shot('weekly-rule-selected');
    expectPublic(n(editor,'text','Week')&&n(editor,'text','1'),
      'Every 1 Week draft applied immediately');
  }
  expectPublic(!publicTexts(editor).some(x=>/ending date|after count|until/i.test(x)),
    'new scoped rule has no selectable ending');
  click(editor,'text','Save');current=shot('saved-scoped-rule');
  expectPublic(!n(current,'text','Save')&&!n(current,'text','Confirm reset'),
    'rule edit with no exceptions saves without reset warning');
  let month=showMonth(g,current);month=navigateMonth(g,month,'2027-06','observation-June',12);
  const found=new Set();
  for(const x of allNodes(month)){
    const date=x.match(/content-desc="Course, (2027-06-\d\d) through 2027-06-\d\d"/)?.[1];
    if(date&&date>='2027-06-01'&&date<=row.through)found.add(date.slice(-2));
  }
  console.log(`${id}: public Month starts June 1–${row.through.slice(-2)}: ${[...found].sort().join(',')}`);
  expectPublic(JSON.stringify([...found].sort())===JSON.stringify(row.starts),
    `exact starts in bounded observation window, including continuing ${row.through}`);
  for(const date of row.absent){
    const iso=`2027-06-${date}`;
    expectPublic(!eventBar(month,'Course',iso),`no Course Month bar ${iso}`);
    let day=visitDay(g,month,iso,'inspect-absent');
    g.swipe(540,1510,540,780,420);day=shot(`absent-${iso}-at-09`);
    expectPublic(!allNodes(day).some(x=>x.includes('Course')),
      `public Day ${iso} lacks Course at 09:00`);
    month=showMonth(g,day);month=navigateMonth(g,month,'2027-06',`return-${iso}`,12);
  }
  for(const date of [row.starts[0],row.starts[1],row.starts.at(-1)]){
    const iso=`2027-06-${date}`;
    const opened=openEvent(g,month,iso,'Course','09:00',`checkpoint-${date}`);
    const rule=(row.scope==='This and future'&&date<'03')?/every day/i:
      row.unit==='Week'?/every week/i:/every 2 days/i;
    expectPublic(n(opened,'text','09:00 – 10:00')&&n(opened,'text','Base')&&
      publicTexts(opened).some(x=>rule.test(x)),
      `Course ${iso} remains 09:00–10:00 with continuing public rule`);
    month=showMonth(g,opened);month=navigateMonth(g,month,'2027-06',`return-checkpoint-${date}`,12);
  }
  console.log(`${id}: PASS: ${row.scope} ${row.unit} rule, exact bounded starts, absent dates and unbounded tail`);
}catch(e){console.log(`${id}: ${e instanceof ProductMismatch?'FAIL':e instanceof SetupIncomplete?'SETUP_INCOMPLETE':'ENVIRONMENT_ERROR'} ${e.message}`);
  process.exitCode=e instanceof ProductMismatch?1:e instanceof SetupIncomplete?4:2;
}finally{try{cleanup();}catch(e){console.log(`${id}: CLEANUP_FAILURE ${e.message}`);process.exitCode=1;}}
