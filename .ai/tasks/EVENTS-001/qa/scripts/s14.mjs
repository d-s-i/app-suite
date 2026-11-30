#!/usr/bin/env node
// S14: new daily recurrence has no count/date ending selector in the public editor.
import {gui,SetupIncomplete,ProductMismatch,requireSetup,expectPublic,
  publicNode,publicTexts,nodeBounds,pause} from './public-gui.mjs';
import {n,openDayFebruary6,returnMonthJanuary} from './f02-public-fixtures.mjs';
const id='QA-EVENTS-001-S14';const g=gui(id),{adb,capture:shot,click}=g;
try{g.preflight();}catch(e){console.log(`${id}: SETUP_INCOMPLETE ${e.message}`);process.exit(4);}
let current=null;
try{
  current=openDayFebruary6(g,'fixture');
  requireSetup(!publicTexts(current).includes('Course'),'Course absent on Day Feb 6 before fixture');
  click(current,'content-desc','New event');let editor=shot('initial-editor');
  expectPublic(n(editor,'content-desc','Start date')?.includes('6 February'),
    'new Course draft must use Day Feb 6');
  const [l,t]=nodeBounds(n(editor,'content-desc','Add a title'));
  adb(['shell','input','tap',String(l+80),String(t+30)]);
  adb(['shell','input','text','Course']);editor=shot('title-Course');
  expectPublic(n(editor,'text','Course'),'title Course entered via GUI');
  adb(['shell','input','keyevent','4']);pause();editor=shot('ready-to-repeat');
  click(editor,'text','Does not repeat');editor=shot('daily-repeat');
  expectPublic(n(editor,'text','Repeat')&&n(editor,'text','Every')&&
    n(editor,'text','1')&&n(editor,'text','Day'), 'repeat Every 1 Day available');
  const visible=publicTexts(editor).join('|');
  expectPublic(!/Never|After count|On date|Until|Ends on|End recurrence|occurrences|ending date/i.test(visible),
    'new series must not expose count/date ending selectors');
  console.log(`${id}: public repeat controls: ${visible}`);
  click(editor,'text','×');current=shot('after-X-Day');
  expectPublic(n(current,'text','Sat')&&n(current,'text','6')&&
    !publicTexts(current).some(x=>x.includes('Course')), 'X must leave Day Feb 6 with no Course');
  console.log(`${id}: PASS: new Every 1 Day rule exposes no count/date ending choice and creates no event`);
}catch(e){console.log(`${id}: ${e instanceof ProductMismatch?'FAIL':e instanceof SetupIncomplete?'SETUP_INCOMPLETE':'ENVIRONMENT_ERROR'} ${e.message}`);
  process.exitCode=e instanceof ProductMismatch?1:e instanceof SetupIncomplete?4:2;
}finally{
  try{
    current=shot('cleanup-current');
    if(n(current,'text','×')){click(current,'text','×');current=shot('cleanup-abandoned-editor');}
    current=returnMonthJanuary(g,current);
    expectPublic(!publicTexts(current).some(x=>x.includes('Course')),'no saved Course after cleanup');
    console.log(`${id}: cleanup PASS: Month January, no Course`);
  }catch(e){console.log(`${id}: CLEANUP_FAILURE ${e.message}`);process.exitCode=1;}
}
