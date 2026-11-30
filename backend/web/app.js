const $ = (id) => document.getElementById(id);

function toast(message) {
  const el = $("toast");
  if (!el) return;
  el.textContent = message;
  el.classList.remove("hidden");
  clearTimeout(window.__focusgateToastTimer);
  window.__focusgateToastTimer = setTimeout(() => el.classList.add("hidden"), 4200);
}

window.addEventListener("error", (event) => {
  const msg = event?.message || "Error desconocido de JavaScript";
  console.error(event.error || event);
  toast(`JS error: ${msg}`);
});

window.addEventListener("unhandledrejection", (event) => {
  const msg = event?.reason?.message || String(event?.reason || "Promise rechazada");
  console.error(event.reason || event);
  toast(`JS promise: ${msg}`);
});

const gateLabels = {
  social: "Social",
  nsfw: "NSFW",
  streaming: "Streaming",
  gaming: "Gaming",
  shopping: "Shopping",
};

const gateIcons = {
  social: `<svg viewBox="0 0 24 24"><circle cx="7" cy="8" r="3"/><circle cx="17" cy="8" r="3"/><circle cx="12" cy="17" r="3"/><path d="M9.6 10.2 11 14.2M14.4 10.2 13 14.2M10 17h4"/></svg>`,
  nsfw: `<svg viewBox="0 0 24 24"><path d="M12 3 20 8v8l-8 5-8-5V8l8-5Z"/><path d="M9 12h6"/><path d="M12 9v6"/></svg>`,
  streaming: `<svg viewBox="0 0 24 24"><rect x="3" y="5" width="18" height="14" rx="3"/><path d="m10 9 5 3-5 3V9Z"/></svg>`,
  gaming: `<svg viewBox="0 0 24 24"><path d="M7 15h-.5A3.5 3.5 0 0 1 3 11.5v-1A3.5 3.5 0 0 1 6.5 7h11A3.5 3.5 0 0 1 21 10.5v1A3.5 3.5 0 0 1 17.5 15H17l-2 2h-6l-2-2Z"/><path d="M8 10v4M6 12h4M16 11h.01M18 13h.01"/></svg>`,
  shopping: `<svg viewBox="0 0 24 24"><path d="M6 8h12l-1 12H7L6 8Z"/><path d="M9 8a3 3 0 0 1 6 0"/></svg>`,
};

const badgeDescriptions = {
  "Morning Lock": "Sin pass antes de las 10:00",
  "Deep Start": "Mañana protegida hasta las 14:00",
  "Clean Afternoon": "Primer pass después de las 17:30",
  "No-Shop Day": "Sin abrir compras hoy",
  "Full Lock Day": "Sin usar pass hoy",
};

let lastStatus = null;
let currentQuestTab = "daily";
let lastQuests = null;

function safeText(id, value) {
  const el = $(id);
  if (el) el.textContent = value;
}

function fmtDuration(seconds) {
  seconds = Math.max(0, Number(seconds || 0));
  const mins = Math.floor(seconds / 60);
  const h = Math.floor(mins / 60);
  const m = mins % 60;

  if (h && m) return `${h}h ${m}m`;
  if (h) return `${h}h`;
  if (m) return `${m}m`;
  return "—";
}

function lastPart(value) {
  const parts = String(value || "").split(" ").filter(Boolean);
  return parts.length ? parts[parts.length - 1] : "—";
}

function modeText(mode) {
  if (mode === "locked") return "Locked";
  if (mode === "pending") return "Pending";
  if (mode === "open") return "Open";
  return mode || "Unknown";
}

async function api(path, options = {}) {
  const res = await fetch(path, {
    headers: { "Content-Type": "application/json" },
    cache: "no-store",
    ...options,
  });

  const data = await res.json().catch(() => ({}));
  if (!res.ok) {
    throw new Error(data.error || data.output || `HTTP ${res.status}`);
  }
  return data;
}

function setModeAtmosphere(data) {
  document.body.classList.remove("mode-locked", "mode-pending", "mode-open");
  document.body.classList.add(`mode-${data.mode || "locked"}`);

  let progress = 100;

  if (data.mode === "open") {
    const total = Math.max(1, Number(data.pass_expires_at || 0) - Number(data.pass_opens_at || 0));
    progress = Math.max(0, Math.min(100, (Number(data.remaining_seconds || 0) / total) * 100));
  }

  if (data.mode === "pending") {
    const total = Math.max(1, Number(data.pass_opens_at || 0) - Number(data.pass_started_at || 0));
    progress = Math.max(0, Math.min(100, (Number(data.opens_in_seconds || 0) / total) * 100));
  }

  document.documentElement.style.setProperty("--progress", String(progress));
}

