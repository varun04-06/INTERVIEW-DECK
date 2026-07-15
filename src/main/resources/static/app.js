const state = {
  token: null,
  sessionId: null,
  questionCount: 0,
};

function authHeaders(extra = {}) {
  return { Authorization: `Bearer ${state.token}`, ...extra };
}

// ==================================================================
// AUTH
// ==================================================================

async function init() {
  const urlParams = new URLSearchParams(window.location.search);
  const tokenFromRedirect = urlParams.get("token");

  if (tokenFromRedirect) {
    localStorage.setItem("id_token", tokenFromRedirect);
    window.history.replaceState({}, document.title, window.location.pathname);
  }

  state.token = localStorage.getItem("id_token");

  if (!state.token) {
    showAuthGate();
    return;
  }

  try {
    const res = await fetch("/auth/me", { headers: authHeaders() });
    if (!res.ok) throw new Error("invalid session");
    const me = await res.json();
    showApp(me);
  } catch {
    localStorage.removeItem("id_token");
    showAuthGate();
  }
}

function showAuthGate() {
  document.getElementById("auth-gate").classList.remove("hidden");
  document.getElementById("app-shell").classList.add("hidden");
}

function showApp(me) {
  document.getElementById("auth-gate").classList.add("hidden");
  document.getElementById("app-shell").classList.remove("hidden");
  document.getElementById("user-badge").textContent = me.name || me.email;
}

document.getElementById("show-register").addEventListener("click", (e) => {
  e.preventDefault();
  document.getElementById("login-form").classList.add("hidden");
  document.getElementById("register-form").classList.remove("hidden");
});
document.getElementById("show-login").addEventListener("click", (e) => {
  e.preventDefault();
  document.getElementById("register-form").classList.add("hidden");
  document.getElementById("login-form").classList.remove("hidden");
});

document.getElementById("login-btn").addEventListener("click", async () => {
  const email = document.getElementById("login-email").value.trim();
  const password = document.getElementById("login-password").value;
  const errorLine = document.getElementById("auth-error");
  errorLine.textContent = "";

  try {
    const res = await fetch("/auth/login", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ email, password }),
    });
    if (!res.ok) {
      const err = await res.json().catch(() => ({}));
      throw new Error(err.message || "Invalid email or password");
    }
    const data = await res.json();
    localStorage.setItem("id_token", data.token);
    state.token = data.token;
    showApp(data);
  } catch (err) {
    errorLine.textContent = err.message;
  }
});

document.getElementById("register-btn").addEventListener("click", async () => {
  const name = document.getElementById("register-name").value.trim();
  const email = document.getElementById("register-email").value.trim();
  const password = document.getElementById("register-password").value;
  const errorLine = document.getElementById("auth-error");
  errorLine.textContent = "";

  try {
    const res = await fetch("/auth/register", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ name, email, password }),
    });
    if (!res.ok) {
      const err = await res.json().catch(() => ({}));
      throw new Error(err.message || "Could not create account");
    }
    const data = await res.json();
    localStorage.setItem("id_token", data.token);
    state.token = data.token;
    showApp(data);
  } catch (err) {
    errorLine.textContent = err.message;
  }
});

document.getElementById("logout-btn").addEventListener("click", () => {
  localStorage.removeItem("id_token");
  state.token = null;
  window.location.reload();
});

// ==================================================================
// TABS
// ==================================================================

document.querySelectorAll(".tab-btn").forEach((btn) => {
  btn.addEventListener("click", () => {
    document.querySelectorAll(".tab-btn").forEach((b) => b.classList.remove("active"));
    document.querySelectorAll(".tab-panel").forEach((p) => p.classList.remove("active"));
    btn.classList.add("active");
    document.getElementById(`tab-${btn.dataset.tab}`).classList.add("active");
    if (btn.dataset.tab === "history") loadHistory();
  });
});

// ==================================================================
// PRACTICE: start session (multipart — role/experience/etc + optional resume PDF)
// ==================================================================

document.getElementById("start-btn").addEventListener("click", async () => {
  const role = document.getElementById("role").value.trim();
  const experience = document.getElementById("experience").value;
  const category = document.getElementById("category").value;
  const difficulty = document.getElementById("difficulty").value;
  const jobDescription = document.getElementById("job-description").value.trim();
  const resumeFile = document.getElementById("resume-file").files[0];
  const errorLine = document.getElementById("setup-error");
  errorLine.textContent = "";

  if (!role || experience === "") {
    errorLine.textContent = "Enter a role and years of experience first.";
    return;
  }

  const formData = new FormData();
  formData.append("role", role);
  formData.append("experience", experience);
  formData.append("category", category);
  formData.append("difficulty", difficulty);
  if (jobDescription) formData.append("jobDescription", jobDescription);
  if (resumeFile) formData.append("resume", resumeFile);

  try {
    const res = await fetch("/api/sessions", {
      method: "POST",
      headers: authHeaders(), // no Content-Type — browser sets multipart boundary
      body: formData,
    });
    if (!res.ok) throw new Error("Could not create session");
    const session = await res.json();

    state.sessionId = session.id;
    state.questionCount = 0;

    document.getElementById("setup-card").classList.add("hidden");
    document.getElementById("session-view").classList.remove("hidden");

    const tailored = session.hasResume || session.hasJobDescription ? " · tailored" : "";
    document.getElementById("session-meta").textContent =
        `${session.role} · ${session.experience}y · ${session.category} · ${session.difficulty}${tailored}`;

    await fetchNextQuestion();
  } catch (err) {
    errorLine.textContent = "Couldn't reach the backend. Is it running?";
  }
});

