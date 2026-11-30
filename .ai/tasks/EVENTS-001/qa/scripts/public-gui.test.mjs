import test from 'node:test';
import assert from 'node:assert/strict';
import {allNodes,publicNode,publicTexts,nodeBounds,expectPublic,requireSetup,
  ProductMismatch,SetupIncomplete} from './public-gui.mjs';
import {timedChip} from './f02-public-fixtures.mjs';
const xml='<hierarchy><node text="Today" package="app.local.calendar" content-desc="Today" bounds="[783,88][915,220]" />' +
  '<node text="Delete" package="com.android.settings" content-desc="Delete" bounds="[0,0][50,50]" />' +
  '<node text="New event" package="app.local.calendar" content-desc="New event" bounds="[915,88][1047,220]" /></hierarchy>';
test('only public nodes in the requested package are observed', () => {
  assert.equal(allNodes(xml).length,2);
  assert.deepEqual(publicTexts(xml),['Today','New event']);
  assert.equal(publicNode(xml,'text','Delete'),undefined);
  assert.equal(publicNode(xml,'text','Delete','com.android.settings')?.includes('Delete'),true);
});
test('public F02 timed chip lookup defaults to the documented 09:30 fixture', () => {
  const chip='<node text="" package="app.local.calendar" content-desc="Alpha at 2027-02-06 09:30" bounds="[143,1037][608,1191]" />';
  assert.deepEqual(nodeBounds(timedChip(chip,'Alpha')),[143,1037,608,1191]);
  assert.equal(timedChip(chip,'Alpha','08:00'),undefined);
});
test('visible rectangle and absent node diagnostics', () => {
  assert.deepEqual(nodeBounds(publicNode(xml,'content-desc','New event')),[915,88,1047,220]);
  assert.throws(()=>nodeBounds(undefined),ProductMismatch);
  assert.throws(()=>expectPublic(false,'mismatch'),ProductMismatch);
  assert.throws(()=>requireSetup(false,'missing fixture'),SetupIncomplete);
});