function emptyStateFor(data) {
  if (data.mode === "pending") {
    return {
      title: "Delay chamber active.",
      detail: "Respira 2 minutos. Si todavía lo quieres, el pass se abrirá solo.",
      timerLabel: "Abre en",
      timerValue: fmtDuration(data.opens_in_seconds),
      timerSub: "Delay consciente",
    };
  }

  if (data.mode === "open") {
    return {
      title: "Intentional rest is active.",
      detail: "Disfruta sin culpa. FocusGate cerrará solo cuando toque.",
      timerLabel: "Restante",
      timerValue: fmtDuration(data.remaining_seconds),
      timerSub: "Pass activo",
    };
  }

  return {
    title: "Gate sealed.",
    detail: "Nada que hacer. Ese es el punto.",
    timerLabel: "Estado",
    timerValue: "Seal",
    timerSub: "Todo cerrado",
  };
}

function renderIdentityMoment(profile = {}, rewards = {}) {
  const identity = profile.identity_phrase || "Mi atención vale demasiado para dejarla en piloto automático.";
  const badges = rewards.badges || {};
  let achieved = "";

  if (badges["Clean Afternoon"]) achieved = "Today: Clean Afternoon achieved.";
  else if (badges["Deep Start"]) achieved = "Today: Deep Start achieved.";
  else if (badges["Morning Lock"]) achieved = "Today: Morning Lock achieved.";

  const identityNote = document.querySelector(".identity-note");
  if (identityNote) {
    identityNote.dataset.identity = achieved ? `${achieved} · ${identity}` : identity;
  }
}

function render(data) {
  const profile = data.profile || {};
  const rewards = data.rewards || {};
  const mode = modeText(data.mode);
  const empty = emptyStateFor(data);

  setModeAtmosphere(data);

  safeText("displayName", profile.display_name || profile.preferred_name || "FocusGate");
  safeText("subtitle", profile.subtitle || "Protejo mis mejores horas.");
  safeText("note", profile.note || "El ocio espera su turno.");
  safeText("pronounsLine", profile.pronouns || "");
  safeText("mode", mode);
  safeText("modeChip", mode);
  safeText("dockMode", mode);
  safeText("timerLabel", empty.timerLabel);
  safeText("timerValue", empty.timerValue);
  safeText("timerSub", empty.timerSub);

  const avatar = $("avatar");
  if (avatar) avatar.src = profile.avatar || "/assets/avatar.svg";

  const modeDot = $("modeDot");
  if (modeDot) {
    modeDot.className = "chip-dot";
    if (data.mode === "open") modeDot.classList.add("open");
    if (data.mode === "pending") modeDot.classList.add("pending");
  }

  const cancelBtn = $("cancelPassBtn");
  if (cancelBtn) {
    cancelBtn.classList.toggle("hidden", data.mode !== "pending");
  }

  const hero = $("heroMessage");
  if (hero) {
    hero.innerHTML = `
      <span class="empty-state">
        <strong>${empty.title}</strong>
        <span>${empty.detail}</span>
      </span>
    `;
  }

  renderIdentityMoment(profile, rewards);
  renderGates(data.lists || {});
  const cats = data.categories || [];
  safeText("dockCats", cats.length ? cats.join(", ") : "—");
  safeText("dockFirstPass", rewards.first_pass_time && rewards.first_pass_time !== "-" ? lastPart(rewards.first_pass_time) : "—");
  safeText("dockRequests", rewards.pass_requests_today ?? 0);
}

