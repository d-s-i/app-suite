// Public UI replay. Start from a clean offline test AVD, with notifications and exact alarms granted in Settings.
import { execFileSync, spawn, spawnSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';
import { mkdirSync, writeFileSync, appendFileSync } from 'node:fs';
import { allNodes, nodeBounds, pause, expectPublic, requireSetup, ProductMismatch } from '../../../EVENTS-001/qa/scripts/public-gui.mjs';
const serial = process.env.ANDROID_SERIAL;
const cases = { '4h':['4 hours','2028-04-15',8], '1d':['1 day','2028-04-14',12], '3d':['3 days','2028-04-12',12], '1w':['1 week','2028-04-08',12], '2w':['2 weeks','2028-04-01',12], '1m':['1 month','2028-03-16',12] };
const id = process.argv[2];
const refusals = {
  'deny-notifications': ['All Calendar notifications', 'notifications are disabled', ['-a','android.settings.APP_NOTIFICATION_SETTINGS','--es','android.provider.extra.APP_PACKAGE','app.local.calendar']],
  'deny-exact-alarms': ['Allow setting alarms and reminders', 'exact alarms are not allowed', ['-a','android.settings.REQUEST_SCHEDULE_EXACT_ALARM','-d','package:app.local.calendar']],
};
const refusal = Object.hasOwn(refusals,id) ? refusals[id] : null;
const spring = id === 'spring';
const trip = id === 'all-day-zone';
const changes = ['move','remove','delete'];
const edit = changes.includes(id);
const elapsed = id === 'elapsed';
const series = id === 'occurrences';
const locked = id === 'locked';
const quick = ['restart-quick-missed','restart-quick-future','restart-quick-observe'].includes(id);
const cold = quick || ['restart-prepare','restart-observe'].includes(id);
const afterBoot = id === 'restart-observe' || id === 'restart-quick-observe';
const supported = [...Object.keys(cases), ...Object.keys(refusals), 'spring', 'all-day-zone', ...changes, 'elapsed', 'occurrences', 'locked'];
const title = quick ? (id==='restart-quick-missed'?'Missed Dentist':'Future Dentist') : series ? 'Course' : trip ? 'Trip' : 'Dentist';
const scenario = cold ? 'S11' : locked ? 'S05' : series ? 'S09' : elapsed ? 'S10' : edit ? 'S08' : trip ? 'S07' : spring ? 'S06' : refusal ? 'S04' : 'S03';
if(id==='--batch'){
  const variants=process.argv.slice(3);
  if(!variants.length || !variants.every(v=>supported.includes(v)) || new Set(variants).size!==variants.length){
    console.error(`Usage: s03.mjs --batch <distinct variants: ${supported.join(', ')}>`);
    process.exit(4);
  }
  for(const [index,variant] of variants.entries()){
    console.log(`[${index+1}/${variants.length}] ${variant} — ${new Date().toISOString()}`);
    const result=spawnSync(process.execPath,[fileURLToPath(import.meta.url),variant],{stdio:'inherit'});
    const code=result.status??4;
    if(code!==0){
      console.error(`Stopped at ${variant} (exit ${code}): ${result.error??result.signal??'review evidence before reusing fixture'}`);
      if(index+1<variants.length) console.error(`Remaining, without verdict: ${variants.slice(index+1).join(', ')}`);
      process.exit(code);
    }
  }
  process.exit(0);
}
const dir = `.ai/tasks/REMINDERS-001/qa/evidence`;
const prefix = `${dir}/${scenario}-${id}`;
const ui = 'app.local.calendar', settings = 'com.android.settings', system = 'com.android.systemui';
const adb = (...args) => execFileSync('adb',['-s',serial,...args],{encoding:'utf8',timeout:15000}).trim();
const shell = (...args) => adb('shell',...args);
const view = () => { const xml=adb('exec-out','uiautomator','dump','/dev/tty'); requireSetup(xml.includes('<hierarchy'),'public UI snapshot unavailable'); return xml; };
const get = (n,k) => n.match(new RegExp(`\\b${k}="([^"]*)"`))?.[1];
function pick(xml,label,pkg=ui,k='text') { return allNodes(xml,pkg).find(n=>get(n,k)===label); }
function tap(node) { requireSetup(node,'replay control unavailable'); const [x,y,r,b]=nodeBounds(node); requireSetup(r>x&&b>y,'control not visible'); shell('input','tap',String((x+r)>>1),String((y+b)>>1)); pause(340); }
const click = (label,pkg,k,xml=view()) => tap(pick(xml,label,pkg,k));
function openSettings(){ shell('am','start','-f','0x10008000','-a','android.settings.DATE_SETTINGS'); pause(); }
function setDate(iso,pkg,xml){
  const [year,month,day]=iso.split('-');
  const current=allNodes(xml,pkg).map(n=>get(n,'content-desc')).find(t=>/^\d\d \w+ \d{4}$/.test(t??''));
  requireSetup(current,'date picker month must be observable');
  const parts=current.split(' ');
  if(parts[2]!==year){ click(parts[2],pkg,'text',xml); click(year,pkg); xml=view(); }
  const desired=new Intl.DateTimeFormat('en-GB',{month:'long',timeZone:'UTC'}).format(new Date(iso));
  const months=Array.from({length:12},(_,i)=>new Intl.DateTimeFormat('en-GB',{month:'long',timeZone:'UTC'}).format(new Date(Date.UTC(2028,i,15))));
  const diff=Number(month)-1-months.indexOf(parts[1]);
  if(diff!==0){
    const [x,y,r,b]=nodeBounds(pick(xml,diff<0?'Previous month':'Next month',pkg,'content-desc'));
    for(let i=0;i<Math.abs(diff);i++){ shell('input','tap',String((x+r)>>1),String((y+b)>>1)); pause(270); }
  }
  click(`${day} ${desired} ${year}`,pkg,'content-desc'); click('OK',pkg);
}
function attest(xml, required){ for (const [k,v] of required) requireSetup(pick(xml,v,ui,k),`missing precondition ${v}`); }
function isChecked(xml,label,pkg=ui){
  const node=pick(xml,label,pkg);
  requireSetup(node,`missing visible control ${label}`);
  const [x,y,r,b]=nodeBounds(node);
  const rows=allNodes(xml,pkg).filter(n=>get(n,'checkable')==='true');
  const containing=rows.find(n=>{const [a,c,d,e]=nodeBounds(n);return a<=x&&c<=y&&d>=r&&e>=b;});
  // App notification settings displays its main switch beside the label, before individual channels.
  const row=containing ?? (label==='All Calendar notifications' ? rows[0] : null);
  requireSetup(row,`cannot read selected state for ${label}`);
  return get(row,'checked')==='true';
}
function denialAndRestore(){
  const [toggle,reason,settingsIntent]=refusal;
  shell('am','start',...settingsIntent); pause(650);
  requireSetup(isChecked(view(),toggle,settings),'access must start granted');
  click(toggle,settings);
  const refused=view();
  requireSetup(!isChecked(refused,toggle,settings),'Android access was not withdrawn');
  writeFileSync(`${prefix}-denied.xml`,refused);
  shell('am','start','-n','app.local.calendar/.MainActivity'); pause(650);
  click('Dentist',ui); click('Edit',ui,'content-desc'); click('Add reminder',ui);
  const notice=view(); observing=true;
  expectPublic(isChecked(notice,'1 hour before'),'saved reminder not retained after permission denial');
  expectPublic(pick(notice,`Reminder delivery is unavailable: ${reason}.`),'delivery warning missing or incorrect');
  expectPublic(pick(notice,'Open Android settings'),'Calendar does not offer a Settings link');
  writeFileSync(`${prefix}-notice.xml`,notice);
  click('Open Android settings',ui,'text',notice);
  const route=view();
  expectPublic(pick(route,toggle,settings),'Calendar Settings link opened the wrong page');
  writeFileSync(`${prefix}-route.xml`,route);
  click(toggle,settings,'text',route);
  const granted=view(); requireSetup(isChecked(granted,toggle,settings),'Android access was not restored');
  writeFileSync(`${prefix}-granted.xml`,granted);
  shell('input','keyevent','BACK'); pause(650);
  const returned=view();
  expectPublic(isChecked(returned,'1 hour before'),'saved reminder missing after restore');
  expectPublic(!pick(returned,`Reminder delivery is unavailable: ${reason}.`),'warning remained after access restored');
  writeFileSync(`${prefix}-returned.xml`,returned);
  // Do not save or change any Calendar field after restoring access.
}
function parisZone(){
  openSettings();
  tap(allNodes(view(),settings).filter(n=>get(n,'text')==='Time zone').at(-1));
  let page=view();
  if(!pick(page,'Region',settings)){
    click('More options',settings,'content-desc',page); click('Select by region',settings); page=view();
  }
  if(!pick(page,'Search region',settings)) click('Region',settings,'text',page);
  click('Search region',settings); shell('input','text','France'); pause();
  const results=allNodes(view(),settings).filter(n=>get(n,'text')==='France'&&nodeBounds(n)[1]>220);
  tap(results.at(-1));
  requireSetup(shell('getprop','persist.sys.timezone')==='Europe/Paris','Paris zone not selected');
  writeFileSync(`${prefix}-zone.xml`,view());
}
function changeDentist(){
  const saved=view(); requireSetup(pick(saved,title),'saved fixture not visible');
  writeFileSync(`${prefix}-saved.xml`,saved);
  click(title,ui,'text',saved);
  if(id==='delete'){
    click('Delete',ui,'content-desc'); click('Confirm delete',ui);
    const after=view(); writeFileSync(`${prefix}-changed.xml`,after);
    expectPublic(!pick(after,title),'deleted event remains on April 15');
    return;
  }
  click('Edit',ui,'content-desc');
  if(id==='move'){
    click('Start time',ui,'content-desc'); click('12 hours',ui,'content-desc');
    click('10 minutes',ui,'content-desc'); click('OK',ui);
    attest(view(),[['text','12:10']]);
  }else{
    click('Add reminder',ui); requireSetup(isChecked(view(),'1 hour before'),'original choice not selected');
    click('1 hour before',ui); click('Done',ui);
  }
  click('Save',ui);
  click(title,ui,'text'); click('Edit',ui,'content-desc');
  const changed=view(); writeFileSync(`${prefix}-changed.xml`,changed);
  if(id==='move') expectPublic(pick(changed,'12:10'),'new start time not saved');
  click('Add reminder',ui);
  const choices=view(); writeFileSync(`${prefix}-changed-choices.xml`,choices);
  expectPublic(isChecked(choices,'1 hour before')===(id==='move'),'incorrect choice after reopening');
  if(id==='remove') expectPublic(!allNodes(choices,ui).some(n=>get(n,'checked')==='true'),'reminder list not empty');
}
function courseOn(day,index){
  const page=view();
  const chip=allNodes(page,ui).filter(n=>get(n,'text')===title&&get(n,'clickable')==='true')[index];
  tap(chip);
  const details=view();
  requireSetup(allNodes(details,ui).some(n=>get(n,'text')?.endsWith(` ${day} April 2028`)),`Course occurrence must be April ${day}`);
  writeFileSync(`${prefix}-occurrence-${day}.xml`,details);
  return details;
}
function changeOccurrences(){
  const first=courseOn(15,0);
  click('Edit',ui,'content-desc',first); click('This occurrence',ui);
  click('Start time',ui,'content-desc'); click('12 hours',ui,'content-desc');
  click('10 minutes',ui,'content-desc'); click('OK',ui); attest(view(),[['text','12:10']]);
  click('Save',ui);
  const second=courseOn(16,1);
  click('Delete',ui,'content-desc',second); click('This occurrence',ui); click('Confirm delete',ui);
  const third=courseOn(17,1);
  expectPublic(allNodes(third,ui).some(n=>get(n,'text')?.startsWith('12:00')),'April 17 time changed');
}
function lockSettings(){
  shell('am','start','-f','0x10008000','-a','android.settings.NOTIFICATION_SETTINGS'); pause(650);
  let page=view();
  const row=()=>pick(page,'Notifications on lock screen',settings);
  for(let i=0;!row()&&i<3;i++){
    shell('input','swipe','500','1480','500','490','400'); pause(); page=view();
  }
  writeFileSync(`${prefix}-notification-settings.xml`,page);
  tap(row());
  page=view(); writeFileSync(`${prefix}-lock-options.xml`,page);
  const hide=allNodes(page,settings).find(n=>/^don.t show any notifications$/i.test(get(n,'text')??''));
  tap(hide);
  writeFileSync(`${prefix}-lock-setting.xml`,view());
  shell('am','start','-a','android.settings.APP_NOTIFICATION_SETTINGS','--es','android.provider.extra.APP_PACKAGE',ui); pause(650);
  click('Event reminders',settings);
  click('Silent',settings);
  const silent=view(); writeFileSync(`${prefix}-silent.xml`,silent);
  const mode=pick(silent,'Silent',settings);
  requireSetup(mode,'silent channel option unavailable');
  const [x,y,r,b]=nodeBounds(mode);
  requireSetup(allNodes(silent,settings).some(n=>{
    const [a,c,d,e]=nodeBounds(n);
    return a<=x&&c<=y&&d>=r&&e>=b&&(get(n,'checked')==='true'||get(n,'selected')==='true');
  }),'silent mode not visibly selected');
}
let observing=false;
try {
  requireSetup(cold||supported.includes(id),`Choose one of: ${supported.join(', ')}`);
  requireSetup(/^emulator-\d+$/.test(serial??''),'Set ANDROID_SERIAL');
  requireSetup(adb('emu','avd','name').split(/\r?\n/)[0]==='events-001-f07-test','wrong AVD');
  requireSetup(execFileSync('adb',['devices'],{encoding:'utf8'}).trim().split('\n').length===2,'requires single dedicated AVD');
  requireSetup(shell('getprop','sys.boot_completed')==='1'&&shell('getprop','ro.build.version.sdk')==='35','AOSP fixture not ready');
  requireSetup(shell('settings','get','global','airplane_mode_on')==='1'&&shell('cmd','wifi','status').startsWith('Wifi is disabled')&&!shell('pm','list','packages','com.google.android.gms'),'offline AOSP required');
  const zone=spring?'Europe/Paris':'Etc/UTC';
  requireSetup(shell('getprop','persist.sys.timezone')===zone&&(cold||shell('settings','get','system','time_12_24')==='24'),`use ${zone} and 24-hour time through Settings`);
  const coldDay=process.env.QA_RESTART_DAY;
  if(cold) requireSetup(/^\d{4}-\d{2}-\d{2}$/.test(coldDay??''),'set approved host-aligned QA_RESTART_DAY');
  const [delay,day,hour]=cold ? ['1 hour',coldDay,11] : trip ? ['1 hour','2028-04-15',6] : spring ? ['1 day','2028-03-25',11] : refusal || edit || elapsed || series || locked ? ['1 hour','2028-04-15',11] : cases[id];
  const eventDay=cold?coldDay:spring?'2028-03-26':'2028-04-15';
  const seconds=()=>Number(shell('date','+%s'));
  const target=quick?Number(process.env.QA_RESTART_TARGET):Date.parse(`${day}T${String(hour).padStart(2,'0')}:00:00${spring?'+01:00':'Z'}`)/1000;
  const missedTarget=quick?Number(process.env.QA_RESTART_MISSED):target-10800;
  const eventInstant=new Date((target+3600)*1000);
  if(quick) requireSetup(Number.isSafeInteger(target)&&Number.isSafeInteger(missedTarget)&&target%300===0&&eventInstant.toISOString().startsWith(day),'invalid quick targets');
  mkdirSync(dir,{recursive:true});
  if(cold){
    requireSetup(Math.abs(seconds()-Date.now()/1000)<15,'guest clock is not aligned with the host');
    requireSetup(afterBoot ? seconds()>missedTarget&&seconds()<target-90 : seconds()<(quick?missedTarget-20:target-10920),'outside restart phase timing');
    writeFileSync(`${prefix}-boot.log`,`${new Date(seconds()*1000).toISOString()} boot=${shell('cat','/proc/sys/kernel/random/boot_id')}\n`);
  }
  if(!afterBoot){
  if(!cold){
  openSettings(); click('Date',settings); setDate(day,settings,view());
  requireSetup(shell('date','+%F')===day,'failed to set fixture date');
  // Set a safe time before the target, then bring the public Calendar back to the date.
  click('Time',settings);
  const hourBefore=String(hour-(elapsed?2:1));
  click(hourBefore,settings,'content-desc'); click(series?'50':'55',settings,'content-desc'); click('OK',settings);
  const lead=target-seconds();
  requireSetup(elapsed ? lead>3840 && lead<=3900 : series ? lead>540 && lead<=600 : lead>240 && lead<=300,'clock setup did not leave the expected lead time');
  }
  writeFileSync(`${prefix}-shade.log`, '');
  shell('am','start','-f','0x10008000','-n','app.local.calendar/.MainActivity'); pause();
  let month=view();
  // The disposable base image contains an older synthetic Course series.
  if(series&&pick(month,title)){
    click(title,ui,'text',month); click('Delete',ui,'content-desc');
    click('Entire series',ui); click('Confirm delete',ui);
    month=view(); writeFileSync(`${prefix}-fixture-cleanup.xml`,month);
  }
  requireSetup(!pick(month,title),`remove prior ${title} in Calendar`);
  click('New event',ui,'content-desc',month);
  click('Add a title',ui,'content-desc'); shell('input','text',title.replaceAll(' ','%s'));  shell('input','keyevent','BACK'); pause();
  if(locked){
    click('Description',ui,'content-desc'); shell('input','text','Checkup'); shell('input','keyevent','BACK'); pause();
    attest(view(),[['text','Checkup']]);
  }
  if((cold&&!quick)||day!==eventDay){ click('Start date',ui,'content-desc'); setDate(eventDay,ui,view()); }
  if(trip){
    click('All day',ui,'content-desc');
    click('End date',ui,'content-desc'); setDate('2028-04-16',ui,view());
  }else{
    click('Start time',ui,'content-desc'); click(`${quick?(eventInstant.getUTCHours()||24):12} hours`,ui,'content-desc');
    if(quick) click(`${eventInstant.getUTCMinutes()} minutes`,ui,'content-desc');
    click('OK',ui);
  }
  const draft=view(); attest(draft,[['content-desc','Start date'],['text',title]]);
  if(trip){
    requireSetup(get(pick(draft,'End date',ui,'content-desc'),'text')?.includes('16 April') && !pick(draft,'Start time',ui,'content-desc'),'wrong all-day date range');
  }else if(cold){
    const label=get(pick(draft,'Start time',ui,'content-desc'),'text')??'';
    const expected=quick?[eventInstant.toISOString().slice(11,16),new Intl.DateTimeFormat('en-US',{hour:'numeric',minute:'2-digit',timeZone:'UTC'}).format(eventInstant)]:['12:00','12:00 PM'];
    requireSetup(expected.some(t=>t.replace(/\s/g,'')===label.replace(/\s/g,'')),`unexpected start time ${label}`);
  }else attest(draft,[['text','12:00']]);
  const dateLabel=cold?new Intl.DateTimeFormat('en-GB',{day:'numeric',month:'long',timeZone:'UTC'}).format(new Date(eventDay)):spring?'26 March':'15 April';
  requireSetup(get(pick(draft,'Start date',ui,'content-desc'),'text')?.includes(dateLabel),'wrong event start date');
  if(series) click('Does not repeat',ui);
  click('Add reminder',ui); const before=view();
  requireSetup(!allNodes(before,ui).some(n=>get(n,'text')?.startsWith('Reminder delivery is unavailable')),'grant both accesses in public Settings');
  requireSetup(allNodes(before,ui).filter(n=>get(n,'checked')==='true').length===0,'new event must start unselected');
  const choices=elapsed||(cold&&!quick)?['4 hours before',`${delay} before`]:[`${delay} before`];
  for(const [i,choice] of choices.entries()) click(choice,ui,'text',i===0?before:view());
  const chosen=view();
  requireSetup(allNodes(chosen,ui).filter(n=>get(n,'checked')==='true').length===choices.length && choices.every(choice=>isChecked(chosen,choice)),'wrong reminder configured');
  writeFileSync(`${prefix}-choices.xml`,chosen);
  click('Done',ui);
  if(elapsed){
    shell('input','swipe','500','15','500','950','450'); pause();
    const preSave=view();
    requireSetup(pick(preSave,'Internet',system)&&!pick(preSave,title,system),'shade must be clear before saving');
    writeFileSync(`${prefix}-before-save.xml`,preSave);
    shell('input','keyevent','BACK'); pause();
  }
  const ready=view(); writeFileSync(`${prefix}-draft.xml`,ready);
  if(elapsed){
    while(seconds()<target-3600) pause(750);
    const saving=seconds();
    requireSetup(saving>=target-3600 && saving<target-3540,'save must begin during the 10:00 UTC minute');
    appendFileSync(`${prefix}-shade.log`,`Save at ${new Date(saving*1000).toISOString()} (elapsed target 08:00 UTC)\n`);
  }
  click('Save',ui,'text',ready);
  if(cold){
    const saved=view();
    requireSetup(!pick(saved,'Save')&&pick(saved,title),'saved event is not visible in Month');
    writeFileSync(`${prefix}-saved.xml`,saved);
    shell('input','keyevent','HOME');
    console.log(`S11 fixture staged for ${day}; no scenario verdict`);
    process.exit(0);
  }
  if(elapsed){
    const saved=view(); requireSetup(pick(saved,title),'saved fixture not visible');
    writeFileSync(`${prefix}-saved.xml`,saved);
  }
  if(refusal) denialAndRestore();
  if(edit) { observing=true; changeDentist(); }
  if(series) { observing=true; changeOccurrences(); }
  if(locked){
    lockSettings();
    shell('input','keyevent','HOME'); pause();
    shell('input','keyevent','KEYCODE_SLEEP'); pause(650);
    shell('input','keyevent','KEYCODE_WAKEUP'); pause(650);
    const initial=view(); writeFileSync(`${prefix}-locked-preflight.xml`,initial);
    const keyguard=xml=>allNodes(xml,system).some(n=>/resource-id="com.android.systemui:id\/(?:keyguard[^" ]*|lockscreen[^" ]*)"/.test(n));
    requireSetup(keyguard(initial)&&seconds()<=target-60,'visible keyguard required before 10:59');
    observing=true;
    for(;;){
      shell('input','keyevent','KEYCODE_WAKEUP');
      const before=seconds(), xml=view(), after=seconds();
      if(!keyguard(xml)) writeFileSync(`${prefix}-keyguard-lost.xml`,xml);
      requireSetup(keyguard(xml),'lock screen not observable');
      const hasCard=allNodes(xml,system).some(n=>/resource-id="com.android.systemui:id\/(?:notification_stack_scroller|expandableNotificationRow)"/.test(n)&&get(n,'bounds')!=='[0,0][0,0]'&&get(n,'resource-id')?.endsWith('/expandableNotificationRow'))||/Dentist|Checkup|Event reminders/.test(xml);
      appendFileSync(`${prefix}-shade.log`,`${new Date(before*1000).toISOString()} .. ${new Date(after*1000).toISOString()} locked card=${hasCard?1:0}\n`);
      if(hasCard) writeFileSync(`${prefix}-lock-unexpected.xml`,xml);
      expectPublic(!hasCard,'reminder visible while locked');
      if(before>target+60){writeFileSync(`${prefix}-locked-final.xml`,xml);break;}
      pause(700);
    }
    shell('input','swipe','500','1610','500','600','400'); pause(650);
    const unlocked=view(); requireSetup(!keyguard(unlocked),'unlock with the public lock screen');
    writeFileSync(`${prefix}-unlocked.xml`,unlocked);
  }
  if(trip){
    const prior=seconds(); parisZone();
    appendFileSync(`${prefix}-shade.log`,`Zone change UTC -> Europe/Paris at ${new Date(prior*1000).toISOString()}\n`);
  }
  }else{
    const previous=shell('cat','/proc/sys/kernel/random/boot_id');
    requireSetup(/^[\da-f-]{36}$/.test(process.env.QA_RESTART_OLD_BOOT??'')&&previous!==process.env.QA_RESTART_OLD_BOOT,'cold boot not observed');
    writeFileSync(`${prefix}-shade.log`,'');
    shell('input','keyevent','KEYCODE_WAKEUP');
    const [,w,h]=[...shell('wm','size').matchAll(/(\d+)x(\d+)/g)].at(-1);
    shell('input','swipe',String(w>>1),String(Math.floor(h*.84)),String(w>>1),String(Math.floor(h*.31)),'400'); pause();
  }
  shell('input','keyevent','HOME'); pause(650);
  let start;
  const [,screenW,screenH]=[...shell('wm','size').matchAll(/(\d+)x(\d+)/g)].at(-1);
  for(let attempt=0;attempt<3;attempt++) {
    shell('input','swipe',String(screenW>>1),'5',String(screenW>>1),String(screenH>>1),'450'); pause();
    start=view();
    if(pick(start,'Internet',system)) break;
  }
  writeFileSync(`${prefix}-shade-preflight.xml`,start);
  requireSetup(pick(start,'Internet',system),'shade must be open');
  if(locked){
    const cards=allNodes(start,system).filter(n=>get(n,'text')===title);
    const body=allNodes(start,system).find(n=>get(n,'text')?.includes('15 April 2028')&&get(n,'text')?.includes('12:00'));
    expectPublic(cards.length===1&&body&&!/Checkup/.test(start),'unexpected or missing unlocked reminder content');
  }else{
    if(elapsed||cold){
      observing=true;
      expectPublic(!pick(start,title,system),cold?'missed reminder appeared after startup':'elapsed reminder appeared immediately after saving');
    }else requireSetup(!pick(start,title,system),'shade must be clear');
    requireSetup(target-seconds()>=60,'observation must begin at least one minute early');
  }
  const countTitle=xml=>allNodes(xml,system).filter(n=>get(n,'text')===title).length;
  function checkMissed(xml){ if(quick) expectPublic(!pick(xml,'Missed Dentist',system),'missed reminder appeared after startup'); }
  checkMissed(start);
  observing=true;
  async function observeDelivery(deliveryTarget,hasDelivery,suffix=''){
  const proof=prefix+suffix;
  let video, seen=false, boundaryOverlap=false;
  while(true){
    const before=seconds();
    if(process.env.QA_TIMING_VIDEO && !video && before>=deliveryTarget-72){
      const remote=`/sdcard/qa-${scenario.toLowerCase()}-${id}${suffix}.mp4`;
      const child=spawn('adb',['-s',serial,'shell','screenrecord','--bugreport','--size','540x960','--bit-rate','2000000','--time-limit','145',remote],{stdio:'ignore'});
      video={remote,child};
    }
    const xml=view(), after=seconds();
    requireSetup(allNodes(xml,system).length>0,'shade no longer observable');
    checkMissed(xml);
    const count=countTitle(xml);
    appendFileSync(`${prefix}-shade.log`,`${new Date(before*1000).toISOString()} .. ${new Date(after*1000).toISOString()} ${title}=${count}\n`);
    expectPublic(count<=1,'duplicate reminder');
    if(count){
      writeFileSync(`${proof}-observed.xml`,xml);
      expectPublic(hasDelivery,'obsolete reminder appeared');
      expectPublic(after>=deliveryTarget,'early reminder');
      if(!seen){
        expectPublic(before<=deliveryTarget+60,'late reminder');
        boundaryOverlap=before<deliveryTarget || after>deliveryTarget+60;
        writeFileSync(`${proof}-first-delivery.xml`,xml);
      }
      seen=true; writeFileSync(`${proof}-delivery.xml`,xml);
    }
    if(before>deliveryTarget+60){
      writeFileSync(`${proof}-window-final.xml`,xml);
      if(hasDelivery){
        expectPublic(seen,'reminder missing in its delivery window');
        expectPublic(count===1,'reminder not present after the delivery window');
      }
      break;
    }
    pause(700);
  }
  if(video){
    const code=await new Promise(resolve=>{
      if(video.child.exitCode!==null) resolve(video.child.exitCode);
      else video.child.once('exit',resolve);
    });
    requireSetup(code===0,'timestamped screen capture failed');
    const local=`${process.env.QA_TIMING_VIDEO}/${scenario}-${id}${suffix}.mp4`;
    mkdirSync(process.env.QA_TIMING_VIDEO,{recursive:true}); adb('pull',video.remote,local);
    console.log(`Timestamped public shade video: ${local}`);
  }
  return boundaryOverlap;
  }
  const hasDelivery=!edit || id==='move';
  if(series){
    await observeDelivery(target,false,'-obsolete');
    shell('input','keyevent','BACK'); openSettings();
    click('Time',settings);
    const beforeJump=seconds();
    click('11',settings,'content-desc');
    const minutes=view(); writeFileSync(`${prefix}-jump-picker.xml`,minutes);
    tap(pick(minutes,'5',settings,'content-desc')??pick(minutes,'05',settings,'content-desc'));
    click('OK',settings);
    const resumed=seconds();
    appendFileSync(`${prefix}-shade.log`,`Settings jump ${new Date(beforeJump*1000).toISOString()} -> ${new Date(resumed*1000).toISOString()}\n`);
    requireSetup(beforeJump>target+60&&resumed>beforeJump&&resumed<=target+540,'jump crossed a delivery window');
    shell('input','keyevent','HOME'); pause(650);
    shell('input','swipe','500','15','500','950','450'); pause();
    requireSetup(pick(view(),'Internet',system)&&seconds()<=target+540,'moved window not ready');
  }
  let boundaryOverlap=locked?false:await observeDelivery(target+(id==='move'||series?600:0),hasDelivery);
  // Dismiss through the shade, then delete from Calendar via its visible details sheet.
  const shade=view();
  // Disposable fixture: use SystemUI's dismissal control and verify it, rather than swiping a label.
  if(hasDelivery) click('Clear all',system,'text',shade);
  shell('input','keyevent','HOME'); pause();
  shell('input','swipe','500','15','500','950','450'); pause();
  const cleared=view();
  requireSetup(pick(cleared,'Internet',system) && !pick(cleared,title,system),'notification cleanup incomplete');
  writeFileSync(`${prefix}-shade-cleared.xml`,cleared);
  const windows=series?[[86400,'10','2028-04-16'],[172800,'10','2028-04-17',true]]:trip?[[2*3600,'9'],[24*3600,'7','2028-04-16']]:spring?[[3600,'11']]:[];
  for(const [offset,leadHour,date,positive] of windows){
    const next=target+offset, previous=seconds();
    requireSetup(previous>target+60 && previous<next-120,'jump must stay between observation windows');
    shell('input','keyevent','BACK'); openSettings();
    if(date){
      // Advance to 23:55, then let midnight pass. Setting the next date at the
      // current hour would skip the morning target; setting 07:55 first goes backward.
      click('Time',settings); click('23',settings,'content-desc'); click('55',settings,'content-desc'); click('OK',settings);
      const evening=seconds();
      requireSetup(evening>previous && evening<next-60,'evening jump crossed an observation window');
      appendFileSync(`${prefix}-shade.log`,`Settings jump ${new Date(previous*1000).toISOString()} -> ${new Date(evening*1000).toISOString()} (before midnight)\n`);
      const deadline=Date.now()+330_000;
      while(shell('date','+%F')!==date){ requireSetup(Date.now()<deadline,'midnight rollover not observed'); pause(2000); }
    }
    const beforeJump=seconds();
    click('Time',settings); click(leadHour,settings,'content-desc'); click('55',settings,'content-desc'); click('OK',settings);
    const resumed=seconds();
    appendFileSync(`${prefix}-shade.log`,`Settings jump ${new Date(beforeJump*1000).toISOString()} -> ${new Date(resumed*1000).toISOString()}\n`);
    requireSetup(resumed>beforeJump && resumed<=next-60,'jump crossed the next observation window');
    shell('input','keyevent','HOME'); pause(650);
    shell('input','swipe','500','15','500','950','450'); pause();
    const initial=view(); requireSetup(pick(initial,'Internet',system)&&seconds()<=next-60,'second shade window not ready');
    if(positive){
      boundaryOverlap=(await observeDelivery(next,true,'-april17'))||boundaryOverlap;
      click('Clear all',system);
      continue;
    }
    for(;;){
      const t=seconds(), xml=view(), end=seconds();
      requireSetup(pick(xml,'Internet',system),'second shade window no longer observable');
      const count=allNodes(xml,system).filter(n=>get(n,'text')===title).length;
      appendFileSync(`${prefix}-shade.log`,`${new Date(t*1000).toISOString()} .. ${new Date(end*1000).toISOString()} negative window +${offset}s ${title}=${count}\n`);
      if(count) writeFileSync(`${prefix}-unexpected-${offset}.xml`,xml);
      expectPublic(count===0,'unexpected reminder in a negative window');
      if(t>next+60){writeFileSync(`${prefix}-negative-${offset}-final.xml`,xml);break;}
      pause(700);
    }
  }
  if(id==='delete') {
    console.log(`QA-REMINDERS-001-${scenario}/${id}: PASS`);
    process.exit(0);
  }
  shell('input','keyevent','BACK'); shell('am','start','-f','0x10008000','-n','app.local.calendar/.MainActivity'); pause(650);
  let page=view();
  if(!pick(page,title)) { const next=pick(page,'Next month',ui,'content-desc'); if(next){tap(next);page=view();} }
  if(!pick(page,title)) {
    const width=1080; shell('input','swipe',String(width-130),'900','130','900','450');pause();page=view();
  }
  click(title,ui,'text',page); click('Delete',ui,'content-desc');
  if(series) click('Entire series',ui);
  click('Confirm delete',ui);
  const cleaned=view(); requireSetup(!pick(cleaned,title),'cleanup incomplete'); writeFileSync(`${prefix}-cleanup.xml`,cleaned);
  if(quick&&boundaryOverlap) console.log('Quick check: review timestamped video to resolve delivery boundary');
  requireSetup(!boundaryOverlap,'First visible sample straddles the delivery-window boundary; finer public capture required');
  if(locked) requireSetup(false,'Review audio/vibration proof and restore public Android settings before final S05 verdict');
  console.log(quick?'Targeted cold boot check: PASS (not the original S11)':`QA-REMINDERS-001-${scenario}/${id}: PASS`);
} catch(e){ console.error(e); process.exitCode = observing && e instanceof ProductMismatch ? 1 : 4; }
