// Public accessibility tree, screenshot, and touch input; no app-private state.
import { execFileSync } from 'node:child_process';
import { mkdirSync, writeFileSync } from 'node:fs';
import { nodeBounds, pause } from '../../../EVENTS-001/qa/scripts/public-gui.mjs';
const serial = process.env.ANDROID_SERIAL;
const dir = process.env.MUSIC_QA_EVIDENCE;
const [action, label, pattern] = process.argv.slice(2);
if (!/^emulator-\d+$/.test(serial ?? '') || !dir || !/^[\w-]+$/.test(label ?? '')) throw Error('Set ANDROID_SERIAL and MUSIC_QA_EVIDENCE; provide action and evidence label');
const adb = (args, encoding = 'utf8') => execFileSync('adb', ['-s',serial,...args], {encoding,maxBuffer:8*1024*1024,timeout:15_000});
const shell = (...args) => adb(['shell',...args]);
if (adb(['emu','avd','name']).split(/\r?\n/)[0] !== 'monorepo-001-test' || shell('settings','get','global','airplane_mode_on').trim() !== '1' || shell('settings','get','global','wifi_on').trim() !== '0') throw Error('Dedicated offline AVD required');
mkdirSync(dir, {recursive:true});
const remote='/data/local/tmp/music-qa-view.xml';
try {
  shell('uiautomator','dump',remote);
  const xml=adb(['exec-out','cat',remote]);
  writeFileSync(`${dir}/${label}.xml`,xml);
  writeFileSync(`${dir}/${label}.png`,adb(['exec-out','screencap','-p'],null));
  const nodes=[...xml.matchAll(/<node\b[^>]+>/g)].map(m=>m[0]);
  const attrs=n=>[...n.matchAll(/(?:text|content-desc)="([^"]+)"/g)].map(m=>m[1]);
  if (action === 'view') console.log([...new Set(nodes.flatMap(attrs))].join('\n'));
  else if (action === 'tap' || action === 'hold' || action === 'assert') {
    const node=nodes.find(n=>attrs(n).includes(pattern));
    if (!node) throw Error(`Missing public label: ${pattern}`);
    if(action !== 'assert') {
      const [x0,y0,x1,y1]=nodeBounds(node);
      const x=Math.floor((x0+x1)/2), y=Math.floor((y0+y1)/2);
      if(action === 'tap') shell('input','tap',x,y);
      else shell('input','swipe',x,y,x,y,650);
      pause(350);
    }
    console.log(`${action}: ${pattern}`);
  } else throw Error('Expected view, tap, hold or assert');
} finally { shell('rm','-f',remote); }
