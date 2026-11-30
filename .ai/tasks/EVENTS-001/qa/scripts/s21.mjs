#!/usr/bin/env node
// S21 Examples: one-time all-day/timed conversion through public Calendar controls.
import {gui,SetupIncomplete,ProductMismatch,requireSetup,expectPublic,
  allNodes,publicTexts,nodeBounds,pause} from './public-gui.mjs';
import {n,allDayChip,timedChip,openDayFebruary6,createF02Event,
  scrollToTimed,openDetails,deleteFromDetails,returnMonthJanuary} from './f02-public-fixtures.mjs';
import {showMonth,navigateMonth,tapMonthDate} from './month-public.mjs';
const mode=process.argv[2],target=mode==='all-day'?'timed':'all-day';
const id=`QA-EVENTS-001-S21-${mode}`,g=gui(id),{adb,capture:shot,tap,click,selectClock}=g;
let created=false;
function cleanup(){
  let xml=shot('cleanup-current');
  if(n(xml,'text','Cancel')&&n(xml,'text','OK')){click(xml,'text','Cancel');xml=shot('cleanup-cancel-picker');}
  if(n(xml,'text','×')){click(xml,'text','×');xml=shot('cleanup-abandon-editor');}
  if(created){
    if(!n(xml,'content-desc','Delete')){
      let m=showMonth(g,xml);m=navigateMonth(g,m,'2027-02','cleanup-February',3);
      const bar=allNodes(m).find(x=>x.includes('content-desc="Switch, 2027-02-06 through 2027-02-06"'));
      expectPublic(bar,'Switch public Month bar available for cleanup');tap(bar);
      xml=shot('cleanup-Switch-details');
    }
    xml=deleteFromDetails(g,xml,'Switch');created=false;
  }
  const m=returnMonthJanuary(g,xml);
  expectPublic(!publicTexts(m).includes('Switch'),'no Switch left after GUI deletion');
  console.log(`${id}: cleanup PASS: one Switch deleted, Month January restored`);
}
try{requireSetup(mode==='all-day'||mode==='timed','choose approved original mode all-day or timed');g.preflight();}
catch(e){console.log(`${id}: SETUP_INCOMPLETE ${e.message}`);process.exit(4);}
try{
  let day=openDayFebruary6(g,'fixture');
  requireSetup(!allNodes(day).some(x=>x.includes('Switch')),'empty Day February 6');
  day=createF02Event(g,day,{title:'Switch',allDay:mode==='all-day',time:'09:30'});
  created=true;
  if(mode==='timed')day=scrollToTimed(g,day,'Switch');
  let details=openDetails(g,day,{title:'Switch',allDay:mode==='all-day'});
  click(details,'content-desc','Edit');let editor=shot('edit-Switch');
  const [l,t,r,b]=nodeBounds(n(editor,'content-desc','All day'));
  adb(['shell','input','tap',String(r-60),String(Math.floor((t+b)/2))]);
  editor=shot(`converted-to-${target}`);
  const endDate=n(editor,'content-desc','End date');
  expectPublic(endDate?.includes('6 February'),'editable February 6 end date remains');
  if(target==='timed'){
    expectPublic(n(editor,'content-desc','Start time')&&n(editor,'content-desc','End time')?.includes('09:00'),
      'all-day to timed proposes 08:00–09:00 and both editable hour controls');
    editor=selectClock(editor,'Start time','09','00','converted-start');
    expectPublic(n(editor,'content-desc','End time')?.includes('10:00'),
      'explicitly chosen 09:00 start proposes one-hour end 10:00');
  }else{
    expectPublic(!n(editor,'content-desc','Start time')&&!n(editor,'content-desc','End time'),
      'timed to all-day hides hour controls and keeps editable inclusive end date');
  }
  click(editor,'content-desc','End date');let picker=shot('end-date-opened');
  expectPublic(n(picker,'text','Cancel')&&n(picker,'text','OK'),
    'End date opens real platform picker');
  click(picker,'text','Cancel');editor=shot('end-date-cancelled');
  if(target==='timed'){
    click(editor,'content-desc','End time');picker=shot('end-time-opened');
    expectPublic(n(picker,'text','Cancel')&&n(picker,'text','OK'),
      'End time opens public time dial');
    click(picker,'text','Cancel');editor=shot('end-time-cancelled');
  }
  click(editor,'text','Save');let current=shot('after-conversion-save');
  const m=showMonth(g,current),feb=navigateMonth(g,m,'2027-02','inspect-February',3);
  const bars=allNodes(feb).filter(x=>x.includes('content-desc="Switch, 2027-02-06 through 2027-02-06"'));
  expectPublic(bars.length===1,'exactly one saved Switch in Month February 6');
  day=tapMonthDate(g,feb,'2027-02-06');
  if(target==='timed')day=scrollToTimed(g,day,'Switch','09:00');
  const allDay=allDayChip(day,'Switch');
  const timed=timedChip(day,'Switch','09:00');
  expectPublic(target==='all-day'?Boolean(allDay)&&!timed:Boolean(timed)&&!allDay,
    'only the chosen mode represented on Day February 6');
  details=openDetails(g,day,{title:'Switch',allDay:target==='all-day',time:'09:00'});
  expectPublic(target==='all-day'?n(details,'text','All day'):
    n(details,'text','09:00 – 10:00'),
    `Switch details show ${target==='all-day'?'All day':'09:00–10:00'}`);
  console.log(`${id}: PASS: one event converted from ${mode} to ${target}, matching editable end controls`);
}catch(e){console.log(`${id}: ${e instanceof ProductMismatch?'FAIL':e instanceof SetupIncomplete?'SETUP_INCOMPLETE':'ENVIRONMENT_ERROR'} ${e.message}`);
  process.exitCode=e instanceof ProductMismatch?1:e instanceof SetupIncomplete?4:2;
}finally{try{cleanup();}catch(e){console.log(`${id}: CLEANUP_FAILURE ${e.message}`);process.exitCode=1;}}
