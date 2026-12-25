import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { execFileSync } from 'node:child_process';

// Consume the existing APS parser IR. This is not a Gherkin parser.
export function expandScenarios(ir) {
  const seen = new Set();
  return ir.scenarios.flatMap(scenario => {
    const id = scenario.name.match(/^(?:CAL|EVENTS|AUDIOBOOK|MUSIC|PERSISTENCE|REMINDERS)-001-S\d+/)?.[0];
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
const persistenceRunners = new Map([
  ['PERSISTENCE-001-F02', 'TransferSteps'],
  ['PERSISTENCE-001-F03', 'FailureSteps'],
]);
function defaultRunner(featureId) {
  if (featureId.startsWith('PERSISTENCE')) return persistenceRunners.get(featureId) ?? 'PersistenceSteps';
  if (featureId === 'REMINDERS-001-F02') return 'ReminderDeliverySteps';
  if (featureId === 'REMINDERS-001-F03') return 'ReminderLifecycleSteps';
  return /^(EVENTS|REMINDERS)/.test(featureId) ? 'EventSteps' : 'CalendarSteps';
}
export function generateKotlin(ir, packageName = 'app.local.calendar.acceptance', baseClass = null) {
  const featureId = ir.name.match(/^(?:CAL|EVENTS|AUDIOBOOK|MUSIC|PERSISTENCE|REMINDERS)-001-F\d+/)?.[0];
  if (!featureId) throw new Error('Missing stable feature ID');
  const methods = expandScenarios(ir).map(c => `    @Test fun ${c.id.replaceAll('-', '')}_row${c.row}() = runScenario(${quote(c.id)}, listOf(\n${c.steps.map(s => `        ${quote(s.keyword)} to ${quote(s.text)}`).join(',\n')}\n    ))`).join('\n\n');
  const runner = baseClass ?? defaultRunner(featureId);
  return `// Generated from approved Gherkin via parse-gherkin; do not edit.\npackage ${packageName}\n\nimport org.junit.Test\n\nclass ${featureId.replaceAll('-', '')}AcceptanceTest : ${runner}() {\n${methods}\n}\n`;
}
function prepareOutput(output) {
  fs.mkdirSync(output, { recursive: true });
  for (const file of fs.readdirSync(output).filter(f => /^(?:CAL|EVENTS|PERSISTENCE|REMINDERS)001F\d+AcceptanceTest\.kt$/.test(f))) fs.unlinkSync(path.join(output, file));
}
function generateFeature(task, output, file) {
  const irPath = path.join(task, 'acceptance', file.replace('.feature', '.json'));
  execFileSync('parse-gherkin', [path.join(task, 'features', file), irPath], { stdio: 'inherit' });
  const ir = JSON.parse(fs.readFileSync(irPath, 'utf8'));
  const featureId = ir.name.match(/^(?:CAL|EVENTS|PERSISTENCE|REMINDERS)-001-F\d+/)?.[0];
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
  const persistence = path.join(root, '.ai/tasks/PERSISTENCE-001');
  const persistenceOutput = path.join(persistence, 'acceptance/generated');
  prepareOutput(persistenceOutput);
  generateFeature(persistence, persistenceOutput, 'local-data.feature');
  generateFeature(persistence, persistenceOutput, 'manual-transfer.feature');
  generateFeature(persistence, persistenceOutput, 'failure-safety.feature');
  const reminders = path.join(root, '.ai/tasks/REMINDERS-001');
  const remindersOutput = path.join(reminders, 'acceptance/generated');
  prepareOutput(remindersOutput);
  generateFeature(reminders, remindersOutput, 'configuration.feature');
  generateFeature(reminders, remindersOutput, 'delivery.feature');
  generateFeature(reminders, remindersOutput, 'lifecycle.feature');
}
if (process.argv[1] && path.resolve(process.argv[1]) === fileURLToPath(import.meta.url)) main();
