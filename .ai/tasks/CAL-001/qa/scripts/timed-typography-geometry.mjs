// Audit retained public captures (440 dpi, font scale 1.0); not a font-size measurement.
import assert from 'node:assert/strict';
import { execFileSync } from 'node:child_process';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { allNodes, nodeBounds } from '../../../EVENTS-001/qa/scripts/public-gui.mjs';

const path = name => fileURLToPath(new URL(`../evidence/f01/${name}`, import.meta.url));
const width = 1080, height = 2400;
function audit(name, label) {
  const nodes=allNodes(readFileSync(path(`${name}.xml`),'utf8'),'app.local.calendar');
  const raw=execFileSync('ffmpeg',['-v','error','-i',path(`${name}.png`),'-f','rawvideo','-pix_fmt','rgb24','-'],{maxBuffer:width*height*3+1024});
  assert.equal(raw.length,width*height*3);
  const color=(x,y)=>raw.subarray(3*(width*y+x),3*(width*y+x)+3).toString('hex');
  const axisRight=1+Array.from({length:200},(_,x)=>x).filter(x=>color(x,246)==='eae7e4').at(-1);
  const text=(n,t)=>n.includes(`text="${t}"`);
  const header=nodes.filter(n=>/text="(?:Mon|Tue|Wed|Thu|Fri|Sat|Sun)"/.test(n));
  assert.equal(header.length,1);
  const weekday=nodeBounds(header[0]);
  const day=nodeBounds(nodes.find(n=>text(n,'15')&&nodeBounds(n)[1]>weekday[3]));
  for(const [left,,right] of [weekday,day]) assert.ok(Math.abs((left+right)-axisRight)<=1);
  assert.ok(nodes.some(n=>text(n,'February')));
  const [l,t,r,b]=nodeBounds(nodes.find(n=>text(n,label)));
  const lines=Array.from({length:b-t},(_,i)=>t+i).filter(y=>color(700,y)==='eae7e4');
  assert.ok(lines.length>=1&&lines.length<=3);
  const lineCenter=(lines[0]+lines.at(-1)+1)/2;
  assert.ok(Math.abs(lineCenter-(t+b)/2)<=.5);
  assert.equal(l,Math.round(10*2.75));assert.equal(axisRight-r,l);
  console.log(JSON.stringify({capture:name,weekdayBounds:weekday,dateBounds:day,axisRightPx:axisRight,hour:label,hourLabelBounds:[l,t,r,b],hourLineCenterPx:lineCenter,layoutPaddingPx:l}));
}
audit('S10-24h','13:00');
audit('S10-12h','1 PM');
console.log('Public geometry only: nominal sp values and independent glyph advance comparison are not established.');
