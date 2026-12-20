import { test } from 'node:test';
import assert from 'node:assert/strict';
import { expandScenarios, generateKotlin } from './generate-acceptance.mjs';

const ir = {
  name: 'CAL-001-F01 Example',
  background: [{ keyword: 'Given', text: 'the calendar contains no events' }],
  scenarios: [{ name: 'CAL-001-S03 Example', steps: [
    { keyword: 'When', text: 'the owner opens <month>' },
    { keyword: 'Then', text: 'the title is <expected>' },
  ], examples: [{ month: 'February', expected: 'février' }, { month: 'March', expected: 'mars' }] }],
};
test('expands all rows and retains background and stable scenario ID', () => {
  const cases = expandScenarios(ir);
  assert.equal(cases.length, 2);
  assert.equal(cases[0].id, 'CAL-001-S03');
  assert.equal(cases[0].steps[0].text, 'the calendar contains no events');
  assert.equal(cases[1].steps[1].text, 'the owner opens March');
  assert.equal(cases[1].steps[2].text, 'the title is mars');
});
test('fails closed on missing and unused parameters', () => {
  assert.throws(() => expandScenarios({ ...ir, scenarios: [{ ...ir.scenarios[0], examples: [{ month: 'May' }] }] }), /Missing/);
  assert.throws(() => expandScenarios({ ...ir, scenarios: [{ ...ir.scenarios[0], examples: [{ month: 'May', expected: 'mai', unused: 'x' }] }] }), /Unused/);
});
test('generates executable tests with safely escaped Kotlin strings', () => {
  const source = generateKotlin({ ...ir, background: [{ keyword: 'Given', text: 'a "quote" and $value' }] });
  assert.match(source, /class CAL001F01AcceptanceTest/);
  assert.match(source, /@Test fun CAL001S03_row1/);
  assert.match(source, /@Test fun CAL001S03_row2/);
  assert(source.includes('\\"quote\\" and \\$value'));
  assert(source.includes('runScenario('));
});
test('EVENTS uses the existing generator and separate event step handlers', () => {
  const events = { ...ir, name: 'EVENTS-001-F01 Creation', scenarios: [{ ...ir.scenarios[0], name: 'EVENTS-001-S01 Creation' }] };
  const kotlin = generateKotlin(events);
  assert.match(kotlin, /class EVENTS001F01AcceptanceTest : EventSteps/);
  assert.match(kotlin, /@Test fun EVENTS001S01_row2/);
});
test('EVENTS F02 expands all six calendar-display cases through existing EventSteps', () => {
  const f02 = { ...ir, name: 'EVENTS-001-F02 Find events', background: [], scenarios: [
    { name: 'EVENTS-001-S07 Display', steps: [], examples: [{}, {}, {}] },
    { name: 'EVENTS-001-S08 Simultaneous', steps: [], examples: [{}, {}] },
    { name: 'EVENTS-001-S09 Overflow', steps: [], examples: [] },
  ] };
  const source = generateKotlin(f02);
  assert.equal(expandScenarios(f02).length, 6);
  assert.match(source, /class EVENTS001F02AcceptanceTest : EventSteps/);
  assert.match(source, /@Test fun EVENTS001S09_row1/);
});
test('EVENTS F03 without ending controls expands to thirteen existing-runner cases', () => {
  const counts = [3, 2, 1, 4, 1, 1, 1];
  const ids = [10, 11, 12, 13, 14, 49, 15];
  const f03 = { ...ir, name: 'EVENTS-001-F03 Recurrence', background: [], scenarios:
    ids.map((id, index) => ({ name: `EVENTS-001-S${id} Example`, steps: [], examples: Array.from({ length: counts[index] }, () => ({})) })) };
  assert.equal(expandScenarios(f03).length, 13);
  const source = generateKotlin(f03);
  assert.match(source, /class EVENTS001F03AcceptanceTest : EventSteps/);
  assert.match(source, /@Test fun EVENTS001S49_row1/);
});
test('EVENTS F04 expands fifteen unbounded monthly cases through the existing EventSteps', () => {
  const counts = [5, 7, 1, 1, 1];
  const ids = [16, 17, 18, 50, 19];
  const f04 = { ...ir, name: 'EVENTS-001-F04 Monthly', background: [], scenarios:
    ids.map((id, index) => ({ name: `EVENTS-001-S${id} Monthly`, steps: [], examples: Array.from({ length: counts[index] }, () => ({})) })) };
  assert.equal(expandScenarios(f04).length, 15);
  const source = generateKotlin(f04);
  assert.match(source, /class EVENTS001F04AcceptanceTest : EventSteps/);
  assert.match(source, /@Test fun EVENTS001S50_row1/);
});
test('EVENTS F05 scoped unbounded editing expands all nineteen cases using EventSteps', () => {
  const counts = [1, 2, 1, 1, 2, 2, 2, 2, 1, 5];
  const ids = [20, 21, 46, 22, 23, 24, 25, 26, 27, 40];
  const f05 = { ...ir, name: 'EVENTS-001-F05 Edit', background: [], scenarios:
    ids.map((id, index) => ({ name: `EVENTS-001-S${id} Edit`, steps: [], examples: Array.from({ length: counts[index] }, () => ({})) })) };
  assert.equal(expandScenarios(f05).length, 19);
  const source = generateKotlin(f05);
  assert.match(source, /class EVENTS001F05AcceptanceTest : EventSteps/);
  assert.match(source, /@Test fun EVENTS001S27_row1/);
});

