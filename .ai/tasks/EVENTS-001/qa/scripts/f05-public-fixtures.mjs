// Reusable public Calendar actions for F05/F06 recurring scenarios. Never injects fixture records.
import {expectPublic,allNodes,publicTexts,nodeBounds,pause} from './public-gui.mjs';
import {n} from './f02-public-fixtures.mjs';
import {showMonth,navigateMonth,tapMonthDate} from './month-public.mjs';
export const eventChip=(xml,title,iso,time)=>allNodes(xml).find(x=>
  x.includes(`content-desc="${title} at ${iso} ${time}"`));
export const eventBar=(xml,title,iso)=>allNodes(xml).find(x=>
  x.includes(`content-desc="${title}, ${iso} through ${iso}"`));
export function fillText(g,editor,field,value,label){
  const {adb,capture:shot,tap}=g;
  const node=n(editor,'content-desc',field);expectPublic(node,`public ${field} editable`);
  tap(node);adb(['shell','input','text',value.replace(/ /g,'%s')]);
  editor=shot(`${label}-typed`);expectPublic(n(editor,'text',value),`${label} visible in editor`);
  adb(['shell','input','keyevent','4']);pause();return shot(`${label}-keyboard-closed`);
}
export function replaceText(g,editor,field,oldText,value,label){
  const {adb,capture:shot,tap}=g;
  const node=n(editor,'content-desc',field);expectPublic(node,`public ${field} editable`);
  tap(node);adb(['shell','input','keyevent','KEYCODE_MOVE_END']);
  for(let i=0;i<oldText.length;i++)adb(['shell','input','keyevent','KEYCODE_DEL']);
  adb(['shell','input','text',value.replace(/ /g,'%s')]);
  editor=shot(`${label}-replaced`);
  expectPublic(n(editor,'text',value)&&!n(editor,'text',oldText),
    `${label} updated without old value`);
  adb(['shell','input','keyevent','4']);pause();return shot(`${label}-keyboard-closed`);
}
export function visitDay(g,current,iso,label='visit'){
  let month=showMonth(g,current);
  month=navigateMonth(g,month,iso.slice(0,7),label,12);
  return tapMonthDate(g,month,iso);
}
export function findChip(g,day,title,iso,time,label='event'){
  const {capture:shot,swipe}=g;
  for(let i=0;i<6&&!eventChip(day,title,iso,time);i++){
    swipe(540,1510,540,780,420);day=shot(`${label}-scroll-${i}`);
  }
  expectPublic(eventChip(day,title,iso,time),`${title} at ${iso} ${time} public Day chip`);
  return day;
}
export function createDailyCourse(g,description='Base'){
  const {capture:shot,click,selectClock,chooseRepeat}=g;
  let current=shot('Course-initial-Month');
  current=visitDay(g,current,'2027-06-01','Course-setup');
  expectPublic(!allNodes(current).some(x=>/Course|Custom|Renamed/.test(x)),
    'empty June 1 before daily series');
  click(current,'content-desc','New event');let editor=shot('Course-new-editor');
  expectPublic(n(editor,'content-desc','Start date')?.includes('1 June'),
    'Course lower bound June 1 publicly selected');
  editor=selectClock(editor,'Start time','09','00','Course-start');
  editor=chooseRepeat(editor,'Day',1,'Course');
  expectPublic(!publicTexts(editor).some(x=>/after count|until|ending date/i.test(x)),
    'new daily series has no ending choice');
  editor=fillText(g,editor,'Add a title','Course','Course-title');
  editor=fillText(g,editor,'Description',description,'Course-description');
  click(editor,'text','Save');current=shot('Course-saved-Day');
  current=findChip(g,current,'Course','2027-06-01','09:00','Course-first');
  expectPublic(eventChip(current,'Course','2027-06-01','09:00'),
    'Course June 1 starts 09:00 after public Save');
  return current;
}
export function openEvent(g,current,iso,title='Course',time='09:00',label='open'){
  const {capture:shot,tap}=g;
  let day=visitDay(g,current,iso,`${label}-${iso}`);
  day=findChip(g,day,title,iso,time,label);
  tap(eventChip(day,title,iso,time));const details=shot(`${label}-${title}-${iso}-details`);
  expectPublic(n(details,'text',title),`opened saved ${title} ${iso}`);
  return details;
}
export function createExceptionFixture(g,current){
  const {capture:shot,click,tap,selectClock}=g;
  let details=openEvent(g,current,'2027-06-02','Course','09:00','fixture-June2');
  click(details,'content-desc','Edit');let prompt=shot('fixture-June2-edit-scope');
  expectPublic(n(prompt,'text','This occurrence'),'individual title/description scope available');
  click(prompt,'text','This occurrence');let editor=shot('fixture-June2-editor');
  editor=replaceText(g,editor,'Add a title','Course','Custom','fixture-June2-title');
  editor=replaceText(g,editor,'Description','Base','Local','fixture-June2-description');
  click(editor,'text','Save');current=shot('fixture-June2-saved');
  details=openEvent(g,current,'2027-06-03','Course','09:00','fixture-June3');
  click(details,'content-desc','Edit');prompt=shot('fixture-June3-edit-scope');
  click(prompt,'text','This occurrence');editor=shot('fixture-June3-editor');
  editor=selectClock(editor,'Start time','11','00','fixture-June3-start');
  expectPublic(n(editor,'text','Course')&&n(editor,'text','Base')&&
    n(editor,'content-desc','End time')?.includes('12:00'),
    'June 3 time-only edit retains inherited title/description');
  click(editor,'text','Save');current=shot('fixture-June3-saved');
  details=openEvent(g,current,'2027-06-04','Course','09:00','fixture-June4');
  click(details,'content-desc','Delete');prompt=shot('fixture-June4-delete-scope');
  expectPublic(n(prompt,'text','This occurrence')&&n(prompt,'text','Entire series'),
    'public recurring deletion scope');
  click(prompt,'text','This occurrence');prompt=shot('fixture-June4-one-selected');
  expectPublic(n(prompt,'text','Confirm delete'),'public deletion confirmation');
  click(prompt,'text','Confirm delete');current=shot('fixture-June4-deleted');
  let month=showMonth(g,current);month=navigateMonth(g,month,'2027-06','fixture-baseline',12);
  const expected=[['Course','01'],['Custom','02'],['Course','03'],
    ['Course','05'],['Course','06'],['Course','07']];
  for(const [title,day] of expected)expectPublic(eventBar(month,title,`2027-06-${day}`),
    `baseline ${title} visible June ${day}`);
  expectPublic(!eventBar(month,'Course','2027-06-04')&&
    !eventBar(month,'Custom','2027-06-04'),
    'baseline June 4 cancelled publicly');
  console.log('F05 exception fixture PASS: June 2 Custom/Local, June 3 11:00, June 4 cancelled, tail June 7');
  return month;
}
export function removeCourseSeries(g,current){
  const {capture:shot,click,tap}=g;
  let month=showMonth(g,current);
  month=navigateMonth(g,month,'2027-06','cleanup-June',12);
  const first=eventBar(month,'Course','2027-06-01')||
    eventBar(month,'Renamed','2027-06-01');
  expectPublic(first,'original series June 1 public Month bar');tap(first);
  let details=shot('cleanup-Course-details');
  click(details,'content-desc','Delete');let warning=shot('cleanup-delete-scope');
  const entire=allNodes(warning).find(x=>x.includes('text="Entire series"'));
  expectPublic(entire,'public Entire series deletion choice');tap(entire);
  warning=shot('cleanup-confirm');
  expectPublic(n(warning,'text','Confirm delete'),'public whole-series final confirmation');
  click(warning,'text','Confirm delete');let after=shot('cleanup-after-delete');
  month=showMonth(g,after);month=navigateMonth(g,month,'2027-06','cleanup-June-check',12);
  expectPublic(!allNodes(month).some(x=>/text="(?:Course|Custom|Renamed)"/.test(x)),
    'June contains no Course/Custom/Renamed after entire-series deletion');
  month=navigateMonth(g,month,'2027-01','cleanup-origin',12);
  console.log('F05 cleanup PASS: original series and exceptions removed publicly; Month January restored');
  return month;
}
