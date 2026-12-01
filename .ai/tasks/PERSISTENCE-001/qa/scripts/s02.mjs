// Public Android UI only. Start from February 2028 Month on a fresh, approved offline fixture.
import { execFileSync } from 'node:child_process';
import { mkdirSync, writeFileSync } from 'node:fs';
import { resolve } from 'node:path';
import { allNodes, publicNode, nodeBounds, pause, expectPublic, requireSetup, SetupIncomplete, ProductMismatch } from '../../../EVENTS-001/qa/scripts/public-gui.mjs';

const serial = process.env.ANDROID_SERIAL;
const output = resolve(process.env.QA_EVIDENCE ?? '.ai/tasks/PERSISTENCE-001/qa/evidence/s02');
const remote = '/sdcard/persistence-qa-s02.xml';
const adb = (args, encoding = 'utf8') => execFileSync('adb', ['-s', serial, ...args], { encoding, timeout: 20000 });
const shell = (...args) => adb(['shell', ...args]).trim();
const input = (...args) => shell('input', ...args.map(String));
function snap(label) {
  shell('uiautomator', 'dump', remote);
  const xml = adb(['exec-out', 'cat', remote]);
  writeFileSync(resolve(output, `${label}.xml`), xml);
  writeFileSync(resolve(output, `${label}.png`), adb(['exec-out', 'screencap', '-p'], null));
  return xml;
}
function tap(node) {
  const [a,b,c,d] = nodeBounds(node);
  input('tap', Math.floor((a+c)/2), Math.floor((b+d)/2));
  pause();
}
function click(xml, value, attr = 'text', pkg) {
  const node = publicNode(xml, attr, value, pkg);
  expectPublic(node, `Missing visible control: ${value}`);
  tap(node);
}
function textField(xml, visible, text, replace = false) {
  const node = publicNode(xml, 'content-desc', visible) ?? allNodes(xml).find(n => n.includes('class="android.widget.EditText"') && n.includes(`text="${visible}"`));
  expectPublic(node, `Missing editable field: ${visible}`);
  tap(node);
  if (replace) {
    input('keyevent', 'KEYCODE_MOVE_END');
    input('keyevent', ...Array(visible.length).fill('KEYCODE_DEL'));
  }
  input('text', text);
  input('keyevent', 'KEYCODE_BACK');
  pause();
}
function day(xml, weekday, date) {
  const [a,b,c] = nodeBounds(publicNode(xml, 'content-desc', `${weekday}, February ${date}, 2028`));
  // Tap the date header above any event bar.
  input('tap', Math.floor((a+c)/2), b+30);
  pause();
}
const dates = [[15,'Tuesday','Course'], [16,'Wednesday','Custom'], [17,'Thursday','Course'], [18,'Friday','Course']];
function verifyDays(phase) {
  for (const [date, weekday, title] of dates) {
    const xml = snap(`${phase}-${date}-day`);
    const rows = allNodes(xml).filter(n => /text="All day  (Course|Custom)"/.test(n));
    expectPublic(rows.length === 1 && rows[0].includes(`text="All day  ${title}"`), `February ${date}: expected only ${title}`);
    tap(rows[0]);
    const detail = snap(`${phase}-${date}-details`);
    for (const value of [title, `${weekday} ${date} February 2028`, 'All day', 'Every day']) {
      expectPublic(publicNode(detail, 'text', value), `February ${date}: missing details ${value}`);
    }
    console.log(`${phase}: February ${date}, exactly one ${title}, all day, every day`);
    click(detail, 'Back', 'content-desc');
    if (date !== 18) { input('swipe', 890, 1200, 230, 1200, 310); pause(); }
  }
}
function offline() {
  requireSetup(shell('settings','get','global','airplane_mode_on') === '1', 'airplane mode needs to be on');
  requireSetup(/^Wi-Fi is disabled/m.test(shell('dumpsys','wifi')), 'Wi-Fi needs to be disabled');
  requireSetup(!shell('pm','list','packages','com.google.android.gms'), 'Play services must be absent');
}
function monthAfterLaunch() {
  for (let i=0; i<=16; i++) {
    const xml = snap(`post-restart-month-${i}`);
    if (publicNode(xml,'text','February 2028')) return xml;
    if (i < 16) { input('swipe', 890, 1200, 230, 1200, 310); pause(350); }
  }
  throw new SetupIncomplete('Could not navigate to February 2028 from the restart fixture clock');
}
try {
  requireSetup(Boolean(serial) && process.env.QA_REBOOT_APPROVED === '1', 'set ANDROID_SERIAL and QA_REBOOT_APPROVED=1 for this approved fixture');
  requireSetup(adb(['emu','avd','name']).split(/\r?\n/)[0] === 'persistence-public-qa', 'wrong AVD');
  requireSetup(shell('getprop','sys.boot_completed') === '1', 'fixture not booted');
  requireSetup(shell('getprop','ro.build.version.sdk') === '35', 'expected AOSP API 35');
  offline();
  mkdirSync(output, {recursive:true});
  const afterOnly = process.env.QA_S02_AFTER_REBOOT === '1';
  if (!afterOnly) {
  if (process.env.QA_S02_PREPARED !== '1') {
  const start = snap('initial-month');
  requireSetup(publicNode(start,'text','February 2028'), 'open February 2028 Month before starting');
  requireSetup(!publicNode(start,'text','Course') && !publicNode(start,'text','Custom'), 'fixture already contains test series');
  day(start,'Tuesday',15);
  click(snap('initial-day'),'New event','content-desc');
  textField(snap('initial-editor'),'Add a title','Course');
  let editor = snap('typed-title');
  tap(allNodes(editor).find(n => n.includes('class="android.widget.Switch"')) ?? publicNode(editor,'content-desc','All day'));
  click(snap('all-day-editor'),'Does not repeat');
  editor = snap('daily-editor');
  for (const value of ['Every','1','Day','Course']) expectPublic(publicNode(editor,'text',value), `Missing daily editor value: ${value}`);
  click(editor,'Save');
  input('swipe', 890, 1200, 230, 1200, 310); pause();
  click(snap('day-to-edit'),'All day  Course');
  click(snap('details-to-edit'),'Edit','content-desc');
  click(snap('edit-scope'),'This occurrence');
  textField(snap('exception-editor'),'Course','Custom',true);
  click(snap('edited-exception'),'Save');
  input('swipe', 230, 1200, 890, 1200, 310); pause();
  } else {
    // Resume only from Day February 15 with the already prepared synthetic series.
    requireSetup(publicNode(snap('prepared-day'),'text','All day  Course'), 'open Day February 15 before resuming');
  }
  verifyDays('before');
  const bootId = shell('cat','/proc/sys/kernel/random/boot_id');
  input('swipe', 530, 22, 530, 1600, 450); pause();
  input('swipe', 530, 100, 530, 1600, 450); pause();
  click(snap('quick-settings'), 'Power menu', 'content-desc', 'com.android.systemui');
  const power = snap('power-menu');
  const restart = publicNode(power,'text','Restart','com.android.systemui') ?? publicNode(power,'content-desc','Restart','com.android.systemui');
  requireSetup(restart, 'Restart not exposed in Power menu');
  tap(restart);
  let rebooted = false;
  for (let i=0; i<35; i++) {
    pause(2000);
    try { if (shell('getprop','sys.boot_completed') === '1' && shell('cat','/proc/sys/kernel/random/boot_id') !== bootId) { rebooted = true; break; } } catch { /* adb reconnects during reboot */ }
  }
  requireSetup(rebooted, 'did not observe a completed OS restart');
  input('keyevent','KEYCODE_MENU');
  offline();
  shell('am','start','-W','-n','app.local.calendar/.MainActivity');
  }
  day(monthAfterLaunch(),'Tuesday',15);
  verifyDays('after');
  click(snap('cleanup-day'),'All day  Course');
  click(snap('cleanup-details'),'Delete','content-desc');
  click(snap('cleanup-scope'),'Entire series');
  click(snap('cleanup-confirmation'),'Confirm delete');
  expectPublic(!publicNode(snap('cleanup-done'),'text','All day  Course'), 'Test series was not deleted');
  shell('rm',remote);
  console.log(afterOnly ? 'S02 post-restart observations and cleanup PASS' : 'QA-PERSISTENCE-001-S02 PASS');
} catch (error) {
  console.error(error);
  process.exitCode = error instanceof ProductMismatch ? 1 : error instanceof SetupIncomplete ? 4 : 2;
}