test('EVENTS F06 two-scope deletion generates seven cases on EventSteps', () => {
  const counts = [2, 2, 2, 1];
  const ids = [28, 29, 30, 31];
  const f06 = { ...ir, name: 'EVENTS-001-F06 Delete', background: [], scenarios:
    ids.map((id, index) => ({ name: `EVENTS-001-S${id} Delete`, steps: [], examples: Array.from({ length: counts[index] }, () => ({})) })) };
  assert.equal(expandScenarios(f06).length, 7);
  const source = generateKotlin(f06);
  assert.match(source, /class EVENTS001F06AcceptanceTest : EventSteps/);
  assert.match(source, /@Test fun EVENTS001S31_row1/);
});
test('EVENTS F07 uses the existing runner for all twenty-two zone and boundary cases', () => {
  const ids = [32, 33, 34, 35, 36, 37, 47, 51, 48, 38];
  const counts = [3, 1, 2, 1, 1, 1, 2, 1, 1, 9];
  const f07 = { ...ir, name: 'EVENTS-001-F07 Time zones', background: [], scenarios:
    ids.map((id, i) => ({ name: `EVENTS-001-S${id} Zone`, steps: [], examples: Array.from({ length: counts[i] }, () => ({})) })) };
  assert.equal(expandScenarios(f07).length, 22);
  const source = generateKotlin(f07);
  assert.match(source, /class EVENTS001F07AcceptanceTest : EventSteps/);
  assert.match(source, /@Test fun EVENTS001S51_row1/);
});

test('REMINDERS lifecycle emits eight cases through ReminderLifecycleSteps', async () => {
  const { readFile } = await import('node:fs/promises');
  const feature = JSON.parse(await readFile(new URL('../../../.ai/tasks/REMINDERS-001/acceptance/lifecycle.json', import.meta.url)));
  assert.deepEqual(expandScenarios(feature).map(({ id, row }) => [id, row]),
    [[6, 1], [7, 1], [8, 1], [8, 2], [8, 3], [9, 1], [10, 1], [11, 1]]
      .map(([id, row]) => [`REMINDERS-001-S${String(id).padStart(2, '0')}`, row]));
  assert.match(generateKotlin(feature), /class REMINDERS001F03AcceptanceTest : ReminderLifecycleSteps/);
  assert.match(generateKotlin({ ...feature, name: 'REMINDERS-001-F02 Delivery' }), /AcceptanceTest : ReminderDeliverySteps/);
});

test('rejects duplicate scenario IDs', () => {
  assert.throws(() => expandScenarios({ ...ir, scenarios: [ir.scenarios[0], ir.scenarios[0]] }), /Duplicate/);
});

test('PERSISTENCE F01 routes every approved scenario to the existing Android runner', async () => {
  const { readFile } = await import('node:fs/promises');
  const feature = JSON.parse(await readFile(new URL('../../../.ai/tasks/PERSISTENCE-001/acceptance/local-data.json', import.meta.url)));
  assert.deepEqual(expandScenarios(feature).map(({ id }) => id),
    ['01', '02', '03', '13', '04'].map(n => `PERSISTENCE-001-S${n}`));
  const kotlin = generateKotlin(feature);
  assert.match(kotlin, /class PERSISTENCE001F01AcceptanceTest : PersistenceSteps/);
  assert.match(generateKotlin({ ...feature, name: 'PERSISTENCE-001-F02 Transfer' }), /AcceptanceTest : TransferSteps/);
  assert.match(generateKotlin({ ...feature, name: 'PERSISTENCE-001-F03 Failures' }), /AcceptanceTest : FailureSteps/);
  assert.match(generateKotlin(feature, undefined, 'CustomSteps'), /AcceptanceTest : CustomSteps/);
  assert.throws(() => generateKotlin({ ...feature, name: 'Invalid' }), /Missing stable feature ID/);
  assert.match(kotlin, /@Test fun PERSISTENCE001S04_row1/);
});
