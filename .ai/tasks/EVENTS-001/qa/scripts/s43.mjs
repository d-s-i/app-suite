#!/usr/bin/env node
// QA-EVENTS-001-S43: create and delete one inclusive all-day range exclusively by the public GUI.
// Preflight requires the dedicated offline AOSP fixture set through visible Android Settings.
import {gui,SetupIncomplete,ProductMismatch,requireSetup,expectPublic,publicNode,
  publicTexts,allNodes,nodeBounds,pause} from './public-gui.mjs';
const id='QA-EVENTS-001-S43';
const {adb,capture:shot,tap,click,swipe,preflight}=gui(id);
const node=(xml,attr,text)=>publicNode(xml,attr,text);
// Day renders its all-day chip with a public prefix, e.g. "All day  Picnic".
const picnicOnDay=xml=>allNodes(xml).find(n=>/text="All day\s+Picnic"/.test(n));
function dateLine(xml) {return publicTexts(xml).find(t=>t.includes('February')&&t.includes('2027')&&
  /\b6\b/.test(t)&&/\b8\b/.test(t));}
function month(xml,target) {
  if(!node(xml,'text',target)){
    const other=target==='February'?'January':'February';
    expectPublic(node(xml,'text',other),`Month must be adjacent to ${target}`);
    swipe(...(target==='February'?[920,930,210,930]:[210,930,920,930]));
    xml=shot(`Month-${target}`);
  }
  expectPublic(node(xml,'text',target),`public Month did not show ${target}`);
  return xml;
}
function dayFromMonth(xml,dateLabel,label){
  click(xml,'content-desc',dateLabel);
  const day=shot(`Day-${label}`);
  expectPublic(node(day,'text','February'),`Day ${label} not open`);
  return day;
}
function returnMonth(){
  adb(['shell','input','keyevent','4']);
  const xml=shot('returned-Month');
  expectPublic(node(xml,'text','February')&&node(xml,'content-desc','Saturday, February 6, 2027'),
    'system Back from Day must return to Month February');
  return xml;
}
function datePicker(editor,field,target,label){
  click(editor,'content-desc',field);
  const picker=shot(`picker-${label}`);
  expectPublic(node(picker,'content-desc',target)&&node(picker,'text','OK')&&node(picker,'text','Cancel'),
    `${field} date picker must offer ${target}`);
  tap(node(picker,'content-desc',target));
  tap(node(picker,'text','OK'));
  pause();
  return shot(`after-${label}`);
}
function openDetailsFromDay(day){
  tap(picnicOnDay(day));
  const details=shot('details');
  expectPublic(node(details,'text','Picnic')&&node(details,'text','All day')&&dateLine(details),
    'Picnic details must show one inclusive Feb 6–8 all-day range without requested hours');
  return details;
}