document.getElementById("end-session-btn").addEventListener("click", () => {
  state.sessionId = null;
  document.getElementById("session-view").classList.add("hidden");
  document.getElementById("setup-card").classList.remove("hidden");
  document.getElementById("question-card").classList.add("hidden");
  document.getElementById("feedback-card").classList.add("hidden");
  document.getElementById("answer-input").value = "";
});

// ==================================================================
// QUESTION FLOW
// ==================================================================

async function fetchNextQuestion() {
  const loading = document.getElementById("loading-line");
  const qCard = document.getElementById("question-card");
  const fCard = document.getElementById("feedback-card");

  fCard.classList.add("hidden");
  qCard.classList.add("hidden");
  loading.textContent = "Drawing a question…";
  loading.classList.remove("hidden");

  try {
    const res = await fetch(`/api/sessions/${state.sessionId}/question`, {
      method: "POST",
      headers: authHeaders(),
    });
    if (!res.ok) throw new Error("Failed to generate question");
    const data = await res.json();

    state.questionCount += 1;
    document.getElementById("q-index").textContent = state.questionCount;
    document.getElementById("question-text").textContent = data.question;
    document.getElementById("answer-input").value = "";
    document.getElementById("answer-input").dataset.qaId = data.qaId;

    qCard.classList.remove("hidden");
  } catch (err) {
    alert("Couldn't generate a question. Check the backend/API key and try again.");
  } finally {
    loading.classList.add("hidden");
  }
}

document.getElementById("submit-answer-btn").addEventListener("click", async () => {
  const answerInput = document.getElementById("answer-input");
  const answer = answerInput.value.trim();
  const qaId = answerInput.dataset.qaId;
  if (!answer) return;

  const loading = document.getElementById("loading-line");
  loading.textContent = "Reading your answer…";
  loading.classList.remove("hidden");
  document.getElementById("submit-answer-btn").disabled = true;

  try {
    const res = await fetch(`/api/qa/${qaId}/evaluate`, {
      method: "POST",
      headers: authHeaders({ "Content-Type": "application/json" }),
      body: JSON.stringify({ answer }),
    });
    if (!res.ok) throw new Error("Failed to evaluate");
    const fb = await res.json();
    renderFeedback(fb);
  } catch (err) {
    alert("Couldn't evaluate that answer. Try again.");
  } finally {
    loading.classList.add("hidden");
    document.getElementById("submit-answer-btn").disabled = false;
  }
});

function renderFeedback(fb) {
  document.getElementById("question-card").classList.add("hidden");

  const badge = document.getElementById("score-badge");
  if (fb.score !== null && fb.score !== undefined) {
    badge.textContent = `${fb.score}/10`;
    badge.className = "score-badge " + (fb.score >= 7 ? "good" : fb.score <= 4 ? "low" : "");
  } else {
    badge.textContent = "—/10";
    badge.className = "score-badge";
  }

  document.getElementById("fb-strengths").textContent = fb.strengths || "—";
  document.getElementById("fb-weaknesses").textContent = fb.weaknesses || "—";
  document.getElementById("fb-improvements").textContent = fb.improvements || "—";
  document.getElementById("fb-ideal").textContent = fb.idealAnswer || "—";

  document.getElementById("feedback-card").classList.remove("hidden");
}

document.getElementById("next-question-btn").addEventListener("click", fetchNextQuestion);

// ==================================================================
// VOICE: text-to-speech for questions
// ==================================================================

document.getElementById("speak-btn").addEventListener("click", () => {
  if (!("speechSynthesis" in window)) {
    alert("Text-to-speech isn't supported in this browser.");
    return;
  }
  const text = document.getElementById("question-text").textContent;
  window.speechSynthesis.cancel(); // stop anything already playing
  window.speechSynthesis.speak(new SpeechSynthesisUtterance(text));
});

// ==================================================================
// VOICE: speech-to-text for answers
// ==================================================================

const SpeechRecognitionImpl = window.SpeechRecognition || window.webkitSpeechRecognition;
const micBtn = document.getElementById("mic-btn");
let recognition = null;
let listening = false;          // true while the user wants the mic on (may span several internal sessions)
let userStopped = true;         // tracks whether the user explicitly clicked stop
let committedText = "";         // fully committed text, carried across session restarts
let sessionFinal = "";          // final speech within the CURRENT internal session only

