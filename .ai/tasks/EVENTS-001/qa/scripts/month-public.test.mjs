import test from 'node:test';
import assert from 'node:assert/strict';
import {dateLabel,monthIndex,isoMonth,displayedMonth,monthStarts} from './month-public.mjs';
const names=['Monday','Tuesday','Wednesday','Thursday','Friday','Saturday','Sunday'];
const xml='<hierarchy>'+Array.from({length:42},(_,i)=>{
  const iso=new Date(Date.UTC(2026,11,28+i)).toISOString().slice(0,10);
  return `<node package="app.local.calendar" content-desc="${dateLabel(iso)}" bounds="[0,0][100,100]" />`;
}).join('')+'<node package="app.local.calendar" content-desc="Course, 2027-01-31 through 2027-01-31" />'+
  '<node package="app.local.calendar" content-desc="Course, 2027-02-28 through 2027-02-28" /></hierarchy>';
test('calendar public dates include leap days and month traversal uses the middle of the rendered grid',()=>{
  assert.equal(dateLabel('2028-02-29'),'Tuesday, February 29, 2028');
  assert.equal(displayedMonth(xml),'2027-01');
  assert.equal(isoMonth(monthIndex('2027-12')+2),'2028-02');
});
test('public Month starts respect an inclusive observation window',()=>{
  assert.deepEqual([...monthStarts(xml,'Course','2027-01-20','2027-01-31')],['2027-01-31']);
});
