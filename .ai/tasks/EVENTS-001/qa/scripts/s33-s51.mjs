#!/usr/bin/env node
// S33/S51: weekly origin clock and chosen elapsed duration across Paris spring DST.
import {gui,SetupIncomplete,ProductMismatch,requireSetup,expectPublic,
  allNodes,publicTexts} from './public-gui.mjs';
import {n} from './f02-public-fixtures.mjs';
import {showMonth,navigateMonth,tapMonthDate} from './month-public.mjs';
import {fillText,openEvent,eventBar} from './f05-public-fixtures.mjs';
import {changePhoneZone} from './settings-public.mjs';
const key=process.argv[2],id=`QA-EVENTS-001-${key}`,duration=key==='S51'?120:60;
const g=gui(id),{adb,capture:shot,tap,click,selectClock,chooseRepeat}=g;
let created=false;
const paris=['2027-03-21','2027-03-28','2027-04-04','2027-04-11'];
function cleanup(){
  let c=shot('cleanup-current');
  if(n(c,'text','This occurrence')&&n(c,'text','Cancel')&&n(c,'text','Edit recurring event')){
    click(c,'text','Cancel');c=shot('cleanup-cancel-edit-scope');
  }
  if(n(c,'text','×')){click(c,'text','×');c=shot('cleanup-abandon-editor');}
  if(created){
    let month=showMonth(g,c);month=navigateMonth(g,month,'2027-03','cleanup-March',12);
    const bar=eventBar(month,'Course','2027-03-21');
    expectPublic(bar,'original Course March 21 bar available for whole-series deletion');tap(bar);
    let details=shot('cleanup-Course-details');click(details,'content-desc','Delete');
    let warning=shot('cleanup-delete-scope');
    const entire=allNodes(warning).find(x=>x.includes('text="Entire series"'));
    expectPublic(entire,'public whole-series deletion choice');tap(entire);
    warning=shot('cleanup-confirm');
    expectPublic(n(warning,'text','Confirm delete'),'public final series confirmation');
    click(warning,'text','Confirm delete');c=shot('cleanup-deleted');created=false;
  }
  if(adb(['shell','getprop','persist.sys.timezone']).trim()!=='Europe/Paris')
    c=changePhoneZone(g,'Europe/Paris','restore-Paris');
  let month=showMonth(g,c);month=navigateMonth(g,month,'2027-01','cleanup-origin',12);
  expectPublic(!allNodes(month).some(x=>x.includes('Course')),
    'Month January restored after GUI series deletion');
  console.log(`${id}: cleanup PASS: Course series GUI-deleted, Paris restored`);
}
try{requireSetup(key==='S33'||key==='S51','choose S33 or S51');g.preflight({zone:'Europe/Paris'});}
catch(e){console.log(`${id}: SETUP_INCOMPLETE ${e.message}`);process.exit(4);}
try{
  let month=shot('initial-Month');requireSetup(n(month,'text','January')&&
    !allNodes(month).some(x=>x.includes('Course')),'empty Month January in Paris');
  month=navigateMonth(g,month,'2027-03','lower-month',12);
  let day=tapMonthDate(g,month,'2027-03-21');
  click(day,'content-desc','New event');let editor=shot('new-Course-editor');
  const hour=key==='S33'?'09':'01',minute=key==='S33'?'00':'30';
  editor=selectClock(editor,'Start time',hour,minute,'Course-start');
  if(key==='S51'){
    editor=selectClock(editor,'End time','03','30','Course-chosen-end');
    expectPublic(n(editor,'content-desc','End time')?.includes('03:30'),
      'owner chose 03:30 end instead of the one-hour default');
  }
  editor=chooseRepeat(editor,'Week',1,'Course-weekly');
  expectPublic(!publicTexts(editor).some(x=>/after count|until date|ending count/i.test(x)),
    'new weekly Course has no ending choice');
  editor=fillText(g,editor,'Add a title','Course','Course-title');
  click(editor,'text','Save');created=true;let current=shot('Course-saved-Paris');
  for(let i=0;i<paris.length;i++){
    const iso=paris[i],time=key==='S33'?'09:00':'01:30';
    const details=openEvent(g,current,iso,'Course',time,`Paris-${i}`);
    const end=key==='S33'?'10:00':i===1?'04:30':'03:30';
    expectPublic(n(details,'text',`${time} – ${end}`)&&
      publicTexts(details).some(x=>/every week/i.test(x)),
      `${iso} Paris interval ${time}–${end} with unbounded weekly rule`);
    current=details;
  }
  if(key==='S33'){
    current=changePhoneZone(g,'America/New_York','display-NY');
    const times=['04:00','03:00','03:00','03:00'];
    for(let i=0;i<paris.length;i++){
      const iso=paris[i],time=times[i],end=time==='04:00'?'05:00':'04:00';
      const details=openEvent(g,current,iso,'Course',time,`NY-${i}`);
      expectPublic(n(details,'text',`${time} – ${end}`),
        `${iso} NY display ${time}–${end}, 60 elapsed minutes`);
      click(details,'content-desc','Edit');let scope=shot(`NY-${i}-edit-scope`);
      expectPublic(n(scope,'text','This occurrence'),'public occurrence edit scope');
      click(scope,'text','This occurrence');editor=shot(`NY-${i}-origin-editor`);
      expectPublic(n(editor,'content-desc','Start time')?.includes('09:00')&&
        publicTexts(editor).some(x=>x.includes('Europe/Paris')),
        `${iso} still edits origin at 09:00 Europe/Paris`);
      click(editor,'text','×');current=shot(`NY-${i}-editor-abandoned`);
    }
    console.log(`${id}: PASS: four weekly NY starts 04/03/03/03, origin 09:00 Paris, 60 elapsed minutes`);
  }else{
    current=changePhoneZone(g,'Etc/UTC','display-UTC');
    const times=[
      ['2027-03-21','00:30','02:30'],
      ['2027-03-28','00:30','02:30'],
      ['2027-04-03','23:30','01:30'],
      ['2027-04-10','23:30','01:30'],
    ];
    for(let i=0;i<times.length;i++){
      const [iso,start,end]=times[i];
      const details=openEvent(g,current,iso,'Course',start,`UTC-${i}`);
      expectPublic(n(details,'text',`${start} – ${end}`),
        `${iso} UTC interval ${start}–${end} proves 120 elapsed minutes`);
      current=details;
    }
    console.log(`${id}: PASS: four Paris spans across gap and four UTC intervals of 120 elapsed minutes`);
  }
}catch(e){console.log(`${id}: ${e instanceof ProductMismatch?'FAIL':e instanceof SetupIncomplete?'SETUP_INCOMPLETE':'ENVIRONMENT_ERROR'} ${e.message}`);
  process.exitCode=e instanceof ProductMismatch?1:e instanceof SetupIncomplete?4:2;
}finally{try{cleanup();}catch(e){console.log(`${id}: CLEANUP_FAILURE ${e.message}`);process.exitCode=1;}}
