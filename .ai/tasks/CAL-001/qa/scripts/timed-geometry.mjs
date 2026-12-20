// Audit public Day/Week captures from timed-basics; no app internals.
import assert from 'node:assert/strict';
import { execFileSync } from 'node:child_process';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { allNodes, nodeBounds } from '../../../EVENTS-001/qa/scripts/public-gui.mjs';

const path = file => fileURLToPath(new URL(`../evidence/f01/${file}`, import.meta.url));
const width = 1080, height = 2400;
function examine(name, mode) {
  const nodes=allNodes(readFileSync(path(`${name}.xml`),'utf8'),'app.local.calendar');
  const raw=execFileSync('ffmpeg',['-v','error','-i',path(`${name}.png`),'-f','rawvideo','-pix_fmt','rgb24','-'],{maxBuffer:width*height*3+1024});
  assert.equal(raw.length,width*height*3);
  function separator(x,y){const i=3*(width*y+x);return raw[i]===234&&raw[i+1]===231&&raw[i+2]===228;}
  const top=242, bottom=mode==='Day'?407:396, axisRight=140;
  for(let y=top;y<bottom;y++) assert.ok(separator(axisRight-2,y)||separator(axisRight-1,y),`${name}: gap in header separator at ${y}`);
  for(let x=0;x<width;x++) assert.ok(separator(x,bottom-2),`${name}: gap in bottom divider at ${x}`);
  for(let y=bottom;y<bottom+20;y++) assert.ok(separator(axisRight-2,y)||separator(axisRight-1,y),`${name}: divider misaligned at grid junction ${y}`);
  if(mode==='Day'){
    const accent=(x,y)=>{const i=3*(width*y+x);return raw[i]===109&&raw[i+1]===74&&raw[i+2]===255;};
    const [left,t,right,b]=nodeBounds(nodes.find(n=>n.includes('text="15"')&&nodeBounds(n)[1]>top));
    assert.ok(accent((left+right)>>1,t-8)&&accent((left+right)>>1,b+6),`${name}: today's outline missing`);
  }
  assert.ok(!nodes.some(n=>/text="(?:Day|Week|Month)"/.test(n)),`${name}: drawer still open`);
  // Use two regular hour lines after the current-time marker on initial entry.
  const sampleX=1050;
  const ys=[];
  for(let y=bottom+120;y<2000;y++)if(separator(sampleX,y)&&!separator(sampleX,y-1))ys.push(y);
  assert.ok(ys.length>=2,`${name}: too few painted hour lines`);
  assert.ok(ys.slice(1).every((y,i)=>y-ys[i]===165),`${name}: not all painted hour lines are 60 dp apart`);
  const hours=nodes.filter(n=>/text="\d\d:\d\d"/.test(n));
  assert.ok(hours.length>=2&&hours.every(n=>nodeBounds(n)[2]<axisRight),`${name}: hour labels not on the left`);
  console.log(`${name}: header divider y=${bottom-2}, full width; axis x=${axisRight}; hour spacing 165 px at 440 dpi`);
}
for(const mode of ['Day','Week'])for(const name of [`S17-${mode}`,`S07-${mode}-top`,`S07-${mode}-bottom`])examine(name,mode);