function renderGates(lists) {
  const gates = $("gates");
  if (!gates) return;

  gates.innerHTML = "";

  const entries = Object.entries(lists);
  const openCount = entries.filter(([, item]) => item.status === "open").length;

  safeText("openCount", openCount);
  safeText("gateSummary", openCount ? `${openCount} abierta${openCount > 1 ? "s" : ""}` : "todo cerrado");

  if (!entries.length) {
    gates.innerHTML = `
      <div class="empty-state">
        <strong>No gate data</strong>
        <span>FocusGate no devolvió compuertas.</span>
      </div>
    `;
    return;
  }

  for (const [key, item] of entries) {
    const row = document.createElement("div");
    row.className = `gate ${item.status === "open" ? "open-gate" : ""}`;

    const left = document.createElement("div");
    left.className = "gate-main";
    left.innerHTML = `
      <div class="gate-icon">${gateIcons[key] || "◈"}</div>
      <div>
        <div class="gate-name">${gateLabels[key] || key}</div>
        <div class="muted">${item.comment || ""}</div>
      </div>
    `;

    const pill = document.createElement("span");
    pill.className = `pill ${item.status === "open" ? "open" : "blocked"}`;
    pill.textContent = item.status === "open" ? "Open" : "Blocked";

    row.appendChild(left);
    row.appendChild(pill);
    gates.appendChild(row);
  }
}

function renderRewards(rewards) {
  const badges = $("badges");
  if (!badges) return;

  const bonusText = `${rewards.bonus_minutes ?? 0}/${rewards.max_bonus_minutes ?? 30}m`;

  badges.innerHTML = "";

  const badgeMap = rewards.badges || {};
  const entries = Object.entries(badgeMap);

  if (!entries.length) {
    badges.innerHTML = `
      <div class="empty-state">
        <strong>No rewards yet</strong>
        <span>Los badges aparecerán cuando haya historial del día.</span>
      </div>
    `;
    return;
  }

  for (const [name, ok] of entries) {
    const card = document.createElement("div");
    card.className = `badge ${ok ? "ok" : ""}`;
    card.innerHTML = `
      <div>
        <strong>${name}</strong>
        <div class="muted">${badgeDescriptions[name] || ""}</div>
      </div>
      <span>${ok ? "✓" : "×"}</span>
    `;
    badges.appendChild(card);
  }
}

