// Public Calendar Month navigation for EVENTS-001 QA; no private date jump/clock/store APIs.
import {expectPublic,allNodes,publicNode,nodeBounds} from './public-gui.mjs';
export const dateLabel=iso=>new Intl.DateTimeFormat('en-US',{
  timeZone:'UTC',weekday:'long',month:'long',day:'numeric',year:'numeric'
}).format(new Date(`${iso}T12:00:00Z`));
export const monthIndex=iso=>Number(iso.slice(0,4))*12+Number(iso.slice(5,7))-1;
export const isoMonth=index=>`${String(Math.floor(index/12)).padStart(4,'0')}-${String(index%12+1).padStart(2,'0')}`;
export function displayedMonth(xml){
  const dates=allNodes(xml).map(x=>x.match(/content-desc="((?:Monday|Tuesday|Wednesday|Thursday|Friday|Saturday|Sunday), [A-Za-z]+ \d+, \d{4})"/)?.[1])
    .filter(Boolean);
  expectPublic(dates.length>=28,'Month must expose a complete public date grid');
  const middle=Date.parse(dates[14]);
  expectPublic(Number.isFinite(middle),'public Month midpoint must parse');
  return new Date(middle).toISOString().slice(0,7);
}
export function navigateMonth(g,xml,target,label='month',maximum=36){
  const {capture:shot,swipe}=g;
  const delta=monthIndex(target)-monthIndex(displayedMonth(xml));
  expectPublic(Math.abs(delta)<=maximum,`Month navigation capped to ${maximum} public swipes`);
  for(let i=0;i<Math.abs(delta);i++){
    const expected=isoMonth(monthIndex(displayedMonth(xml))+(delta>0?1:-1));
    for(let attempt=0;attempt<3;attempt++){
      swipe(...(delta>0?[920,930,210,930]:[210,930,920,930]));
      xml=shot(`${label}-${target}-page-${i}-attempt-${attempt}`);
      if(displayedMonth(xml)===expected)break;
      expectPublic(displayedMonth(xml)===isoMonth(monthIndex(expected)-(delta>0?1:-1)),
        'public Month swipe has not yet settled; retry only from unchanged visible month');
    }
    expectPublic(displayedMonth(xml)===expected,`public Month swipe reached ${expected}`);
  }
  expectPublic(displayedMonth(xml)===target,`public Month reached ${target}`);
  return xml;
}
export function tapMonthDate(g,xml,iso){
  const {adb,capture:shot}=g;
  const cell=publicNode(xml,'content-desc',dateLabel(iso));
  expectPublic(cell,`public ${iso} Month cell visible`);
  const [left,top,right]=nodeBounds(cell),number=String(Number(iso.slice(-2)));
  const digit=allNodes(xml).find(x=>x.includes(`text="${number}"`)&&
    nodeBounds(x)[0]>=left&&nodeBounds(x)[2]<=right&&
    nodeBounds(x)[3]>top+10&&nodeBounds(x)[1]<top+90);
  expectPublic(digit,`public ${iso} date number above event bars`);
  const [a,b,c,d]=nodeBounds(digit),y=Math.min(d-4,top+25);
  expectPublic(y>top&&y<d,`date number hit inside ${iso} cell`);
  adb(['shell','input','tap',String(Math.floor((a+c)/2)),String(y)]);
  const day=shot(`Day-${iso}`);
  expectPublic(publicNode(day,'text',number),`Day ${iso} must be visible`);
  return day;
}
export function showMonth(g,xml){
  const {capture:shot,click}=g;
  if(publicNode(xml,'content-desc','Back')&&publicNode(xml,'content-desc','Delete')){
    click(xml,'content-desc','Back');xml=shot('back-from-details');
  }
  click(xml,'content-desc','Calendar views');const drawer=shot('drawer-Month');
  click(drawer,'text','Month');return shot('selected-Month');
}
export function monthStarts(xml,title,lower,upper){
  const escaped=title.replace(/[.*+?^${}()|[\]\\]/g,'\\$&');
  const pattern=new RegExp(`content-desc="${escaped}, (\\d{4}-\\d\\d-\\d\\d) through \\d{4}-\\d\\d-\\d\\d"`);
  return new Set(allNodes(xml).map(x=>x.match(pattern)?.[1]).filter(x=>x&&x>=lower&&x<=upper));
}
