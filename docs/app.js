(function () {
  var REPO_API = "https://api.github.com/repos/risumisra/vayu/releases/latest";
  var FALLBACK_URL = "https://github.com/risumisra/vayu/releases/latest";

  var navToggle = document.getElementById("nav-toggle");
  var mobileMenu = document.getElementById("mobile-menu");
  var versionBadge = document.getElementById("version-badge");
  var downloadBtn = document.getElementById("hero-download-btn");
  var downloadLabel = document.getElementById("hero-download-label");
  var heroMeta = document.getElementById("hero-meta");
  var shaValue = document.getElementById("sha256-value");
  var copyBtn = document.getElementById("copy-sha-btn");
  var latestSha = "";

  if (navToggle && mobileMenu) {
    navToggle.addEventListener("click", function () {
      var open = mobileMenu.classList.toggle("is-open");
      navToggle.setAttribute("aria-expanded", open ? "true" : "false");
    });
    var links = mobileMenu.querySelectorAll("a");
    for (var i = 0; i < links.length; i++) {
      links[i].addEventListener("click", function () {
        mobileMenu.classList.remove("is-open");
        navToggle.setAttribute("aria-expanded", "false");
      });
    }
  }

  if (copyBtn) {
    copyBtn.addEventListener("click", function () {
      if (!latestSha || !navigator.clipboard) {
        return;
      }
      navigator.clipboard.writeText(latestSha).then(function () {
        copyBtn.textContent = "Copied";
        setTimeout(function () {
          copyBtn.textContent = "Copy";
        }, 1600);
      }).catch(function () {});
    });
  }

  function cleanVersion(tag) {
    if (!tag) {
      return "03.02.48";
    }
    return tag.replace(/^v/i, "").split("-")[0] || "03.02.48";
  }

  function formatMb(bytes) {
    if (!Number.isFinite(bytes) || bytes <= 0) {
      return "77.8 MB";
    }
    return (bytes / (1024 * 1024)).toFixed(1) + " MB";
  }

  function setSha(hex) {
    latestSha = hex.toLowerCase();
    if (shaValue) {
      shaValue.textContent = latestSha;
    }
    if (copyBtn) {
      copyBtn.disabled = false;
    }
  }

  fetch(REPO_API, { headers: { Accept: "application/vnd.github+json" } })
    .then(function (res) {
      if (!res.ok) {
        throw new Error("HTTP " + res.status);
      }
      return res.json();
    })
    .then(function (release) {
      var ver = cleanVersion(release.tag_name);
      var assets = Array.isArray(release.assets) ? release.assets : [];
      var apk = assets.find(function (a) {
        return /\.apk$/i.test(a.name) && /arm64/i.test(a.name);
      }) || assets.find(function (a) {
        return /\.apk$/i.test(a.name);
      });
      var shaAsset = assets.find(function (a) {
        return /\.sha256$/i.test(a.name);
      });
      var apkUrl = (apk && apk.browser_download_url) ? apk.browser_download_url : (release.html_url || FALLBACK_URL);
      var sizeLabel = apk ? formatMb(apk.size) : "77.8 MB";

      if (downloadBtn) {
        downloadBtn.href = apkUrl;
      }
      if (downloadLabel) {
        downloadLabel.textContent = "Download Vayu " + ver;
      }
      if (versionBadge) {
        versionBadge.textContent = "v" + ver + " \u00B7 Android";
      }
      if (heroMeta) {
        heroMeta.textContent = sizeLabel + " \u00B7 arm64-v8a \u00B7 Android 7.0+ \u00B7 Installs alongside official Telegram";
      }

      var match = (release.body || "").match(/\b[a-fA-F0-9]{64}\b/);
      if (match) {
        setSha(match[0]);
      } else if (shaAsset && shaAsset.browser_download_url) {
        fetch(shaAsset.browser_download_url)
          .then(function (r) { return r.ok ? r.text() : ""; })
          .then(function (txt) {
            var m = txt.match(/\b[a-fA-F0-9]{64}\b/);
            if (m) {
              setSha(m[0]);
            }
          })
          .catch(function () {});
      }
    })
    .catch(function () {
      if (shaValue) {
        shaValue.textContent = "Visit GitHub Releases to verify the latest SHA-256 checksum.";
      }
    });
})();
