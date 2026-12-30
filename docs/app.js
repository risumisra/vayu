const REPO_API = "https://api.github.com/repos/risumisra/vayu/releases/latest";

const els = {
  pillText: document.getElementById("release-pill-text"),
  downloadBtn: document.getElementById("download-btn"),
  downloadLabel: document.getElementById("download-label"),
  metaSize: document.getElementById("meta-size"),
  metaDate: document.getElementById("meta-date"),
  shaValue: document.getElementById("sha256-value"),
  copyShaBtn: document.getElementById("copy-sha-btn"),
  copyShaLabel: document.getElementById("copy-sha-label"),
  verifyCmdText: document.getElementById("verify-cmd-text"),
  copyCmdBtn: document.getElementById("copy-cmd-btn"),
  changelog: document.getElementById("changelog-card"),
  phoneStatus: document.getElementById("phone-status"),
  phoneModeBadge: document.getElementById("phone-mode-badge"),
  phoneTicks: document.getElementById("phone-ticks"),
  deletableBubble: document.getElementById("deletable-bubble"),
  deletedBadge: document.getElementById("deleted-badge"),
  simDeleteBtn: document.getElementById("sim-delete-btn"),
  simPanicBtn: document.getElementById("sim-panic-btn"),
  phonePanicOverlay: document.getElementById("phone-panic-overlay"),
  phoneUnlockBtn: document.getElementById("phone-unlock-btn"),
  bentoModeDesc: document.getElementById("bento-mode-desc"),
  toggleTtlBtn: document.getElementById("toggle-ttl-btn"),
  ttlLabel: document.getElementById("ttl-label"),
  pinDots: document.getElementById("pin-dots"),
  pinResult: document.getElementById("pin-result"),
  btnRealPin: document.getElementById("btn-real-pin"),
  btnDecoyPin: document.getElementById("btn-decoy-pin"),
  toolPanel: document.getElementById("tool-panel")
};

let latestSha256 = "";
let latestApkName = "VAYU-full-arm64-v8a.apk";
let currentCmdMode = "termux";

function formatBytes(bytes) {
  if (!Number.isFinite(bytes) || bytes <= 0) {
    return "APK";
  }
  return (bytes / (1024 * 1024)).toFixed(1) + " MB";
}

function formatDate(iso) {
  if (!iso) {
    return "Latest";
  }
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) {
    return "Latest";
  }
  return d.toLocaleDateString("en-US", { year: "numeric", month: "short", day: "numeric" });
}

