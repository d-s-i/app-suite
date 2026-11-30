#!/usr/bin/env node
// One S04 Examples row per invocation: mandatory title validation through public Calendar GUI.
import {gui,SetupIncomplete,ProductMismatch,requireSetup,expectPublic,publicNode,
  publicTexts,nodeBounds,pause} from './public-gui.mjs';
const kind=process.argv[2],id=`QA-EVENTS-001-S04-${kind}`;
const {adb,capture:shot,tap,click,swipe,selectClock,preflight}=gui(id);
const node=(xml,a,v)=>publicNode(xml,a,v);
function restore(){
  let current=shot('cleanup-current');
  if(node(current,'text','×')){click(current,'text','×');current=shot('cleanup-closed-editor');}
  if(node(current,'text','Dentist'))throw new Error('unexpected saved Dentist requires public GUI deletion');
  if(!node(current,'text','January')){
    if(!node(current,'content-desc','Wednesday, January 20, 2027')&&
       node(current,'content-desc','Calendar views')){
      click(current,'content-desc','Calendar views');const d=shot('cleanup-drawer');
      click(d,'text','Month');current=shot('cleanup-selected-Month');
    }
    expectPublic(node(current,'text','February'),'Month February required for cleanup');
    swipe(210,930,920,930);current=shot('cleanup-Month-January');
  }
  expectPublic(node(current,'text','January')&&node(current,'content-desc','Wednesday, January 20, 2027'),
    'cleanup must return to Month January without saving');
  console.log(`${id}: cleanup PASS: Month January restored`);
}
try{requireSetup(kind==='empty'||kind==='spaces','choose empty or spaces');preflight();}
catch(e){console.log(`${id}: SETUP_INCOMPLETE ${e.message}`);process.exit(4);}
try{
  let m=shot('initial-Month');
  requireSetup(node(m,'text','January')&&node(m,'content-desc','Wednesday, January 20, 2027'),
    'start with Month January on empty fixture');
  swipe(920,930,210,930);m=shot('Month-February');
  requireSetup(node(m,'text','February')&&!publicTexts(m).includes('Dentist'),
    'no previous Dentist in February');
  click(m,'content-desc','Saturday, February 6, 2027');let day=shot('Day-Feb-6');
  expectPublic(node(day,'text','Sat')&&node(day,'text','6'),'public Day February 6');
  click(day,'content-desc','New event');let editor=shot('initial-editor');
  expectPublic(node(editor,'content-desc','Start date')?.includes('6 February'),
    'contextual February 6 date required');
  editor=selectClock(editor,'Start time','09','30','start-09-30');
  expectPublic(node(editor,'content-desc','End time')?.includes('text="10:30"'),
    '09:30 start must initially propose 10:30 end');
  if(kind==='spaces'){
    const [left,top]=nodeBounds(node(editor,'content-desc','Add a title'));
    adb(['shell','input','tap',String(left+80),String(top+30)]);
    adb(['shell','input','text','%s%s%s']);
    editor=shot('three-spaces');
    expectPublic(node(editor,'text','   '), 'three literal ASCII spaces must be retained in title input');
    adb(['shell','input','keyevent','4']);pause();
    editor=shot('ready-to-save');
  }
  click(editor,'text','Save');const rejected=shot('rejected');
  expectPublic(node(rejected,'text','New event')&&node(rejected,'content-desc','Start time')?.includes('09:30'),
    'missing title must not dismiss editor or change the chosen time');
  const titleError=publicTexts(rejected).find(t=>/title/i.test(t)&&/required|enter|missing|blank/i.test(t));
  expectPublic(titleError, 'editor must visibly identify the title as required');
  console.log(`${id}: validation: ${titleError}`);
  click(rejected,'text','×');day=shot('after-X-Day');
  expectPublic(node(day,'text','Sat')&&node(day,'text','6')&&!node(day,'text','Dentist'),
    'Day February 6 must remain empty after abandoning invalid editor');
  console.log(`${id}: PASS: ${kind==='empty'?'empty':'three-space'} title rejected; editor retained; no event saved`);
}catch(e){console.log(`${id}: ${e instanceof ProductMismatch?'FAIL':e instanceof SetupIncomplete?'SETUP_INCOMPLETE':'ENVIRONMENT_ERROR'} ${e.message}`);
  process.exitCode=e instanceof ProductMismatch?1:e instanceof SetupIncomplete?4:2;
}finally{try{restore();}catch(e){console.log(`${id}: CLEANUP_FAILURE ${e.message}`);process.exitCode=1;}}
