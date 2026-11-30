#!/usr/bin/env node
// One S44 Examples row per invocation: public rejection of an equal/earlier timed end.
import {gui,SetupIncomplete,ProductMismatch,requireSetup,expectPublic,publicNode,
  publicTexts,allNodes,nodeBounds,pause} from './public-gui.mjs';
const row=process.argv[2],id=`QA-EVENTS-001-S44-${row}`;
const choices={equal:{date:'6 February',time:'09:30'},
  'earlier-minute':{date:'6 February',time:'09:29'},
  'previous-date':{date:'5 February',time:'11:30'}};
const {adb,capture:shot,tap,click,swipe,selectClock,selectExactMinute,preflight}=gui(id);
const node=(xml,a,v)=>publicNode(xml,a,v);
const dentist=xml=>allNodes(xml).some(n=>/text="[^"]*Dentist/.test(n));
function cleanup(){
  let c=shot('cleanup-current');
  if(node(c,'text','OK')&&node(c,'text','Cancel')){
    click(c,'text','Cancel');c=shot('cleanup-dismissed-picker');
  }
  if(node(c,'text','×')){click(c,'text','×');c=shot('cleanup-discarded-editor');}
  if(dentist(c))throw new Error('unexpected saved Dentist requires public GUI deletion');
  if(!node(c,'content-desc','Wednesday, January 20, 2027')){
    if(node(c,'content-desc','Calendar views')){
      click(c,'content-desc','Calendar views');const d=shot('cleanup-drawer');
      click(d,'text','Month');c=shot('cleanup-selected-Month');
    }
  }
  if(!node(c,'text','January')){
    expectPublic(node(c,'text','February')&&!dentist(c),
      'Month February must be free of Dentist after invalid creation');
    swipe(210,930,920,930);c=shot('cleanup-Month-January');
  }
  expectPublic(node(c,'text','January')&&node(c,'content-desc','Wednesday, January 20, 2027'),
    'cleanup must return Month January');
  console.log(`${id}: cleanup PASS: no saved Dentist, Month January`);
}
try{requireSetup(Boolean(choices[row]),'choose equal, earlier-minute or previous-date');preflight();}
catch(e){console.log(`${id}: SETUP_INCOMPLETE ${e.message}`);process.exit(4);}
try{
  let m=shot('initial-Month');
  requireSetup(node(m,'text','January')&&node(m,'content-desc','Wednesday, January 20, 2027'),
    'empty Month January starting point');
  swipe(920,930,210,930);m=shot('Month-February');
  requireSetup(node(m,'text','February')&&!dentist(m), 'empty February fixture');
  click(m,'content-desc','Saturday, February 6, 2027');let day=shot('Day-Feb-6');
  expectPublic(node(day,'text','Sat')&&node(day,'text','6'),'Day February 6 required');
  click(day,'content-desc','New event');let editor=shot('initial-editor');
  expectPublic(node(editor,'content-desc','Start date')?.includes('6 February'),
    'contextual start February 6');
  editor=selectClock(editor,'Start time','09','30','start-09-30');
  expectPublic(node(editor,'content-desc','End time')?.includes('10:30'),
    'automatic proposed end 10:30');
  if(row==='previous-date'){
    click(editor,'content-desc','End date');const picker=shot('end-date-picker');
    expectPublic(node(picker,'content-desc','05 February 2027'),
      'earlier February 5 is offered in the public date picker');
    tap(node(picker,'content-desc','05 February 2027'));click(picker,'text','OK');pause();
    editor=shot('end-previous-date');
    expectPublic(node(editor,'content-desc','End date')?.includes('5 February'),
      'requested earlier end date Feb 5 must be retained for validation');
    editor=selectClock(editor,'End time','11','30','end-11-30');
  }else if(row==='equal')editor=selectClock(editor,'End time','09','30','end-09-30');
  else editor=selectExactMinute(editor,'End time','09','29','end-09-29');
  expectPublic(node(editor,'content-desc','End date')?.includes(choices[row].date)&&
    node(editor,'content-desc','End time')?.includes(choices[row].time),
    'chosen invalid end must be visible without silent substitution');
  const [left,top]=nodeBounds(node(editor,'content-desc','Add a title'));
  adb(['shell','input','tap',String(left+80),String(top+30)]);
  adb(['shell','input','text','Dentist']);editor=shot('typed-title');
  expectPublic(node(editor,'text','Dentist'),'title Dentist typed in public form');
  adb(['shell','input','keyevent','4']);pause();editor=shot('ready-to-save');
  click(editor,'text','Save');const rejected=shot('rejected');
  expectPublic(node(rejected,'text','New event')&&node(rejected,'text','Dentist')&&
    node(rejected,'content-desc','End date')?.includes(choices[row].date)&&
    node(rejected,'content-desc','End time')?.includes(choices[row].time),
    'invalid end must remain in draft and must not save/alter the user choice');
  const error=publicTexts(rejected).find(t=>/end/i.test(t)&&/start/i.test(t));
  expectPublic(error,'editor must identify end must follow start');
  console.log(`${id}: visible validation: ${error}`);
  click(rejected,'text','×');day=shot('after-X-Day');
  expectPublic(node(day,'text','Sat')&&node(day,'text','6')&&!dentist(day),
    'no Dentist on Day February 6 after discarding invalid draft');
  adb(['shell','input','keyevent','4']);m=shot('Month-after-X');
  expectPublic(node(m,'text','February')&&!dentist(m),
    'no Dentist in Month February on either Feb 5 or 6');
  console.log(`${id}: PASS: ${choices[row].date} ${choices[row].time} rejected, error visible, no event saved`);
}catch(e){console.log(`${id}: ${e instanceof ProductMismatch?'FAIL':e instanceof SetupIncomplete?'SETUP_INCOMPLETE':'ENVIRONMENT_ERROR'} ${e.message}`);
  process.exitCode=e instanceof ProductMismatch?1:e instanceof SetupIncomplete?4:2;
}finally{try{cleanup();}catch(e){console.log(`${id}: CLEANUP_FAILURE ${e.message}`);process.exitCode=1;}}