function humanizeHistoryLine(line) {
  const match = line.match(/^#\d+\s+(\d{4}-\d{2}-\d{2})\s+(\d{2}:\d{2}:\d{2})\s+(\w+)\s+mode=(\w+|-)\s+cats=(.*)$/);
  if (!match) return null;

  const time = match[2].slice(0, 5);
  const event = match[3];
  const cats = match[5] && match[5] !== "-" ? match[5] : "";

  if (event === "seal") {
    return {
      time,
      title: "Gate sealed",
      detail: "Todas las compuertas cerradas.",
    };
  }

  if (event === "pass_requested") {
    return {
      time,
      title: "Pass requested",
      detail: cats ? `Solicitud para abrir: ${cats}.` : "Solicitud registrada.",
    };
  }

  if (event === "pass_opened") {
    return {
      time,
      title: "Pass opened",
      detail: cats ? `Abierto: ${cats}.` : "Pass activo.",
    };
  }

  return {
    time,
    title: event.replaceAll("_", " "),
    detail: cats || "Evento registrado.",
  };
}

function renderActivity(output) {
  const feed = $("activityFeed");
  if (!feed) return;

  feed.innerHTML = "";

  const rawLines = String(output || "")
    .split("\n")
    .filter((line) => line.startsWith("#"))
    .slice(0, 6);

  const events = rawLines.map(humanizeHistoryLine).filter(Boolean);

  if (!events.length) {
    feed.innerHTML = `
      <div class="activity-item">
        <div class="activity-title">No motion yet</div>
        <div class="activity-detail">Cuando uses FocusGate, tu historial aparecerá aquí.</div>
      </div>
    `;
    return;
  }

  for (const event of events) {
    const item = document.createElement("div");
    item.className = "activity-item";
    item.innerHTML = `
      <div class="activity-time">${event.time}</div>
      <div class="activity-title">${event.title}</div>
      <div class="activity-detail">${event.detail}</div>
    `;
    feed.appendChild(item);
  }
}





function renderFocusScore(score) {
  safeText("focusScoreValue", String(score.score ?? "--"));
  safeText("focusScoreMini", `${score.score ?? 0}%`);
  safeText("focusScoreTitle", score.title || "Focus Score");
  safeText("focusScoreMood", score.mood || "Leyendo tu día sin juzgarlo.");

  const orb = document.querySelector(".score-orb");
  if (orb) {
    orb.style.setProperty("--score-progress", String(score.score ?? 0));
  }

  const box = $("focusScoreHighlights");
  if (!box) return;

  const items = Array.isArray(score.highlights) ? score.highlights.slice(0, 3) : [];
  box.innerHTML = "";

  if (!items.length) {
    box.innerHTML = `
      <div class="empty-state">
        <strong>No signals yet.</strong>
        <span>Cuando uses FocusGate, tu score tendrá lectura humana.</span>
      </div>
    `;
    return;
  }

  for (const item of items) {
    const row = document.createElement("div");
    row.className = "score-highlight";
    row.innerHTML = `<span>✓</span><div>${item}</div>`;
    box.appendChild(row);
  }
}

async function loadFocusScore() {
  const score = await api("/api/score");
  renderFocusScore(score);
  return score;
}


function setQuestTab(tab) {
  currentQuestTab = tab;

  document.querySelectorAll(".quest-tab").forEach((btn) => {
    btn.classList.toggle("active", btn.dataset.questTab === tab);
  });

  if (lastQuests) {
    renderQuestList(lastQuests);
  }
}

function questGroup(quests, tab) {
  if (tab === "daily") return quests.daily || [];
  if (tab === "weekly") return quests.weekly || [];
  if (tab === "season") return quests.season?.quests || [];
  return [];
}

function renderQuests(quests) {
  lastQuests = quests;

  const overall = Math.round((quests.summary?.overall_progress || 0) * 100);

  safeText("questsSeasonName", quests.season?.name || "FocusGate Quests");
  safeText("questsSeasonDescription", quests.season?.description || "Misiones de enfoque y descanso consciente.");
  safeText("questsOverall", `${overall}%`);

  const core = document.querySelector(".season-progress-core");
  if (core) {
    core.style.setProperty("--quest-overall", String(overall));
  }

  safeText(
    "questsDailySummary",
    `${quests.summary?.completed_daily ?? 0}/${quests.summary?.total_daily ?? 0}`
  );
  safeText(
    "questsWeeklySummary",
    `${quests.summary?.completed_weekly ?? 0}/${quests.summary?.total_weekly ?? 0}`
  );
  safeText(
    "questsSeasonSummary",
    `${quests.summary?.completed_season ?? 0}/${quests.summary?.total_season ?? 0}`
  );

  renderQuestList(quests);
}

function renderQuestList(quests) {
  const list = $("questList");
  if (!list) return;

  const items = questGroup(quests, currentQuestTab);
  list.innerHTML = "";

  if (!items.length) {
    list.innerHTML = `
      <div class="empty-state">
        <strong>No quests loaded.</strong>
        <span>FocusGate todavía no devolvió misiones para esta categoría.</span>
      </div>
    `;
    return;
  }

  items.forEach((quest, index) => {
    const progress = Math.max(0, Math.min(1, Number(quest.progress || 0)));
    const pct = Math.round(progress * 100);

    const card = document.createElement("div");
    card.className = `quest-card ${quest.complete ? "complete" : ""}`;
    card.dataset.tier = quest.tier || "common";
    card.style.setProperty("--quest-progress", String(progress));
    card.style.animationDelay = `${index * 45}ms`;

    card.innerHTML = `
      <div class="quest-icon">${quest.icon || "◇"}</div>

      <div class="quest-main">
        <div class="quest-title-row">
          <strong>${quest.title || "Quest"}</strong>
          <span class="quest-tier">${quest.tier || "common"}</span>
        </div>
        <p class="quest-desc">${quest.description || ""}</p>
        <div class="quest-progress-wrap">
          <div class="quest-progress-bar"></div>
        </div>
      </div>

      <div class="quest-count">
        ${quest.current ?? 0}<span>/${quest.goal ?? 1}</span>
        <div class="muted">${pct}%</div>
      </div>
    `;

    list.appendChild(card);
  });
}

async function loadQuests() {
  const quests = await api("/api/quests");
  renderQuests(quests);
  return quests;
}


async function loadStatus() {
  const data = await api("/api/status");
  lastStatus = data;
  render(data);

  const today = await api("/api/today");
  safeText("today", today.output || "Sin datos.");

  const history = await api("/api/history");
  renderActivity(history.output || "");

  await loadQuests();
  await loadFocusScore();

  return data;
}

function renderAvatarHistory(profile = {}) {
  const box = $("avatarHistory");
  if (!box) return;

  const current = profile.avatar || "/assets/avatar.svg";
  const history = Array.isArray(profile.avatar_history) ? profile.avatar_history : [];

  const items = [
    {
      url: "/assets/avatar.svg",
      filename: "default avatar",
      created_at: "default",
      source: "default",
    },
  ];

  for (const item of history) {
    if (item && item.url && !items.some((x) => x.url === item.url)) {
      items.push(item);
    }
  }

  box.innerHTML = "";

  for (const item of items) {
    const btn = document.createElement("button");
    btn.type = "button";
    btn.className = `avatar-history-item ${item.url === current ? "active" : ""}`;
    btn.title = item.filename || item.url;
    btn.innerHTML = `<img src="${item.url}" alt="Avatar guardado">`;

    btn.addEventListener("click", async () => {
      try {
        const data = await api("/api/profile/avatar/select", {
          method: "POST",
          body: JSON.stringify({ avatar: item.url }),
        });

        const profile = data.profile;
        $("profileAvatar").value = profile.avatar || "/assets/avatar.svg";
        renderAvatarHistory(profile);
        updateProfilePreview();
        await loadStatus();
        toast("Avatar seleccionado.");
      } catch (err) {
        toast(`Error seleccionando avatar: ${err.message}`);
      }
    });

    box.appendChild(btn);
  }
}

function updateProfilePreview() {
  const nameEl = $("profilePreviewName");
  const pronounsEl = $("profilePreviewPronouns");
  const avatarEl = $("profilePreviewAvatar");

  if (nameEl) {
    nameEl.textContent =
      $("profileDisplayName")?.value?.trim() ||
      $("profilePreferredName")?.value?.trim() ||
      "FocusGate";
  }

  if (pronounsEl) {
    pronounsEl.textContent = $("profilePronouns")?.value?.trim() || "—";
  }

  if (avatarEl) {
    avatarEl.src = $("profileAvatar")?.value?.trim() || "/assets/avatar.svg";
  }
}

function fillProfileForm(profile = {}) {
  $("profileDisplayName").value = profile.display_name || "";
  $("profilePreferredName").value = profile.preferred_name || "";
  $("profilePronouns").value = profile.pronouns || "";
  $("profileSubtitle").value = profile.subtitle || "";
  $("profileDescription").value = profile.description || "";
  $("profileNote").value = profile.note || "";
  $("profileIdentityPhrase").value = profile.identity_phrase || "";
  $("profileAvatar").value = profile.avatar || "/assets/avatar.svg";

  renderAvatarHistory(profile);
  updateProfilePreview();
}

function readProfileForm() {
  return {
    display_name: $("profileDisplayName").value.trim(),
    preferred_name: $("profilePreferredName").value.trim(),
    pronouns: $("profilePronouns").value.trim(),
    subtitle: $("profileSubtitle").value.trim(),
    description: $("profileDescription").value.trim(),
    note: $("profileNote").value.trim(),
    identity_phrase: $("profileIdentityPhrase").value.trim(),
    avatar: $("profileAvatar").value.trim() || "/assets/avatar.svg",
  };
}

async function saveProfile() {
  const data = await api("/api/profile", {
    method: "POST",
    body: JSON.stringify(readProfileForm()),
  });

  fillProfileForm(data.profile);
  await loadStatus();
  toast("Identidad guardada.");
  $("profileDialog").close();

  return data;
}

function fileToDataURL(file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => resolve(String(reader.result));
    reader.onerror = () => reject(reader.error);
    reader.readAsDataURL(file);
  });
}

