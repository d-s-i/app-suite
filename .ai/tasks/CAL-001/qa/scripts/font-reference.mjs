// Compare public screenshot glyphs with known-size rasters of the pinned Proton font.
import assert from 'node:assert/strict';
import { createHash } from 'node:crypto';
import { execFileSync, spawnSync } from 'node:child_process';
import { readFileSync } from 'node:fs';
import { allNodes, nodeBounds } from '../../../EVENTS-001/qa/scripts/public-gui.mjs';
const font=process.argv[2];
assert.ok(font&&/^[/\w.-]+$/.test(font),'pass the pinned Roboto-Medium.ttf path');
assert.equal(createHash('sha256').update(readFileSync(font)).digest('hex'),'4ac8e03606ffa4c37f61a6510a2080f1f37a7054f4726c214887d3b23f72e369');
const dir=new URL('../evidence/f01/',import.meta.url);
const cache=new Map();
function ink(raw,w,[l,t,r,b],threshold){
  const points=[];
  for(let y=t;y<b;y++)for(let x=l;x<r;x++)if(raw[(w*y+x)*3]<threshold)points.push([x,y]);
  assert.ok(points.length,'no ink in sample');
  const left=Math.min(...points.map(p=>p[0])), top=Math.min(...points.map(p=>p[1]));
  const right=Math.max(...points.map(p=>p[0])), bottom=Math.max(...points.map(p=>p[1]));
  return {left,top,right,bottom,mask:new Set(points.map(([x,y])=>`${x-left},${y-top}`))};
}
function reference(text,size){
  const key=`${text}/${size}`;
  if(!cache.has(key)){
    const filter=`drawtext=fontfile=${font}:text='${text.replaceAll(':','\\:')}':fontsize=${size}:fontcolor=black:x=10:y=70:y_align=baseline`;
    const r=spawnSync('ffmpeg',['-threads','1','-filter_threads','1','-loglevel','trace','-f','lavfi','-i','color=white:s=160x100','-vf',filter,'-frames:v','1','-pix_fmt','rgb24','-f','rawvideo','-'],{maxBuffer:2e6});
    assert.equal(r.status,0,r.stderr.toString());
    cache.set(key,{...ink(r.stdout,160,[0,0,160,100],128),advance:Number(r.stderr.toString().match(/width64: (\d+)/)?.[1])/64});
  }
  return cache.get(key);
}
function screenshot(name){
  const raw=execFileSync('ffmpeg',['-v','error','-i',new URL(`${name}.png`,dir).pathname,'-f','rawvideo','-pix_fmt','rgb24','-'],{maxBuffer:8e6});
  const nodes=allNodes(readFileSync(new URL(`${name}.xml`,dir),'utf8'),'app.local.calendar');
  return {raw,nodes};
}
function compare(raw,rect,text,size,threshold){
  const obs=ink(raw,1080,rect,threshold), ref=reference(text,size);
  function score(model){
    let best=0;
    for(let dx=-1;dx<=1;dx++)for(let dy=-1;dy<=1;dy++){
      let overlap=0;
      for(const p of obs.mask){const [x,y]=p.split(',').map(Number);if(model.mask.has(`${x+dx},${y+dy}`))overlap++;}
      best=Math.max(best,overlap/(obs.mask.size+model.mask.size-overlap));
    }
    return best;
  }
  const scoreAt=score(ref);
  const other=[size-3,size+3].map(s=>score(reference(text,s)));
  return {baseline:obs.bottom-(ref.bottom-70),inkCenter:(obs.left+obs.right+1)/2,refScore:scoreAt,neighborScores:other,inkDelta:[obs.right-obs.left-ref.right+ref.left,obs.bottom-obs.top-ref.bottom+ref.top]};
}
const month=screenshot('S01');
const cells=month.nodes.filter(n=>/content-desc="\w+, \w+ \d+, 2028"/.test(n));
assert.equal(cells.length,42);
const rows=[];
for(const n of cells){
  const day=n.match(/, \w+ (\d+), 2028/)[1];
  const [l,t,r]=nodeBounds(n), x=Math.round((l+r)/2);
  // The straight sides of today's accent outline are outside the central crop.
  const today=day==='15'&&/February/.test(n);
  const m=compare(month.raw,[x-23,t+23,x+23,t+56],day,33,today?182:/February/.test(n)?134:182);
  assert.equal(m.baseline-t,Math.round(18*2.75),'unexpected date-number baseline');
  const ref=reference(day,33);
  const expectedInkOffset=(ref.left+ref.right+1)/2-10-ref.advance/2;
  assert.ok(Math.abs((m.inkCenter-(l+r)/2)-expectedInkOffset)<=1,`date ${day} is not centered`);
  rows.push({date:n.match(/content-desc="([^"]*)"/)[1],offset:m.baseline-t,...m});
}
// Compare the entire grid: a few narrow individual glyphs cannot distinguish sizes.
const monthScore=rows.reduce((sum,row)=>sum+row.refScore,0);
const alternatives=[0,1].map(i=>rows.reduce((sum,row)=>sum+row.neighborScores[i],0));
assert.ok(monthScore>Math.max(...alternatives),'expected 12sp raster must fit the grid better than adjacent sizes');
console.log(JSON.stringify({month:rows,monthScore,alternatives},null,2));
for(const [name,text,size,rect] of [
  ['S21-initial','Tue',33,[38,277,103,309]],['S21-initial','15',44,[45,327,95,378]],
  ['S10-24h','13:00',33,[28,1968,112,2007]],['S10-12h','1 PM',33,[28,718,125,757]],
]){
  const m=compare(screenshot(name).raw,rect,text,size,134);
  assert.ok(m.refScore>Math.max(...m.neighborScores),`${text}: expected-size raster must fit better than alternatives`);
  assert.ok(m.inkDelta.every(delta=>Math.abs(delta)<=1),`${text}: expected-size ink extent differs`);
  console.log(JSON.stringify({name,text,sizePx:size,...m}));
}
for(const format of [24,12]){
  const labels=Array.from({length:23},(_,i)=>format===24?`${String(i+1).padStart(2,'0')}:00`:`${(i+1)%12||12} ${i+1<12?'AM':'PM'}`);
  const advance=Math.max(...labels.map(t=>reference(t,33).advance));
  const expectedAxisPx=Math.ceil(advance)+2*Math.round(10*2.75);
  const {raw}=screenshot(`S10-${format}h`);
  const divider=Buffer.from([234,231,228]);
  const paintedAxisPx=1+Array.from({length:200},(_,x)=>x).filter(x=>raw.subarray(3*(1080*246+x),3*(1080*246+x)+3).equals(divider)).at(-1);
  assert.equal(paintedAxisPx,expectedAxisPx);
  console.log(JSON.stringify({format,advance,expectedAxisPx,paintedAxisPx}));
}
