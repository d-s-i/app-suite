#!/usr/bin/env node
// S07, one Month/Week/Day Examples row per run, using only visible Calendar + and Settings preflight.
import {gui,SetupIncomplete,ProductMismatch,requireSetup,expectPublic,
  allNodes,publicTexts,nodeBounds} from './public-gui.mjs';
import {n,createF02Event,openDayFebruary6,scrollToTimed,timedChip,
  deleteFromDetails,returnMonthJanuary} from './f02-public-fixtures.mjs';
const view=process.argv[2],id=`QA-EVENTS-001-S07-${view}`;
const g=gui(id),{adb,capture:shot,tap,click,swipe}=g;
let current=null,created=[],detailsFor=null;
const representation=(xml,title)=>allNodes(xml).find(x=>x.includes(`content-desc="${title}`)||
  /text="[^"]+"/.test(x)&&x.includes(title));
const weekHeader=xml=>expectPublic(publicTexts(xml).join('|').includes('Mon|1|Tue|2|Wed|3|Thu|4|Fri|5|Sat|6|Sun|7'),
  'Week must align Feb 6 under Saturday');
function choose(xml,target){click(xml,'content-desc','Calendar views');let drawer=shot(`drawer-${target}`);
  click(drawer,'text',target);return shot(`selected-${target}`);}
function monthForFebruary(xml){if(!n(xml,'content-desc','Saturday, February 6, 2027'))xml=choose(xml,'Month');
  expectPublic(n(xml,'text','February')&&n(xml,'content-desc','Saturday, February 6, 2027'),
    'Month February public cells required');return xml;}