async function uploadAvatarFile(file) {
  if (!file) return null;

  const allowed = ["image/png", "image/jpeg", "image/webp", "image/svg+xml"];
  if (!allowed.includes(file.type)) {
    throw new Error("Solo PNG, JPG, WEBP o SVG.");
  }

  if (file.size > 3 * 1024 * 1024) {
    throw new Error("La imagen pesa más de 3 MB.");
  }

  const dataUrl = await fileToDataURL(file);

  const data = await api("/api/profile/avatar", {
    method: "POST",
    body: JSON.stringify({ data_url: dataUrl }),
  });

  return data.profile;
}

async function importAvatarFromUrl() {
  const url = $("profileAvatar").value.trim();

  if (!url) {
    toast("Pega una URL de imagen primero.");
    return;
  }

  if (!url.startsWith("http://") && !url.startsWith("https://")) {
    toast("La URL debe empezar con http:// o https://");
    return;
  }

  const data = await api("/api/profile/avatar/url", {
    method: "POST",
    body: JSON.stringify({ url }),
  });

  const profile = data.profile;
  $("profileAvatar").value = profile.avatar || "/assets/avatar.svg";
  renderAvatarHistory(profile);
  updateProfilePreview();
  await loadStatus();
  toast("Imagen importada y guardada en tu vault.");
}



