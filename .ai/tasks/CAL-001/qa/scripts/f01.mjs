import { execFileSync } from 'node:child_process';
import { mkdirSync, writeFileSync } from 'node:fs';
import { allNodes, nodeBounds, pause, expectPublic, requireSetup, ProductMismatch } from '../../../EVENTS-001/qa/scripts/public-gui.mjs';
const serial=process.env.ANDROID_SERIAL;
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
const out='.ai/tasks/CAL-001/qa/evidence/f01';
const launch=(pkg,act)=>shell('am','start','-a','android.intent.action.MAIN','-c','android.intent.category.LAUNCHER','-n',`${pkg}/${act}`);
function capture(name){const xml=view();writeFileSync(`${out}/${name}.xml`,xml);writeFileSync(`${out}/${name}.png`,execFileSync('adb',['-s',serial,'exec-out','screencap','-p']));return xml;}
const format=new Intl.DateTimeFormat('en-US',{weekday:'long',month:'long',year:'numeric',day:'numeric',timeZone:'UTC'});
const dates=xml=>allNodes(xml,ui).filter(n=>/^(Monday|Tuesday|Wednesday|Thursday|Friday|Saturday|Sunday), \w+ \d+, \d{4}$/.test(get(n,'content-desc')??''));
function range(xml,first){const cells=dates(xml);expectPublic(cells.length===42,'expected 42 cells');
  for(let i=0;i<42;i++)expectPublic(get(cells[i],'content-desc')===format.format(new Date(Date.parse(first)+86400000*i)),`incorrect cell ${i}`);
  return cells;
}
function start(){launch(ui,'.MainActivity');pause(800);}
function swipe(dir){const cells=allNodes(view(),ui).filter(n=>/\d{4}$/.test(get(n,'content-desc')??'')&&get(n,'text')==='');
  requireSetup(cells.length>=42,'Month grid not observable');const [,y,,b]=nodeBounds(cells[21]);const middle=(y+b)>>1;
  shell('input','swipe',dir==='left'?'900':'180',String(middle),dir==='left'?'180':'900',String(middle),'360');pause(650);}
