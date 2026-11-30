// Repeated F02 synthetic setup/cleanup through the public Calendar GUI only.
// Caller supplies the existing public-gui adapter; no store/clock injection or private fixture API.
import {expectPublic,publicNode,allNodes,nodeBounds,pause} from './public-gui.mjs';
export const n=(xml,attr,value)=>publicNode(xml,attr,value);
export const visibleText=(xml,text)=>allNodes(xml).find(node=>node.includes(`text="${text}"`));
export const textContains=(xml,text)=>allNodes(xml).find(node=>/text="[^"]+"/.test(node)&&node.includes(text));
export const timedChip=(xml,title,time='09:30')=>allNodes(xml).find(node=>
  node.includes(`content-desc="${title} at 2027-02-06 ${time}"`));
export const allDayChip=(xml,title)=>allNodes(xml).find(node=>
  /text="All day\s+/.test(node)&&node.includes(title));
export function openDayFebruary6(g,label='setup') {
  const {capture:shot,swipe,click}=g;
  let m=shot(`${label}-Month-January`);
  expectPublic(n(m,'text','January')&&n(m,'content-desc','Wednesday, January 20, 2027'),
    'fixture must start from Month January 2027');
  swipe(920,930,210,930);m=shot(`${label}-Month-February`);
  expectPublic(n(m,'text','February')&&n(m,'content-desc','Saturday, February 6, 2027'),
    'Month February 6 must be publicly reachable');
  click(m,'content-desc','Saturday, February 6, 2027');
  const d=shot(`${label}-Day-February-6`);
  expectPublic(n(d,'text','Sat')&&n(d,'text','6'),'Day February 6 must be selected');
  return d;
}
function fillPublicText(g,editor,desc,text,label) {
  const {adb,capture:shot}=g;
  const [x,y]=nodeBounds(n(editor,'content-desc',desc));
  adb(['shell','input','tap',String(x+75),String(y+30)]);
  adb(['shell','input','text',text.replace(/ /g,'%s')]);
  editor=shot(`typed-${label}`);
  expectPublic(visibleText(editor,text),`${desc} must show ${text}`);
  adb(['shell','input','keyevent','4']);pause();
  return shot(`after-${label}-keyboard`);
}
export function createF02Event(g,day,{title,description='',allDay=false,time='09:30'}) {
  const {capture:shot,click,adb,selectClock}=g;
  click(day,'content-desc','New event');let editor=shot(`${title}-creation`);
  expectPublic(n(editor,'content-desc','Start date')?.includes('6 February'),
    `${title} must use Day February 6 contextual date`);
  if(allDay){
    const [x1,y1,x2,y2]=nodeBounds(n(editor,'content-desc','All day'));
    adb(['shell','input','tap',String(x2-60),String(Math.floor((y1+y2)/2))]);
    editor=shot(`${title}-all-day`);
    expectPublic(!n(editor,'content-desc','Start time')&&n(editor,'content-desc','End date')?.includes('6 February'),
      `${title} must be all-day on Feb 6 with inclusive same-day end`);
  }else{
    const [hour,minute]=time.split(':');
    editor=selectClock(editor,'Start time',hour,minute,`${title}-start`);
    expectPublic(n(editor,'content-desc','End time')?.includes('10:30'),
      `${title} at 09:30 must propose 10:30`);
  }
  editor=fillPublicText(g,editor,'Add a title',title,`${title}-title`);
  if(description)editor=fillPublicText(g,editor,'Description',description,`${title}-description`);
  click(editor,'text','Save');day=shot(`${title}-saved-Day`);
  expectPublic(n(day,'text','February')&&n(day,'text','Sat')&&n(day,'text','6')&&
    !n(day,'text','New event'),`${title} must save and return to Day February 6`);
  return day;
}
export function scrollToTimed(g,day,title,time='09:30') {
  const {capture:shot,swipe}=g;
  for(let i=0;i<6&&!timedChip(day,title,time);i++){
    swipe(540,1510,540,780,420);day=shot(`${title}-scroll-${i}`);
  }
  expectPublic(timedChip(day,title,time),`${title} chip at ${time} must be publicly reachable`);
  return day;
}
export function openDetails(g,day,{title,allDay=false,time='09:30'}) {
  const {capture:shot,tap}=g;
  const chip=allDay?allDayChip(day,title):timedChip(day,title,time);
  expectPublic(chip,`${title} must have a visible public representation`);
  tap(chip);
  const details=shot(`${title}-details`);
  expectPublic(n(details,'text',title),`details title ${title} must be visible`);
  return details;
}
export function deleteFromDetails(g,details,title) {
  const {capture:shot,click}=g;
  click(details,'content-desc','Delete');const warning=shot(`${title}-delete-warning`);
  expectPublic(n(warning,'text','Confirm delete'),`${title} deletion must ask confirmation`);
  click(warning,'text','Confirm delete');return shot(`${title}-deleted-Day`);
}
export function returnMonthJanuary(g,current) {
  const {capture:shot,click,swipe}=g;
  if(!n(current,'content-desc','Wednesday, January 20, 2027')){
    click(current,'content-desc','Calendar views');const drawer=shot('cleanup-drawer');
    click(drawer,'text','Month');current=shot('cleanup-selected-Month');
  }
  if(!n(current,'text','January')){
    expectPublic(n(current,'text','February'),'cleanup must begin in Month February');
    swipe(210,930,920,930);current=shot('cleanup-Month-January');
  }
  expectPublic(n(current,'text','January')&&n(current,'content-desc','Wednesday, January 20, 2027'),
    'public navigation must restore Month January');
  return current;
}
