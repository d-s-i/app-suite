#!/usr/bin/env node
// S45: reject an all-day end before its start through the public Calendar GUI.
import {gui,SetupIncomplete,ProductMismatch,requireSetup,expectPublic,publicNode,
  publicTexts,allNodes,nodeBounds,pause} from './public-gui.mjs';
const id='QA-EVENTS-001-S45';
const {adb,capture:shot,tap,click,swipe,preflight}=gui(id);
const node=(xml,a,v)=>publicNode(xml,a,v);
const chip=xml=>allNodes(xml).find(n=>/text="All day\s+Picnic"/.test(n));
function pick(editor,field,target,label){
  click(editor,'content-desc',field);
  const picker=shot(`picker-${label}`);
  expectPublic(node(picker,'content-desc',target)&&node(picker,'text','OK'),
    `${field} must allow selecting ${target}`);
  tap(node(picker,'content-desc',target));click(picker,'text','OK');pause();
  return shot(`after-${label}`);
}
function day(m,publicDate,label){
  click(m,'content-desc',publicDate);
  const d=shot(`Day-${label}`);
  expectPublic(node(d,'text','February'),'selected public Day not visible');
  return d;
}
function restoreMonth(){
  let current=shot('cleanup-current');
  if(node(current,'text','OK')&&node(current,'text','Cancel')){
    click(current,'text','Cancel');current=shot('cleanup-dismissed-picker');
  }
  if(node(current,'text','×')){click(current,'text','×');current=shot('cleanup-discarded-editor');}
  if(!node(current,'content-desc','Saturday, February 6, 2027')&&
     node(current,'content-desc','Calendar views')){
    click(current,'content-desc','Calendar views');const drawer=shot('cleanup-drawer');
    click(drawer,'text','Month');current=shot('cleanup-selected-Month');
  }
  if(!node(current,'text','January')){
    expectPublic(node(current,'text','February'),'cleanup Month February required');
    expectPublic(!allNodes(current).some(n=>/text="[^"]*Picnic|content-desc="Picnic/.test(n)),
      'synthetic Picnic remains; public GUI deletion needed before cleanup can pass');
    swipe(210,930,920,930);current=shot('cleanup-Month-January');
  }
  expectPublic(node(current,'text','January')&&node(current,'content-desc','Wednesday, January 20, 2027'),
    'cleanup must return to Month January');
  console.log(`${id}: cleanup PASS: Month January restored`);
}
try{preflight();}catch(e){console.log(`${id}: SETUP_INCOMPLETE ${e.message}`);process.exit(4);}
try{
  let m=shot('before');
  requireSetup(node(m,'text','January')&&node(m,'content-desc','Wednesday, January 20, 2027'),
    'start from public Month January empty fixture');
  swipe(920,930,210,930);m=shot('Month-February');
  requireSetup(node(m,'text','February')&&!publicTexts(m).includes('Picnic'),
    'February must be empty of Picnic before creating the invalid draft');
  click(m,'content-desc','New event');let editor=shot('timed-default');
  expectPublic(node(editor,'content-desc','Start time')?.includes('text="08:00"'),
    'new form initially timed');
  const [x1,y1,x2,y2]=nodeBounds(node(editor,'content-desc','All day'));
  adb(['shell','input','tap',String(x2-60),String(Math.floor((y1+y2)/2))]);
  editor=shot('all-day');
  expectPublic(!node(editor,'content-desc','Start time')&&!node(editor,'content-desc','End time'),
    'all-day switch must hide requested hours');
  editor=pick(editor,'Start date','06 February 2027','start-Feb-6');
  expectPublic(node(editor,'content-desc','End date')?.includes('6 February'),
    'all-day end initially same as selected start');
  editor=pick(editor,'End date','05 February 2027','end-Feb-5');
  const [left,top]=nodeBounds(node(editor,'content-desc','Add a title'));
  adb(['shell','input','tap',String(left+80),String(top+30)]);
  adb(['shell','input','text','Picnic']);
  editor=shot('typed-title');expectPublic(node(editor,'text','Picnic'),'typed title not shown');
  adb(['shell','input','keyevent','4']);pause();
  editor=shot('before-save');click(editor,'text','Save');
  const rejected=shot('rejected');
  expectPublic(node(rejected,'text','New event')&&node(rejected,'text','Picnic')&&
    node(rejected,'content-desc','End date')?.includes('5 February'),
    'invalid range must remain in editor without saving or silently changing end date');
  const error=publicTexts(rejected).find(t=>/end/i.test(t)&&/start/i.test(t));
  expectPublic(error, 'editor must identify why an all-day end before the start is invalid');
  console.log(`${id}: observed public validation: ${error}`);
  click(rejected,'text','×');m=shot('after-X');
  expectPublic(node(m,'text','February')&&!publicTexts(m).includes('Picnic'),
    'discarding invalid draft must not save Picnic in Month');
  for(const [date,label] of [['Friday, February 5, 2027','Feb-5'],
    ['Saturday, February 6, 2027','Feb-6']]){
    const d=day(m,date,label);
    expectPublic(!chip(d),'reversed all-day Picnic must be absent on '+label);
    adb(['shell','input','keyevent','4']);m=shot(`returned-Month-${label}`);
    expectPublic(node(m,'text','February'),'system Back must return Month February');
  }
  console.log(`${id}: PASS: reversed Feb 6–5 rejected with visible validation, no Picnic saved`);
}catch(e){
  console.log(`${id}: ${e instanceof ProductMismatch?'FAIL':e instanceof SetupIncomplete?'SETUP_INCOMPLETE':'ENVIRONMENT_ERROR'} ${e.message}`);
  process.exitCode=e instanceof ProductMismatch?1:e instanceof SetupIncomplete?4:2;
}finally{
  try{restoreMonth();}catch(e){console.log(`${id}: CLEANUP_FAILURE ${e.message}`);process.exitCode=1;}
}
