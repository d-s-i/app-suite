#!/usr/bin/env node
// S28 Examples: one-time deletion preserves independent same-day neighbour in all views.
import {gui,SetupIncomplete,ProductMismatch,requireSetup,expectPublic,
  allNodes,publicTexts} from './public-gui.mjs';
import {n,allDayChip,openDayFebruary6,createF02Event,scrollToTimed,
  openDetails,deleteFromDetails,returnMonthJanuary} from './f02-public-fixtures.mjs';
import {showMonth,navigateMonth,tapMonthDate} from './month-public.mjs';
const mode=process.argv[2],id=`QA-EVENTS-001-S28-${mode}`;
const g=gui(id),{capture:shot,click,tap}=g;
let removeSaved=false,keepSaved=false;
function openFromMonth(current,title){
  let m=showMonth(g,current);m=navigateMonth(g,m,'2027-02','cleanup-February',3);
  const bar=allNodes(m).find(x=>x.includes(`content-desc="${title}, 2027-02-06 through 2027-02-06"`));
  expectPublic(bar,`${title} Month bar for public details`);tap(bar);
  return shot(`${title}-opened-from-Month`);
}
function cleanup(){
  let c=shot('cleanup-current');
  if(n(c,'text','×')){click(c,'text','×');c=shot('cleanup-abandon-editor');}
  for(const [title,exists] of [['Remove',removeSaved],['Keep',keepSaved]]){
    if(!exists)continue;
    if(!n(c,'content-desc','Delete')||!n(c,'text',title))c=openFromMonth(c,title);
    c=deleteFromDetails(g,c,title);
    if(title==='Remove')removeSaved=false;else keepSaved=false;
  }
  const m=returnMonthJanuary(g,c);
  expectPublic(!publicTexts(m).some(x=>/Remove|Keep/.test(x)),
    'Month January empty after public cleanup');
  console.log(`${id}: cleanup PASS: both one-time fixtures removed by GUI`);
}
try{requireSetup(mode==='all-day'||mode==='timed','choose approved S28 all-day/timed row');g.preflight();}
catch(e){console.log(`${id}: SETUP_INCOMPLETE ${e.message}`);process.exit(4);}
try{
  let day=openDayFebruary6(g,'fixture');
  requireSetup(!allNodes(day).some(x=>/Remove|Keep/.test(x)),
    'empty February 6 before unrelated fixtures');
  day=createF02Event(g,day,{title:'Remove',allDay:mode==='all-day',time:'09:30'});removeSaved=true;
  day=createF02Event(g,day,{title:'Keep',allDay:true,description:'Unrelated'});keepSaved=true;
  if(mode==='timed')day=scrollToTimed(g,day,'Remove');
  let details=openDetails(g,day,{title:'Remove',allDay:mode==='all-day'});
  day=deleteFromDetails(g,details,'Remove');removeSaved=false;
  let month=showMonth(g,day);month=navigateMonth(g,month,'2027-02','inspect-Month',3);
  expectPublic(!allNodes(month).some(x=>/text="Remove"|content-desc="Remove,/.test(x))&&
    allNodes(month).some(x=>x.includes('content-desc="Keep, 2027-02-06 through 2027-02-06"')),
    'Month February 6 excludes Remove but retains Keep');
  click(month,'content-desc','Calendar views');let drawer=shot('week-drawer');
  click(drawer,'text','Week');let week=shot('selected-Week');
  expectPublic(!allNodes(week).some(x=>x.includes('Remove'))&&
    allNodes(week).some(x=>x.includes('Keep')),
    'Week excludes Remove but displays independent all-day Keep');
  day=tapMonthDate(g,showMonth(g,week),'2027-02-06');
  expectPublic(!allNodes(day).some(x=>x.includes('Remove'))&&allDayChip(day,'Keep'),
    'Day February 6 excludes Remove and retains Keep');
  details=openDetails(g,day,{title:'Keep',allDay:true});
  expectPublic(n(details,'text','Unrelated')&&n(details,'text','All day'),
    'unchanged Keep details retain Unrelated description');
  console.log(`${id}: PASS: one-time ${mode} Remove deleted, Keep preserved in Month/Week/Day`);
}catch(e){console.log(`${id}: ${e instanceof ProductMismatch?'FAIL':e instanceof SetupIncomplete?'SETUP_INCOMPLETE':'ENVIRONMENT_ERROR'} ${e.message}`);
  process.exitCode=e instanceof ProductMismatch?1:e instanceof SetupIncomplete?4:2;
}finally{try{cleanup();}catch(e){console.log(`${id}: CLEANUP_FAILURE ${e.message}`);process.exitCode=1;}}
