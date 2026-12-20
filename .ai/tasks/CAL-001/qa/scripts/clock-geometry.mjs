// Audit public clock and timed-grid captures; independent of Calendar source.
import assert from 'node:assert/strict';
import { execFileSync } from 'node:child_process';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { allNodes, nodeBounds } from '../../../EVENTS-001/qa/scripts/public-gui.mjs';
const file=name=>fileURLToPath(new URL(`../evidence/f01/${name}`,import.meta.url));
const minutes=Object.fromEntries(readFileSync(file('clock-minutes.log'),'utf8').trim().split('\n').map(l=>{const [key,a,b]=l.split(' ');assert.equal(a,'2028-02-15-12:00');assert.equal(b,a);return [key,a];}));
for(const name of ['S15-Day','S15-Week','S21-initial']){
  assert.ok(minutes[name==='S21-initial'?'S21':name]);
  const nodes=allNodes(readFileSync(file(`${name}.xml`),'utf8'),'app.local.calendar');
  const text=t=>nodes.find(n=>n.includes(`text="${t}"`));
  const [hl,ht,hr,hb]=nodeBounds(text('12:00'));
  const [l,t,r,b]=nodeBounds(nodes.find(n=>n.includes('content-desc="Current time 12:00:')));
  const y=Math.floor((ht+hb)/2);
  const width=1080,height=2400;
  const buf=execFileSync('ffmpeg',['-v','error','-i',file(`${name}.png`),'-f','rawvideo','-pix_fmt','rgb24','-'],{maxBuffer:width*height*3+1024});
  assert.equal(buf.length,width*height*3);
  const accent=(x,y)=>{const i=3*(width*y+x);return buf[i]===109&&buf[i+1]===74&&buf[i+2]===255;};
  assert.ok(y>=t&&y<=b,'line not aligned with the noon label');
  for(let x=l;x<r;x++)assert.ok(accent(x,y),'painted line does not span the date column');
  assert.ok(accent(l-8,y)&&accent(l-5,y-7),'painted dot missing');
  if(name.endsWith('Week')){
    const [dayLeft,,dayRight]=nodeBounds(text('Tue'));
    assert.ok(l<=dayLeft&&r>=dayRight&&text('15'));
    assert.ok(!accent(r+10,y)&&!accent(l-20,y),'line extends into neighboring date');
  }else assert.ok(l>hr&&r===width&&text('Tue')&&text('15'));
  if(name==='S21-initial'){
    const gridTop=nodeBounds(text('11:00'))[1];
    assert.equal(gridTop,407);
    assert.ok(Math.abs((y-gridTop)-165)<=1,'initial viewport is not one hour before noon');
    assert.ok(!text('10:00'),'initial viewport begins before 11:00');
    console.log(`${name}: grid top ${gridTop}, painted noon line ${y}, offset ${y-gridTop} px`);
  }else console.log(`${name}: noon line and dot at y=${y}, column ${l}–${r}`);
}
