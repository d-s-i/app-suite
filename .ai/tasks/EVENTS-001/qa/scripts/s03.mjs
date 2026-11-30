#!/usr/bin/env node
// S03: offline one-hour timed creation through public Calendar and its real time/date pickers.
import {gui,SetupIncomplete,ProductMismatch,requireSetup,expectPublic,publicNode,
  publicTexts,allNodes,nodeBounds,pause} from './public-gui.mjs';
const id='QA-EVENTS-001-S03';
const {adb,capture:shot,tap,click,swipe,selectClock,preflight}=gui(id);
const node=(xml,a,v)=>publicNode(xml,a,v);
const eventChip=xml=>allNodes(xml).find(n=>n.includes('content-desc="Dentist at 2027-02-06 09:30"'));
function findVisibleDentist(){
  let day=shot('find-Day');
  for(let i=0;i<4&&!eventChip(day);i++){
    swipe(540,1510,540,780,420);day=shot(`scroll-timed-${i}`);
  }
  expectPublic(eventChip(day),'Dentist timed chip at 09:30 must be publicly visible in Day');
  return day;
}
function cleanup(saved,detailsOpen){
  let current=shot('cleanup-current');
  if(saved){
    if(!detailsOpen){
      if(node(current,'text','×')){click(current,'text','×');current=shot('cleanup-abandoned-editor');}
      if(!eventChip(current))current=findVisibleDentist();
      tap(eventChip(current));current=shot('cleanup-details');
    }
    expectPublic(node(current,'content-desc','Delete'),'open saved Dentist details for public deletion');
    click(current,'content-desc','Delete');let confirm=shot('cleanup-confirm');
    expectPublic(node(confirm,'text','Confirm delete'),'public delete confirmation required');
    click(confirm,'text','Confirm delete');current=shot('cleanup-after-delete');
    expectPublic(!eventChip(current),'Dentist must be absent after GUI deletion');
  }else if(node(current,'text','×')){click(current,'text','×');current=shot('cleanup-discarded-editor');}
  if(!node(current,'content-desc','Wednesday, January 20, 2027')){
    if(node(current,'content-desc','Calendar views')){
      click(current,'content-desc','Calendar views');const drawer=shot('cleanup-drawer');
      click(drawer,'text','Month');current=shot('cleanup-selected-Month');
    }
  }
  if(!node(current,'text','January')){
    expectPublic(node(current,'text','February'),'Month February expected for cleanup');
    swipe(210,930,920,930);current=shot('cleanup-Month-January');
  }
  expectPublic(node(current,'text','January')&&node(current,'content-desc','Wednesday, January 20, 2027'),
    'cleanup must leave Month January');
  console.log(`${id}: cleanup PASS: synthetic Dentist deleted via public confirmation, Month January`);
}
try{preflight();}catch(e){console.log(`${id}: SETUP_INCOMPLETE ${e.message}`);process.exit(4);}
let saved=false,detailsOpen=false;
try{
  let m=shot('before');
  requireSetup(node(m,'text','January')&&node(m,'content-desc','Wednesday, January 20, 2027'),
    'empty Month January required');
  swipe(920,930,210,930);m=shot('Month-February');
  requireSetup(node(m,'text','February')&&!publicTexts(m).includes('Dentist'),
    'February empty of Dentist');
  click(m,'content-desc','Saturday, February 6, 2027');let day=shot('initial-Day');
  expectPublic(node(day,'text','Sat')&&node(day,'text','6'),'Day February 6 before creation');
  click(day,'content-desc','New event');let editor=shot('initial-timed-editor');
  expectPublic(node(editor,'content-desc','Start date')?.includes('6 February')&&
    node(editor,'content-desc','Start time')?.includes('08:00'), 'real timed form/contextual date');
  editor=selectClock(editor,'Start time','09','30','Dentist-start');
  expectPublic(node(editor,'content-desc','End time')?.includes('text="10:30"')&&
    node(editor,'content-desc','End date')?.includes('6 February'),
    'proposed end must be same date at 10:30 UTC');
  for(const field of ['End date','End time']){
    click(editor,'content-desc',field);
    const picker=shot(`editable-${field.replace(' ','-')}`);
    expectPublic(node(picker,'text','Cancel')&&node(picker,'text','OK'),
      `${field} must open a real editable picker`);
    click(picker,'text','Cancel');pause();editor=shot(`after-${field.replace(' ','-')}-cancel`);
    expectPublic(node(editor,'content-desc',field),'end picker cancellation must retain draft');
  }
  expectPublic(node(editor,'content-desc','End time')?.includes('10:30'),
    'canceling end pickers must retain 10:30');
  const [left,top]=nodeBounds(node(editor,'content-desc','Add a title'));
  adb(['shell','input','tap',String(left+80),String(top+30)]);
  adb(['shell','input','text','Dentist']);editor=shot('typed-Dentist');
  expectPublic(node(editor,'text','Dentist'),'typed title must be visible');
  adb(['shell','input','keyevent','4']);pause();editor=shot('ready-to-save');
  click(editor,'text','Save');saved=true;
  day=shot('saved-Day');
  expectPublic(node(day,'text','February')&&node(day,'text','Sat')&&node(day,'text','6')&&
    !node(day,'text','New event'),'Save returns to Day February 6');
  day=findVisibleDentist();tap(eventChip(day));detailsOpen=true;
  const details=shot('details');
  expectPublic(node(details,'text','Dentist')&&node(details,'text','Saturday 6 February 2027')&&
    node(details,'text','09:30 – 10:30'), 'saved UTC interval must be 09:30–10:30, 60 elapsed minutes');
  expectPublic(!publicTexts(details).some(t=>/Description|Reminder|Sign in|Log in/i.test(t)),
    'blank description and unrequested reminder/account rows must be absent');
  console.log(`${id}: PASS: offline creation without GMS/login; editable +1h end, saved 09:30–10:30, no blank description`);
}catch(e){console.log(`${id}: ${e instanceof ProductMismatch?'FAIL':e instanceof SetupIncomplete?'SETUP_INCOMPLETE':'ENVIRONMENT_ERROR'} ${e.message}`);
  process.exitCode=e instanceof ProductMismatch?1:e instanceof SetupIncomplete?4:2;
}finally{try{cleanup(saved,detailsOpen);}catch(e){console.log(`${id}: CLEANUP_FAILURE ${e.message}`);process.exitCode=1;}}
