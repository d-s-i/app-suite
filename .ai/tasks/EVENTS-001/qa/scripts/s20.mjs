#!/usr/bin/env node
// S20: create, edit and delete a single event using only public Calendar controls.
import {gui,SetupIncomplete,ProductMismatch,requireSetup,expectPublic,
  allNodes,publicTexts,nodeBounds,pause} from './public-gui.mjs';
import {n,openDayFebruary6,createF02Event,scrollToTimed,openDetails,
  deleteFromDetails} from './f02-public-fixtures.mjs';
import {showMonth,navigateMonth,tapMonthDate} from './month-public.mjs';
const id='QA-EVENTS-001-S20',g=gui(id),{adb,capture:shot,tap,click,selectClock}=g;
let created=false,edited=false;
const movedChip=xml=>allNodes(xml).find(x=>
  x.includes('content-desc="Consultation at 2027-02-07 11:00"'));
function scrollToMoved(day){
  for(let i=0;i<4&&!movedChip(day);i++){
    g.swipe(540,1510,540,780,420);day=shot(`Consultation-Feb7-scroll-${i}`);
  }
  expectPublic(movedChip(day),'Consultation at 11:00 on February 7 reachable in public Day');
  return day;
}
function replace(editor,field,oldText,newText,label){
  const node=n(editor,'content-desc',field);expectPublic(node,`editable ${field} visible`);
  tap(node);adb(['shell','input','keyevent','KEYCODE_MOVE_END']);
  for(let i=0;i<oldText.length;i++)adb(['shell','input','keyevent','KEYCODE_DEL']);
  adb(['shell','input','text',newText]);
  editor=shot(`${label}-typed`);
  expectPublic(n(editor,'text',newText)&&!n(editor,'text',oldText),
    `${field} replaced publicly, without old text`);
  adb(['shell','input','keyevent','4']);pause();return shot(`${label}-keyboard-closed`);
}
function dayAt(xml,iso,label){
  let m=showMonth(g,xml);m=navigateMonth(g,m,iso.slice(0,7),label,4);
  return tapMonthDate(g,m,iso);
}
function cleanup(){
  let xml=shot('cleanup-current');
  if(n(xml,'text','×')){click(xml,'text','×');xml=shot('cleanup-abandon-editor');}
  if(created){
    if(!n(xml,'content-desc','Delete')){
      if(edited){
        let month=showMonth(g,xml);month=navigateMonth(g,month,'2027-02','cleanup-moved',4);
        const bar=allNodes(month).find(x=>
          x.includes('content-desc="Consultation, 2027-02-07 through 2027-02-07"'));
        expectPublic(bar,'public Consultation Month bar for cleanup');tap(bar);
        xml=shot('cleanup-moved-details');
      }else{
        let day=dayAt(xml,'2027-02-06','cleanup-Dentist');day=scrollToTimed(g,day,'Dentist');
        xml=openDetails(g,day,{title:'Dentist'});
      }
    }
    xml=deleteFromDetails(g,xml,edited?'Consultation':'Dentist');created=false;
  }
  const m=showMonth(g,xml),j=navigateMonth(g,m,'2027-01','cleanup-origin',4);
  expectPublic(!publicTexts(j).some(x=>/Dentist|Consultation/.test(x)),
    'Month January restored without synthetic event');
  console.log(`${id}: cleanup PASS: one saved event deleted through public confirmation`);
}
try{g.preflight();}catch(e){console.log(`${id}: SETUP_INCOMPLETE ${e.message}`);process.exit(4);}
try{
  let day=openDayFebruary6(g,'fixture');
  requireSetup(!publicTexts(day).some(x=>/Dentist|Consultation/.test(x)),
    'empty February 6 before one-time event creation');
  day=createF02Event(g,day,{title:'Dentist',description:'Checkup',time:'09:30'});created=true;
  day=scrollToTimed(g,day,'Dentist');let details=openDetails(g,day,{title:'Dentist'});
  expectPublic(n(details,'text','Checkup')&&n(details,'text','09:30 – 10:30'),
    'original Dentist 09:30–10:30 with Checkup visible');
  click(details,'content-desc','Edit');let editor=shot('edit-Dentist');
  editor=replace(editor,'Add a title','Dentist','Consultation','title');
  editor=replace(editor,'Description','Checkup','Followup','description');
  click(editor,'content-desc','Start date');let picker=shot('start-date-picker');
  expectPublic(n(picker,'content-desc','07 February 2027'),
    'public date picker offers February 7');
  tap(n(picker,'content-desc','07 February 2027'));
  click(picker,'text','OK');pause();editor=shot('February-7-selected');
  expectPublic(n(editor,'content-desc','Start date')?.includes('7 February'),
    'draft start date moved to February 7');
  editor=selectClock(editor,'Start time','11','00','Consultation-start');
  expectPublic(n(editor,'content-desc','End date')?.includes('7 February')&&
    n(editor,'content-desc','End time')?.includes('12:00'),
    'one-hour calculated end follows edited start without explicit end edit');
  click(editor,'text','Save');edited=true;let current=shot('after-edit-save');
  expectPublic(!n(current,'text','Save'),'editor closed after one-time edit');
  let six=dayAt(current,'2027-02-06','inspect-six');
  expectPublic(!allNodes(six).some(x=>x.includes('Dentist')||x.includes('Consultation')),
    'February 6 no longer represents Dentist or Consultation');
  let seven=dayAt(six,'2027-02-07','inspect-seven');
  seven=scrollToMoved(seven);
  const hits=allNodes(seven).filter(x=>x.includes('content-desc="Consultation at 2027-02-07 11:00"'));
  expectPublic(hits.length===1&&!allNodes(seven).some(x=>x.includes('Dentist')),
    'exactly one Consultation at 11:00 on February 7, no Dentist');
  tap(movedChip(seven));details=shot('Consultation-Feb7-details');
  expectPublic(n(details,'text','Consultation')&&n(details,'text','Followup')&&n(details,'text','11:00 – 12:00')&&
    publicTexts(details).some(x=>/7 February 2027/.test(x)),
    'saved February 7 Consultation shows Followup and UTC 11:00–12:00');
  console.log(`${id}: PASS: one-time edit moved/renamed one event, +1 hour end, original absent`);
}catch(e){console.log(`${id}: ${e instanceof ProductMismatch?'FAIL':e instanceof SetupIncomplete?'SETUP_INCOMPLETE':'ENVIRONMENT_ERROR'} ${e.message}`);
  process.exitCode=e instanceof ProductMismatch?1:e instanceof SetupIncomplete?4:2;
}finally{try{cleanup();}catch(e){console.log(`${id}: CLEANUP_FAILURE ${e.message}`);process.exitCode=1;}}
