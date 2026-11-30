#!/usr/bin/env node
// S13, one Examples row per invocation: real inline swipes, centered popups, Cancel/Select/direct taps.
import {gui,SetupIncomplete,ProductMismatch,requireSetup,expectPublic,
  allNodes,publicTexts,publicNode,nodeBounds,pause} from './public-gui.mjs';
import {n,openDayFebruary6,returnMonthJanuary} from './f02-public-fixtures.mjs';
const rows={
  'days-1':{unit:'Day',interval:1,max:31},'days-31':{unit:'Day',interval:31,max:31},
  'weeks-1':{unit:'Week',interval:1,max:5},'weeks-5':{unit:'Week',interval:5,max:5},
};
const key=process.argv[2],row=rows[key],id=`QA-EVENTS-001-S13-${key}`;
const g=gui(id),{adb,capture:shot,tap,click,swipe}=g;
let current=null;
const inline=xml=>({unit:n(xml,'text','Week')?'Week':n(xml,'text','Day')?'Day':null,
  interval:Number(publicTexts(xml).find(t=>/^\d{1,2}$/.test(t)))});
function value(xml){const nums=allNodes(xml).filter(x=>/text="\d{1,2}"/.test(x));
  // Editor date/time strings are not bare numerals; the bounded recurrence value is the only one.
  return Number(nums[0]?.match(/text="(\d{1,2})"/)?.[1]);}
function swipeValue(xml,direction,count,label){
  for(let i=0;i<count;i++){
    swipe(350,direction==='up'?1305:1225,350,direction==='up'?1225:1305,410);
    pause(65);
  }
  xml=shot(label);
  expectPublic(n(xml,'text','Every')&&!n(xml,'text','Select')&&
    !n(xml,'text','Repeat by')&&!n(xml,'text','Every how many days?'),
    'inline swipes must not open a choice popup/keyboard');
  return xml;
}
function swipeUnit(xml,direction,label){
  swipe(575,direction==='up'?1326:1218,575,direction==='up'?1203:1332,610);
  pause(200);xml=shot(label);
  expectPublic(n(xml,'text','Every')&&!n(xml,'text','Select')&&
    !n(xml,'text','Repeat by')&&!n(xml,'text','Every how many days?'),
    'unit inline swipe must not open a choice popup/keyboard');return xml;
}
function popupCentered(popup,expected){
  const list=allNodes(popup).find(x=>x.includes('scrollable="true"'));
  expectPublic(list,'public choice popup must have scrollable options');
  const [l,t,r,b]=nodeBounds(list),center=(t+b)/2;
  const options=allNodes(popup).map(x=>({text:x.match(/text="(\d+)"/)?.[1],box:x.includes('bounds=')?nodeBounds(x):null}))
    .filter(x=>x.text&&x.box&&x.box[1]>=t&&x.box[3]<=b);
  const chosen=options.reduce((a,x)=>Math.abs((x.box[1]+x.box[3])/2-center)<
    Math.abs((a.box[1]+a.box[3])/2-center)?x:a,options[0]);
  expectPublic(chosen&&Number(chosen.text)===expected,
    `popup centered option must be ${expected}, observed ${chosen?.text}`);
  return {list,center,chosen};
}
function centeredNumber(popup){
  const list=allNodes(popup).find(x=>x.includes('scrollable="true"'));
  expectPublic(list,'number popup must expose public scrollable list');
  const [l,t,r,b]=nodeBounds(list),center=(t+b)/2;
  const options=allNodes(popup).map(x=>({num:Number(x.match(/text="(\d+)"/)?.[1]),node:x}))
    .filter(x=>Number.isInteger(x.num)&&x.num>=1&&x.num<=row.max&&x.node.includes('bounds='));
  expectPublic(options.length>0,'popup has visible numeric choices');
  return options.reduce((a,x)=>Math.abs((nodeBounds(x.node)[1]+nodeBounds(x.node)[3])/2-center)<
    Math.abs((nodeBounds(a.node)[1]+nodeBounds(a.node)[3])/2-center)?x:a).num;
}
function reachBound(popup,target,label){
  const list=allNodes(popup).find(x=>x.includes('scrollable="true"'));
  const [l,t,r,b]=nodeBounds(list);
  for(let i=0;i<16&&centeredNumber(popup)!==target;i++){
    const up=target>centeredNumber(popup);
    swipe(540,up?b-80:t+80,540,up?t+80:b-80,550);
    popup=shot(`${label}-scroll-${i}`);
  }
  expectPublic(centeredNumber(popup)===target,`popup must center ${target} at bound`);
  const up=target===row.max;
  swipe(540,up?b-80:t+80,540,up?t+80:b-80,550);
  popup=shot(`${label}-outside-bound`);
  expectPublic(centeredNumber(popup)===target,`popup must not scroll past ${target}`);
  return popup;
}
function openNumber(editor,label){click(editor,'text',String(value(editor)));
  const popup=shot(label);expectPublic(n(popup,'text','Select')&&n(popup,'text','Cancel'),
    'tapping inline number opens popup with Select/Cancel');return popup;}
