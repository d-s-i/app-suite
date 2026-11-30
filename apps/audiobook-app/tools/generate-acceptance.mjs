import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { execFileSync } from 'node:child_process';
import { generateKotlin } from '../../calendar-app/tools/generate-acceptance.mjs';

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../../..');
const task = path.join(root, '.ai/tasks/AUDIOBOOK-001');
const output = path.join(task, 'acceptance/generated');
fs.mkdirSync(output, { recursive: true });
for (const file of fs.readdirSync(output).filter(name => /^AUDIOBOOK001F\d+AcceptanceTest\.kt$/.test(name))) fs.unlinkSync(path.join(output, file));
for (const file of fs.readdirSync(path.join(task, 'features')).filter(name => name.endsWith('.feature')).sort()) {
  const name = file.replace('.feature', '');
  const irFile = path.join(task, 'acceptance', `${name}.json`);
  execFileSync('parse-gherkin', [path.join(task, 'features', file), irFile], { stdio: 'inherit' });
  const ir = JSON.parse(fs.readFileSync(irFile, 'utf8'));
  const id = ir.name.match(/^AUDIOBOOK-001-F\d+/)?.[0];
  if (!id) throw new Error(`Unexpected feature ID: ${ir.name}`);
  fs.writeFileSync(path.join(output, `${id.replaceAll('-', '')}AcceptanceTest.kt`),
    generateKotlin(ir, 'app.local.audiobook.acceptance', 'AudiobookSteps'));
}
