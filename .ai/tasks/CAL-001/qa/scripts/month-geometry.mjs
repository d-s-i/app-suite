// Audit retained public S01 screenshot against the approved pinned source dimensions for S02.
import assert from 'node:assert/strict';
import { execFileSync } from 'node:child_process';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { allNodes, nodeBounds } from '../../../EVENTS-001/qa/scripts/public-gui.mjs';

const path = name => fileURLToPath(new URL(`../evidence/f01/S01.${name}`, import.meta.url));
const xml = readFileSync(path('xml'), 'utf8');
const width = 1080, height = 2400, density = 440 / 160;
const raw = execFileSync('ffmpeg', ['-v','error','-i',path('png'),'-f','rawvideo','-pix_fmt','rgb24','-'], {maxBuffer:width*height*3+1024});
assert.equal(raw.length,width*height*3);
const rgb = (x,y) => raw.subarray(3*(width*y+x),3*(width*y+x)+3);
const eq = (p,r,g,b) => p[0]===r && p[1]===g && p[2]===b;
const nodes = allNodes(xml,'app.local.calendar');
const bounds = label => nodeBounds(nodes.find(n=>n.includes(`content-desc="${label}"`)));
const [,top,,bottom] = bounds('Tuesday, February 15, 2028');
const [,gridTop] = bounds('Monday, January 31, 2028');
const monday = nodes.findIndex(n=>n.includes('content-desc="Monday"'));
const [x0,headerTop,x1,headerBottom] = nodeBounds(nodes[monday-1]);
assert.equal(x1-x0,width); assert.equal(headerBottom,gridTop);
assert.equal(headerBottom-headerTop,24*density);

function stroke(x,y,dx,dy,opacity) {
  let mass=0, moment=0;
  for(let i=-5;i<=5;i++) {
    const a=opacity(rgb(x+i*dx,y+i*dy));
    mass+=a; moment+=a*(i+.5);
  }
  return {mass,center:moment/mass};
}
const line = p => (255-p[0])/(255-234);
const purple = p => (255-p[1])/(255-74);
const horizontal=stroke(15,gridTop,0,1,line).mass;
const vertical=stroke(154,400,1,0,line).mass;
const left=stroke(203,985,1,0,purple),right=stroke(261,985,1,0,purple);
const upper=stroke(232,971,0,1,purple),lower=stroke(232,1026,0,1,purple);
const outlineWidth=261+right.center-203-left.center;
const outlineHeight=1026+lower.center-971-upper.center;
const near=(actual,expected)=>assert.ok(Math.abs(actual-expected)<=.5,`Measured ${actual}px; expected ${expected}px`);
for(const v of [horizontal,vertical,left.mass,right.mass,upper.mass,lower.mass]) near(v,density);
near(outlineWidth,21*density);near(outlineHeight,20*density);
// Fit the antialiased upper-left arc to a stroked rounded rectangle.
const outlineLeft=203+left.center, outlineTop=971+upper.center;
function arcError(radius) {
  let error=0;
  for(let x=200;x<225;x++)for(let y=967;y<985;y++){
    const dx=Math.abs(x+.5-outlineLeft-outlineWidth/2)-(outlineWidth/2-radius);
    const dy=Math.abs(y+.5-outlineTop-outlineHeight/2)-(outlineHeight/2-radius);
    const distance=Math.hypot(Math.max(dx,0),Math.max(dy,0))+Math.min(Math.max(dx,dy),0)-radius;
    const coverage=Math.max(0,Math.min(1,density/2+.5-Math.abs(distance)));
    error+=(coverage-purple(rgb(x,y)))**2;
  }
  return error;
}
const outlineRadiusPx=Array.from({length:201},(_,i)=>8+i/20).reduce((best,r)=>arcError(r)<arcError(best)?r:best);
near(outlineRadiusPx,5*density);
let accent=0;
for(let y=gridTop;y<2268;y++)for(let x=0;x<width;x++)if(eq(rgb(x,y),109,74,255)){
  accent++; assert.ok(x>=155 && x<310 && y>=top && y<bottom,'accent found outside today');
}
assert.ok(accent>0);
const darkest=(l,t)=>{let r=255;for(let y=t+24;y<t+53;y++)for(let x=l;x<l+44;x++)r=Math.min(r,rgb(x,y)[0]);return r;};
const january=darkest(56,gridTop), february=darkest(56,top);
const [,marchTop]=bounds('Monday, March 6, 2028');
const march=darkest(56,marchTop);
assert.ok(january>february && march>february,'adjacent numbers must be lighter on white');
console.log(JSON.stringify({headerPx:headerBottom-headerTop,horizontalStrokePx:horizontal,verticalStrokePx:vertical,outlineWidthPx:outlineWidth,outlineHeightPx:outlineHeight,outlineRadiusPx,outlineStrokePx:[left.mass,right.mass,upper.mass,lower.mass],onlyTodayAccent:true,darkestRed:{january,february,march},notMeasured:['nominal rendered font size','text baseline']},null,2));
