#!/usr/bin/env node
// One S02 Examples row per invocation: public all-day creation, originating-view return, details and GUI deletion.
import {gui,SetupIncomplete,ProductMismatch,requireSetup,expectPublic,publicNode,
  publicTexts,allNodes,nodeBounds,pause} from './public-gui.mjs';
const view=process.argv[2],id=`QA-EVENTS-001-S02-${view}`;
const {adb,capture:shot,tap,click,swipe,preflight}=gui(id);
const node=(xml,a,v)=>publicNode(xml,a,v);
const picnic=xml=>allNodes(xml).find(n=>/text="[^"]*Picnic/.test(n));
function week(xml,first){
  const text=publicTexts(xml).join('|');
  const expected=['Mon','Tue','Wed','Thu','Fri','Sat','Sun']
    .flatMap((day,i)=>[day,String(first+i)]).join('|');
  expectPublic(text.includes(expected),`Week must show Mon ${first}–Sun ${first+6}`);
}
function choose(xml,target){
  click(xml,'content-desc','Calendar views');const drawer=shot(`drawer-${target}`);
  click(drawer,'text',target);return shot(`selected-${target}`);
}
function cleanup(saved){
  let current=shot('cleanup-current');
  if(node(current,'text','OK')&&node(current,'text','Cancel')){
    click(current,'text','Cancel');current=shot('cleanup-dismissed-picker');
  }
  if(node(current,'text','×')){click(current,'text','×');current=shot('cleanup-discarded-draft');}
  if(saved){
    if(!node(current,'content-desc','Delete')){
      expectPublic(picnic(current),'must locate saved Picnic through public view for cleanup');
      tap(picnic(current));current=shot('cleanup-details');
    }
    expectPublic(node(current,'content-desc','Delete'),'public Delete action must be available');
    click(current,'content-desc','Delete');const dialog=shot('cleanup-confirm');
    expectPublic(node(dialog,'text','Confirm delete'),'public deletion confirmation required');
    click(dialog,'text','Confirm delete');current=shot('cleanup-after-delete');
    expectPublic(!picnic(current),'Picnic must be absent after confirmed deletion');
  }
  if(!node(current,'content-desc','Wednesday, January 20, 2027'))current=choose(current,'Month');
  if(!node(current,'text','January')){
    expectPublic(node(current,'text','February'),'cleanup needs Month February');
    swipe(210,930,920,930);current=shot('cleanup-Month-January');
  }
  expectPublic(node(current,'text','January')&&node(current,'content-desc','Wednesday, January 20, 2027'),
    'cleanup must return Month January');
  console.log(`${id}: cleanup PASS: Picnic deleted with GUI confirmation; Month January`);
}
try{requireSetup(['Month','Week','Day'].includes(view),'choose approved Month/Week/Day row');preflight();}
catch(e){console.log(`${id}: SETUP_INCOMPLETE ${e.message}`);process.exit(4);}
let saved=false;
try{
  let current=shot('initial-Month');
  requireSetup(node(current,'text','January')&&node(current,'content-desc','Wednesday, January 20, 2027'),
    'empty Month January starting period required');
  if(view!=='Month'){
    click(current,'content-desc','Wednesday, January 20, 2027');
    current=shot('Day-January-20');
    expectPublic(node(current,'text','Wed')&&node(current,'text','20'),'Day January 20 initial view');
    if(view==='Week'){current=choose(current,'Week');week(current,18);}
  }
  click(current,'content-desc','New event');let editor=shot('timed-default');
  expectPublic(node(editor,'content-desc','Start date')?.includes('20 January')&&
    node(editor,'content-desc','Start time')?.includes('08:00'), 'contextual timed default Jan 20');
  const [x1,y1,x2,y2]=nodeBounds(node(editor,'content-desc','All day'));
  adb(['shell','input','tap',String(x2-60),String(Math.floor((y1+y2)/2))]);
  editor=shot('all-day');expectPublic(!node(editor,'content-desc','Start time'),
    'All day switch must remove requested hours');
  click(editor,'content-desc','Start date');let picker=shot('date-picker-January');
  expectPublic(node(picker,'content-desc','20 January 2027')&&node(picker,'text','OK'),
    'visible January date picker required');
  adb(['shell','input','tap','830','605']);picker=shot('date-picker-February');
  expectPublic(node(picker,'content-desc','06 February 2027'),'February 6 selectable publicly');
  tap(node(picker,'content-desc','06 February 2027'));click(picker,'text','OK');pause();
  editor=shot('selected-all-day-Feb-6');
  expectPublic(node(editor,'content-desc','Start date')?.includes('6 February')&&
    node(editor,'content-desc','End date')?.includes('6 February')&&
    !node(editor,'content-desc','End time'),'single-date all-day end inclusive and no hour');
  const [a,b]=nodeBounds(node(editor,'content-desc','Add a title'));
  adb(['shell','input','tap',String(a+80),String(b+30)]);
  adb(['shell','input','text','Picnic']);editor=shot('typed-Picnic');
  expectPublic(node(editor,'text','Picnic'),'Picnic title typed through form');
  adb(['shell','input','keyevent','4']);pause();editor=shot('before-description');
  const [d,e]=nodeBounds(node(editor,'content-desc','Description'));
  adb(['shell','input','tap',String(d+70),String(e+30)]);
  adb(['shell','input','text','Bring%spapers']);editor=shot('typed-description');
  expectPublic(node(editor,'text','Bring papers'),'Bring papers description entered');
  adb(['shell','input','keyevent','4']);pause();editor=shot('ready-to-save');
  click(editor,'text','Save');saved=true;current=shot('returned-originating-view');
  expectPublic(node(current,'text','February')&&!node(current,'text','New event'),
    `Save must return to originating ${view} in February`);
  if(view==='Week')week(current,1);
  if(view==='Day')expectPublic(node(current,'text','Sat')&&node(current,'text','6'),
    'Day must return February 6 immediately');
  expectPublic(picnic(current),'Picnic must be represented on February 6');
  tap(picnic(current));const details=shot('details');
  expectPublic(node(details,'text','Picnic')&&node(details,'text','Bring papers')&&
    node(details,'text','Saturday 6 February 2027')&&node(details,'text','All day'),
    'details must show title/description and inclusive single all-day date without hours');
  console.log(`${id}: PASS: ${view} returns Feb 6 with Picnic; public details include Bring papers and single-date All day`);
}catch(e){console.log(`${id}: ${e instanceof ProductMismatch?'FAIL':e instanceof SetupIncomplete?'SETUP_INCOMPLETE':'ENVIRONMENT_ERROR'} ${e.message}`);
  process.exitCode=e instanceof ProductMismatch?1:e instanceof SetupIncomplete?4:2;
}finally{try{cleanup(saved);}catch(e){console.log(`${id}: CLEANUP_FAILURE ${e.message}`);process.exitCode=1;}}