if (!SpeechRecognitionImpl) {
  micBtn.disabled = true;
  micBtn.title = "Voice input isn't supported in this browser (try Chrome)";
} else {
  recognition = new SpeechRecognitionImpl();
  // Chrome's continuous:true mode periodically restarts its recognition
  // service internally and can re-finalize overlapping audio as "new"
  // results, causing duplicated text with no reliable way to detect it
  // from the outside. Running short, non-continuous sessions and
  // restarting them ourselves avoids that entirely.
  recognition.continuous = false;
  recognition.interimResults = true;
  recognition.lang = "en-US";

  recognition.onresult = (event) => {
    const answerInput = document.getElementById("answer-input");
    let interim = "";

    for (let i = event.resultIndex; i < event.results.length; i++) {
      const result = event.results[i];
      if (result.isFinal) {
        sessionFinal += result[0].transcript + " ";
      } else {
        interim += result[0].transcript;
      }
    }

    answerInput.value = (committedText + " " + sessionFinal + interim).trim();
  };

  recognition.onend = () => {
    // Commit whatever this session finalized, exactly once.
    committedText = (committedText + " " + sessionFinal).trim();
    sessionFinal = "";

    if (!userStopped) {
      // User hasn't clicked stop — seamlessly start the next short session.
      recognition.start();
    } else {
      listening = false;
      micBtn.classList.remove("listening");
    }
  };

  recognition.onerror = () => {
    userStopped = true;
    listening = false;
    micBtn.classList.remove("listening");
  };

  micBtn.addEventListener("click", () => {
    if (listening) {
      userStopped = true;
      recognition.stop();
    } else {
      committedText = document.getElementById("answer-input").value;
      sessionFinal = "";
      userStopped = false;
      listening = true;
      micBtn.classList.add("listening");
      recognition.start();
    }
  });
}

// ==================================================================
// HISTORY
// ==================================================================

async function loadHistory() {
  const list = document.getElementById("history-list");
  const empty = document.getElementById("history-empty");
  document.getElementById("session-detail").classList.add("hidden");
  list.classList.remove("hidden");
  list.innerHTML = "";

  const res = await fetch("/api/sessions", { headers: authHeaders() });
  const sessions = await res.json();

  if (sessions.length === 0) {
    empty.classList.remove("hidden");
    return;
  }
  empty.classList.add("hidden");

  sessions.forEach((s) => {
    const card = document.createElement("div");
    card.className = "history-card";
    const date = new Date(s.createdAt).toLocaleDateString(undefined, { month: "short", day: "numeric", year: "numeric" });
    card.innerHTML = `
      <div class="h-left">
        <h4>${escapeHtml(s.role)}</h4>
        <span>${s.category} · ${s.difficulty} · ${date}</span>
      </div>
      <div class="h-right">
        <div class="avg">${s.averageScore !== null && s.averageScore !== undefined ? s.averageScore + "/10" : "—"}</div>
        <span>${s.questionCount} question${s.questionCount === 1 ? "" : "s"}</span>
      </div>
      <button class="delete-x" title="Delete session">✕</button>
    `;
    card.querySelector(".delete-x").addEventListener("click", async (e) => {
      e.stopPropagation();
      if (!confirm("Delete this session and all its questions?")) return;
      await fetch(`/api/sessions/${s.id}`, { method: "DELETE", headers: authHeaders() });
      loadHistory();
    });
    card.addEventListener("click", () => showSessionDetail(s.id));
    list.appendChild(card);
  });
}

async function showSessionDetail(sessionId) {
  const res = await fetch(`/api/sessions/${sessionId}`, { headers: authHeaders() });
  const session = await res.json();

  document.getElementById("history-list").classList.add("hidden");
  const detail = document.getElementById("session-detail");
  const body = document.getElementById("session-detail-body");

  const date = new Date(session.createdAt).toLocaleDateString(undefined, { month: "short", day: "numeric", year: "numeric" });
  let html = `
    <div class="card-eyebrow">${session.category} · ${session.difficulty} · ${date}</div>
    <h1 class="card-title">${escapeHtml(session.role)}</h1>
    <p class="card-sub">${session.experience} years experience</p>
  `;

  if (session.qaPairs.length === 0) {
    html += `<p class="empty-line" style="text-align:left; padding:0;">No questions answered in this session.</p>`;
  }

  session.qaPairs.forEach((qa, i) => {
    html += `
      <div class="qa-detail">
        <div class="q">Q${i + 1}. ${escapeHtml(qa.question)}</div>
        ${qa.answer ? `<div class="a">${escapeHtml(qa.answer)}</div>` : `<div class="a">No answer submitted.</div>`}
        ${qa.score !== null && qa.score !== undefined ? `<span class="score-badge ${qa.score >= 7 ? "good" : qa.score <= 4 ? "low" : ""}">${qa.score}/10</span>` : ""}
      </div>
    `;
  });

  body.innerHTML = html;
  detail.classList.remove("hidden");
}

document.getElementById("back-to-list-btn").addEventListener("click", () => {
  document.getElementById("session-detail").classList.add("hidden");
  document.getElementById("history-list").classList.remove("hidden");
});

function escapeHtml(str) {
  const div = document.createElement("div");
  div.textContent = str;
  return div.innerHTML;
}

// ==================================================================
init();