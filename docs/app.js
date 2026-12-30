const REPO_API = "https://api.github.com/repos/risumisra/vayu/releases/latest";

const els = {
  themeToggle: document.getElementById("theme-toggle"),
  iconSun: document.getElementById("icon-sun"),
  iconMoon: document.getElementById("icon-moon"),
  releaseTag: document.getElementById("release-tag"),
  downloadBtn: document.getElementById("download-btn"),
  downloadLabel: document.getElementById("download-label"),
  apkSize: document.getElementById("apk-size"),
  releaseDate: document.getElementById("release-date"),
  shaValue: document.getElementById("sha256-value"),
  copyShaBtn: document.getElementById("copy-sha"),
  copyShaLabel: document.getElementById("copy-sha-label"),
  changelog: document.getElementById("changelog")
};

let latestSha256 = "";

function applyTheme(theme) {
  document.documentElement.setAttribute("data-theme", theme);
  const isDark = theme === "dark";
  els.iconSun.hidden = !isDark;
  els.iconMoon.hidden = isDark;
  try {
    localStorage.setItem("vayu_theme", theme);
  } catch (_) {}
}

function initTheme() {
  let saved = "dark";
  try {
    const stored = localStorage.getItem("vayu_theme");
    if (stored === "light" || stored === "dark") {
      saved = stored;
    }
  } catch (_) {}
  applyTheme(saved);
  els.themeToggle.addEventListener("click", () => {
    const current = document.documentElement.getAttribute("data-theme");
    applyTheme(current === "dark" ? "light" : "dark");
  });
}

function formatBytes(bytes) {
  if (!Number.isFinite(bytes) || bytes <= 0) {
    return "Size unavailable";
  }
  const mb = bytes / (1024 * 1024);
  return mb.toFixed(1) + " MB";
}

function formatDate(iso) {
  if (!iso) {
    return "Latest release";
  }
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) {
    return "Latest release";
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

function renderInlineMarkdown(text) {
  return escapeHtml(text)
    .replace(/\*\*(.+?)\*\*/g, "<strong>$1</strong>")
    .replace(/`([^`]+)`/g, "<code>$1</code>");
}

function renderMarkdown(md) {
  if (!md || !md.trim()) {
    return '<p class="muted">No release notes provided for this build.</p>';
  }
  const lines = md.split(/\r?\n/);
  const parts = [];
  let inList = false;

  for (const rawLine of lines) {
    const line = rawLine.trim();
    if (!line) {
      if (inList) {
        parts.push("</ul>");
        inList = false;
      }
      continue;
    }
    if (line.startsWith("### ")) {
      if (inList) {
        parts.push("</ul>");
        inList = false;
      }
      parts.push("<h3>" + renderInlineMarkdown(line.slice(4)) + "</h3>");
    } else if (line.startsWith("## ")) {
      if (inList) {
        parts.push("</ul>");
        inList = false;
      }
      parts.push("<h3>" + renderInlineMarkdown(line.slice(3)) + "</h3>");
    } else if (line.startsWith("- ") || line.startsWith("* ")) {
      if (!inList) {
        parts.push("<ul>");
        inList = true;
      }
      parts.push("<li>" + renderInlineMarkdown(line.slice(2)) + "</li>");
    } else {
      if (inList) {
        parts.push("</ul>");
        inList = false;
      }
      parts.push("<p>" + renderInlineMarkdown(line) + "</p>");
    }
  }
  if (inList) {
    parts.push("</ul>");
  }
  return parts.join("");
}

function extractShaFromBody(body) {
  if (!body) {
    return "";
  }
  const match = body.match(/\b[a-fA-F0-9]{64}\b/);
  return match ? match[0].toLowerCase() : "";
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
    els.releaseTag.textContent = tag;
    els.releaseDate.textContent = formatDate(release.published_at);

    const assets = Array.isArray(release.assets) ? release.assets : [];
    const apk = assets.find((a) => /\.apk$/i.test(a.name) && /arm64/i.test(a.name))
      || assets.find((a) => /\.apk$/i.test(a.name));
    const shaAsset = assets.find((a) => /\.sha256$/i.test(a.name));

    if (apk) {
      els.downloadBtn.href = apk.browser_download_url;
      els.downloadLabel.textContent = "Download APK (" + tag + " · arm64-v8a)";
      els.apkSize.textContent = formatBytes(apk.size);
    } else {
      els.downloadBtn.href = release.html_url || "https://github.com/risumisra/vayu/releases";
      els.apkSize.textContent = "Build pending";
    }

    let sha = extractShaFromBody(release.body);
    if (!sha && shaAsset && shaAsset.browser_download_url) {
      try {
        const shaRes = await fetch(shaAsset.browser_download_url);
        if (shaRes.ok) {
          const text = (await shaRes.text()).trim();
          const m = text.match(/\b[a-fA-F0-9]{64}\b/);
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
      els.shaValue.textContent = "Checksum will appear once the release artifact is published.";
    }

    els.changelog.innerHTML = renderMarkdown(release.body || "");
  } catch (err) {
    els.releaseTag.textContent = "Build pending";
    els.apkSize.textContent = "No release published yet";
    els.shaValue.textContent = "Publish your first GitHub Actions build to populate the download link and SHA-256 checksum.";
    els.changelog.innerHTML = '<p class="muted">No published GitHub Release found at <code>risumisra/vayu</code> yet. Once the CI workflow finishes, this page updates automatically.</p>';
  }
}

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

initTheme();
fetchRelease();
