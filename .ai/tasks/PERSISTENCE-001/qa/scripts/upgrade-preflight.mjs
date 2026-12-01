// Host-only preflight for QA-PERSISTENCE-001-S03. Does not connect to a device.
import { execFileSync } from 'node:child_process';
import { createHash } from 'node:crypto';
import { readFileSync } from 'node:fs';
import { join } from 'node:path';

const [older, newer] = process.argv.slice(2);
const sdk = process.env.ANDROID_HOME ?? process.env.ANDROID_SDK_ROOT;
function assert(condition, message) { if (!condition) throw new Error(message); }
function metadata(path) {
  const tools = join(sdk, 'build-tools', '35.0.0');
  const run = (tool, args) => execFileSync(join(tools, tool), args, {encoding:'utf8', timeout:20000});
  const badging = run('aapt', ['dump','badging',path]);
  const certs = run('apksigner', ['verify','--print-certs',path]);
  const [, id, version] = badging.match(/^package: name='([^']+)' versionCode='(\d+)'/m) ?? [];
  const signers = [...certs.matchAll(/^Signer #\d+ certificate SHA-256 digest: ([a-f0-9]{64})$/gim)].map(x => x[1].toLowerCase()).sort();
  assert(id === 'app.local.calendar' && Number.isSafeInteger(Number(version)) && signers.length, `Unrecognized Calendar APK metadata: ${path}`);
  return { path, id, code: Number(version), signers, sha256: createHash('sha256').update(readFileSync(path)).digest('hex') };
}
try {
  assert(sdk && older && newer && process.argv.length === 4, 'Set ANDROID_HOME and pass OLD_APK NEW_APK');
  const baseline = metadata(older), candidate = metadata(newer);
  assert(candidate.code > baseline.code, 'Candidate versionCode must exceed baseline versionCode');
  assert(JSON.stringify(candidate.signers) === JSON.stringify(baseline.signers), 'APK signer fingerprints differ');
  console.log(JSON.stringify({check:'S03 APK metadata only', baseline,candidate},null,2));
} catch (error) {
  console.error(`SETUP_INCOMPLETE: ${error.message}`);
  process.exitCode = 4;
}
