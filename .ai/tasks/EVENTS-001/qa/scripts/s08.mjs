#!/usr/bin/env node
// S08 Day/Week: two simultaneous public GUI events occupy separate touchable timed lanes.
import {gui,SetupIncomplete,ProductMismatch,requireSetup,expectPublic,
  publicNode,publicTexts,nodeBounds} from './public-gui.mjs';
import {n,createF02Event,openDayFebruary6,scrollToTimed,openDetails,
  deleteFromDetails,timedChip,returnMonthJanuary} from './f02-public-fixtures.mjs';
const view=process.argv[2],id=`QA-EVENTS-001-S08-${view}`;
const g=gui(id),{adb,capture:shot,tap,click}=g;
let created=[],current=null,detailsFor=null;
const expected=['Alpha','Beta'];
function header(xml){
  expectPublic(n(xml,'text','February'),'February view must be visible');
  if(view==='Day')expectPublic(n(xml,'text','Sat')&&n(xml,'text','6'),'Day Feb 6');
  else expectPublic(publicTexts(xml).join('|').includes('Mon|1|Tue|2|Wed|3|Thu|4|Fri|5|Sat|6|Sun|7'),
    'Week Feb 1–7, Saturday column at Feb 6');
}
function switchToWeek(day){
  click(day,'content-desc','Calendar views');const drawer=shot('drawer-Week');
  click(drawer,'text','Week');const week=shot('Week-February-6');header(week);return week;
}
function chip(title){
  current=scrollToTimed(g,current,title);
  const result=timedChip(current,title);
  expectPublic(result,`public timed chip for ${title}`);
  return result;
}
function deleteKnown(title){
  if(detailsFor!==title){
    if(detailsFor){click(current,'content-desc','Back');current=shot('cleanup-back-to-calendar');detailsFor=null;}
    const c=chip(title);tap(c);current=shot(`cleanup-${title}-details`);detailsFor=title;
  }
  current=deleteFromDetails(g,current,title);detailsFor=null;
  created=created.filter(x=>x!==title);
  expectPublic(!timedChip(current,title),`${title} must be absent immediately after deletion`);
}
try{requireSetup(view==='Day'||view==='Week','choose approved Day or Week row');g.preflight();}
catch(e){console.log(`${id}: SETUP_INCOMPLETE ${e.message}`);process.exit(4);}
try{
  current=openDayFebruary6(g,'fixture');
  requireSetup(!publicTexts(current).some(t=>expected.some(x=>t.includes(x))),
    'no Alpha/Beta before fixture creation');
  current=createF02Event(g,current,{title:'Alpha',description:'First'});created.push('Alpha');
  current=createF02Event(g,current,{title:'Beta',description:'Second'});created.push('Beta');
  if(view==='Week')current=switchToWeek(current);else header(current);
  const a=nodeBounds(chip('Alpha')),b=nodeBounds(chip('Beta'));
  const timeOverlap=Math.max(a[1],b[1])<Math.min(a[3],b[3]);
  const disjointX=a[2]<=b[0]||b[2]<=a[0];
  expectPublic(timeOverlap&&disjointX,
    'Alpha/Beta at 09:30 must render as disjoint side-by-side blocks, not merged or hidden');
  console.log(`${id}: public block bounds Alpha=${a.join(',')} Beta=${b.join(',')}`);
  tap(timedChip(current,'Alpha'));current=shot('Alpha-details');detailsFor='Alpha';
  expectPublic(n(current,'text','Alpha')&&n(current,'text','First')&&n(current,'text','09:30 – 10:30'),
    'Alpha details must have First and original interval');
  click(current,'content-desc','Back');detailsFor=null;current=shot('after-Alpha-back');
  chip('Beta');tap(timedChip(current,'Beta'));current=shot('Beta-details');detailsFor='Beta';
  expectPublic(n(current,'text','Beta')&&n(current,'text','Second')&&n(current,'text','09:30 – 10:30'),
    'Beta details must have Second and original interval');
  console.log(`${id}: PASS: both independently touchable side-by-side 09:30 blocks, First/Second details`);
}catch(e){console.log(`${id}: ${e instanceof ProductMismatch?'FAIL':e instanceof SetupIncomplete?'SETUP_INCOMPLETE':'ENVIRONMENT_ERROR'} ${e.message}`);
  process.exitCode=e instanceof ProductMismatch?1:e instanceof SetupIncomplete?4:2;
}finally{
  try{
    for(const title of [...created].reverse())deleteKnown(title);
    if(detailsFor){click(current,'content-desc','Back');current=shot('cleanup-back');detailsFor=null;}
    current=returnMonthJanuary(g,current);
    expectPublic(!publicTexts(current).some(t=>expected.includes(t)),
      'cleanup Month January contains no Alpha/Beta');
    console.log(`${id}: cleanup PASS: Alpha and Beta deleted through public confirmation, Month January`);
  }catch(e){console.log(`${id}: CLEANUP_FAILURE ${e.message}`);process.exitCode=1;}
}
