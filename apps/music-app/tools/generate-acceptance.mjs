import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { execFileSync } from 'node:child_process';
import { generateKotlin } from '../../calendar-app/tools/generate-acceptance.mjs';

const task = fileURLToPath(new URL('../../../.ai/tasks/MUSIC-001/', import.meta.url));
const output = path.join(task, 'acceptance/generated');
fs.mkdirSync(output, { recursive: true });
for (const [id, file] of [['F01', 'local-playback'], ['F02', 'manual-queue'], ['F03', 'playback-modes'], ['F04', 'player-layout'], ['F05', 'audiobooks-in-flow'], ['F06', 'player-tabs-and-media-card']]) {
  const irFile = path.join(task, `acceptance/${file}.json`);
  execFileSync('parse-gherkin', [path.join(task, `features/${file}.feature`), irFile], { stdio: 'inherit' });
  const ir = JSON.parse(fs.readFileSync(irFile, 'utf8'));
  if (!ir.name.startsWith(`MUSIC-001-${id} `)) throw new Error(`Expected MUSIC-001-${id}`);
  fs.writeFileSync(path.join(output, `MUSIC001${id}AcceptanceTest.kt`), generateKotlin(ir, 'app.local.music.acceptance', 'MusicSteps'));
}