function selectPassCard(kind) {
  const input = $("passKind");
  if (input) input.value = kind;

  document.querySelectorAll(".pass-card").forEach((card) => {
    card.classList.toggle("active", card.dataset.pass === kind);
  });

  const reason = $("passReason");
  if (!reason) return;

  const prompts = {
    total: "¿Qué descanso completo estás eligiendo y cuándo lo vas a cerrar?",
    streaming: "¿Qué vas a ver/escuchar específicamente?",
    gaming: "¿Qué vas a jugar y por cuánto tiempo?",
    shopping: "¿Qué vas a comprar? ¿Cuál es tu presupuesto máximo?",
    social: "¿A qué entras y qué quieres hacer exactamente?",
    nsfw: "¿Esto es una decisión consciente o un impulso automático?",
  };

  reason.placeholder = prompts[kind] || "Describe tu intención.";
}




async function cancelPendingPass() {
  const data = await api("/api/cancel", {
    method: "POST",
    body: "{}",
  });

  toast("Pass cancelado. Gate sigue sellado.");
  await loadStatus();
  return data;
}


async function requestPass(kind, reason) {
  const categories = kind === "total"
    ? ["social", "nsfw", "streaming", "gaming", "shopping"]
    : [kind];
  const data = await api("/api/pass", {
    method: "POST",
    body: JSON.stringify({ categories, reason, request_id: crypto.randomUUID() }),
  });

  toast("Pass solicitado. FocusGate abrirá después del delay.");
  await loadStatus();
  return data;
}





let selectedReviewOutcome = "yes";
let shouldReviewAfterSeal = false;

function openReviewDialog() {
  selectedReviewOutcome = "yes";
  document.querySelectorAll(".review-option").forEach((btn) => {
    btn.classList.toggle("active", btn.dataset.reviewOutcome === selectedReviewOutcome);
  });

  const note = $("reviewNote");
  if (note) note.value = "";

  $("reviewDialog")?.showModal();
}

async function savePassReview() {
  const note = $("reviewNote")?.value?.trim() || "";

  const data = await api("/api/review", {
    method: "POST",
    body: JSON.stringify({
      outcome: selectedReviewOutcome,
      note,
    }),
  });

  toast("Intent review guardado.");
  await loadStatus();
  return data;
}


function openSealDialog() {
  const state = lastStatus?.mode ? modeText(lastStatus.mode) : "Unknown";
  safeText("sealPreviewState", state);
  $("sealDialog")?.showModal();
}


async function seal() {
  await api("/api/seal", { method: "POST", body: "{}" });
  toast("FocusGate sealed. Todo cerrado.");
  await loadStatus();
}



function showMainTab(tab) {
  if (tab === "profile") {
    $("editProfileBtn")?.click();
    return;
  }

  document.querySelectorAll(".main-tab").forEach((btn) => {
    btn.classList.toggle("active", btn.dataset.appTab === tab);
  });

  const views = [
    ...document.querySelectorAll(".view-home"),
    ...document.querySelectorAll(".view-quests"),
    ...document.querySelectorAll(".view-history"),
    ...document.querySelectorAll(".view-focus"),
  ];

  views.forEach((el) => el.classList.add("app-view-hidden"));

  document.querySelectorAll(`.view-${tab}`).forEach((el) => {
    el.classList.remove("app-view-hidden");
  });

  const grid = document.querySelector(".dashboard-grid");
  if (grid) {
    const visibleChildren = [...grid.children].some((child) => {
      return !child.classList.contains("app-view-hidden");
    });
    grid.classList.toggle("app-view-hidden", !visibleChildren);
  }

  if (tab === "quests" && typeof loadQuests === "function") {
    loadQuests().catch((err) => toast(`Error cargando quests: ${err.message}`));
  }

  if (tab === "history") {
    loadStatus().catch((err) => toast(`Error cargando history: ${err.message}`));
  }
}


