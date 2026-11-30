#!/usr/bin/env node
// S38 Examples: exclusive midnight end and next-day fragment through public Month/Week/Day.
import {gui,SetupIncomplete,ProductMismatch,requireSetup,expectPublic,
  allNodes,publicTexts,nodeBounds,pause} from './public-gui.mjs';
import {n} from './f02-public-fixtures.mjs';
import {showMonth,navigateMonth,tapMonthDate} from './month-public.mjs';
import {eventChip,findChip,fillText} from './f05-public-fixtures.mjs';
const rows={
  'Month-2259':{view:'Month',start:'22:59',end:'23:59',last:'2027-01-15'},
  'Month-2300':{view:'Month',start:'23:00',end:'00:00',last:'2027-01-15'},
  'Month-2330':{view:'Month',start:'23:30',end:'00:30',last:'2027-01-16'},
  'Week-2259':{view:'Week',start:'22:59',end:'23:59',last:'2027-01-15'},
  'Week-2300':{view:'Week',start:'23:00',end:'00:00',last:'2027-01-15'},
  'Week-2330':{view:'Week',start:'23:30',end:'00:30',last:'2027-01-16'},
  'Day-2259':{view:'Day',start:'22:59',end:'23:59',last:'2027-01-15'},
  'Day-2300':{view:'Day',start:'23:00',end:'00:00',last:'2027-01-15'},
  'Day-2330':{view:'Day',start:'23:30',end:'00:30',last:'2027-01-16'},
};
const key=process.argv[2],row=rows[key],id=`QA-EVENTS-001-S38-${key}`;
const g=gui(id),{adb,capture:shot,click,tap,swipe,selectClock,selectExactMinute}=g;
let created=false,deleted=false;
const first='2027-01-15',second='2027-01-16';
const bar=(month,last)=>allNodes(month).find(x=>
  x.includes(`content-desc="Night, ${first} through ${last}"`));