function escapeHtml(str) {
  return String(str)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

function inlineMd(text) {
  return escapeHtml(text)
    .replace(/\*\*(.+?)\*\*/g, "<strong>$1</strong>")
    .replace(/`([^`]+)`/g, "<code>$1</code>");
}

function renderMd(md) {
  if (!md || !md.trim()) {
    return '<p class="muted">No release notes provided for this build.</p>';
  }
  const out = [];
  let inList = false;
  for (const raw of md.split(/\r?\n/)) {
    const line = raw.trim();
    if (!line) {
      if (inList) {
        out.push("</ul>");
        inList = false;
      }
      continue;
    }
    if (line.startsWith("### ") || line.startsWith("## ")) {
      if (inList) {
        out.push("</ul>");
        inList = false;
      }
      out.push("<h3>" + inlineMd(line.replace(/^#{2,3}\s+/, "")) + "</h3>");
    } else if (line.startsWith("- ") || line.startsWith("* ")) {
      if (!inList) {
        out.push("<ul>");
        inList = true;
      }
      out.push("<li>" + inlineMd(line.slice(2)) + "</li>");
    } else {
      if (inList) {
        out.push("</ul>");
        inList = false;
      }
      out.push("<p>" + inlineMd(line) + "</p>");
    }
  }
  if (inList) {
    out.push("</ul>");
  }
  return out.join("");
}

function updateVerifyCmd() {
  if (currentCmdMode === "termux") {
    els.verifyCmdText.textContent = "sha256sum ~/storage/downloads/" + latestApkName;
  } else {
    els.verifyCmdText.textContent = "sha256sum ./" + latestApkName;
  }
}

async function fetchRelease() {
  try {
    const res = await fetch(REPO_API, {
      headers: { Accept: "application/vnd.github+json" }
    });
    if (!res.ok) {
      throw new Error("HTTP " + res.status);
    }
    const release = await res.json();
    const tag = release.tag_name || "Latest";
    els.pillText.textContent = tag + " · arm64-v8a";
    els.metaSize.classList.remove("shimmer-meta");
    els.metaDate.classList.remove("shimmer-meta");
    els.metaDate.textContent = formatDate(release.published_at);

    const assets = Array.isArray(release.assets) ? release.assets : [];
    const apk = assets.find((a) => /\.apk$/i.test(a.name) && /arm64/i.test(a.name))
      || assets.find((a) => /\.apk$/i.test(a.name));
    const shaAsset = assets.find((a) => /\.sha256$/i.test(a.name));

    if (apk) {
      latestApkName = apk.name;
      els.downloadBtn.href = apk.browser_download_url;
      els.downloadLabel.textContent = "Download APK (" + tag + ")";
      els.metaSize.textContent = formatBytes(apk.size);
    } else {
      els.downloadBtn.href = release.html_url || "https://github.com/risumisra/vayu/releases";
      els.metaSize.textContent = "Pending";
    }
    updateVerifyCmd();

    let sha = "";
    const bodyMatch = (release.body || "").match(/\b[a-fA-F0-9]{64}\b/);
    if (bodyMatch) {
      sha = bodyMatch[0].toLowerCase();
    } else if (shaAsset && shaAsset.browser_download_url) {
      try {
        const sr = await fetch(shaAsset.browser_download_url);
        if (sr.ok) {
          const m = (await sr.text()).match(/\b[a-fA-F0-9]{64}\b/);
          if (m) {
            sha = m[0].toLowerCase();
          }
        }
      } catch (_) {}
    }

    if (sha) {
      latestSha256 = sha;
      els.shaValue.textContent = sha;
      els.copyShaBtn.disabled = false;
    } else {
      els.shaValue.textContent = "Checksum unavailable for this release.";
    }
    els.changelog.innerHTML = renderMd(release.body || "");
  } catch (_) {
    els.pillText.textContent = "GitHub Releases";
    els.metaSize.classList.remove("shimmer-meta");
    els.metaDate.classList.remove("shimmer-meta");
    els.metaSize.textContent = "arm64-v8a";
    els.metaDate.textContent = "View releases";
    els.shaValue.textContent = "Could not reach GitHub API (rate limit or offline). Check releases directly on GitHub.";
    els.changelog.innerHTML = '<p class="muted">Release notes are temporarily unavailable. Visit <a href="https://github.com/risumisra/vayu/releases" target="_blank" rel="noopener noreferrer">GitHub Releases</a> for the latest APK and SHA-256 checksum.</p>';
  }
}

function initHeroPhone() {
  const btns = document.querySelectorAll("#hero-mode-control .seg-btn");
  btns.forEach((btn) => {
    btn.addEventListener("click", () => {
      btns.forEach((b) => b.classList.remove("active"));
      btn.classList.add("active");
      const mode = btn.dataset.mode;
      els.phoneTicks.className = "tick-wrap";
      if (mode === "normal") {
        els.phoneStatus.textContent = "Online · Normal mode";
        els.phoneModeBadge.textContent = "Normal";
      } else if (mode === "reply") {
        els.phoneStatus.textContent = "Frozen · Read on reply";
        els.phoneModeBadge.textContent = "On Reply";
        els.phoneTicks.classList.add("mode-reply");
      } else {
        els.phoneStatus.textContent = "Offline · Never marks read";
        els.phoneModeBadge.textContent = "Ghost";
        els.phoneTicks.classList.add("mode-ghost");
      }
    });
  });

  let simulatedDeleted = false;
  els.simDeleteBtn.addEventListener("click", () => {
    simulatedDeleted = !simulatedDeleted;
    els.deletableBubble.classList.toggle("is-deleted", simulatedDeleted);
    els.deletedBadge.hidden = !simulatedDeleted;
    els.simDeleteBtn.textContent = simulatedDeleted ? "Restore view" : "Delete message";
  });

  els.simPanicBtn.addEventListener("click", () => {
    els.phonePanicOverlay.hidden = !els.phonePanicOverlay.hidden;
  });
  els.phoneUnlockBtn.addEventListener("click", () => {
    els.phonePanicOverlay.hidden = true;
  });
}

function initBentoWidgets() {
  const modeDescriptions = {
    normal: "Sends read receipts normally when you open a chat.",
    reply: "Hides read state until you explicitly reply in that conversation.",
    ghost: "Drops readHistory packets permanently, even after replying."
  };
  const segBtns = document.querySelectorAll("#bento-mode-seg button");
  segBtns.forEach((btn) => {
    btn.addEventListener("click", () => {
      segBtns.forEach((b) => {
        b.classList.remove("active");
        b.setAttribute("aria-selected", "false");
      });
      btn.classList.add("active");
      btn.setAttribute("aria-selected", "true");
      els.bentoModeDesc.textContent = modeDescriptions[btn.dataset.bmode];
    });
  });

  let ttlOn = true;
  els.toggleTtlBtn.addEventListener("click", () => {
    ttlOn = !ttlOn;
    els.ttlLabel.textContent = "TTL media saved locally: " + (ttlOn ? "ON" : "OFF");
  });

  els.btnRealPin.addEventListener("click", () => {
    els.pinDots.className = "pin-dots filled";
    els.pinResult.textContent = "Verified — opens protected chat";
  });
  els.btnDecoyPin.addEventListener("click", () => {
    els.pinDots.className = "pin-dots decoy";
    els.pinResult.textContent = "Decoy matched — opens empty scratchpad view";
  });

  const toolViews = {
    notes: '<strong>Profile note · Local SQLite</strong><p class="muted" style="margin:6px 0 0;">Prefers async updates before noon. Never leaves your device.</p>',
    guard: '<strong>Confirm before sending media?</strong><p class="muted" style="margin:6px 0 0;">Brief 1-second confirmation bar prevents accidental forwards to guarded groups.</p>',
    ai: '<strong>Unread highlights (BYOK)</strong><ul style="margin:6px 0 0;padding-left:18px;font-size:12.5px;"><li>Build target moved to full arm64-v8a</li><li>Review Friday test checklist</li><li>SHA-256 sidecar verified</li></ul>',
    stats: '<div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:6px;"><strong>Avg reply time: 14m</strong><span class="mono muted" style="font-size:11px;">Peak 21:00</span></div><svg width="100%" height="38" viewBox="0 0 260 38" fill="none" aria-label="Reply activity sparkline"><polyline points="4,30 38,24 72,27 108,14 142,19 178,9 214,16 254,6" stroke="#0284C7" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/></svg>'
  };
  const renderTool = (key) => {
    els.toolPanel.innerHTML = toolViews[key] || toolViews.notes;
  };
  renderTool("notes");

  const toolBtns = document.querySelectorAll(".tool-tab");
  toolBtns.forEach((btn) => {
    btn.addEventListener("click", () => {
      toolBtns.forEach((b) => {
        b.classList.remove("active");
        b.setAttribute("aria-selected", "false");
      });
      btn.classList.add("active");
      btn.setAttribute("aria-selected", "true");
      renderTool(btn.dataset.tool);
    });
  });
}

function initVerifyControls() {
  els.copyShaBtn.addEventListener("click", async () => {
    if (!latestSha256) {
      return;
    }
    try {
      await navigator.clipboard.writeText(latestSha256);
      els.copyShaLabel.textContent = "Copied";
      setTimeout(() => {
        els.copyShaLabel.textContent = "Copy SHA-256";
      }, 1800);
    } catch (_) {}
  });

  const cmdTabs = document.querySelectorAll(".cmd-tab");
  cmdTabs.forEach((tab) => {
    tab.addEventListener("click", () => {
      cmdTabs.forEach((t) => t.classList.remove("active"));
      tab.classList.add("active");
      currentCmdMode = tab.dataset.cmd;
      updateVerifyCmd();
    });
  });

  els.copyCmdBtn.addEventListener("click", async () => {
    try {
      await navigator.clipboard.writeText(els.verifyCmdText.textContent);
      els.copyCmdBtn.textContent = "Copied";
      setTimeout(() => {
        els.copyCmdBtn.textContent = "Copy";
      }, 1800);
    } catch (_) {}
  });
}

function initReveals() {
  const nodes = document.querySelectorAll(".reveal");
  if (!("IntersectionObserver" in window)) {
    nodes.forEach((n) => n.classList.add("in-view"));
    return;
  }
  const obs = new IntersectionObserver((entries) => {
    for (const entry of entries) {
      if (entry.isIntersecting) {
        entry.target.classList.add("in-view");
        obs.unobserve(entry.target);
      }
    }
  }, { threshold: 0.12 });
  nodes.forEach((n) => obs.observe(n));
}

initHeroPhone();
initBentoWidgets();
initVerifyControls();
initReveals();
fetchRelease();
