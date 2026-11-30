#!/usr/bin/env node
// S05: one public Cancel/system Back/X row per invocation; unsaved draft never persists.
import {gui,SetupIncomplete,ProductMismatch,requireSetup,expectPublic,
  publicNode,publicTexts,nodeBounds,pause} from './public-gui.mjs';
const action=process.argv[2],id=`QA-EVENTS-001-S05-${action}`;
const {adb,capture:shot,tap,click,swipe,selectClock,preflight}=gui(id);
const node=(xml,a,v)=>publicNode(xml,a,v);
function cleanup(){
  let c=shot('cleanup-current');
  if(node(c,'text','OK')&&node(c,'text','Cancel')){
    click(c,'text','Cancel');c=shot('cleanup-dismissed-picker');
  }
  if(node(c,'text','×')){click(c,'text','×');c=shot('cleanup-abandoned-editor');}
  if(node(c,'text','Draft'))throw new Error('unexpected saved Draft must be deleted via GUI');
  if(!node(c,'content-desc','Wednesday, January 20, 2027')){
    if(node(c,'content-desc','Calendar views')){
      click(c,'content-desc','Calendar views');const d=shot('cleanup-drawer');
      click(d,'text','Month');c=shot('cleanup-selected-Month');
    }
  }
  if(!node(c,'text','January')){
    expectPublic(node(c,'text','February'),'Month February required for cleanup');
    swipe(210,930,920,930);c=shot('cleanup-Month-January');
  }
  expectPublic(node(c,'text','January')&&node(c,'content-desc','Wednesday, January 20, 2027'),
    'cleanup must leave Month January');
  console.log(`${id}: cleanup PASS: Month January, no saved Draft`);
}
try{requireSetup(['Cancel','Back','X'].includes(action),'choose Cancel, Back or X');preflight();}
catch(e){console.log(`${id}: SETUP_INCOMPLETE ${e.message}`);process.exit(4);}
try{
  const before=shot('before');
  requireSetup(node(before,'text','January')&&node(before,'content-desc','Wednesday, January 20, 2027'),
    'Month January empty starting state required');
  click(before,'content-desc','New event');let editor=shot('new-draft');
  expectPublic(node(editor,'content-desc','Start date')?.includes('20 January'),
    'Month January must default to today January 20');
  click(editor,'content-desc','Start date');let picker=shot('picker-January');
  expectPublic(node(picker,'content-desc','20 January 2027')&&node(picker,'text','OK'),
    'public January date picker required');
  // Next-month arrow is part of Android's public date picker. Assert February target appears before tapping.
  adb(['shell','input','tap','830','605']);picker=shot('picker-February');
  expectPublic(node(picker,'content-desc','06 February 2027'),'public February 6 must be selectable');
  tap(node(picker,'content-desc','06 February 2027'));click(picker,'text','OK');pause();
  editor=shot('start-February-6');
  expectPublic(node(editor,'content-desc','Start date')?.includes('6 February'),
    'start date must change to February 6');
  editor=selectClock(editor,'Start time','10','00','Draft-start-10');
  expectPublic(node(editor,'content-desc','End time')?.includes('11:00'),
    'changing start to 10:00 must propose 11:00');
  const [left,top]=nodeBounds(node(editor,'content-desc','Add a title'));
  adb(['shell','input','tap',String(left+80),String(top+30)]);
  adb(['shell','input','text','Draft']);editor=shot('typed-title');
  expectPublic(node(editor,'text','Draft'),'title Draft visible');
  adb(['shell','input','keyevent','4']);pause();
  editor=shot('before-description');
  const description=node(editor,'content-desc','Description');
  expectPublic(description,'description field must be publicly editable');
  const [x,y]=nodeBounds(description);
  adb(['shell','input','tap',String(x+70),String(y+30)]);
  adb(['shell','input','text','Unsaved']);editor=shot('typed-description');
  expectPublic(node(editor,'text','Unsaved'),'Unsaved description visible');
  adb(['shell','input','keyevent','4']);pause();editor=shot('ready-to-abandon');
  if(action==='Back')adb(['shell','input','keyevent','4']);
  else click(editor,'text',action==='X'?'×':'Cancel');
  let after=shot('returned-January');
  // An optional public discard confirmation is part of the approved contract.
  if(node(after,'text','Discard')){click(after,'text','Discard');after=shot('after-discard-confirmation');}
  expectPublic(node(after,'text','January')&&node(after,'content-desc','Wednesday, January 20, 2027')&&
    !node(after,'text','New event'),`${action} must restore Month January, without navigation to draft date`);
  swipe(920,930,210,930);let feb=shot('Month-February');
  expectPublic(node(feb,'text','February')&&!publicTexts(feb).includes('Draft'),
    'abandoned Draft must not appear in Month February');
  click(feb,'content-desc','Saturday, February 6, 2027');const day=shot('Day-February-6');
  expectPublic(node(day,'text','Sat')&&node(day,'text','6')&&
    !publicTexts(day).some(t=>t.includes('Draft')),
    'abandoned Draft must not appear on Day February 6');
  console.log(`${id}: PASS: ${action} discarded titled/dated/timed/description draft, original Month restored, no event on Feb 6`);
}catch(e){console.log(`${id}: ${e instanceof ProductMismatch?'FAIL':e instanceof SetupIncomplete?'SETUP_INCOMPLETE':'ENVIRONMENT_ERROR'} ${e.message}`);
  process.exitCode=e instanceof ProductMismatch?1:e instanceof SetupIncomplete?4:2;
}finally{try{cleanup();}catch(e){console.log(`${id}: CLEANUP_FAILURE ${e.message}`);process.exitCode=1;}}