function bindEvents() {
  $("openPassBtn")?.addEventListener("click", () => {
    $("passDialog")?.showModal();
  });

  $("cancelPassBtn")?.addEventListener("click", async () => {
    try {
      await cancelPendingPass();
    } catch (err) {
      toast(`Error cancelando pass: ${err.message}`);
    }
  });

  $("sealBtn")?.addEventListener("click", () => {
    openSealDialog();
  });

  $("confirmSealBtn")?.addEventListener("click", async (event) => {
    event.preventDefault();

    try {
      // Leer estado real justo antes de sellar.
      // No confiar en lastStatus porque puede estar atrasado unos segundos.
      const liveStatus = await api("/api/status");
      shouldReviewAfterSeal = liveStatus?.mode === "open";

      $("sealDialog")?.close();
      await seal();

      if (shouldReviewAfterSeal) {
        shouldReviewAfterSeal = false;
        openReviewDialog();
      }
    } catch (err) {
      toast(`Error: ${err.message}`);
    }
  });

  $("refreshBtn")?.addEventListener("click", async () => {
    try {
      await loadStatus();
      toast("Actualizado.");
    } catch (err) {
      toast(`Error: ${err.message}`);
    }
  });
  document.querySelectorAll(".pass-card").forEach((card) => {
    card.addEventListener("click", () => {
      selectPassCard(card.dataset.pass || "streaming");
    });
  });

  selectPassCard($("passKind")?.value || "streaming");

  $("confirmPassBtn")?.addEventListener("click", async (event) => {
    event.preventDefault();

    const kind = $("passKind").value;
    const reason = $("passReason").value.trim();

    if ((kind === "shopping" || kind === "total" || kind === "nsfw") && !reason) {
      toast("Este pass requiere intención clara antes de abrir.");
      return;
    }

    try {
      $("passDialog").close();
      await requestPass(kind, reason);
      $("passReason").value = "";
    } catch (err) {
      toast(`Error: ${err.message}`);
    }
  });

  $("editProfileBtn")?.addEventListener("click", async () => {
    try {
      const profile = await api("/api/profile");
      fillProfileForm(profile);
      $("profileDialog").showModal();
    } catch (err) {
      toast(`Error cargando perfil: ${err.message}`);
    }
  });

  $("saveProfileBtn")?.addEventListener("click", async (event) => {
    event.preventDefault();

    try {
      await saveProfile();
    } catch (err) {
      toast(`Error guardando perfil: ${err.message}`);
    }
  });

  [
    "profileDisplayName",
    "profilePreferredName",
    "profilePronouns",
    "profileAvatar",
  ].forEach((id) => {
    const el = $(id);
    if (el) el.addEventListener("input", updateProfilePreview);
  });

  $("avatarImportBtn")?.addEventListener("click", async () => {
    try {
      await importAvatarFromUrl();
    } catch (err) {
      toast(`Error importando avatar: ${err.message}`);
    }
  });

  $("avatarUploadBtn")?.addEventListener("click", () => {
    $("profileAvatarFile")?.click();
  });

  document.querySelectorAll(".review-option").forEach((btn) => {
    btn.addEventListener("click", () => {
      selectedReviewOutcome = btn.dataset.reviewOutcome || "yes";
      document.querySelectorAll(".review-option").forEach((item) => {
        item.classList.toggle("active", item === btn);
      });
    });
  });

  $("saveReviewBtn")?.addEventListener("click", async (event) => {
    event.preventDefault();

    try {
      $("reviewDialog")?.close();
      await savePassReview();
    } catch (err) {
      toast(`Error guardando review: ${err.message}`);
    }
  });

  $("profileAvatarFile")?.addEventListener("change", async () => {
    const input = $("profileAvatarFile");
    const file = input.files && input.files[0];
    if (!file) return;

    try {
      const profile = await uploadAvatarFile(file);
      $("profileAvatar").value = profile.avatar || "/assets/avatar.svg";
      renderAvatarHistory(profile);
      updateProfilePreview();
      await loadStatus();
      toast("Avatar subido y guardado en tu vault.");
      input.value = "";
    } catch (err) {
      toast(`Error subiendo avatar: ${err.message}`);
    }
  });
}

bindEvents();

loadStatus().catch((err) => {
  toast(`Error cargando FocusGate: ${err.message}`);
});

setInterval(() => {
  loadStatus().catch((err) => console.warn("FocusGate refresh failed", err));
}, 15000);