function cancel(popup,label){click(popup,'text','Cancel');return shot(label);}
function restore(){let xml=shot('cleanup-current');
  if(n(xml,'text','Select')&&n(xml,'text','Cancel'))xml=cancel(xml,'cleanup-cancel-popup');
  if(n(xml,'text','×')){click(xml,'text','×');xml=shot('cleanup-abandoned-editor');}
  current=returnMonthJanuary(g,xml);
  expectPublic(!publicTexts(current).includes('Course'),'no Course after draft abandonment');
  console.log(`${id}: cleanup PASS: Month January, no Course`);
}
try{requireSetup(Boolean(row),'select days-1/days-31/weeks-1/weeks-5');g.preflight();}
catch(e){console.log(`${id}: SETUP_INCOMPLETE ${e.message}`);process.exit(4);}
try{
  current=openDayFebruary6(g,'fixture');
  requireSetup(!publicTexts(current).includes('Course'),'no Course on Day February 6 before draft');
  click(current,'content-desc','New event');let editor=shot('new-editor');
  const [x,y]=nodeBounds(n(editor,'content-desc','Add a title'));
  adb(['shell','input','tap',String(x+80),String(y+30)]);
  adb(['shell','input','text','Course']);editor=shot('typed-Course');
  adb(['shell','input','keyevent','4']);pause();editor=shot('before-Repeat');
  click(editor,'text','Does not repeat');editor=shot('Every-1-Day');
  expectPublic(n(editor,'text','Every')&&n(editor,'text','1')&&n(editor,'text','Day'),
    'bounded inline controls start at Every 1 Day');
  // Demonstrate unit gliding in place; Week rows additionally check >5 day interval clamps.
  if(row.unit==='Week'){
    editor=swipeValue(editor,'up',6,'Day-over-five');
    expectPublic(value(editor)>5,'day interval greater than five before switching unit');
    editor=swipeUnit(editor,'up','Week-clamped');
    expectPublic(n(editor,'text','Week')&&value(editor)===5,
      'public switch to Week clamps day value above five to weekly maximum 5');
  }else{
    editor=swipeUnit(editor,'up','temporary-Week');
    expectPublic(n(editor,'text','Week'),'unit glides inline to Week');
    editor=swipeUnit(editor,'down','returned-Day');
    expectPublic(n(editor,'text','Day'),'unit glides inline back to Day');
  }
  let currentValue=value(editor);
  editor=swipeValue(editor,'down',currentValue-1,'minimum-1');
  expectPublic(value(editor)===1,'bounded number must reach minimum 1');
  editor=swipeValue(editor,'down',1,'below-minimum');
  expectPublic(value(editor)===1,'gliding below minimum must remain 1');
  editor=swipeValue(editor,'up',row.max-1,`maximum-${row.max}`);
  expectPublic(value(editor)===row.max,`bounded ${row.unit} maximum ${row.max}`);
  editor=swipeValue(editor,'up',1,'above-maximum');
  expectPublic(value(editor)===row.max,'gliding above maximum must not exceed bound');
  editor=swipeValue(editor,'down',row.max-row.interval,'return-requested-interval');
  expectPublic(value(editor)===row.interval&&n(editor,'text',row.unit),
    `inline row must show Every ${row.interval} ${row.unit}`);
  let popup=openNumber(editor,'number-popup-centered');popupCentered(popup,row.interval);
  popup=reachBound(popup,1,'number-popup-first');popupCentered(popup,1);
  popup=reachBound(popup,row.max,'number-popup-last');popupCentered(popup,row.max);
  editor=cancel(popup,'popup-boundaries-cancelled');
  expectPublic(value(editor)===row.interval,'Cancel after reaching popup bounds preserves inline choice');
  const scrollUp=row.interval<row.max;
  popup=openNumber(editor,'number-popup-cancel-pending');
  let [l,t,r,b]=nodeBounds(allNodes(popup).find(x=>x.includes('scrollable="true"')));
  swipe(540,scrollUp?b-80:t+80,540,scrollUp?t+80:b-80,550);
  popup=shot('popup-scrolled-pending');
  expectPublic(centeredNumber(popup)!==row.interval,'scroll must change centered pending choice');
  editor=cancel(popup,'popup-cancelled');
  expectPublic(value(editor)===row.interval,'Cancel discards scrolled pending option');
  popup=openNumber(editor,'number-popup-select-pending');
  [l,t,r,b]=nodeBounds(allNodes(popup).find(x=>x.includes('scrollable="true"')));
  swipe(540,scrollUp?b-80:t+80,540,scrollUp?t+80:b-80,550);
  popup=shot('popup-select-pending');
  const pending=centeredNumber(popup);
  expectPublic(pending!==row.interval,'Select requires a changed pending choice');
  click(popup,'text','Select');editor=shot('number-pending-selected');
  expectPublic(value(editor)===pending,'Select must apply the centered pending number');
  popup=openNumber(editor,'number-popup-direct-choice');
  popup=reachBound(popup,row.interval,'number-popup-restore-target');
  click(popup,'text',String(row.interval));editor=shot('number-direct-applied');
  expectPublic(n(editor,'text','Every')&&value(editor)===row.interval&&
    !n(editor,'text','Select'),'tapping a popup row applies immediately and closes');
  click(editor,'text',row.unit);popup=shot('unit-popup-cancel-pending');
  expectPublic(n(popup,'text',row.unit)&&n(popup,'text','Select'),
    'unit popup scrollable and selected unit available');
  [l,t,r,b]=nodeBounds(allNodes(popup).find(x=>x.includes('scrollable="true"')));
  swipe(540,row.unit==='Day'?b-80:t+80,540,row.unit==='Day'?t+80:b-80,550);
  popup=shot('unit-popup-scrolled-pending');
  const unitList=allNodes(popup).find(x=>x.includes('scrollable="true"'));
  const [ul,ut,ur,ub]=nodeBounds(unitList),unitCenter=(ut+ub)/2;
  const unitChoices=allNodes(popup).filter(x=>/text="(?:Day|Week|Month)"/.test(x));
  expectPublic(unitChoices.length>=2,'unit popup must expose scrollable choices');
  const centeredUnit=unitChoices.reduce((a,x)=>
    Math.abs((nodeBounds(x)[1]+nodeBounds(x)[3])/2-unitCenter)<
      Math.abs((nodeBounds(a)[1]+nodeBounds(a)[3])/2-unitCenter)?x:a)
    .match(/text="(Day|Week|Month)"/)?.[1];
  expectPublic(centeredUnit&&centeredUnit!==row.unit,
    `unit popup scroll must center a different pending choice, observed ${centeredUnit}`);
  editor=cancel(popup,'unit-popup-cancelled');
  expectPublic(n(editor,'text',row.unit)&&value(editor)===row.interval,
    'Cancel discards pending unit choice');
  click(editor,'text',row.unit);popup=shot('unit-popup-direct-choice');
  click(popup,'text',row.unit);editor=shot('unit-direct-applied');
  expectPublic(n(editor,'text','Every')&&n(editor,'text',row.unit)&&value(editor)===row.interval&&
    !n(editor,'text','Select'),'tapping unit popup row applies and closes');
  click(editor,'text','×');current=shot('after-X-Day');
  expectPublic(n(current,'text','Sat')&&n(current,'text','6')&&
    !publicTexts(current).some(x=>x.includes('Course')),'abandonment saves no event');
  console.log(`${id}: PASS: bounded inline drag 1–${row.max}, clamping, centered popup Cancel/direct taps, no saved Course`);
}catch(e){console.log(`${id}: ${e instanceof ProductMismatch?'FAIL':e instanceof SetupIncomplete?'SETUP_INCOMPLETE':'ENVIRONMENT_ERROR'} ${e.message}`);
  process.exitCode=e instanceof ProductMismatch?1:e instanceof SetupIncomplete?4:2;
}finally{try{restore();}catch(e){console.log(`${id}: CLEANUP_FAILURE ${e.message}`);process.exitCode=1;}}