function inspectAbsentDays(month){
  for(const [date,label] of [['Friday, February 5, 2027','Feb-5'],
    ['Sunday, February 7, 2027','Feb-7']]){
    click(month,'content-desc',date);let d=shot(`absent-${label}-Day`);
    // Scroll until the 09:00–10:00 slot is visible; all-day entries stay above the hour grid.
    for(let i=0;i<4&&!(n(d,'text','09:00')&&n(d,'text','10:00'));i++){
      swipe(540,1520,540,760,420);d=shot(`absent-${label}-scrolled-${i}`);
    }
    expectPublic(n(d,'text','09:00')&&n(d,'text','10:00'),`09:30 must be inspected on ${label}`);
    expectPublic(!representation(d,'Picnic')&&!representation(d,'Dentist'),
      `neither fixture may occur on ${label}`);
    adb(['shell','input','keyevent','4']);month=shot(`return-Month-after-${label}`);
    expectPublic(n(month,'text','February'),`Back from ${label} to Month`);
  }
  return month;
}
function rowView(m){
  if(view==='Month')return m;
  const [left,top,right]=nodeBounds(n(m,'content-desc','Saturday, February 6, 2027'));
  const dateNumber=allNodes(m).find(x=>x.includes('text="6"')&&
    nodeBounds(x)[0]>=left&&nodeBounds(x)[2]<=right&&nodeBounds(x)[1]<top+90);
  expectPublic(dateNumber,'the public February 6 date number must be touchable above event bars');
  tap(dateNumber);let d=shot('Day-Feb-6');
  expectPublic(n(d,'text','Sat')&&n(d,'text','6'),'Day February 6');
  if(view==='Week'){d=choose(d,'Week');weekHeader(d);}
  return d;
}
function opening(title){
  if(title==='Dentist'&&view!=='Month')current=scrollToTimed(g,current,'Dentist');
  const r=representation(current,title);
  expectPublic(r,`${title} must be represented in ${view} on Feb 6`);
  tap(r);current=shot(`${title}-details`);detailsFor=title;
  expectPublic(n(current,'text',title),`${title} title in details`);
  return current;
}
function controls(details){
  const bounds=['Back','Edit','Delete'].map(label=>nodeBounds(n(details,'content-desc',label)));
  // API-35 fixture at 440 dpi, 48dp buttons should expose >=132px public hit rectangles.
  expectPublic(bounds.every(([l,t,r,b])=>r-l>=132&&b-t>=132),
    'Back/Edit/Delete must each have >=48dp public touch targets');
  expectPublic(bounds[0][2]<=bounds[1][0]&&bounds[1][2]<=bounds[2][0],
    'accessible controls remain separate in top bar');
}
function deleteKnown(title){
  if(!detailsFor&&n(current,'content-desc','Delete')&&n(current,'text',title))detailsFor=title;
  if(detailsFor!==title){
    if(detailsFor){click(current,'content-desc','Back');current=shot('cleanup-return-to-view');detailsFor=null;}
    current=monthForFebruary(current);
    const r=representation(current,title);expectPublic(r,`locate ${title} in Month for deletion`);
    tap(r);current=shot(`cleanup-${title}-details`);detailsFor=title;
  }
  current=deleteFromDetails(g,current,title);detailsFor=null;
  created=created.filter(x=>x!==title);
}
try{requireSetup(['Month','Week','Day'].includes(view),'choose Month/Week/Day Examples row');g.preflight();}
catch(e){console.log(`${id}: SETUP_INCOMPLETE ${e.message}`);process.exit(4);}
try{
  current=openDayFebruary6(g,'fixture');
  requireSetup(!representation(current,'Picnic')&&!representation(current,'Dentist'),
    'both synthetic titles absent before public fixture creation');
  current=createF02Event(g,current,{title:'Picnic',description:'Outside',allDay:true});created.push('Picnic');
  current=createF02Event(g,current,{title:'Dentist',description:'Checkup'});created.push('Dentist');
  current=monthForFebruary(current);
  current=inspectAbsentDays(current);
  current=rowView(current);
  expectPublic(representation(current,'Picnic'),`Picnic must be accessible in ${view}`);
  if(view==='Week')weekHeader(current);
  const picnic=opening('Picnic');controls(picnic);
  const written=publicTexts(picnic).find(t=>t.includes('Saturday 6 February 2027'));
  expectPublic(written&&!written.includes('–')&&n(picnic,'text','All day')&&n(picnic,'text','Outside'),
    'Picnic details must show one full date, All day, Outside, without duplicating day');
  click(picnic,'content-desc','Back');current=shot('after-Picnic-back');detailsFor=null;
  const dentist=opening('Dentist');controls(dentist);
  expectPublic(n(dentist,'text','Saturday 6 February 2027')&&
    n(dentist,'text','09:30 – 10:30')&&n(dentist,'text','Checkup'),
    'Dentist details must show full date, saved 09:30–10:30 UTC and Checkup');
  expectPublic(!publicTexts(dentist).some(t=>/Time zone|Reminder/i.test(t)),
    'read-only details must show no visible zone/reminder label');
  click(dentist,'content-desc','Edit');let editor=shot('Dentist-edit-origin');detailsFor=null;
  expectPublic(n(editor,'text','Time zone: Etc/UTC'),'saved origin zone must be labelled in editor');
  click(editor,'text','×');current=shot('after-edit-cancel');
  if(!n(current,'content-desc','Delete')){
    current=monthForFebruary(current);tap(representation(current,'Dentist'));
    current=shot('Dentist-details-after-edit');
  }
  detailsFor='Dentist';click(current,'content-desc','Delete');const warning=shot('Dentist-delete-warning');
  expectPublic(n(warning,'text','Cancel')&&n(warning,'text','Confirm delete'),
    'Delete must ask before altering saved event');
  click(warning,'text','Cancel');current=shot('Dentist-after-delete-cancel');
  expectPublic(n(current,'text','Dentist'),'canceling Delete preserves Dentist details');
  console.log(`${id}: PASS: both events on Feb 6 only, ${view} representations, readable details/actions, origin-zone editing and deletion consent`);
}catch(e){console.log(`${id}: ${e instanceof ProductMismatch?'FAIL':e instanceof SetupIncomplete?'SETUP_INCOMPLETE':'ENVIRONMENT_ERROR'} ${e.message}`);
  process.exitCode=e instanceof ProductMismatch?1:e instanceof SetupIncomplete?4:2;
}finally{
  try{
    for(const title of [...created].reverse())deleteKnown(title);
    if(detailsFor){click(current,'content-desc','Back');current=shot('cleanup-back');detailsFor=null;}
    current=returnMonthJanuary(g,current);
    expectPublic(!representation(current,'Picnic')&&!representation(current,'Dentist'),
      'both synthetic fixtures deleted by public actions');
    console.log(`${id}: cleanup PASS: Picnic/Dentist deleted, Month January restored`);
  }catch(e){console.log(`${id}: CLEANUP_FAILURE ${e.message}`);process.exitCode=1;}
}