function selectView(xml,view){
  if(view==='Day')return xml;
  click(xml,'content-desc','Calendar views');const drawer=shot(`drawer-${view}`);
  click(drawer,'text',view);return shot(`selected-${view}`);
}
function cleanup(){
  let c=shot('cleanup-current');
  if(n(c,'text','Cancel')&&n(c,'text','OK')){click(c,'text','Cancel');c=shot('cleanup-cancel-picker');}
  if(n(c,'text','×')){click(c,'text','×');c=shot('cleanup-abandon-editor');}
  if(created){
    if(!n(c,'content-desc','Delete')){
      c=showMonth(g,c);c=navigateMonth(g,c,'2027-01','cleanup-month',3);
      const visible=bar(c,row.last)||bar(c,first);
      expectPublic(visible,'Night Month bar reachable for public deletion');tap(visible);
      c=shot('cleanup-Night-details');
    }
    click(c,'content-desc','Delete');let warning=shot('cleanup-confirm');
    expectPublic(n(warning,'text','Confirm delete'),'one-time Night deletion confirmation');
    click(warning,'text','Confirm delete');c=shot('cleanup-deleted');created=false;deleted=true;
  }
  c=showMonth(g,c);c=navigateMonth(g,c,'2027-01','cleanup-origin',3);
  expectPublic(!allNodes(c).some(x=>x.includes('Night')),
    'Month January Night absent after GUI cleanup');
  console.log(`${id}: cleanup PASS: ${deleted?'Night deleted once':'unsaved Night draft abandoned'} and Month January restored`);
}
try{requireSetup(Boolean(row),'choose approved S38 view/start row');g.preflight();}
catch(e){console.log(`${id}: SETUP_INCOMPLETE ${e.message}`);process.exit(4);}
try{
  let month=shot('initial-Month');
  requireSetup(n(month,'text','January')&&!allNodes(month).some(x=>x.includes('Night')),
    'empty Month January 2027 initial state');
  let current=tapMonthDate(g,month,first);current=selectView(current,row.view);
  click(current,'content-desc','New event');let editor=shot('new-Night-editor');
  expectPublic(n(editor,'content-desc','Start date'),'public Night start-date field');
  if(!n(editor,'content-desc','Start date').includes('15 January')){
    click(editor,'content-desc','Start date');const picker=shot('January-15-picker');
    expectPublic(n(picker,'content-desc','15 January 2027'),
      'January 15 selectable in the public platform picker');
    tap(n(picker,'content-desc','15 January 2027'));
    click(picker,'text','OK');pause();editor=shot('January-15-draft');
  }
  expectPublic(n(editor,'content-desc','Start date')?.includes('15 January')&&
    n(editor,'content-desc','End date')?.includes('15 January'),
    'Night start January 15 and untouched default end follows start date');
  const [hour,minute]=row.start.split(':');
  editor=minute==='59'?selectExactMinute(editor,'Start time',hour,minute,'Night-start'):
    selectClock(editor,'Start time',hour,minute,'Night-start');
  expectPublic(n(editor,'content-desc','End time')?.includes(row.end)&&
    n(editor,'content-desc','End date')?.includes(row.end==='23:59'?'15 January':'16 January'),
    'default +1 hour proposes exact end date/time, including midnight exclusivity');
  editor=fillText(g,editor,'Add a title','Night','Night-title');
  click(editor,'text','Save');created=true;current=shot('Night-saved-view');
  expectPublic(!n(current,'text','Save'),'one-time Night editor closed after Save');
  month=showMonth(g,current);month=navigateMonth(g,month,'2027-01','inspect-Month',3);
  const visible=bar(month,row.last);
  expectPublic(visible&&allNodes(month).filter(x=>/content-desc="Night, 2027-01-15 through/.test(x)).length===1,
    `one logical Night bar ends on ${row.last}`);
  tap(visible);let details=shot('start-fragment-details');
  const expectedDate=row.end==='23:59'?'Friday 15 January 2027':
    'Friday 15 January 2027 – Saturday 16 January 2027';
  expectPublic(n(details,'text','Night')&&n(details,'text',expectedDate)&&
    n(details,'text',`${row.start} – ${row.end}`),
    'saved detail identifies original Jan15 start and computed +1h interval');
  click(details,'content-desc','Back');month=shot('returned-Month');
  let day=tapMonthDate(g,month,first);
  day=findChip(g,day,'Night',first,row.start,'start-fragment');
  tap(eventChip(day,'Night',first,row.start));details=shot('Day-Jan15-fragment-details');
  expectPublic(n(details,'text',expectedDate)&&n(details,'text',`${row.start} – ${row.end}`),
    'Jan15 Day fragment opens original Night');
  click(details,'content-desc','Back');day=shot('returned-Day-Jan15');
  month=showMonth(g,day);month=navigateMonth(g,month,'2027-01','navigate-Jan16',3);
  day=tapMonthDate(g,month,second);
  const overnight=allNodes(day).find(x=>x.includes('content-desc="Night at '));
  expectPublic(Boolean(overnight)===(row.last===second),
    `Jan16 Day fragment ${row.last===second?'present':'absent'}; exact midnight exclusive`);
  if(overnight){
    tap(overnight);details=shot('Day-Jan16-fragment-details');
    expectPublic(n(details,'text',expectedDate)&&n(details,'text',`${row.start} – ${row.end}`),
      'Jan16 Day fragment opens same original Jan15 Night');
    click(details,'content-desc','Back');day=shot('returned-Day-Jan16');
  }
  if(row.view==='Week'){
    let week=selectView(day,'Week');
    const nextFragment=allNodes(week).some(x=>x.includes('Night')&&x.includes('2027-01-16'));
    expectPublic(nextFragment===(row.last===second),
      'Week midnight next-date fragment follows exclusive end');
    for(let i=0;i<6&&!allNodes(week).some(x=>x.includes('Night')&&x.includes('2027-01-15'));i++){
      swipe(540,1510,540,780,420);week=shot(`Week-Jan15-late-scroll-${i}`);
    }
    expectPublic(allNodes(week).some(x=>x.includes('Night')&&x.includes('2027-01-15')),
      'Week also represents original Jan15 late Night fragment');
  }
  if(row.view==='Month')expectPublic(bar(month,row.last),
    'Month occupies exactly saved Jan15–last-date range');
  console.log(`${id}: PASS: ${row.view} ${row.start}→${row.end}, Jan16 ${row.last===second?'present':'absent'}, one Night`);
}catch(e){console.log(`${id}: ${e instanceof ProductMismatch?'FAIL':e instanceof SetupIncomplete?'SETUP_INCOMPLETE':'ENVIRONMENT_ERROR'} ${e.message}`);
  process.exitCode=e instanceof ProductMismatch?1:e instanceof SetupIncomplete?4:2;
}finally{try{cleanup();}catch(e){console.log(`${id}: CLEANUP_FAILURE ${e.message}`);process.exitCode=1;}}