function monthOf(xml){const d=get(dates(xml)[14],'content-desc');return new Date(d.split(', ').slice(1).join(', ')+' UTC').toISOString().slice(0,7);}
function go(month){for(let i=0;i<16;i++){const m=monthOf(view());if(m===month)return;swipe(m<month?'left':'right');} requireSetup(false,`could not reach ${month}`);}
function localeMonth(locale,monthName,yearName,weekdays){
  requireSetup(shell('am','get-config').split(/\s+/).some(s=>s.startsWith('config:') ? false : s.includes(`-${locale}-`) || s.includes(`-${locale},`)), 'unexpected primary public device locale');
  start(); click('Today',ui,'content-desc');
  function check(label,title){
    const xml=capture(label);
    expectPublic(pick(xml,title),'unexpected localized toolbar title');
    const headers=weekdays.map(name=>pick(xml,name,ui,'content-desc'));
    expectPublic(headers.every(Boolean),'localized weekday headers missing');
    expectPublic(headers.every((node,i)=>!i||nodeBounds(headers[i-1])[0]<nodeBounds(node)[0]),'weekday order is not Monday-first');
    console.log(`${label} PASS`);
  }
  check(`S05-${locale}-2028-02`,monthName);
  swipe('right'); swipe('right');
  check(`S05-${locale}-2027-12`,yearName);
  click('Today',ui,'content-desc');
}
function french(){
  shell('am','start','-a','android.settings.LOCALE_SETTINGS'); pause(650);
  click('Add a language',settings);
  const page=capture('S05-language-list');
  const search=allNodes(page,settings).find(n=>/^Search(?: languages)?$/.test(get(n,'content-desc')??''));
  if(search){tap(search);shell('input','text','French');pause(500);}
  const results=capture('S05-language-results');
  tap(allNodes(results,settings).find(n=>get(n,'resource-id')==='android:id/locale'&&get(n,'content-desc')==='French'));
  const regions=capture('S05-language-regions');
  click('France',settings,'text',regions);
  const order=capture('S05-language-order');
  const frenchRow=allNodes(order,settings).find(n=>/^Fran[cç]ais(?: \(France\))?$/.test(get(n,'text')??''));
  if(frenchRow&&shell('am','get-config').includes('en-rUS')){
    click('More options',settings,'content-desc',order); click('Remove',settings);
    click('English (United States)',settings);
    const marked=capture('S05-language-marked');
    tap(allNodes(marked,settings).find(n=>/^Remove(?: languages?)?$/.test(get(n,'content-desc')??'')));
    const confirm=capture('S05-language-confirm');
    const remove=pick(confirm,'REMOVE',settings)??pick(confirm,'Remove',settings)??pick(confirm,'OK',settings);
    if(remove)tap(remove);
  }
  capture('S05-language-final');
}
function choose(mode){click('Calendar views',ui,'content-desc');click(mode,ui);}
function timed(mode,first,last=first,label){
  const xml=label?capture(label):view();
  const texts=allNodes(xml,ui).filter(n=>get(n,'text'));
  const heads=texts.filter(n=>/^(Mon|Tue|Wed|Thu|Fri|Sat|Sun)$/.test(get(n,'text')));
  expectPublic(heads.length===(mode==='Week'?7:1),'wrong timed column count');
  for(const [i,n] of heads.entries()){
    const date=new Date(Date.parse(first)+86400000*i);
    expectPublic(get(n,'text')===new Intl.DateTimeFormat('en-US',{weekday:'short',timeZone:'UTC'}).format(date),'wrong weekday');
    const [l,t,r,b]=nodeBounds(n);
    expectPublic(texts.some(m=>{const [a,c,d,e]=nodeBounds(m);return c>t&&c<=b+35&&e>b&&Math.abs((a+d)-(l+r))<=4&&get(m,'text')===String(date.getUTCDate());}),'wrong day number');
  }
  expectPublic(new Date(Date.parse(first)+(heads.length-1)*86400000).toISOString().slice(0,10)===last,'invalid range fixture');
  const toolbar=new Intl.DateTimeFormat('en-US',{month:'long',...(first.startsWith('2028-')?{}:{year:'numeric'}),timeZone:'UTC'}).format(new Date(first));
  const title=texts.find(n=>{const [l,t]=nodeBounds(n);return l>165&&l<220&&t<220;});
  expectPublic(get(title,'text')===toolbar,'wrong month/year in timed toolbar');
  expectPublic(texts.every(n=>n===title||/^(Mon|Tue|Wed|Thu|Fri|Sat|Sun|\d{1,2}|\d\d:\d\d|\d{1,2} [AP]M)$/.test(get(n,'text'))),'unexpected timed content');
  return xml;
}
function openDay(date){choose('Month');go(date.slice(0,7));tap(pick(view(),format.format(new Date(date)),ui,'content-desc'));}
function timedBasics(){
  const scroll=(top)=>{for(let i=0;i<5;i++){shell('input','swipe','550',top?'610':'2110','550',top?'2110':'610','170');pause(350);}};
  for(const mode of ['Week','Day']){
    const first=mode==='Week'?'2028-02-14':'2028-02-15', last=mode==='Week'?'2028-02-20':first;
    choose('Month'); click('Today',ui,'content-desc'); choose(mode);
    const start=timed(mode,first,last,`S17-${mode}`);
    expectPublic(allNodes(start,ui).some(n=>/^\d\d:\d\d$/.test(get(n,'text')??'')),'time labels absent');
    expectPublic(!allNodes(start,ui).some(n=>/expand|collapse|dropdown/i.test(get(n,'content-desc')??'')),'expansion control visible');
    console.log(`S17/${mode} PASS`);
    scroll(true); expectPublic(pick(timed(mode,first,last,`S07-${mode}-top`),'01:00'),'top hour absent');
    scroll(false); expectPublic(pick(timed(mode,first,last,`S07-${mode}-bottom`),'23:00'),'bottom hour absent');
    console.log(`S07/${mode} PASS`);
  }
  choose('Month');click('Today',ui,'content-desc');choose('Week');
  const week=timed('Week','2028-02-14','2028-02-20','S08-before');tap(pick(week,'Fri'));timed('Day','2028-02-18','2028-02-18','S08');console.log('S08 PASS');
  openDay('2028-02-15'); scroll(true);
  for(let i=0;i<8&&!pick(view(),'13:00');i++){shell('input','swipe','550','1840','550','1320','600');pause(500);}
  expectPublic(pick(timed('Day','2028-02-15','2028-02-15','S10-24h'),'13:00'),'13:00 not visible');console.log('S10/24h PASS');
}
function navigation(){
  for(const [i,[mode,first,last,dir,to,toLast]] of [
    ['Week','2028-02-21','2028-02-27','left','2028-02-28','2028-03-05'],['Week','2028-01-03','2028-01-09','right','2027-12-27','2028-01-02'],
    ['Day','2028-02-29','2028-02-29','left','2028-03-01','2028-03-01'],['Day','2028-01-01','2028-01-01','right','2027-12-31','2027-12-31']].entries()){
    openDay(first);if(mode==='Week')choose(mode);timed(mode,first,last,`S11-${i+1}-before`);
    shell('input','swipe',dir==='left'?'950':'220','1050',dir==='left'?'220':'950','1050','450');pause(800);
    timed(mode,to,toLast,`S11-${i+1}`);console.log(`S11/${i+1} PASS`);
  }
  for(const mode of ['Month','Week','Day']){
    openDay('2027-12-20');if(mode!=='Day')choose(mode);
    if(mode==='Month')range(capture('S12-Month-before'),'2027-11-29');else timed(mode,'2027-12-20',mode==='Week'?'2027-12-26':'2027-12-20',`S12-${mode}-before`);
    click('Today',ui,'content-desc');
    const xml=mode==='Month'?capture('S12-Month'):timed(mode,mode==='Week'?'2028-02-14':'2028-02-15',mode==='Week'?'2028-02-20':'2028-02-15',`S12-${mode}`);
    if(mode==='Month')range(xml,'2028-01-31');
    const [l,t,r,b]=nodeBounds(pick(xml,'Today',ui,'content-desc'));
    expectPublic(allNodes(xml,ui).some(n=>{const [a,c,d,e]=nodeBounds(n);return get(n,'text')==='15'&&a>=l&&c>=t&&d<=r&&e<=b;}),'Today must show 15');console.log(`S12/${mode} PASS`);
  }
  for(const [id,date,title,first] of [['S14','2028-03-01','March','2028-02-28'],['S16-February','2028-02-20','February','2028-01-31'],['S16-March','2028-03-01','March','2028-02-28'],['S18','2028-02-20','February','2028-01-31']]){
    openDay(date);timed('Day',date,date,`${id}-before`);
    if(id==='S14')choose('Month');else{
      if(id==='S18'){
        click('Calendar views',ui,'content-desc');expectPublic(pick(capture('S18-drawer'),'Month'),'drawer did not open');shell('input','keyevent','BACK');pause(650);
        const day=timed('Day',date,date,'S18-drawer-closed');expectPublic(!pick(day,'Month'),'drawer still open');
      }
      shell('input','keyevent','BACK');pause(650);
    }
    const xml=capture(id);expectPublic(pick(xml,title)&&!pick(xml,'Month'),'wrong Month title or drawer still open');range(xml,first);console.log(`${id} PASS`);
  }
}
try{
  requireSetup(/^emulator-\d+$/.test(serial??'')&&adb('emu','avd','name').split(/\r?\n/)[0]==='cal001-public-qa','wrong fixture');
  requireSetup(shell('settings','get','global','airplane_mode_on')==='1'&&shell('cmd','wifi','status').startsWith('Wifi is disabled')&&!shell('pm','list','packages','com.google.android.gms'),'offline AOSP required');
  mkdirSync(out,{recursive:true});
  if(process.argv[2]==='reference'){
    const pkg='me.proton.android.calendar';launch(pkg,'me.proton.android.calendar.presentation.main.MainActivity');pause(1500);
    const first=capture('proton-reference-launch');
    const deny=allNodes(first,'com.android.permissioncontroller').find(n=>/^don.t allow$/i.test(get(n,'text')??''));
    if(deny){tap(deny);pause(1000);}
    capture('proton-reference-offline');
    console.log('Proton launch captured; review whether empty calendar is accessible without account');process.exit(0);
  }
  openSettings();
  if(shell('getprop','persist.sys.timezone')!=='Etc/UTC'){
        if(shell('settings','get','global','auto_time_zone')==='1') click('Set automatically',settings);
    const page=capture('settings-zone-before'); tap(allNodes(page,settings).filter(n=>get(n,'text')==='Time zone').at(-1));
    const zonePage=capture('settings-zone-picker');
    if(pick(zonePage,'More options',settings,'content-desc')) { click('More options',settings,'content-desc',zonePage); click('Select by UTC offset',settings); }
    click('Coordinated Universal Time',settings); shell('input','keyevent','BACK'); pause();
  }
  if(shell('settings','get','system','time_12_24')!=='24'){
    if(shell('settings','get','system','time_12_24')==='null')click('Use locale default',settings);
    if(shell('settings','get','system','time_12_24')!=='24')click('Use 24-hour format',settings);
  }
  requireSetup(shell('getprop','persist.sys.timezone')==='Etc/UTC'&&shell('settings','get','system','time_12_24')==='24'&&shell('am','get-config').includes('en-rUS'),'UTC/en-US/24h fixture required');
  if(shell('settings','get','global','auto_time')==='1') click('Set time automatically',settings);
  click('Date',settings);setDate('2028-02-15',settings,capture('date-picker'));click('Time',settings);
  click('12',settings,'content-desc');const minutes=view();tap(pick(minutes,'0',settings,'content-desc')??pick(minutes,'00',settings,'content-desc'));click('OK',settings);
  requireSetup(shell('date','+%F-%H:%M')==='2028-02-15-12:00','fixture clock mismatch');capture('fixture');
  if(process.argv[2]==='locale'){
    localeMonth('en-rUS','February','December 2027',['Monday','Tuesday','Wednesday','Thursday','Friday','Saturday','Sunday']);
    french();
    localeMonth('fr-rFR','Février','Décembre 2027',['lundi','mardi','mercredi','jeudi','vendredi','samedi','dimanche']);
    process.exit(0);
  }
  const enlarged=process.argv[2]==='font-enlarged';
  if(process.argv[2]==='font-probe'||enlarged){
    shell('am','start','-a','android.settings.TEXT_READING_SETTINGS');pause(800);
    capture('S23-font-settings');
    const scale=()=>shell('settings','get','system','font_scale');
    console.log(`initial font_scale=${scale()}`);
    for(let i=0;i<8;i++){
      let page=view(); const before=scale();
      for(let j=0;j<3&&!pick(page,'Font size',settings,'content-desc');j++){
        shell('input','swipe','550','1900','550','1100','450');pause(500);page=view();
      }
      const slider=pick(page,'Font size',settings,'content-desc');
      if(!slider) capture('S23-font-control-missing',page);
      requireSetup(slider,'font slider unavailable');
      const [,top,,bottom]=nodeBounds(slider);
      const larger=allNodes(page,settings).find(n=>{
        if(get(n,'content-desc')!=='Make larger')return false;
        const [,t,,b]=nodeBounds(n);return t<bottom&&b>top;
      });
      requireSetup(larger,'font increase control unavailable');
      if(get(larger,'enabled')==='false')break;
      tap(larger);pause(650);
      console.log(`step ${i+1} font_scale=${scale()}`);
      if(scale()===before||(enlarged&&scale()==='1.8'))break;
    }
    capture(enlarged?'S23-enlarged-settings':'S23-font-settings-last');
    if(!enlarged)process.exit(0);
  }
  if(process.argv[2]==='font-default'||enlarged){
    const scale=enlarged?1.8:1;
    const density=shell('wm','density');
    requireSetup(Number(shell('settings','get','system','font_scale'))===scale&&density.split('\n').at(-1).endsWith('440'),`expected font scale ${scale} at 440 dpi`);
    console.log(`font_scale=${scale}; ${density}`);
    start();
    for(const format of ['24h','12h']){
      if(format==='12h'){
        openSettings();
        let page=view();
        for(let i=0;i<5&&!pick(page,'Use 24-hour format',settings);i++){
          shell('input','swipe','550','2080','550','840','450');pause(500);page=view();
        }
        click('Use 24-hour format',settings,'text',page);
        requireSetup(shell('settings','get','system','time_12_24')==='12','12-hour time not active');start();
      }
      for(const mode of ['Day','Week']){
        choose('Month');click('Today',ui,'content-desc'); choose(mode);
        shell('input','swipe','550','580','550','2200','180');pause(800);
        shell('input','swipe','550','580','550','2200','180');pause(800);
        const seen=new Set();
        for(let i=0;i<6;i++){
          const first=mode==='Day'?'2028-02-15':'2028-02-14';
          const xml=timed(mode,first,mode==='Day'?first:'2028-02-20',`S23-${enlarged?'enlarged-':''}${format}-${mode}-${i}`);
          for(const n of allNodes(xml,ui)){
            const label=get(n,'text');
            if((format==='24h'? /^\d\d:00$/ : /^\d{1,2} [AP]M$/).test(label??'')){
              const [,t,,b]=nodeBounds(n);if(t>455&&b<2268&&b-t>=(enlarged?50:35))seen.add(label);
            }
          }
          if(seen.size===23)break;
          shell('input','swipe','550','1900','550','1100','750');pause(550);
        }
        const expected=Array.from({length:23},(_,i)=>format==='24h'?`${String(i+1).padStart(2,'0')}:00`:`${(i+1)%12||12} ${i+1<12?'AM':'PM'}`);
        requireSetup(expected.every(x=>seen.has(x)),`missing full public samples: ${expected.filter(x=>!seen.has(x)).join(', ')}`);
        console.log(`S23/${format}/${mode}/${scale}: all 23 labels captured; inspect pixels before verdict`);
      }
    }
    process.exit(0);
  }
  if(process.argv[2]==='clock'){
    start();
    const clockLog=[];
    for(const mode of ['Day','Week']){
      choose('Month');click('Today',ui,'content-desc');
      const minute=()=>shell('date','+%F-%H:%M');
      const before=minute(); choose(mode);
      const first=mode==='Day'?'2028-02-15':'2028-02-14',last=mode==='Day'?first:'2028-02-20';
      if(mode==='Day'){
        timed(mode,first,last,'S21-initial');
        clockLog.push(`S21 ${before} ${minute()}`);
      }
      click('Today',ui,'content-desc');
      // Small vertical adjustment towards the current hour; this must not page the date.
      shell('input','swipe','550','1100','550','1055','650');pause(350);
      timed(mode,first,last,`S15-${mode}`);clockLog.push(`S15-${mode} ${before} ${minute()}`);
    }
    writeFileSync(`${out}/clock-minutes.log`,clockLog.join('\n')+'\n');
    process.exit(0);
  }
  if(process.argv[2]==='navigation'){ start(); navigation(); process.exit(0); }
  if(process.argv[2]==='timed-basics'){ start(); timedBasics(); process.exit(0); }
  if(process.argv[2]==='12h'){
    click('Use 24-hour format',settings);
    requireSetup(shell('settings','get','system','time_12_24')==='12','Android did not apply 12-hour time');
    start(); choose('Day');
    for(let i=0;i<8&&!pick(view(),'1 PM');i++){
      shell('input','swipe','550','1840','550','1320','600'); pause(500);
    }
    const xml=timed('Day','2028-02-15','2028-02-15','S10-12h');
    const labels=allNodes(xml,ui).map(n=>get(n,'text')).filter(t=>/^\d{1,2} [AP]M$/.test(t??''));
    expectPublic(labels.includes('1 PM')&&labels.includes('2 PM')&&labels.indexOf('2 PM')===labels.indexOf('1 PM')+1,'13th hour missing or out of sequence');
    console.log('S10/12h PASS');process.exit(0);
  }
  start();const initial=capture('S01');expectPublic(pick(initial,'February'),'February title missing');const cells=range(initial,'2028-01-31');
  const bounds=cells.map(nodeBounds), widths=bounds.map(([l,t,r])=>r-l), heights=bounds.map(([l,t,r,b])=>b-t);
  expectPublic(new Set(bounds.map(b=>b[0])).size===7&&new Set(bounds.map(b=>b[1])).size===6&&Math.max(...widths)-Math.min(...widths)<=1&&Math.max(...heights)-Math.min(...heights)<=1,'unequal grid');
  const weekdays=['Monday','Tuesday','Wednesday','Thursday','Friday','Saturday','Sunday'];
  expectPublic(weekdays.every((label,i)=>{const h=pick(initial,label,ui,'content-desc');if(!h)return false;const [l,,r]=nodeBounds(h);return Math.abs(l-bounds[i][0])<=1&&Math.abs(r-bounds[i][2])<=1;}),'weekday columns incorrect');
  expectPublic(!allNodes(initial,ui).some(n=>{const t=get(n,'text');return t&&!/^(February|[MTWFS]|\d{1,2})$/.test(t);}), 'unexpected on-screen month content');
  console.log('S01 PASS');
  for(const [i,[from,dir,to,first]] of [['2028-01','left','2028-02','2028-01-31'],['2027-03','right','2027-02','2027-02-01'],['2027-12','left','2028-01','2027-12-27'],['2028-01','right','2027-12','2027-11-29']].entries()){
    go(from);capture(`S03-${i+1}-before`);swipe(dir);const xml=capture(`S03-${i+1}`);expectPublic(monthOf(xml)===to,'wrong resulting month');range(xml,first);console.log(`S03/${i+1} PASS`);click('Today',ui,'content-desc');
  }
  for(const date of ['2028-02-20','2028-01-31','2028-03-01']){
    go('2028-02');tap(pick(view(),format.format(new Date(date)),ui,'content-desc'));const xml=capture(`S04-${date}`);
    expectPublic(dates(xml).length===0&&pick(xml,new Intl.DateTimeFormat('en-US',{weekday:'short',timeZone:'UTC'}).format(new Date(date)))&&pick(xml,String(Number(date.slice(-2)))),'wrong Day header');
    expectPublic(!pick(xml,'Save')&&allNodes(xml,ui).every(n=>{const t=get(n,'text');return !t||/^(January|February|March|\d{1,2}|Sun|Mon|Wed|\d\d:\d\d)$/.test(t);}), 'unexpected Day content');
    console.log(`S04/${date} PASS`);shell('input','keyevent','BACK');pause();click('Today',ui,'content-desc');
  }
}catch(e){console.error(e);process.exitCode=e instanceof ProductMismatch?1:4;}
