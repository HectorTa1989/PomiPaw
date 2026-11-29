"use strict";
const $ = (id) => document.getElementById(id);
const imageTag = (id, cls = "") =>
  '<img class="' + cls + '" src="assets/' + id + '.webp" alt="">';
const lighting = {
  day: "Sunbeam studio",
  dusk: "Peach twilight",
  night: "Moonlit studio",
};
const soundNames = {
  quiet: "Quiet",
  rain: "Soft rain",
  forest: "Woodland breeze",
};
let state = fresh(),
  page = "room",
  sheetType = "",
  busy = false,
  reacting = false;
let greetingTimer,
  toastTimer,
  audioCtx,
  audioSource,
  audioGain,
  audioKind,
  completionPending = false;
const sheet = $("sheet");
const channel =
  typeof BroadcastChannel === "function"
    ? new BroadcastChannel("pomipaw-studio")
    : null;
function toast(message) {
  $("toast").textContent = message;
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => ($("toast").textContent = ""), 3000);
}
let lastNativeAlert;
function syncNativeAlert(mayPrompt = false) {
  const bridge = window.webkit?.messageHandlers?.timerAlert;
  if (!bridge) return;
  const run = state.session;
  const deadline =
    state.chime && run?.started != null && run.target !== null
      ? run.started + run.target - run.elapsed
      : null;
  const key = deadline === null ? "quiet" : run.id + "-" + deadline;
  if (key === lastNativeAlert) return;
  lastNativeAlert = key;
  bridge.postMessage({ deadline, mode: state.mode, mayPrompt });
}
async function update(change, mayPrompt = false) {
  state = await transact(change);
  syncNativeAlert(mayPrompt);
  channel?.postMessage("changed");
  render();
}
async function sync() {
  state = await transact();
  syncNativeAlert();
  render();
  tick();
}
channel?.addEventListener("message", () => sync().catch(storageError));
document.addEventListener("visibilitychange", () => {
  if (!document.hidden) sync().catch(storageError);
});
function storageError(e) {
  console.error(e);
  toast("Progress could not be saved. Please check device storage.");
}
function openSheet(type, title, content) {
  sheetType = type;
  $("sheetContent").innerHTML =
    '<div class="dialog-head"><h2 id="dialogTitle">' +
    title +
    '</h2><button class="icon-btn" data-action="close" aria-label="Close">' +
    icon("close") +
    "</button></div>" +
    content;
  sheet.setAttribute("aria-labelledby", "dialogTitle");
  if (!sheet.open) sheet.showModal();
}
function closeSheet() {
  sheet.close();
  sheetType = "";
}
function showPage(next) {
  page = next;
  for (const key of ["room", "shelf", "journal"])
    $(key + "Page").hidden = key !== page;
  document.querySelectorAll("nav button").forEach((b) => {
    if (b.dataset.action === page) b.setAttribute("aria-current", "page");
    else b.removeAttribute("aria-current");
  });
  render();
}
function dayEntries() {
  return state.history.filter((e) => localDay(e.at) === localDay(Date.now()));
}
function countBrew(id) {
  return state.history.filter((e) => e.blend === id).length;
}
function render() {
  const run = state.session,
    brew = recipeFor(run?.blend ?? state.blend);
  document
    .querySelectorAll(".leafCount")
    .forEach((e) => (e.textContent = state.leaves));
  $("lightName").textContent = lighting[state.light];
  $("scene").dataset.light = state.light;
  $("decoration").innerHTML = state.decor ? imageTag(state.decor) : "";
  $("blendName").textContent = brew.name;
  $("blendNote").textContent = brew.note;
  $("blendThumb").src = "assets/" + brew.id + ".webp";
  document.querySelectorAll("[data-mode]").forEach((b) => {
    b.setAttribute("aria-pressed", b.dataset.mode === state.mode);
    b.disabled = !!run;
  });
  const free = state.mode === "focus" && state.countUp;
  const presets = state.mode === "focus" ? [15, 25, 50] : [5, 10, 15];
  $("presets").innerHTML = free
    ? ""
    : presets
        .map(
          (n) =>
            '<button data-min="' +
            n +
            '" aria-pressed="' +
            (state[state.mode] === n) +
            '" ' +
            (run ? "disabled" : "") +
            ">" +
            n +
            " min</button>",
        )
        .join("") +
      '<button data-action="settings" aria-pressed="' +
      !presets.includes(state[state.mode]) +
      '" ' +
      (run ? "disabled" : "") +
      ">Custom</button>";
  document.querySelector(".recipe").hidden = state.mode === "break";
  document.querySelector('[data-action="blend"]').disabled = !!run;
  document.querySelector(".timer-head button").disabled = !!run;
  $("start").innerHTML =
    icon(run?.started != null ? "pause" : "play") +
    "<span>" +
    (run
      ? run.started === null
        ? "Resume"
        : "Pause"
      : state.mode === "break"
        ? "Start break"
        : "Start focus") +
    "</span>";
  $("end").hidden = !run;
  $("end").textContent = free
    ? "Finish focus"
    : "End " + (state.mode === "break" ? "break" : "session");
  $("timerState").textContent = run
    ? run.started === null
      ? "Paused"
      : state.mode === "break"
        ? "Resting with Pomi"
        : free
          ? "Counting up"
          : "Your tea is steeping"
    : state.mode === "break"
      ? "Time for a breather"
      : free
        ? "Open-ended focus"
        : "Ready to focus";
  if (!reacting) renderPomi();
  const today = dayEntries();
  $("todayMinutes").textContent = Math.floor(
    today.reduce((v, e) => v + e.ms, 0) / 60000,
  );
  $("todayBrews").textContent = today.length;
  $("dayMessage").textContent = today.length
    ? "Latest brew · " + recipeFor(today[0].blend).name
    : "Your first cup starts with a focus session.";
  $("previewTeas").innerHTML = teas
    .map(
      (t) =>
        '<button data-tea="' +
        t.id +
        '" aria-label="' +
        t.name +
        ", " +
        countBrew(t.id) +
        ' brewed" title="' +
        t.name +
        '">' +
        imageTag(t.id) +
        (countBrew(t.id)
          ? '<span class="owned-dot">' + countBrew(t.id) + "</span>"
          : "") +
        "</button>",
    )
    .join("");
  if (page === "shelf") renderShelf();
  if (page === "journal") renderJournal();
  displayTime();
  if (state.reward && sheetType !== "reward") showReward();
  if (!state.reward && sheetType === "reward") closeSheet();
}
function renderPomi() {
  const run = state.session,
    resting = state.mode === "break",
    paused = run?.started === null;
  const art = resting ? "nap" : run ? "ready" : "pomi";
  $("mascotArt").src = "assets/" + art + ".webp";
  const button = document.querySelector(".mascot");
  button.className =
    "mascot" + (resting ? " napping" : run && !paused ? " brewing" : "");
  $("pomiStatus").textContent = resting
    ? "Pomi is resting"
    : paused
      ? "Pomi is waiting"
      : run
        ? "Pomi is brewing"
        : "Pomi is here";
  $("speech").textContent = resting
    ? "“Let’s rest our paws for a moment.”"
    : paused
      ? "“Your cup can wait. Take your time.”"
      : run
        ? "“I’ll mind the teapot while you focus.”"
        : "“I put the kettle on. Ready when you are!”";
}
function displayTime() {
  const now = Date.now(),
    run = state.session,
    free = state.mode === "focus" && state.countUp;
  const sec = run
    ? run.target === null
      ? Math.floor(elapsed(run, now) / 1000)
      : Math.ceil(Math.max(0, run.target - elapsed(run, now)) / 1000)
    : free
      ? 0
      : state[state.mode] * 60;
  const display =
    String(Math.floor(sec / 60)).padStart(2, "0") +
    ":" +
    String(sec % 60).padStart(2, "0");
  $("clock").textContent = display;
  document.title = run ? display + " · Pomipaw" : "Pomipaw · Focus teahouse";
}
async function tick() {
  displayTime();
  const run = state.session;
  if (
    !run ||
    run.target === null ||
    elapsed(run, Date.now()) < run.target ||
    completionPending
  )
    return;
  completionPending = true;
  try {
    let finished = false;
    await update((s) => {
      finished = finishSession(s, Date.now());
    });
    if (finished && state.chime) bell();
  } catch (e) {
    storageError(e);
  } finally {
    completionPending = false;
  }
}
function renderShelf() {
  $("shelfPage").innerHTML =
    '<div class="title-row"><div><h1>Your tea shelf</h1><p>' +
    teas.filter((t) => countBrew(t.id) > 0).length +
    ' of 6 blends brewed. Choose a cup to see its recipe.</p></div></div><div class="cards">' +
    teas
      .map(
        (t) =>
          '<button class="tea-card" data-tea="' +
          t.id +
          '">' +
          imageTag(t.id) +
          "<h2>" +
          t.name +
          "</h2><p>" +
          countBrew(t.id) +
          " brewed</p></button>",
      )
      .join("") +
    "</div>";
}
function quantity(n, word, plural = word + "s") {
  return n + " " + (n === 1 ? word : plural);
}
function renderJournal() {
  const total = Math.floor(state.history.reduce((v, e) => v + e.ms, 0) / 60000);
  const days = Array.from({ length: 7 }, (_, i) => {
    const d = new Date();
    d.setDate(d.getDate() - 6 + i);
    const ms = state.history
      .filter((e) => localDay(e.at) === localDay(d))
      .reduce((v, e) => v + e.ms, 0);
    return {
      label: d.toLocaleDateString(undefined, { weekday: "short" }),
      n: Math.floor(ms / 60000),
    };
  });
  const max = Math.max(1, ...days.map((d) => d.n));
  $("journalPage").innerHTML =
    '<div class="title-row"><div><h1>Focus journal</h1><p>' +
    quantity(total, "minute") +
    " focused · " +
    quantity(state.history.length, "cup") +
    ' brewed</p></div></div><div class="journal-layout"><section class="panel"><h2>The past seven days</h2><div class="week">' +
    days
      .map(
        (d) =>
          "<div><span>" +
          d.n +
          'm</span><b style="height:' +
          Math.max(3, (75 * d.n) / max) +
          'px"></b>' +
          d.label +
          "</div>",
      )
      .join("") +
    '</div></section><section class="panel"><h2>Brewing history</h2>' +
    (state.history.length
      ? '<ul class="history">' +
        state.history
          .map(
            (e) =>
              "<li>" +
              imageTag(e.blend) +
              "<span><strong>" +
              recipeFor(e.blend).name +
              "</strong><small>" +
              new Date(e.at).toLocaleString(undefined, {
                month: "short",
                day: "numeric",
                hour: "numeric",
                minute: "2-digit",
              }) +
              '</small></span><span class="amount">' +
              Math.floor(e.ms / 60000) +
              " min</span></li>",
          )
          .join("") +
        "</ul>"
      : '<p class="intro">Pomi will write down each cup you finish here.</p>') +
    "</section></div>";
}
function showReward() {
  const reward = state.reward;
  if (reward.type === "break") {
    openSheet(
      "reward",
      "Break complete",
      imageTag("wave", "reward-art") +
        '<p class="reward-text">Pomi is ready for another brew.</p><div class="actions"><button class="primary" data-action="backFocus">Back to focus</button></div>',
    );
    return;
  }
  const t = recipeFor(reward.blend);
  openSheet(
    "reward",
    "Your tea is ready!",
    imageTag(t.id, "reward-art") +
      '<div class="reward-text"><h3>' +
      t.name +
      '</h3><p class="intro">' +
      quantity(Math.floor(reward.ms / 60000), "minute") +
      " focused · +" +
      quantity(reward.leaves, "tea leaf", "tea leaves") +
      '</p><p class="detail">Pomi saved this cup to your shelf.</p></div><div class="actions"><button class="secondary" data-action="collect">Collect cup</button><button class="primary" data-action="takeBreak">Start a break</button></div>',
  );
}
function settings() {
  openSheet(
    "settings",
    "Timer settings",
    '<form id="settingsForm"><label class="field">Session length (minutes)<input id="minutes" type="number" min="1" max="180" step="1" required value="' +
      state[state.mode] +
      '"></label>' +
      (state.mode === "focus"
        ? '<label class="field">Timer mode<select id="timing"><option value="down">Countdown</option><option value="up" ' +
          (state.countUp ? "selected" : "") +
          '>Count up</option></select></label><p class="detail">In count-up mode, finish after one minute to collect your tea.</p>'
        : "") +
      '<label class="field"><span><input type="checkbox" id="chime" style="width:auto" ' +
      (state.chime ? "checked" : "") +
      "> Play a completion chime" +
      (window.webkit?.messageHandlers?.timerAlert
        ? " and send a timer alert"
        : "") +
      '</span></label><div class="actions"><button class="primary" type="submit">Save settings</button></div></form>',
  );
}
function showBlends() {
  openSheet(
    "blend",
    "Choose your brew",
    teas
      .map(
        (t) =>
          '<button class="option" data-select="' +
          t.id +
          '" aria-pressed="' +
          (state.blend === t.id) +
          '">' +
          imageTag(t.id) +
          "<span><strong>" +
          t.name +
          "</strong><br><small>" +
          t.note +
          "</small></span>" +
          (state.blend === t.id ? icon("check") : "") +
          "</button>",
      )
      .join(""),
  );
}
function showTea(id) {
  const t = recipeFor(id);
  openSheet(
    "tea",
    t.name,
    imageTag(t.id, "reward-art") +
      '<p class="reward-text">' +
      t.note +
      "<br><small>" +
      countBrew(id) +
      ' cups brewed</small></p><div class="actions"><button class="primary" data-select="' +
      id +
      '" ' +
      (state.session ? "disabled" : "") +
      ">" +
      (state.session ? "Session in progress" : "Brew this tea") +
      "</button></div>",
  );
}
function showDecor() {
  openSheet(
    "decorate",
    "Room details",
    '<p class="detail">Choose the light in Pomi’s studio.</p><div class="swatches">' +
      Object.entries(lighting)
        .map(
          ([id, label]) =>
            '<button class="option" data-light-choice="' +
            id +
            '" aria-pressed="' +
            (state.light === id) +
            '">' +
            label +
            "</button>",
        )
        .join("") +
      '</div><h3 class="subheading">Display cups</h3><p class="detail">Earn one tea leaf per focus minute. Spend leaves to display a keepsake in your room.</p>' +
      ["strawberry", "citrus", "lavender"]
        .map((id, i) => {
          const owned = state.owned.includes(id),
            cost = (i + 1) * 5;
          return (
            '<button class="option" data-decor="' +
            id +
            '" aria-pressed="' +
            (state.decor === id) +
            '" ' +
            (!owned && state.leaves < cost ? "disabled" : "") +
            ">" +
            imageTag(id) +
            "<span>" +
            recipeFor(id).name +
            "</span><small>" +
            (owned
              ? state.decor === id
                ? "Remove"
                : "Display"
              : cost + " leaves") +
            "</small></button>"
          );
        })
        .join("") +
      '<p class="intro">' +
      state.leaves +
      " tea leaves available</p>",
  );
}
function prepareAudio() {
  try {
    const AC = window.AudioContext || window.webkitAudioContext;
    if (!AC) return;
    audioCtx ??= new AC();
    if (audioCtx.state === "suspended") audioCtx.resume().catch(() => {});
  } catch {}
}
function bell() {
  if (audioCtx?.state !== "running") return;
  [523.25, 659.25, 783.99].forEach((hz, i) => {
    const osc = audioCtx.createOscillator(),
      gain = audioCtx.createGain(),
      at = audioCtx.currentTime + i * 0.17;
    osc.frequency.value = hz;
    gain.gain.setValueAtTime(0.055, at);
    gain.gain.exponentialRampToValueAtTime(0.001, at + 0.65);
    osc.connect(gain).connect(audioCtx.destination);
    osc.start(at);
    osc.stop(at + 0.66);
  });
}
function soundscape() {
  if (!audioCtx) return;
  if (audioKind !== state.sound) {
    audioSource?.stop();
    audioSource = null;
    audioGain?.disconnect();
    audioGain = null;
    audioKind = state.sound;
    if (audioKind !== "quiet") {
      const rate = audioCtx.sampleRate,
        buffer = audioCtx.createBuffer(1, rate * 4, rate),
        data = buffer.getChannelData(0);
      let prev = 0;
      for (let i = 0; i < data.length; i++) {
        prev = (prev + 0.08 * (Math.random() * 2 - 1)) / 1.04;
        data[i] =
          audioKind === "rain"
            ? prev * 2 + (Math.random() - 0.5) * 0.16
            : prev * (1.6 + 0.65 * Math.cos((i / data.length) * Math.PI * 2));
      }
      audioSource = audioCtx.createBufferSource();
      audioSource.buffer = buffer;
      audioSource.loop = true;
      audioGain = audioCtx.createGain();
      audioSource.connect(audioGain).connect(audioCtx.destination);
      audioSource.start();
    }
  }
  if (audioGain)
    audioGain.gain.setTargetAtTime(state.volume, audioCtx.currentTime, 0.08);
}
function showSound() {
  openSheet(
    "sound",
    "Room sounds",
    Object.entries(soundNames)
      .map(
        ([id, name]) =>
          '<button class="option" data-sound="' +
          id +
          '" aria-pressed="' +
          (state.sound === id) +
          '"><span>' +
          name +
          "</span>" +
          (state.sound === id ? icon("check") : "") +
          "</button>",
      )
      .join("") +
      '<label class="field">Volume<input id="volume" type="range" min="0" max="100" value="' +
      Math.round(state.volume * 100) +
      '"></label>',
  );
}
async function dismiss() {
  if (sheetType === "reward") {
    await update((s) => {
      s.reward = null;
    });
    return;
  }
  closeSheet();
}
sheet.addEventListener("cancel", (e) => {
  e.preventDefault();
  dismiss().catch(storageError);
});
sheet.addEventListener("click", (e) => {
  if (e.target === sheet) {
    const r = sheet.getBoundingClientRect();
    if (
      e.clientX < r.left ||
      e.clientX > r.right ||
      e.clientY < r.top ||
      e.clientY > r.bottom
    )
      dismiss().catch(storageError);
  }
});
document.addEventListener("submit", async (e) => {
  if (e.target.id !== "settingsForm") return;
  e.preventDefault();
  const mins = Number($("minutes").value),
    up = $("timing")?.value === "up",
    chime = $("chime").checked;
  if (!Number.isInteger(mins) || mins < 1 || mins > 180) return;
  closeSheet();
  try {
    await update((s) => {
      if (s.session) return;
      s[s.mode] = mins;
      if (s.mode === "focus") s.countUp = up;
      s.chime = chime;
    });
  } catch (err) {
    storageError(err);
  }
});
document.addEventListener("input", (e) => {
  if (e.target.id === "volume" && audioGain)
    audioGain.gain.setTargetAtTime(
      Number(e.target.value) / 100,
      audioCtx.currentTime,
      0.08,
    );
});
document.addEventListener("change", (e) => {
  if (e.target.id === "volume") {
    const v = Number(e.target.value) / 100;
    update((s) => (s.volume = v))
      .then(soundscape)
      .catch(storageError);
  }
});
function pet() {
  clearTimeout(greetingTimer);
  reacting = true;
  document.querySelector(".mascot").className = "mascot hello";
  $("mascotArt").src = "assets/wave.webp";
  $("speech").textContent = "“Here’s a little flower for you!”";
  greetingTimer = setTimeout(() => {
    reacting = false;
    renderPomi();
  }, 2300);
}
async function act(b) {
  const d = b.dataset,
    action = d.action;
  if (d.mode || d.min) {
    await update((s) => {
      if (s.session) return;
      if (d.mode) s.mode = d.mode;
      if (d.min) s[s.mode] = Number(d.min);
    });
    return;
  }
  if (d.tea) {
    showTea(d.tea);
    return;
  }
  if (d.select) {
    closeSheet();
    await update((s) => {
      if (!s.session) {
        s.blend = d.select;
        s.mode = "focus";
      }
    });
    showPage("room");
    return;
  }
  if (d.lightChoice) {
    await update((s) => (s.light = d.lightChoice));
    showDecor();
    return;
  }
  if (d.decor) {
    const id = d.decor,
      cost = (["strawberry", "citrus", "lavender"].indexOf(id) + 1) * 5;
    await update((s) => {
      if (!s.owned.includes(id)) {
        if (s.leaves < cost) return;
        s.leaves -= cost;
        s.owned.push(id);
      }
      s.decor = s.decor === id ? null : id;
    });
    showDecor();
    return;
  }
  if (d.sound) {
    prepareAudio();
    await update((s) => (s.sound = d.sound));
    soundscape();
    showSound();
    return;
  }
  if (["room", "shelf", "journal"].includes(action)) {
    showPage(action);
    return;
  }
  switch (action) {
    case "close":
      await dismiss();
      break;
    case "start":
      prepareAudio();
      soundscape();
      await update((s) => {
        if (!finishSession(s, Date.now()) && !s.reward)
          startSession(s, Date.now());
      }, true);
      break;
    case "end": {
      const run = state.session;
      if (!run) return;
      if (
        run.mode === "break" ||
        (run.target === null && elapsed(run, Date.now()) >= 60000)
      ) {
        await update((s) => {
          if (s.session?.id === run.id) {
            finishSession(s, Date.now(), true);
            if (run.mode === "break") s.mode = "focus";
          }
        });
        break;
      }
      openSheet(
        "end",
        "End this session?",
        '<p class="dialog-copy">This unfinished brew will be discarded. You can pause the timer to save your place.</p><div class="actions"><button class="secondary" data-action="close">Keep focusing</button><button class="primary" data-action="discard" data-id="' +
          run.id +
          '">End session</button></div>',
      );
      break;
    }
    case "discard":
      closeSheet();
      await update((s) => {
        if (s.session?.id === d.id) finishSession(s, Date.now(), true);
      });
      break;
    case "takeBreak":
    case "backFocus":
    case "collect":
      await update((s) => {
        if (!s.reward) return;
        s.reward = null;
        if (action === "takeBreak") {
          s.mode = "break";
          startSession(s, Date.now());
        }
        if (action === "backFocus") s.mode = "focus";
      }, action === "takeBreak");
      break;
    case "settings":
      settings();
      break;
    case "decorate":
      showDecor();
      break;
    case "blend":
      showBlends();
      break;
    case "sound":
      prepareAudio();
      soundscape();
      showSound();
      break;
    case "pet":
      pet();
      break;
    case "expand":
      toggleRoom();
      break;
  }
}
function toggleRoom() {
  const card = document.querySelector(".room-card"),
    expanded = card.classList.toggle("expanded");
  document
    .querySelector(".enlarge")
    .setAttribute(
      "aria-label",
      expanded ? "Close expanded room" : "Expand tea room",
    );
  document.querySelector("header").inert = expanded;
  document.querySelector(".timer-card").inert = expanded;
  document.querySelector(".lower-grid").inert = expanded;
  document.querySelector(".title-row").inert = expanded;
  document.body.style.overflow = expanded ? "hidden" : "";
  document.querySelector(".enlarge").focus();
}
document.addEventListener("keydown", (e) => {
  if (
    e.key === "Escape" &&
    !sheet.open &&
    document.querySelector(".room-card.expanded")
  )
    toggleRoom();
});
document.addEventListener("click", async (e) => {
  const b = e.target.closest("button");
  if (!b || busy || b.disabled || (b.type === "submit" && b.closest("form")))
    return;
  busy = true;
  try {
    await act(b);
  } catch (err) {
    storageError(err);
  } finally {
    busy = false;
  }
});
icons();
showPage("room");
sync().catch(storageError);
setInterval(tick, 300);
if ("serviceWorker" in navigator && /^https?:$/.test(location.protocol))
  navigator.serviceWorker.register("./sw.js").catch(console.warn);
