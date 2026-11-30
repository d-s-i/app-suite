import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { execFileSync } from 'node:child_process';

// Consume the existing APS parser IR. This is not a Gherkin parser.
export function expandScenarios(ir) {
  const seen = new Set();
  return ir.scenarios.flatMap(scenario => {
    const id = scenario.name.match(/^(?:CAL|EVENTS|AUDIOBOOK)-001-S\d+/)?.[0];
    if (!id || seen.has(id)) throw new Error(`Duplicate or missing scenario ID: ${scenario.name}`);
    seen.add(id);
    return expandRows(ir.background ?? [], scenario, id);
  });
}
function expandRows(background, scenario, id) {
  const steps = [...background, ...scenario.steps];
  const placeholders = new Set(steps.flatMap(s => [...s.text.matchAll(/<([^>]+)>/g)].map(m => m[1])));
  return (scenario.examples.length ? scenario.examples : [{}]).map((row, index) => {
    for (const name of placeholders) if (!(name in row)) throw new Error(`Missing parameter ${name}`);
    for (const name of Object.keys(row)) if (!placeholders.has(name)) throw new Error(`Unused parameter ${name}`);
    return { id, row: index + 1, steps: steps.map(s => ({ ...s, text: s.text.replace(/<([^>]+)>/g, (_, key) => row[key]) })) };
  });
}
const quote = text => JSON.stringify(text).replaceAll('$', '\\$');
export function generateKotlin(ir, packageName = 'app.local.calendar.acceptance', baseClass = null) {
  const featureId = ir.name.match(/^(?:CAL|EVENTS|AUDIOBOOK)-001-F\d+/)?.[0];
  if (!featureId) throw new Error('Missing stable feature ID');
  const methods = expandScenarios(ir).map(c => `    @Test fun ${c.id.replaceAll('-', '')}_row${c.row}() = runScenario(${quote(c.id)}, listOf(\n${c.steps.map(s => `        ${quote(s.keyword)} to ${quote(s.text)}`).join(',\n')}\n    ))`).join('\n\n');
  return `// Generated from approved Gherkin via parse-gherkin; do not edit.\npackage ${packageName}\n\nimport org.junit.Test\n\nclass ${featureId.replaceAll('-', '')}AcceptanceTest : ${baseClass ?? (featureId.startsWith('EVENTS') ? 'EventSteps' : 'CalendarSteps')}() {\n${methods}\n}\n`;
}
function prepareOutput(output) {
  fs.mkdirSync(output, { recursive: true });
  for (const file of fs.readdirSync(output).filter(f => /^(?:CAL|EVENTS)001F\d+AcceptanceTest\.kt$/.test(f))) fs.unlinkSync(path.join(output, file));
}
function generateFeature(task, output, file) {
  const irPath = path.join(task, 'acceptance', file.replace('.feature', '.json'));
  execFileSync('parse-gherkin', [path.join(task, 'features', file), irPath], { stdio: 'inherit' });
  const ir = JSON.parse(fs.readFileSync(irPath, 'utf8'));
  const featureId = ir.name.match(/^(?:CAL|EVENTS)-001-F\d+/)?.[0];
  const kotlin = generateKotlin(ir);
  fs.writeFileSync(path.join(output, `${featureId.replaceAll('-', '')}AcceptanceTest.kt`), kotlin);
  console.log(`${featureId}: generated ${expandScenarios(ir).length} executable cases`);
}
function main() {
  const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../../..');
  const task = path.join(root, '.ai/tasks/CAL-001');
  const output = path.join(task, 'acceptance/generated');
  prepareOutput(output);
  for (const file of fs.readdirSync(path.join(task, 'features')).filter(f => f.endsWith('.feature')).sort()) {
    generateFeature(task, output, file);
  }
  // One parser/generator/runner for both tasks; keep generated output task-scoped.
  const events = path.join(root, '.ai/tasks/EVENTS-001');
  const eventOutput = path.join(events, 'acceptance/generated');
  prepareOutput(eventOutput);
  generateFeature(events, eventOutput, 'creation.feature');
  generateFeature(events, eventOutput, 'calendar-display.feature');
  generateFeature(events, eventOutput, 'recurrence-days-weeks.feature');
  generateFeature(events, eventOutput, 'recurrence-months.feature');
  generateFeature(events, eventOutput, 'editing.feature');
  generateFeature(events, eventOutput, 'deletion.feature');
  generateFeature(events, eventOutput, 'time-zones-and-boundaries.feature');
}
if (process.argv[1] && path.resolve(process.argv[1]) === fileURLToPath(import.meta.url)) main();
