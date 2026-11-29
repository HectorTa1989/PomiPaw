"use strict";
const teas = [
  { id: "chamomile", name: "Honey chamomile", note: "A soft, floral brew" },
  {
    id: "strawberry",
    name: "Strawberry cream",
    note: "Sweet berries and silky cream",
  },
  { id: "citrus", name: "Citrus sunshine", note: "A bright twist of lemon" },
  { id: "lavender", name: "Lavender hush", note: "A fragrant garden blend" },
  {
    id: "blueberry",
    name: "Blueberry mist",
    note: "A mellow woodland infusion",
  },
  {
    id: "cocoa",
    name: "Starlight cocoa",
    note: "Dark cocoa with a buttery biscuit",
  },
];
const fresh = () => ({
  mode: "focus",
  focus: 25,
  break: 5,
  countUp: false,
  blend: "chamomile",
  light: "day",
  leaves: 0,
  owned: [],
  decor: null,
  sound: "quiet",
  volume: 0.3,
  chime: true,
  session: null,
  history: [],
  reward: null,
});
const recipeFor = (id) => teas.find((t) => t.id === id) || teas[0];
function elapsed(session, now) {
  return Math.max(
    0,
    session.elapsed +
      (session.started === null ? 0 : Math.max(0, now - session.started)),
  );
}
function startSession(s, now) {
  if (s.session) {
    if (s.session.started === null) s.session.started = now;
    else {
      s.session.elapsed = elapsed(s.session, now);
      s.session.started = null;
    }
    return;
  }
  s.reward = null;
  s.session = {
    id: crypto.randomUUID ? crypto.randomUUID() : String(now) + Math.random(),
    mode: s.mode,
    blend: s.blend,
    target: s.mode === "focus" && s.countUp ? null : s[s.mode] * 60000,
    elapsed: 0,
    started: now,
  };
}
function finishSession(s, now, manual = false) {
  const run = s.session;
  if (!run) return false;
  const duration = elapsed(run, now);
  if (!manual && (run.target === null || duration < run.target)) return false;
  if (
    run.mode === "focus" &&
    (run.target === null ? duration >= 60000 : duration >= run.target)
  ) {
    const ms = run.target ?? duration;
    const leaves = Math.floor(ms / 60000);
    const entry = {
      id: run.id,
      blend: run.blend,
      ms,
      leaves,
      at: run.target === null ? now : now - (duration - ms),
    };
    s.history.unshift(entry);
    s.leaves += leaves;
    s.reward = { ...entry, type: "tea" };
  } else if (run.mode === "break" && !manual)
    s.reward = { type: "break", id: run.id };
  s.session = null;
  return true;
}
function localDay(ms) {
  const d = new Date(ms);
  return [d.getFullYear(), d.getMonth() + 1, d.getDate()].join("-");
}
// Each transition reads the latest committed state inside one write transaction.
// A second tab or a second expiry callback therefore cannot award the same cup.
const dbReady = new Promise((resolve, reject) => {
  const open = indexedDB.open("pomipaw-teahouse", 1);
  open.onupgradeneeded = () => open.result.createObjectStore("studio");
  open.onsuccess = () => resolve(open.result);
  open.onerror = () => reject(open.error);
});
async function transact(change) {
  const db = await dbReady;
  return new Promise((resolve, reject) => {
    const tx = db.transaction("studio", change ? "readwrite" : "readonly");
    const store = tx.objectStore("studio");
    const get = store.get("home");
    let state;
    get.onsuccess = () => {
      state = Object.assign(fresh(), get.result);
      if (change) {
        change(state);
        store.put(state, "home");
      }
    };
    tx.oncomplete = () => resolve(state);
    tx.onabort = () => reject(tx.error);
    tx.onerror = () => reject(tx.error);
  });
}