try{preflight();}catch(e){console.log(`${id}: SETUP_INCOMPLETE ${e.message}`);process.exit(4);}
let phase='month',saved=false,detailsOpen=false;
try{
  let m=shot('initial-Month');
  requireSetup(node(m,'text','January')&&node(m,'content-desc','Wednesday, January 20, 2027'),
    'start with empty Month January on the dedicated fixture');
  m=month(m,'February');
  requireSetup(!publicTexts(m).includes('Picnic'),'Picnic fixture must be absent before scenario');
  click(m,'content-desc','New event');phase='editor';
  let editor=shot('timed-default');
  expectPublic(node(editor,'content-desc','Start time')?.includes('text="08:00"')&&
    node(editor,'content-desc','End time')?.includes('text="09:00"'),
    'new event must initially be timed before activating All day');
  const [x1,y1,x2,y2]=nodeBounds(node(editor,'content-desc','All day'));
  adb(['shell','input','tap',String(x2-60),String(Math.floor((y1+y2)/2))]);
  editor=shot('all-day-enabled');
  expectPublic(node(editor,'content-desc','All day')&&!node(editor,'content-desc','Start time')&&
    !node(editor,'content-desc','End time'),'All day must hide requested time controls');
  editor=datePicker(editor,'Start date','06 February 2027','start-Feb-6');
  expectPublic(node(editor,'content-desc','Start date')?.includes('6 February'),
    'start date did not change to Feb 6');
  editor=datePicker(editor,'End date','08 February 2027','end-Feb-8');
  expectPublic(node(editor,'content-desc','End date')?.includes('8 February')&&
    !node(editor,'content-desc','End time'),'inclusive end Feb 8 must remain all-day');
  const [a,b]=nodeBounds(node(editor,'content-desc','Add a title'));
  adb(['shell','input','tap',String(a+80),String(b+30)]);
  adb(['shell','input','text','Picnic']);
  editor=shot('typed-Picnic');
  expectPublic(node(editor,'text','Picnic'),'Picnic must be typed through visible title field');
  adb(['shell','input','keyevent','4']);pause();
  editor=shot('ready-to-save');
  click(editor,'text','Save');phase='month';saved=true;
  pause();m=shot('saved-Month');
  expectPublic(node(m,'text','February')&&!node(m,'text','New event'),
    'Save must return to originating Month in February');
  const dates=[['Friday, February 5, 2027','Feb-5',false],
    ['Saturday, February 6, 2027','Feb-6',true],
    ['Sunday, February 7, 2027','Feb-7',true],
    ['Monday, February 8, 2027','Feb-8',true],
    ['Tuesday, February 9, 2027','Feb-9',false]];
  for(const [label,key,expected] of dates){
    const day=dayFromMonth(m,label,key);phase='day';
    expectPublic(Boolean(picnicOnDay(day))===expected,
      `Picnic ${expected?'must be visible':'must be absent'} on ${key}`);
    m=returnMonth();phase='month';
  }
  const day=dayFromMonth(m,'Saturday, February 6, 2027','details-Fixture');phase='day';
  let details=openDetailsFromDay(day);phase='details';detailsOpen=true;
  click(details,'content-desc','Edit');phase='editor';detailsOpen=false;
  editor=shot('edit-all-day');
  expectPublic(node(editor,'content-desc','End date')?.includes('8 February')&&
    !node(editor,'content-desc','Start time')&&!node(editor,'content-desc','End time'),
    'editing all-day must retain its inclusive end-date control and no hour');
  editor=datePicker(editor,'End date','09 February 2027','draft-end-Feb-9');
  expectPublic(node(editor,'content-desc','End date')?.includes('9 February')&&
    !node(editor,'content-desc','End time'),'end date must be changeable without adding time');
  click(editor,'text','×');phase='unknown';
  const afterCancel=shot('abandoned-edit');
  // Navigate back to the saved event using the same public UI, without assuming a private ID.
  if(node(afterCancel,'text','Picnic')&&node(afterCancel,'content-desc','Delete')){
    details=afterCancel;phase='details';detailsOpen=true;
  }else{
    let current=afterCancel;
    if(!node(current,'content-desc','Saturday, February 6, 2027')){
      if(node(current,'content-desc','Calendar views')){
        click(current,'content-desc','Calendar views');
        const drawer=shot('return-drawer');click(drawer,'text','Month');current=shot('return-Month');
      }
    }
    expectPublic(node(current,'content-desc','Saturday, February 6, 2027'),
      'return to Month February after canceling edit');
    const again=dayFromMonth(current,'Saturday, February 6, 2027','after-edit-cancel');phase='day';
    details=openDetailsFromDay(again);phase='details';detailsOpen=true;
  }
  expectPublic(dateLine(details)&&node(details,'text','All day'),
    'abandoning edit must keep the saved Feb 6–8 all-day range');
  console.log(`${id}: PASS: Feb 6–8 included, Feb 5/9 excluded; details and editable all-day end; abandoned draft unchanged`);
}catch(e){console.log(`${id}: ${e instanceof ProductMismatch?'FAIL':e instanceof SetupIncomplete?'SETUP_INCOMPLETE':'ENVIRONMENT_ERROR'} ${e.message}`);
  process.exitCode=e instanceof ProductMismatch?1:e instanceof SetupIncomplete?4:2;
}finally{
  try{
    if(phase==='editor'){
      let current=shot('cleanup-editor');
      if(node(current,'text','OK')&&node(current,'text','Cancel')){
        click(current,'text','Cancel');current=shot('cleanup-after-picker');
      }
      if(node(current,'text','×'))click(current,'text','×');
      phase='unknown';
    }
    if(saved){
      if(!detailsOpen){
        let current=shot('cleanup-locate');
        for(let i=0;i<2&&!node(current,'content-desc','Saturday, February 6, 2027');i++){
          adb(['shell','input','keyevent','4']);current=shot(`cleanup-back-${i}`);
        }
        if(node(current,'content-desc','Saturday, February 6, 2027')){
          const day=dayFromMonth(current,'Saturday, February 6, 2027','cleanup-find');
          if(picnicOnDay(day)){
            tap(picnicOnDay(day));detailsOpen=true;
          }
        }
      }
      expectPublic(detailsOpen,'cannot locate synthetic Picnic through public UI for deletion');
      let details=shot('cleanup-details');
      click(details,'content-desc','Delete');
      const confirm=shot('cleanup-confirm');
      expectPublic(node(confirm,'text','Confirm delete'),'delete must ask confirmation');
      click(confirm,'text','Confirm delete');saved=false;
      let current=shot('cleanup-after-delete');
      if(!node(current,'content-desc','Saturday, February 6, 2027')){
        adb(['shell','input','keyevent','4']);current=shot('cleanup-return-Month');
      }
      expectPublic(node(current,'content-desc','Saturday, February 6, 2027')&&
        !publicTexts(current).includes('Picnic'),'synthetic Picnic removed, Month February visible');
      phase='month';
    }
    let current=shot('cleanup-current');
    if(node(current,'text','February')){
      swipe(210,930,920,930);current=shot('cleanup-Month-January');
    }
    expectPublic(node(current,'text','January')&&node(current,'content-desc','Wednesday, January 20, 2027')&&
      !publicTexts(current).includes('Picnic'),'cleanup must leave Month January empty');
    console.log(`${id}: cleanup PASS: synthetic Picnic deleted through GUI; Month January restored`);
  }catch(e){console.log(`${id}: CLEANUP_FAILURE ${e.message}`);process.exitCode=1;}
}
