// Public Android Date & time screen interactions for EVENTS-001-F07; never writes settings directly.
import {allNodes,nodeBounds,expectPublic,pause} from './public-gui.mjs';
const choices={
  'Europe/Paris':{region:'France',city:'Paris'},
  'America/New_York':{region:'United States',city:'New York'},
  'Asia/Tokyo':{region:'Japan',city:'Tokyo'},
  'Pacific/Honolulu':{region:'United States',city:'Honolulu'},
  'Pacific/Kiritimati':{region:'Kiribati',city:'Kiritimati'},
};
const nodes=xml=>allNodes(xml,'com.android.settings');
const text=(xml,value)=>nodes(xml).find(x=>x.match(/text="([^"]*)"/)?.[1]===value);
const desc=(xml,value)=>nodes(xml).find(x=>x.includes(`content-desc="${value}"`));
function settingsAction(g,xml,value){const node=text(xml,value)||desc(xml,value);
  expectPublic(node,`public Android Settings choice ${value}`);g.tap(node);}
function openTimeZone(g,label){
  const {adb,capture:shot,tap}=g;
  adb(['shell','am','start','-a','android.settings.DATE_SETTINGS']);pause();
  let page=shot(`${label}-Date-and-time`);
  if(text(page,'CANCEL')&&text(page,'OK')){
    settingsAction(g,page,'CANCEL');page=shot(`${label}-dismissed-Settings-picker`);
  }
  const zones=nodes(page).filter(x=>x.match(/text="([^"]*)"/)?.[1]==='Time zone');
  expectPublic(zones.length>=2,'Date & time displays zone section and manual Time zone row');
  for(let attempt=0;attempt<2;attempt++){
    tap(zones.at(-1));page=shot(`${label}-Select-time-zone-${attempt}`);
    if(desc(page,'More options'))break;
  }
  expectPublic(desc(page,'More options'),'visible Select time zone screen');
  return page;
}
function menuAction(g,xml,label,choice){
  const {capture:shot,tap}=g;
  tap(desc(xml,'More options'));const menu=shot(`${label}-menu`);
  settingsAction(g,menu,choice);return shot(`${label}-${choice.replaceAll(' ','-')}`);
}
export function changePhoneZone(g,zone,label='zone'){
  const {adb,capture:shot,tap,swipe}=g;
  expectPublic(zone==='Etc/UTC'||Boolean(choices[zone]),`approved public phone zone ${zone}`);
  let page=openTimeZone(g,label);
  if(zone==='Etc/UTC'){
    if(!text(page,'Select UTC offset'))page=menuAction(g,page,label,'Select by UTC offset');
    settingsAction(g,page,'Select UTC offset');let list=shot(`${label}-UTC-offset-list`);
    settingsAction(g,list,'Coordinated Universal Time');page=shot(`${label}-UTC-selected`);
    expectPublic(nodes(page).some(x=>x.includes('Coordinated Universal Time (GMT+00:00)')),
      'UTC selected via public offset control');
  }else{
    if(!text(page,'Region'))page=menuAction(g,page,label,'Select by region');
    else settingsAction(g,page,'Region');
    let regions=shot(`${label}-regions`);
    const search=text(regions,'Search region');
    expectPublic(search,'visible Search region field');tap(search);
    adb(['shell','input','text',choices[zone].region.replace(/ /g,'%s')]);
    regions=shot(`${label}-region-search`);
    const result=nodes(regions).find(x=>x.match(/text="([^"]*)"/)?.[1]===choices[zone].region&&
      nodeBounds(x)[1]>220);
    expectPublic(result,`public region ${choices[zone].region} offered`);tap(result);
    let city=shot(`${label}-region-selected`);
    if(nodes(city).some(x=>x.includes(`${choices[zone].city} (GMT`))){
      // Single-zone regions (e.g. France) select their only city immediately.
      page=city;
    }else{
      for(let i=0;i<10&&!text(city,choices[zone].city);i++){
        swipe(540,1530,540,765,420);city=shot(`${label}-city-scroll-${i}`);
      }
      expectPublic(text(city,choices[zone].city),
        `public city ${choices[zone].city} offered in region`);
      tap(text(city,choices[zone].city));page=shot(`${label}-city-selected`);
    }
    expectPublic(nodes(page).some(x=>x.includes(`${choices[zone].city} (GMT`)),
      `selected city ${choices[zone].city} visible on Settings screen`);
  }
  adb(['shell','input','keyevent','4']);pause();
  const result=shot(`${label}-Date-and-time-after-zone`);
  expectPublic(text(result,'Set time automatically')&&text(result,'Set automatically'),
    'returned to Android Date & time settings');
  const observed=adb(['shell','getprop','persist.sys.timezone']).trim();
  expectPublic(observed===zone,`Android displays phone zone ${observed}, expected ${zone}`);
  adb(['shell','am','start','-n','app.local.calendar/.MainActivity']);pause();
  const calendar=shot(`${label}-Calendar-returned`);
  expectPublic(allNodes(calendar).length>0,'Calendar is visible after public Settings change');
  console.log(`${g.id||label}: public phone zone ${zone} selected via Settings and Calendar reopened`);
  return calendar;
}
