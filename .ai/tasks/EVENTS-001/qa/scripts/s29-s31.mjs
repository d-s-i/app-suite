#!/usr/bin/env node
// S29/S30/S31: public one-occurrence/whole-series deletion, cancellation, navigation.
import {gui,SetupIncomplete,ProductMismatch,requireSetup,expectPublic,
  allNodes,publicTexts} from './public-gui.mjs';
import {n} from './f02-public-fixtures.mjs';
import {showMonth,navigateMonth} from './month-public.mjs';
import {createDailyCourse,openEvent,visitDay,eventBar,eventChip,findChip,
  removeCourseSeries} from './f05-public-fixtures.mjs';
const key=process.argv[2],valid=new Set(['S29-one','S29-whole','S30-one','S30-whole','S31']);
const id=`QA-EVENTS-001-${key}`,g=gui(id),{capture:shot,click,tap}=g;
let created=false;
function cleanup(){
  let c=shot('cleanup-current');
  if(n(c,'text','Delete event?')&&n(c,'text','Cancel')){
    click(c,'text','Cancel');c=shot('cleanup-cancel-deletion');
  }
  if(created)removeCourseSeries(g,c);
  else {let m=showMonth(g,c);m=navigateMonth(g,m,'2027-01','cleanup-origin',12);
    console.log(`${id}: cleanup PASS: Month January restored, no remaining fixture`);}
}
try{requireSetup(valid.has(key),'choose approved S29/S30 one/whole or S31');g.preflight();}
catch(e){console.log(`${id}: SETUP_INCOMPLETE ${e.message}`);process.exit(4);}
try{
  let current=createDailyCourse(g);created=true;
  const details=openEvent(g,current,'2027-06-03','Course','09:00','delete-June3');
  click(details,'content-desc','Delete');let prompt=shot('delete-scope');
  expectPublic(n(prompt,'text','This occurrence')&&n(prompt,'text','Entire series')&&
    !n(prompt,'text','This and future'),'only occurrence/whole deletion scopes publicly offered');
  const scope=key.endsWith('whole')?'Entire series':'This occurrence';
  click(prompt,'text',scope);prompt=shot('scope-selected');
  expectPublic(n(prompt,'text','Confirm delete')&&n(prompt,'text','Cancel'),
    'deletion remains pending until public confirmation');
  if(key.startsWith('S30')){
    click(prompt,'text','Cancel');current=shot('delete-cancelled');
    expectPublic(n(current,'text','Course'),'Cancel retains original Course details');
  }else{
    click(prompt,'text','Confirm delete');current=shot('deletion-confirmed');
  }
  let month=showMonth(g,current);month=navigateMonth(g,month,'2027-06','inspect-June',12);
  if(key==='S31'){
    month=navigateMonth(g,month,'2027-07','leave-June',12);
    expectPublic(n(month,'text','July'),'public navigation leaves June');
    month=navigateMonth(g,month,'2027-06','return-June',12);
  }
  const wanted=key==='S29-whole'?[]:
    key==='S29-one'||key==='S31'?['01','02','04','05','06','07','08','09','10']:
      ['01','02','03','04','05','06','07','08','09','10'];
  const starts=new Set();
  for(const x of allNodes(month)){
    const iso=x.match(/content-desc="Course, (2027-06-\d\d) through 2027-06-\d\d"/)?.[1];
    if(iso&&iso>='2027-06-01'&&iso<='2027-06-10')starts.add(iso.slice(-2));
  }
  console.log(`${id}: public Course Month June1–10 starts: ${[...starts].sort().join(',')}`);
  expectPublic(JSON.stringify([...starts].sort())===JSON.stringify(wanted),
    `exact expected Course starts, count ${wanted.length}, no compensating new occurrence`);
  if(key==='S29-whole'){
    const day=visitDay(g,month,'2027-06-03','inspect-absent');
    expectPublic(!allNodes(day).some(x=>x.includes('Course')),
      'whole-series deletion leaves June 3 Day empty');
    created=false;
  }else if(key==='S29-one'||key==='S31'){
    const day=visitDay(g,month,'2027-06-03','inspect-cancellation');
    expectPublic(!allNodes(day).some(x=>x.includes('Course')),
      'only June 3 remains absent after navigation');
    month=showMonth(g,day);month=navigateMonth(g,month,'2027-06','return-after-absence',12);
    for(const date of key==='S31'?['02','04','06']:['01','05','06']){
      const iso=`2027-06-${date}`;
      const details=openEvent(g,month,iso,'Course','09:00',`neighbour-${date}`);
      expectPublic(n(details,'text','Base')&&n(details,'text','09:00 – 10:00'),
        `unchanged daily occurrence ${iso} at 09:00`);
      month=showMonth(g,details);month=navigateMonth(g,month,'2027-06',`return-${date}`,12);
    }
  }else{
    for(const date of ['01','02','03','04','05','06']){
      const iso=`2027-06-${date}`;
      expectPublic(eventBar(month,'Course',iso),`Cancel retains Course ${iso}`);
    }
    for(const date of ['03','06']){
      const iso=`2027-06-${date}`;
      let day=visitDay(g,month,iso,`cancelled-${date}`);
      day=findChip(g,day,'Course',iso,'09:00',`cancelled-${date}`);
      expectPublic(eventChip(day,'Course',iso,'09:00'),
        `Cancel keeps ${iso} 09:00 in public Day`);
      month=showMonth(g,day);month=navigateMonth(g,month,'2027-06',`return-${date}`,12);
    }
  }
  console.log(`${id}: PASS: ${scope}, ${key.startsWith('S30')?'cancel preserved all starts':
    key==='S29-whole'?'whole series removed':'single position removed without affecting unbounded tail'}`);
}catch(e){console.log(`${id}: ${e instanceof ProductMismatch?'FAIL':e instanceof SetupIncomplete?'SETUP_INCOMPLETE':'ENVIRONMENT_ERROR'} ${e.message}`);
  process.exitCode=e instanceof ProductMismatch?1:e instanceof SetupIncomplete?4:2;
}finally{try{cleanup();}catch(e){console.log(`${id}: CLEANUP_FAILURE ${e.message}`);process.exitCode=1;}}