// Robust quest tab delegation.
document.addEventListener("click", (event) => {
  const tab = event.target.closest(".quest-tab");
  if (!tab) return;

  event.preventDefault();
  const kind = tab.dataset.questTab || "daily";

  if (typeof setQuestTab === "function") {
    setQuestTab(kind);
  } else {
    console.warn("setQuestTab no está disponible todavía.");
  }
});


// Robust main tab delegation.
document.addEventListener("click", (event) => {
  const tab = event.target.closest(".main-tab");
  if (!tab) return;

  event.preventDefault();

  const name = tab.dataset.appTab || "home";

  if (typeof showMainTab === "function") {
    showMainTab(name);
  } else {
    console.warn("showMainTab no está disponible todavía.");
  }
});


/* Focus Pomodoro */

let focusTotalSeconds = 25 * 60;
let focusRemainingSeconds = 25 * 60;
let focusRunning = false;
let focusTimerHandle = null;
let focusModeLabel = "Focus";

function formatClock(seconds) {
  seconds = Math.max(0, Number(seconds || 0));
  const m = Math.floor(seconds / 60);
  const s = seconds % 60;
  return `${String(m).padStart(2, "0")}:${String(s).padStart(2, "0")}`;
}

function renderFocusTimer() {
  safeText("focusTimer", formatClock(focusRemainingSeconds));
  safeText("focusModeLabel", focusModeLabel);

  const progress = focusTotalSeconds > 0
    ? Math.max(0, Math.min(100, (focusRemainingSeconds / focusTotalSeconds) * 100))
    : 100;

  const orb = document.querySelector(".focus-orb");
  if (orb) orb.style.setProperty("--focus-progress", String(progress));

  document.body.classList.toggle("focus-running", focusRunning);

  const intent = $("focusIntent")?.value?.trim();
  if (focusRunning) {
    safeText("focusStatusText", intent ? `Trabajando en: ${intent}` : "Sesión activa. Mantén una sola intención.");
  } else if (focusRemainingSeconds === 0) {
    safeText("focusStatusText", "Sesión terminada. Respira, registra cómo te fue y decide lo siguiente.");
  } else {
    safeText("focusStatusText", "Elige una intención y empieza. La app no te juzga; te acompaña.");
  }
}

function setFocusPreset(minutes, label) {
  focusRunning = false;
  clearInterval(focusTimerHandle);
  focusTotalSeconds = Math.max(1, Number(minutes || 25)) * 60;
  focusRemainingSeconds = focusTotalSeconds;
  focusModeLabel = label || "Focus";

  document.querySelectorAll(".focus-preset").forEach((btn) => {
    btn.classList.toggle("active", Number(btn.dataset.focusMinutes) === Number(minutes));
  });

  renderFocusTimer();
}

function startFocusTimer() {
  if (focusRunning) return;

  focusRunning = true;
  renderFocusTimer();

  clearInterval(focusTimerHandle);
  focusTimerHandle = setInterval(() => {
    focusRemainingSeconds -= 1;

    if (focusRemainingSeconds <= 0) {
      focusRemainingSeconds = 0;
      focusRunning = false;
      clearInterval(focusTimerHandle);
      toast("Focus session complete.");
    }

    renderFocusTimer();
  }, 1000);
}

function pauseFocusTimer() {
  focusRunning = false;
  clearInterval(focusTimerHandle);
  renderFocusTimer();
}

function resetFocusTimer() {
  focusRunning = false;
  clearInterval(focusTimerHandle);
  focusRemainingSeconds = focusTotalSeconds;
  renderFocusTimer();
}

document.addEventListener("click", (event) => {
  const preset = event.target.closest(".focus-preset");
  if (preset) {
    setFocusPreset(Number(preset.dataset.focusMinutes || 25), preset.dataset.focusLabel || "Focus");
    return;
  }

  if (event.target.closest("#focusStartBtn")) {
    startFocusTimer();
    return;
  }

  if (event.target.closest("#focusPauseBtn")) {
    pauseFocusTimer();
    return;
  }

  if (event.target.closest("#focusResetBtn")) {
    resetFocusTimer();
    return;
  }
});

document.addEventListener("input", (event) => {
  if (event.target && event.target.id === "focusIntent") {
    renderFocusTimer();
  }
});

renderFocusTimer();

