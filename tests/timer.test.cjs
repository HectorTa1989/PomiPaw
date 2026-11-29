const { test } = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const vm = require("node:vm");
const path = require("node:path");
const engine = vm.runInNewContext(
  fs.readFileSync(path.join(__dirname, "../www/state.js"), "utf8") +
    "\n;({fresh,startSession,finishSession,elapsed})",
  { crypto: require("node:crypto"), indexedDB: { open: () => ({}) } },
);
test("a backgrounded countdown awards the planned duration once at its actual deadline", () => {
  const s = engine.fresh();
  engine.startSession(s, 100);
  assert.equal(engine.finishSession(s, 120 * 60000), true);
  assert.equal(s.history[0].at, 100 + 25 * 60000);
  assert.equal(s.leaves, 25);
  assert.equal(engine.finishSession(s, 130 * 60000), false);
  assert.equal(s.history.length, 1);
});
test("pause and restore exclude the entire paused interval", () => {
  const s = engine.fresh();
  engine.startSession(s, 0);
  engine.startSession(s, 5000);
  const restored = JSON.parse(JSON.stringify(s));
  assert.equal(engine.elapsed(restored.session, 50000), 5000);
  engine.startSession(restored, 50000);
  assert.equal(engine.elapsed(restored.session, 55000), 10000);
});
test("an abandoned countdown grants no cup", () => {
  const s = engine.fresh();
  engine.startSession(s, 0);
  engine.finishSession(s, 61000, true);
  assert.equal(s.history.length, 0);
  assert.equal(s.leaves, 0);
});
test("open-ended focus awards only after a full minute", () => {
  for (const [ms, n] of [
    [59999, 0],
    [60000, 1],
    [119999, 1],
    [120000, 2],
  ]) {
    const s = engine.fresh();
    s.countUp = true;
    engine.startSession(s, 0);
    assert.equal(engine.finishSession(s, ms), false);
    engine.finishSession(s, ms, true);
    assert.equal(s.leaves, n);
    assert.equal(s.history.length, n > 0 ? 1 : 0);
  }
});
test("breaks end without focus credit", () => {
  const s = engine.fresh();
  s.mode = "break";
  engine.startSession(s, 0);
  engine.finishSession(s, 300000);
  assert.equal(s.reward.type, "break");
  assert.equal(s.history.length, 0);
  assert.equal(s.leaves, 0);
});
