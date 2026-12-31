(function () {
  var API_URL = "https://api.github.com/repos/risumisra/vayu/releases/latest";
  var FALLBACK_URL = "https://github.com/risumisra/vayu/releases/latest";

  var releaseMeta = document.getElementById("release-meta");
  var downloadBtn = document.getElementById("download-btn");
  var downloadLabel = document.getElementById("download-label");
  var apkNote = document.getElementById("apk-note");
  var shaText = document.getElementById("sha256-text");
  var copyBtn = document.getElementById("copy-sha-btn");
  var currentSha = "";

  function formatMb(bytes) {
    if (!Number.isFinite(bytes) || bytes <= 0) {
      return "";
    }
    return (bytes / (1024 * 1024)).toFixed(1) + " MB";
  }

  function cleanVersion(tag) {
    if (!tag) {
      return "03.02.48";
    }
    return tag.replace(/^v/i, "").split("-")[0] || "03.02.48";
  }

  if (copyBtn) {
    copyBtn.addEventListener("click", function () {
      if (!currentSha || !navigator.clipboard) {
        return;
      }
      navigator.clipboard.writeText(currentSha).then(function () {
        copyBtn.textContent = "Copied";
        setTimeout(function () {
          copyBtn.textContent = "Copy";
        }, 1600);
      }).catch(function () {});
    });
  }

  fetch(API_URL, { headers: { Accept: "application/vnd.github+json" } })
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

      var sizeLabel = apk ? formatMb(apk.size) : "";
      if (releaseMeta) {
        releaseMeta.textContent = "v" + ver + (sizeLabel ? " \u00B7 " + sizeLabel : "") + " \u00B7 Android 7.0+";
      }
      if (downloadBtn) {
        downloadBtn.href = (apk && apk.browser_download_url) ? apk.browser_download_url : (release.html_url || FALLBACK_URL);
      }
      if (downloadLabel) {
        downloadLabel.textContent = "Download Vayu " + ver;
      }
      if (apkNote) {
        apkNote.textContent = "Version " + ver + (sizeLabel ? " \u00B7 " + sizeLabel : "") + " \u00B7 Free and open source";
      }

      var match = (release.body || "").match(/\b[a-fA-F0-9]{64}\b/);
      if (match) {
        currentSha = match[0].toLowerCase();
        if (shaText) {
          shaText.textContent = currentSha;
        }
        if (copyBtn) {
          copyBtn.disabled = false;
        }
      } else if (shaAsset && shaAsset.browser_download_url) {
        fetch(shaAsset.browser_download_url)
          .then(function (r) { return r.ok ? r.text() : ""; })
          .then(function (txt) {
            var m = txt.match(/\b[a-fA-F0-9]{64}\b/);
            if (m) {
              currentSha = m[0].toLowerCase();
              if (shaText) {
                shaText.textContent = currentSha;
              }
              if (copyBtn) {
                copyBtn.disabled = false;
              }
            }
          })
          .catch(function () {});
      }
    })
    .catch(function () {
      if (downloadBtn) {
        downloadBtn.href = FALLBACK_URL;
      }
    });
})();
