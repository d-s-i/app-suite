// Public Android QA routes for the paused player. Run in nix develop .#android.
import { execFileSync } from 'node:child_process';
import { readFileSync, statSync, writeFileSync } from 'node:fs';
import { nodeBounds, publicNode, pause } from '../../../EVENTS-001/qa/scripts/public-gui.mjs';
const serial = process.env.ANDROID_SERIAL;
const id = process.argv[2];
const wav = process.env.QA_EMULATOR_WAV;
const app = 'app.local.audiobook';
const base = '.ai/tasks/AUDIOBOOK-001/qa';
const path = '/sdcard/audiobook-qa-paused.xml';
const adb = (args, encoding = 'utf8') => execFileSync('adb', ['-s',serial,...args],{encoding,timeout:20000,maxBuffer:8*1024*1024});
const sh = (...args) => adb(['shell',...args]);
function setup(ok, message) { if (!ok) throw Error(`SETUP INCOMPLETE: ${message}`); }
function expect(ok, message) { if (!ok) throw Error(`PUBLIC MISMATCH: ${message}`); }
setup(serial && ['s05','s06','s07','s08','s09','s10','s11','s15','s16','s17'].includes(id), 'dedicated serial and supported F02 scenario required');
setup(adb(['emu','avd','name']).split(/\r?\n/)[0]==='monorepo-001-test' && sh('settings','get','global','airplane_mode_on').trim()==='1' && sh('settings','get','global','wifi_on').trim()==='0','dedicated offline AVD required');
if (id !== 's06' && id !== 's11') setup(wav && statSync(wav).isFile(), 'QEMU audio capture file required');
if (id === 's15' || id === 's16') setup(statSync(wav).size > 44 && process.env.QA_AUDIO_CONTROL_VERIFIED === 'yes', 'verify a positive audio control on this run first');
const read = (xml, attr, value) => publicNode(xml, attr, value, app);
function capture(phase) {
  sh('uiautomator','dump',path);
  const xml = adb(['exec-out','cat',path]);
  writeFileSync(`${base}/evidence/${id}-${phase}.xml`,xml);
  writeFileSync(`${base}/evidence/${id}-${phase}.png`,adb(['exec-out','screencap','-p'],null));
  return xml;
}
function near(node, xf=.5, yf=.5) {
  const [x,y,r,b] = nodeBounds(node);
  return [Math.round(x+(r-x)*xf), Math.round(y+(b-y)*yf)];
}
function tap(node, xf, yf) { sh('input','tap',...near(node,xf,yf)); pause(500); }
function drag(node, from, to) { sh('input','swipe',...near(node,from),...near(node,to),500); pause(500); }
function verify(xml, elapsed, total) {
  expect(read(xml,'text',elapsed) && read(xml,'text',total) && read(xml,'content-desc','Lire'),`expected paused ${elapsed} / ${total}`);
}
const desc = (xml, value) => read(xml,'content-desc',value);
const atlas = ['s05','s06','s09','s10','s11'].includes(id);
const folder = ['s07','s17'].includes(id);
const title = atlas ? 'Atlas' : folder ? 'Récit' : 'Voyage.m4a';
const total = atlas ? '02:00:00' : folder ? '00:03:15' : '00:05:00';
function elapsed(xml) {
  const t = xml.match(/text="(\d\d):(\d\d):(\d\d)"/);
  expect(t, 'elapsed time is visible');
  return +t[1]*3600 + +t[2]*60 + +t[3];
}
function verifyTone(start, end, frequency, phase) {
  // QEMU WAV capture is 44.1 kHz stereo signed 16-bit. One-second windows avoid startup transients.
  const samples = readFileSync(wav).subarray(start,end);
  let strongest=0, amplitude=0;
  for(let off=0;off+176400<=samples.length;off+=176400) {
    let r=0,q=0,p=0;
    for(let i=0;i<44100;i++) {
      const x=samples.readInt16LE(off+i*4), angle=2*Math.PI*frequency*i/44100;
      p+=x*x;r+=x*Math.cos(angle);q+=x*Math.sin(angle);
    }
    if(p){ strongest=Math.max(strongest,2*(r*r+q*q)/(44100*p)); amplitude=Math.max(amplitude,Math.sqrt(p/44100)); }
  }
  console.log(`${phase}: QEMU PCM ${start} → ${end}, ${frequency} Hz fraction ${strongest.toFixed(3)}, RMS ${amplitude.toFixed(2)}`);
  expect(strongest>.8 && amplitude>2,`expected ${frequency} Hz in emulator output during ${phase}`);
}
execFileSync(process.execPath,[`${base}/scripts/f01.mjs`,atlas?'s01':folder?'s03':'s02'],{stdio:'inherit'});
try {
  sh('am','start','-W','-n',`${app}/.MainActivity`);
  const opened=capture('opened');
  if (read(opened,'text','Bibliothèque')) tap(read(opened,'text',title));
  else if (folder) { tap(desc(opened,'Retour à la bibliothèque')); tap(read(capture('library'),'text',title)); }
  const initial = capture('initial');
  setup(read(initial,'text','00:00:00') && read(initial,'text',total) && desc(initial,'Lire'),'fresh paused book and known duration');
  const bytesBefore = wav ? statSync(wav).size : null;
  if (id==='s11') {
    for (let i=0;i<4;i++) tap(desc(initial,'Avancer de 15 secondes'));
    const first=capture('atlas-before'); verify(first,'00:01:00','02:00:00');
    tap(desc(first,'Retour à la bibliothèque'));
    execFileSync(process.execPath,[`${base}/scripts/f01.mjs`,'s02','append-voyage'],{stdio:'inherit'});
    sh('am','start','-W','-n',`${app}/.MainActivity`);
    tap(read(capture('two-books'),'text','Voyage.m4a'));
    const voyage=capture('voyage-initial'); verify(voyage,'00:00:00','00:05:00');
    for (let i=0;i<8;i++) tap(desc(voyage,'Avancer de 15 secondes'));
    const second=capture('voyage-before'); verify(second,'00:02:00','00:05:00');
    tap(desc(second,'Retour à la bibliothèque'));
    tap(read(capture('choose-atlas'),'text','Atlas'));
    const atlasAgain=capture('atlas-reopened'); verify(atlasAgain,'00:01:00','02:00:00');
    tap(desc(atlasAgain,'Retour à la bibliothèque'));
    tap(read(capture('choose-voyage'),'text','Voyage.m4a'));
    verify(capture('voyage-reopened'),'00:02:00','00:05:00');
  } else if (id==='s10') {
    const speeds=['0.25','0.5','0.75','1','1.25','1.5','1.75','2'];
    const rate=process.argv[3];
    setup(speeds.includes(rate),'choose one of the eight specified rates');
    const label=rate+'×';
    function speed(x, current, desired) {
      tap(read(x,'text',current)); let wheel=capture(`wheel-${desired}`);
      if (!read(wheel,'text',desired)) {
        const scroll=wheel.match(/<node\b[^>]*package="app\.local\.audiobook"[^>]*scrollable="true"[^>]*>/)?.[0];
        const higher=parseFloat(desired)>parseFloat(current);
        const [l,t,r,b]=nodeBounds(scroll);
        sh('input','swipe',Math.round((l+r)/2),Math.round(t+(b-t)*(higher?.8:.2)),Math.round((l+r)/2),Math.round(t+(b-t)*(higher?.2:.8)),420);
        pause(700); wheel=capture(`scroll-${desired}`);
      }
      tap(read(wheel,'text',desired)); const chosen=capture(`selected-${desired}`);
      expect(read(chosen,'text',desired) && !read(chosen,'text','Vitesse de lecture'),`selected multiplier ${desired}`);
      return chosen;
    }
    tap(desc(initial,'Lire'));
    const x=speed(capture('playing'),'1×',label);
    expect(desc(x,'Pause'),'playback active before timing');
    const sample=(phase)=>{
      const a=performance.now(); sh('uiautomator','dump',path); const b=performance.now();
      const xml=adb(['exec-out','cat',path]);
      writeFileSync(`${base}/evidence/s10-${rate}-${phase}.xml`,xml);
      return {time:(a+b)/2, duration:b-a, xml, bytes:statSync(wav).size};
    };
    const first=sample('before');
    pause(Math.max(0,60000-(performance.now()-first.time)-first.duration/2));
    const last=sample('after');
    const wall=(last.time-first.time)/1000, diff=elapsed(last.xml)-elapsed(first.xml);
    console.log(`S10 ${label}: monotonic ${wall.toFixed(3)}s, ${elapsed(first.xml)} → ${elapsed(last.xml)} sec, progression ${diff}s, expected ${60*Number(rate)}s`);
    setup(Math.abs(wall-60)<.8 && Math.abs(first.duration-last.duration)<1000,'display capture timing unstable');
    expect(desc(first.xml,'Pause') && desc(last.xml,'Pause') && read(last.xml,'text',label),'playing at selected speed over the observation');
    expect(Math.abs(diff-60*Number(rate))<=2,'progression outside approved ±2 seconds');
    const audio=readFileSync(wav).subarray(first.bytes,last.bytes);
    console.log(`PCM duration: ${(audio.length/176400).toFixed(3)} s`);
    expect(audio.length/176400>=57,'continuous emulator audio output missing');
    for (let k=0;k+176400<=audio.length;k+=176400) {
      let sum=0; for(let j=k;j<k+176400;j+=16){const n=audio.readInt16LE(j);sum+=n*n;}
      expect(Math.sqrt(sum/11025)>2,`no audible signal in PCM second ${k/176400}`);
    }
    tap(desc(last.xml,'Pause')); speed(capture('paused'),label,'1×');
  } else if (['s07','s09','s17'].includes(id)) {
    const names=atlas?['Start','Middle','End']:['01.mp3','02.m4a','03.mp3'];
    const tones=atlas?[430,560,670]:[255,345,395];
    function chapter(index, phase, action) {
      const start=statSync(wav).size; action(); pause(3100);
      const x=capture(phase);
      expect(read(x,'text',`Chapitres · ${names[index]}`) && desc(x,'Pause'),`expected active ${names[index]} while playing`);
      verifyTone(start,statSync(wav).size,tones[index],phase);
      return x;
    }
    let x=chapter(0,'first',()=>tap(desc(initial,'Lire')));
    if (id==='s17') {
      x=chapter(2,'seek-third',()=>tap(desc(x,'Position de lecture'),.75));
      x=chapter(0,'seek-first',()=>drag(desc(x,'Position de lecture'),.75,.25));
      const earlier=elapsed(x); pause(1400);
      const advancing=capture('advancing'); expect(elapsed(advancing)>earlier && elapsed(advancing)<65 && desc(advancing,'Pause'),'earlier track continues without pressing Play');
    } else {
      x=chapter(1,'next',()=>tap(desc(x,'Chapitre suivant')));
      tap(read(x,'text',`Chapitres · ${names[1]}`));
      const list=capture('choose-chapter');
      x=chapter(2,'chosen',()=>tap(read(list,'text',names[2])));
      x=chapter(1,'previous',()=>tap(desc(x,'Chapitre précédent')));
    }
    tap(desc(x,'Pause'));
  } else if (id === 's05' || id === 's08') {
    if (atlas) for (let i=0;i<4;i++) tap(desc(initial,'Avancer de 15 secondes'));
    const ready=capture('ready'); verify(ready,atlas?'00:01:00':'00:00:00',total);
    const start=statSync(wav).size;
    tap(desc(ready,'Lire')); pause(3200);
    const playing=capture('playing');
    expect(desc(playing,'Pause') && elapsed(playing)>elapsed(ready) && read(playing,'text',total),'play advances elapsed and keeps total');
    verifyTone(start,statSync(wav).size,atlas?430:710,'playing');
    if (!atlas) expect(!/Chapitres|Chapitre précédent|Chapitre suivant/.test(playing),'chapterless UI exposes no chapter controls');
    tap(desc(playing,'Pause'));
    const stopped=capture('paused'); pause(2300);
    const held=capture('held');
    expect(desc(held,'Lire') && elapsed(stopped)===elapsed(held) && read(held,'text',total),'paused elapsed stays stable');
    if (atlas) {
      const resume=statSync(wav).size;
      tap(desc(held,'Lire')); pause(3000);
      const resumed=capture('resumed');
      expect(desc(resumed,'Pause') && elapsed(resumed)>elapsed(held) && elapsed(resumed)<elapsed(held)+12 && read(resumed,'text',total),'resume advances from the paused position and keeps total');
      verifyTone(resume,statSync(wav).size,430,'resumed');
      tap(desc(resumed,'Pause'));
    }
  } else if (id === 's06') {
    for (let i=0;i<4;i++) tap(desc(initial,'Avancer de 15 secondes'));
    const atMinute = capture('at-minute');
    setup(read(atMinute,'text','00:01:00') && desc(atMinute,'Lire'),'paused at exactly one minute');
    tap(desc(atMinute,'Avancer de 15 secondes'));
    const forward = capture('forward'); verify(forward,'00:01:15',total);
    tap(desc(forward,'Reculer de 15 secondes')); verify(capture('rewind'),'00:01:00',total);
  } else if (id === 's15') {
    // Tap the printed 15, at the bottom of each labelled transport target.
    tap(desc(initial,'Reculer de 15 secondes'),.5,.9); verify(capture('clamped'),'00:00:00',total);
    for (let i=0;i<2;i++) tap(desc(initial,'Avancer de 15 secondes'),.5,.9);
    verify(capture('forward-twice'),'00:00:30',total);
    tap(desc(initial,'Reculer de 15 secondes'),.5,.9); verify(capture('rewind'),'00:00:15',total);
  } else {
    tap(desc(initial,'Position de lecture'));
    const middle = capture('midpoint');
    const t = ['00:02:29','00:02:30','00:02:31'].find(x=>read(middle,'text',x));
    expect(t && desc(middle,'Lire'),'midpoint within 00:02:29–31, still paused');
    tap(desc(middle,'Retour à la bibliothèque'));
    tap(read(capture('back'),'text',title));
    const reopened = capture('reopened'); verify(reopened,t,total);
    drag(desc(reopened,'Position de lecture'),.5,.999);
    const end = capture('end');
    expect((end.match(/text="00:05:00"/g)??[]).length===2 && desc(end,'Lire'),'both elapsed and total at 00:05:00, still paused');
    drag(desc(end,'Position de lecture'),.98,.001); verify(capture('start'),'00:00:00',total);
  }
  if (id === 's15' || id === 's16') {
    const bytesAfter = statSync(wav).size;
    console.log(`Captured output bytes: ${bytesBefore} → ${bytesAfter}`);
    expect(bytesAfter===bytesBefore,'emulator emitted audio during paused operations');
  }
  tap(desc(capture('done'),'Retour à la bibliothèque'));
  console.log(`${id}: PASS`);
} finally { sh('input','keyevent','KEYCODE_HOME'); sh('rm','-f',path); }
