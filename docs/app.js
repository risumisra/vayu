(function () {
  var REPO_API = "https://api.github.com/repos/risumisra/vayu/releases/latest";
  var FALLBACK_URL = "https://github.com/risumisra/vayu/releases/latest";
  var reducedMotion = window.matchMedia && window.matchMedia("(prefers-reduced-motion: reduce)").matches;
  var isFinePointer = window.matchMedia && window.matchMedia("(pointer: fine)").matches;

  var els = {
    cursorCanvas: document.getElementById("cursor-canvas"),
    topbar: document.getElementById("topbar"),
    scrollFill: document.getElementById("scroll-rail-fill"),
    skyCanvas: document.getElementById("sky-canvas"),
    navDownload: document.getElementById("nav-download-btn"),
    installDownload: document.getElementById("install-download-btn"),
    installLabel: document.getElementById("install-download-label"),
    navVersion: document.getElementById("nav-version"),
    menuVersion: document.getElementById("menu-version"),
    heroTitle: document.getElementById("hero-release-title"),
    heroMeta: document.getElementById("hero-release-meta"),
    shaValue: document.getElementById("sha256-value"),
    copyShaBtn: document.getElementById("copy-sha-btn"),
    menuOpenBtn: document.getElementById("menu-open-btn"),
    menuCloseBtn: document.getElementById("menu-close-btn"),
    menuOverlay: document.getElementById("menu-overlay"),
    subviewInbox: document.getElementById("subview-inbox"),
    subviewThread: document.getElementById("subview-thread"),
    subviewSettingsHome: document.getElementById("subview-settings-home"),
    subviewVayuPrefs: document.getElementById("subview-vayu-prefs"),
    btnChatBack: document.getElementById("btn-chat-back"),
    btnOpenVayuPrefs: document.getElementById("btn-open-vayu-prefs"),
    btnPrefsBack: document.getElementById("btn-prefs-back"),
    btnProfileToSettings: document.getElementById("btn-profile-to-settings"),
    phoneAvatar: document.getElementById("phone-avatar"),
    phoneName: document.getElementById("phone-name"),
    phoneSub: document.getElementById("phone-sub"),
    phoneTicks: document.getElementById("phone-ticks"),
    phoneTargetBubble: document.getElementById("phone-target-bubble"),
    phoneSavedTag: document.getElementById("phone-saved-tag"),
    phoneReactions: document.getElementById("phone-reactions"),
    inlineCustomBadge: document.getElementById("inline-custom-badge"),
    reactTag: document.getElementById("react-tag"),
    inboxStealthChip: document.getElementById("inbox-stealth-chip"),
    dockUnreadBadge: document.getElementById("dock-unread-badge"),
    profileStatusTxt: document.getElementById("profile-status-txt"),
    realChatList: document.getElementById("real-chat-list"),
    decoyChatList: document.getElementById("decoy-chat-list"),
    lockVeil: document.getElementById("phone-lock-veil"),
    channelVerPreview: document.getElementById("channel-ver-preview"),
    prefVersionLabel: document.getElementById("pref-version-label"),
    phoneDock: document.getElementById("phone-dock"),
    phoneDockFade: document.getElementById("phone-dock-fade"),
    dockIndicator: document.getElementById("dock-indicator"),
    btnCycleStealth: document.getElementById("btn-cycle-stealth"),
    stealthBtnLabel: document.getElementById("stealth-btn-label"),
    btnToggleDelete: document.getElementById("btn-toggle-delete"),
    deleteBtnLabel: document.getElementById("delete-btn-label"),
    btnToggleDecoy: document.getElementById("btn-toggle-decoy"),
    decoyBtnLabel: document.getElementById("decoy-btn-label"),
    btnCycleDock: document.getElementById("btn-cycle-dock"),
    dockBtnLabel: document.getElementById("dock-btn-label"),
    swStayOffline: document.getElementById("sw-stay-offline"),
    swReadNoTick: document.getElementById("sw-read-no-tick"),
    swLockDecoy: document.getElementById("sw-lock-decoy"),
    swCustomEmojis: document.getElementById("sw-custom-emojis"),
    swSaveDeleted: document.getElementById("sw-save-deleted"),
    swFloatingNav: document.getElementById("sw-floating-nav")
  };

  var latestSha = "";

  function initCursorGalaxy() {
    var canvas = els.cursorCanvas;
    if (!canvas || !canvas.getContext || reducedMotion || !isFinePointer) {
      if (canvas) {
        canvas.style.display = "none";
      }
      return;
    }
    var ctx = canvas.getContext("2d");
    var dpr = Math.min(window.devicePixelRatio || 1, 1.5);
    var width = 0;
    var height = 0;
    var particles = [];
    var ripples = [];
    var lastX = -999;
    var lastY = -999;
    var rafId = null;

    function resize() {
      width = window.innerWidth;
      height = window.innerHeight;
      canvas.width = Math.max(1, Math.floor(width * dpr));
      canvas.height = Math.max(1, Math.floor(height * dpr));
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    }

    function isDarkZone(clientY) {
      var hero = document.querySelector(".hero");
      var footer = document.querySelector(".footer");
      if (hero) {
        var hr = hero.getBoundingClientRect();
        if (clientY >= hr.top && clientY <= hr.bottom) {
          return true;
        }
      }
      if (footer) {
        var fr = footer.getBoundingClientRect();
        if (clientY >= fr.top && clientY <= fr.bottom) {
          return true;
        }
      }
      return false;
    }

    function startLoop() {
      if (rafId === null) {
        rafId = requestAnimationFrame(step);
      }
    }

    function spawnBurst(x, y, count) {
      var dark = isDarkZone(y);
      for (var i = 0; i < count; i++) {
        if (particles.length >= 42) {
          particles.shift();
        }
        var angle = Math.random() * Math.PI * 2;
        var speed = 0.25 + Math.random() * 0.85;
        particles.push({
          x: x + (Math.random() - 0.5) * 6,
          y: y + (Math.random() - 0.5) * 6,
          vx: Math.cos(angle) * speed,
          vy: Math.sin(angle) * speed,
          r: 1 + Math.random() * 1.5,
          life: 1,
          decay: 0.018 + Math.random() * 0.016,
          dark: dark
        });
      }
      startLoop();
    }

    function step() {
      ctx.clearRect(0, 0, width, height);
      var i;
      var j;

      for (i = particles.length - 1; i >= 0; i--) {
        var p = particles[i];
        p.x += p.vx;
        p.y += p.vy;
        p.vx *= 0.985;
        p.vy *= 0.985;
        p.life -= p.decay;
        if (p.life <= 0) {
          particles.splice(i, 1);
          continue;
        }
        var col = p.dark ? "220,228,222" : "17,20,24";
        ctx.fillStyle = "rgba(" + col + "," + (p.life * 0.65).toFixed(3) + ")";
        ctx.beginPath();
        ctx.arc(p.x, p.y, p.r, 0, Math.PI * 2);
        ctx.fill();
      }

      for (i = 0; i < particles.length; i++) {
        var a = particles[i];
        for (j = i + 1; j < particles.length; j++) {
          var b = particles[j];
          var dx = a.x - b.x;
          var dy = a.y - b.y;
          var d2 = dx * dx + dy * dy;
          if (d2 < 3600) {
            var lineAlpha = (1 - d2 / 3600) * Math.min(a.life, b.life) * 0.24;
            var lc = a.dark ? "220,228,222" : "17,20,24";
            ctx.strokeStyle = "rgba(" + lc + "," + lineAlpha.toFixed(3) + ")";
            ctx.lineWidth = 0.8;
            ctx.beginPath();
            ctx.moveTo(a.x, a.y);
            ctx.lineTo(b.x, b.y);
            ctx.stroke();
          }
        }
      }

      for (i = ripples.length - 1; i >= 0; i--) {
        var rp = ripples[i];
        rp.r += 2.2;
        rp.alpha -= 0.028;
        if (rp.alpha <= 0) {
          ripples.splice(i, 1);
          continue;
        }
        var rc = rp.dark ? "220,228,222" : "17,20,24";
        ctx.strokeStyle = "rgba(" + rc + "," + rp.alpha.toFixed(3) + ")";
        ctx.lineWidth = 1.2;
        ctx.beginPath();
        ctx.arc(rp.x, rp.y, rp.r, 0, Math.PI * 2);
        ctx.stroke();
      }

      if (particles.length > 0 || ripples.length > 0) {
        rafId = requestAnimationFrame(step);
      } else {
        rafId = null;
      }
    }

    resize();
    window.addEventListener("resize", resize, { passive: true });
    window.addEventListener("mousemove", function (e) {
      var dist = Math.hypot(e.clientX - lastX, e.clientY - lastY);
      if (dist > 14) {
        lastX = e.clientX;
        lastY = e.clientY;
        spawnBurst(e.clientX, e.clientY, 1);
      }
    }, { passive: true });

    window.addEventListener("mousedown", function (e) {
      var dark = isDarkZone(e.clientY);
      if (ripples.length >= 6) {
        ripples.shift();
      }
      ripples.push({ x: e.clientX, y: e.clientY, r: 6, alpha: 0.42, dark: dark });
      spawnBurst(e.clientX, e.clientY, 6);
    }, { passive: true });
  }

  function initSkyCanvas() {
    var canvas = els.skyCanvas;
    if (!canvas || !canvas.getContext) {
      return;
    }
    var ctx = canvas.getContext("2d");
    var width = 0;
    var height = 0;
    var dpr = Math.min(window.devicePixelRatio || 1, 1.5);
    var targetPx = 0;
    var targetPy = 0;
    var currentPx = 0;
    var currentPy = 0;
    var clouds = [];
    var streaks = [];
    var i;

    for (i = 0; i < 10; i++) {
      clouds.push({
        x: Math.random(),
        y: 0.16 + Math.random() * 0.72,
        rx: 0.24 + Math.random() * 0.22,
        ry: 0.08 + Math.random() * 0.09,
        speed: 0.004 + Math.random() * 0.008,
        alpha: 0.07 + Math.random() * 0.1,
        warm: i % 3 === 0
      });
    }

    for (i = 0; i < 18; i++) {
      streaks.push({
        x: Math.random(),
        y: 0.08 + Math.random() * 0.84,
        len: 0.06 + Math.random() * 0.11,
        speed: 0.014 + Math.random() * 0.022,
        alpha: 0.025 + Math.random() * 0.04
      });
    }

    function resize() {
      width = canvas.clientWidth || window.innerWidth;
      height = canvas.clientHeight || window.innerHeight;
      canvas.width = Math.max(1, Math.floor(width * dpr));
      canvas.height = Math.max(1, Math.floor(height * dpr));
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    }

    resize();
    window.addEventListener("resize", resize, { passive: true });

    if (!reducedMotion) {
      window.addEventListener("mousemove", function (e) {
        var nx = (e.clientX / Math.max(1, window.innerWidth)) * 2 - 1;
        var ny = (e.clientY / Math.max(1, window.innerHeight)) * 2 - 1;
        targetPx = nx * 12;
        targetPy = ny * 12;
      }, { passive: true });
    }

    var lastTime = performance.now();

    function drawFrame(now) {
      var dt = Math.min(0.05, Math.max(0.001, (now - lastTime) / 1000));
      lastTime = now;

      currentPx += (targetPx - currentPx) * 0.06;
      currentPy += (targetPy - currentPy) * 0.06;

      var bg = ctx.createLinearGradient(0, 0, 0, height);
      bg.addColorStop(0, "#12171D");
      bg.addColorStop(0.46, "#1E2630");
      bg.addColorStop(0.78, "#2B343E");
      bg.addColorStop(1, "#5C5855");
      ctx.fillStyle = bg;
      ctx.fillRect(0, 0, width, height);

      var glow = ctx.createRadialGradient(
        width * 0.52 + currentPx * 0.8,
        height * 0.86 + currentPy * 0.4,
        10,
        width * 0.52,
        height * 0.86,
        Math.max(width, height) * 0.55
      );
      glow.addColorStop(0, "rgba(182, 168, 158, 0.22)");
      glow.addColorStop(0.55, "rgba(106, 100, 96, 0.12)");
      glow.addColorStop(1, "rgba(18, 23, 29, 0)");
      ctx.fillStyle = glow;
      ctx.fillRect(0, 0, width, height);

      for (var c = 0; c < clouds.length; c++) {
        var cl = clouds[c];
        if (!reducedMotion) {
          cl.x += cl.speed * dt;
          if (cl.x - cl.rx > 1.2) {
            cl.x = -cl.rx - 0.15;
          }
        }
        var cx = cl.x * width + currentPx * (0.4 + c * 0.06);
        var cy = cl.y * height + currentPy * (0.3 + c * 0.05);
        var rad = Math.max(width * cl.rx, height * cl.ry);
        ctx.save();
        ctx.translate(cx, cy);
        ctx.scale(1, (height * cl.ry) / Math.max(1, rad));
        var g = ctx.createRadialGradient(0, 0, 0, 0, 0, rad);
        if (cl.warm) {
          g.addColorStop(0, "rgba(196, 186, 176, " + cl.alpha.toFixed(3) + ")");
          g.addColorStop(0.5, "rgba(106, 100, 96, " + (cl.alpha * 0.45).toFixed(3) + ")");
          g.addColorStop(1, "rgba(18, 23, 29, 0)");
        } else {
          g.addColorStop(0, "rgba(180, 194, 200, " + cl.alpha.toFixed(3) + ")");
          g.addColorStop(0.55, "rgba(43, 52, 62, " + (cl.alpha * 0.5).toFixed(3) + ")");
          g.addColorStop(1, "rgba(18, 23, 29, 0)");
        }
        ctx.fillStyle = g;
        ctx.beginPath();
        ctx.arc(0, 0, rad, 0, Math.PI * 2);
        ctx.fill();
        ctx.restore();
      }

      ctx.lineWidth = 1;
      for (var s = 0; s < streaks.length; s++) {
        var st = streaks[s];
        if (!reducedMotion) {
          st.x += st.speed * dt;
          if (st.x > 1.2) {
            st.x = -st.len - 0.1;
          }
        }
        var sx = st.x * width + currentPx * 0.6;
        var sy = st.y * height + currentPy * 0.4;
        var sl = st.len * width;
        var sg = ctx.createLinearGradient(sx, sy, sx + sl, sy);
        sg.addColorStop(0, "rgba(220, 228, 222, 0)");
        sg.addColorStop(0.5, "rgba(220, 228, 222, " + st.alpha.toFixed(3) + ")");
        sg.addColorStop(1, "rgba(220, 228, 222, 0)");
        ctx.strokeStyle = sg;
        ctx.beginPath();
        ctx.moveTo(sx, sy);
        ctx.lineTo(sx + sl, sy);
        ctx.stroke();
      }

      if (!reducedMotion) {
        requestAnimationFrame(drawFrame);
      }
    }

    drawFrame(lastTime);
  }

  function initScrollChrome() {
    var ticking = false;
    function update() {
      ticking = false;
      var y = window.scrollY || window.pageYOffset || 0;
      if (els.topbar) {
        els.topbar.classList.toggle("is-scrolled", y > 28);
      }
      if (els.scrollFill) {
        var max = Math.max(1, document.documentElement.scrollHeight - window.innerHeight);
        var ratio = Math.max(0.06, Math.min(1, y / max));
        els.scrollFill.style.transform = "scaleY(" + ratio.toFixed(4) + ")";
      }
    }
    window.addEventListener("scroll", function () {
      if (!ticking) {
        ticking = true;
        requestAnimationFrame(update);
      }
    }, { passive: true });
    update();
  }

  function initMenu() {
    if (!els.menuOpenBtn || !els.menuOverlay) {
      return;
    }
    function setOpen(open) {
      els.menuOverlay.classList.toggle("is-open", open);
      els.menuOverlay.setAttribute("aria-hidden", open ? "false" : "true");
      els.menuOpenBtn.setAttribute("aria-expanded", open ? "true" : "false");
      document.body.style.overflow = open ? "hidden" : "";
    }
    els.menuOpenBtn.addEventListener("click", function () { setOpen(true); });
    if (els.menuCloseBtn) {
      els.menuCloseBtn.addEventListener("click", function () { setOpen(false); });
    }
    var links = els.menuOverlay.querySelectorAll("[data-menu-link]");
    for (var i = 0; i < links.length; i++) {
      links[i].addEventListener("click", function () { setOpen(false); });
    }
    window.addEventListener("keydown", function (e) {
      if (e.key === "Escape" && els.menuOverlay.classList.contains("is-open")) {
        setOpen(false);
      }
    });
  }

  function initInteractiveStage() {
    var dockKeys = ["chats", "contacts", "settings", "profile"];
    var dockNames = ["Chats", "Contacts", "Settings", "Profile"];

    var state = {
      dockIdx: 0,
      inThread: false,
      inVayuPrefs: false,
      stayOffline: false,
      readWithoutTick: false,
      isDeleted: false,
      isDecoy: false,
      customEmojis: true,
      floatingNav: true
    };

    var pins = document.querySelectorAll(".pin[data-pin]");
    var cards = document.querySelectorAll(".hotspot-card[data-hotspot]");
    var mTabs = document.querySelectorAll(".m-hs-tab[data-m-tab]");
    var dockTabs = document.querySelectorAll(".dock-tab[data-dock-idx]");
    var phoneViews = document.querySelectorAll(".phone-view[data-view]");
    var chatRows = document.querySelectorAll(".chat-row[data-open-chat]");
    var reactPills = document.querySelectorAll(".react-pill[data-react]");
    var presenceLabels = document.querySelectorAll("[data-presence='online']");
    var decoyTimer = null;

    function setActiveHotspot(key) {
      var i;
      for (i = 0; i < pins.length; i++) {
        pins[i].classList.toggle("is-active", pins[i].getAttribute("data-pin") === key);
      }
      for (i = 0; i < cards.length; i++) {
        cards[i].classList.toggle("is-active", cards[i].getAttribute("data-hotspot") === key);
      }
      for (i = 0; i < mTabs.length; i++) {
        mTabs[i].classList.toggle("is-active", mTabs[i].getAttribute("data-m-tab") === key);
      }
    }

    function setSwitch(el, on) {
      if (el) {
        el.setAttribute("aria-checked", on ? "true" : "false");
      }
    }

    function applyViews() {
      var activeKey = dockKeys[state.dockIdx];
      var i;
      for (i = 0; i < phoneViews.length; i++) {
        var isMatch = phoneViews[i].getAttribute("data-view") === activeKey;
        phoneViews[i].classList.toggle("is-active", isMatch);
        phoneViews[i].setAttribute("aria-hidden", isMatch ? "false" : "true");
      }
      if (els.dockIndicator) {
        els.dockIndicator.style.transform = "translateX(" + (state.dockIdx * 100) + "%)";
      }
      for (i = 0; i < dockTabs.length; i++) {
        var activeTab = i === state.dockIdx;
        dockTabs[i].classList.toggle("is-active", activeTab);
        dockTabs[i].setAttribute("aria-selected", activeTab ? "true" : "false");
      }
      if (els.dockBtnLabel) {
        els.dockBtnLabel.textContent = "Tab: " + dockNames[state.dockIdx];
      }
      if (els.subviewInbox && els.subviewThread) {
        els.subviewInbox.classList.toggle("is-active", !state.inThread);
        els.subviewInbox.setAttribute("aria-hidden", state.inThread ? "true" : "false");
        els.subviewThread.classList.toggle("is-active", state.inThread);
        els.subviewThread.setAttribute("aria-hidden", state.inThread ? "false" : "true");
      }
      if (els.subviewSettingsHome && els.subviewVayuPrefs) {
        els.subviewSettingsHome.classList.toggle("is-active", !state.inVayuPrefs);
        els.subviewSettingsHome.setAttribute("aria-hidden", state.inVayuPrefs ? "true" : "false");
        els.subviewVayuPrefs.classList.toggle("is-active", state.inVayuPrefs);
        els.subviewVayuPrefs.setAttribute("aria-hidden", state.inVayuPrefs ? "false" : "true");
      }
      if (els.phoneDock) {
        var hideDock = state.dockIdx === 0 && state.inThread;
        els.phoneDock.classList.toggle("is-flat", !state.floatingNav);
        els.phoneDock.classList.toggle("is-hidden", hideDock);
        if (els.phoneDockFade) {
          els.phoneDockFade.classList.toggle("is-hidden", hideDock || !state.floatingNav);
        }
      }
    }

    function applyStealth() {
      var modeLabel = "Normal";
      var statusText = "last seen at 12:31:50 PM";
      var tickCls = "p-ticks";
      if (state.stayOffline) {
        modeLabel = "Offline";
        statusText = "offline after send";
        tickCls = "p-ticks mode-ghost";
      } else if (state.readWithoutTick) {
        modeLabel = "No Ticks";
        statusText = "read without ticks";
        tickCls = "p-ticks mode-reply";
      }
      if (els.phoneTicks) {
        els.phoneTicks.className = tickCls;
      }
      if (els.phoneSub) {
        els.phoneSub.textContent = statusText;
      }
      if (els.stealthBtnLabel) {
        els.stealthBtnLabel.textContent = "Mode: " + modeLabel;
      }
      if (els.inboxStealthChip) {
        els.inboxStealthChip.hidden = !state.stayOffline && !state.readWithoutTick;
        els.inboxStealthChip.textContent = state.stayOffline ? "Offline" : "No Ticks";
      }
      if (els.profileStatusTxt) {
        els.profileStatusTxt.textContent = state.stayOffline ? "offline" : "online";
      }
      for (var i = 0; i < presenceLabels.length; i++) {
        presenceLabels[i].textContent = state.stayOffline ? "offline" : (i === 1 ? "online" : "last seen at 2:39:23 PM");
      }
      setSwitch(els.swStayOffline, state.stayOffline);
      setSwitch(els.swReadNoTick, state.readWithoutTick);
    }

    function applyDelete() {
      if (els.phoneTargetBubble) {
        els.phoneTargetBubble.classList.toggle("is-deleted", state.isDeleted);
      }
      if (els.phoneSavedTag) {
        els.phoneSavedTag.hidden = !state.isDeleted;
      }
      if (els.deleteBtnLabel) {
        els.deleteBtnLabel.textContent = state.isDeleted ? "Restore Message" : "Simulate Delete";
      }
      setSwitch(els.swSaveDeleted, state.isDeleted);
    }

    function applyCustomEmojis() {
      if (els.phoneReactions) {
        els.phoneReactions.classList.toggle("is-plain", !state.customEmojis);
      }
      if (els.inlineCustomBadge) {
        els.inlineCustomBadge.classList.toggle("is-plain", !state.customEmojis);
      }
      if (els.reactTag) {
        els.reactTag.textContent = state.customEmojis ? "Custom" : "Standard";
      }
      setSwitch(els.swCustomEmojis, state.customEmojis);
    }

    function applyDecoy(animateVeil) {
      if (els.decoyBtnLabel) {
        els.decoyBtnLabel.textContent = state.isDecoy ? "Back to Real Inbox" : "Switch to Decoy";
      }
      setSwitch(els.swLockDecoy, state.isDecoy);
      if (decoyTimer) {
        clearTimeout(decoyTimer);
        decoyTimer = null;
      }
      var swap = function () {
        if (els.realChatList) { els.realChatList.hidden = state.isDecoy; }
        if (els.decoyChatList) { els.decoyChatList.hidden = !state.isDecoy; }
        if (els.dockUnreadBadge) { els.dockUnreadBadge.hidden = state.isDecoy; }
      };
      if (animateVeil && els.lockVeil && !reducedMotion) {
        els.lockVeil.classList.add("is-active");
        decoyTimer = setTimeout(function () {
          swap();
          els.lockVeil.classList.remove("is-active");
        }, 180);
      } else {
        swap();
        if (els.lockVeil) { els.lockVeil.classList.remove("is-active"); }
      }
    }

    function openChatView(name, initials, cls) {
      if (els.phoneName && name) { els.phoneName.textContent = name; }
      if (els.phoneAvatar && initials) {
        els.phoneAvatar.textContent = initials;
        els.phoneAvatar.className = "sq-avatar-sm " + (cls || "av-steel");
      }
      state.dockIdx = 0;
      state.inThread = true;
      applyViews();
    }

    var j;
    for (j = 0; j < pins.length; j++) {
      pins[j].addEventListener("click", function () {
        setActiveHotspot(this.getAttribute("data-pin"));
      });
    }
    for (j = 0; j < mTabs.length; j++) {
      mTabs[j].addEventListener("click", function () {
        setActiveHotspot(this.getAttribute("data-m-tab"));
      });
    }
    for (j = 0; j < dockTabs.length; j++) {
      dockTabs[j].addEventListener("click", function () {
        var nextIdx = Number(this.getAttribute("data-dock-idx")) || 0;
        if (nextIdx === 0 && state.dockIdx === 0 && state.inThread) {
          state.inThread = false;
        } else if (nextIdx === 2 && state.dockIdx === 2 && state.inVayuPrefs) {
          state.inVayuPrefs = false;
        } else {
          state.dockIdx = nextIdx;
        }
        setActiveHotspot("dock");
        applyViews();
      });
    }
    for (j = 0; j < chatRows.length; j++) {
      chatRows[j].addEventListener("click", function () {
        openChatView(
          this.getAttribute("data-open-chat"),
          this.getAttribute("data-open-initials"),
          this.getAttribute("data-open-cls")
        );
      });
    }
    for (j = 0; j < reactPills.length; j++) {
      reactPills[j].addEventListener("click", function () {
        var active = this.classList.toggle("is-active");
        var cnt = this.querySelector(".react-count");
        if (cnt) {
          var v = Number(cnt.textContent) || 0;
          cnt.textContent = String(Math.max(0, active ? v + 1 : v - 1));
        }
      });
    }

    if (els.btnChatBack) {
      els.btnChatBack.addEventListener("click", function () {
        state.inThread = false;
        applyViews();
      });
    }
    if (els.btnOpenVayuPrefs) {
      els.btnOpenVayuPrefs.addEventListener("click", function () {
        state.inVayuPrefs = true;
        applyViews();
      });
    }
    if (els.btnPrefsBack) {
      els.btnPrefsBack.addEventListener("click", function () {
        state.inVayuPrefs = false;
        applyViews();
      });
    }
    if (els.btnProfileToSettings) {
      els.btnProfileToSettings.addEventListener("click", function () {
        state.dockIdx = 2;
        state.inVayuPrefs = false;
        setActiveHotspot("dock");
        applyViews();
      });
    }

    if (els.btnCycleStealth) {
      els.btnCycleStealth.addEventListener("click", function () {
        if (!state.stayOffline && !state.readWithoutTick) {
          state.readWithoutTick = true;
          state.stayOffline = false;
        } else if (state.readWithoutTick && !state.stayOffline) {
          state.stayOffline = true;
          state.readWithoutTick = true;
        } else {
          state.stayOffline = false;
          state.readWithoutTick = false;
        }
        setActiveHotspot("stealth");
        state.dockIdx = 0;
        state.inThread = true;
        applyStealth();
        applyViews();
      });
    }
    if (els.btnToggleDelete) {
      els.btnToggleDelete.addEventListener("click", function () {
        state.isDeleted = !state.isDeleted;
        setActiveHotspot("history");
        state.dockIdx = 0;
        state.inThread = true;
        applyDelete();
        applyViews();
      });
    }
    if (els.btnToggleDecoy) {
      els.btnToggleDecoy.addEventListener("click", function () {
        state.isDecoy = !state.isDecoy;
        setActiveHotspot("lock");
        state.dockIdx = 0;
        state.inThread = false;
        applyViews();
        applyDecoy(true);
      });
    }
    if (els.btnCycleDock) {
      els.btnCycleDock.addEventListener("click", function () {
        state.dockIdx = (state.dockIdx + 1) % dockNames.length;
        if (state.dockIdx === 0) {
          state.inThread = false;
        }
        setActiveHotspot("dock");
        applyViews();
      });
    }

    if (els.swStayOffline) {
      els.swStayOffline.addEventListener("click", function () {
        state.stayOffline = !state.stayOffline;
        setActiveHotspot("stealth");
        applyStealth();
      });
    }
    if (els.swReadNoTick) {
      els.swReadNoTick.addEventListener("click", function () {
        state.readWithoutTick = !state.readWithoutTick;
        setActiveHotspot("stealth");
        applyStealth();
      });
    }
    if (els.swLockDecoy) {
      els.swLockDecoy.addEventListener("click", function () {
        state.isDecoy = !state.isDecoy;
        setActiveHotspot("lock");
        applyDecoy(false);
      });
    }
    if (els.swCustomEmojis) {
      els.swCustomEmojis.addEventListener("click", function () {
        state.customEmojis = !state.customEmojis;
        applyCustomEmojis();
      });
    }
    if (els.swSaveDeleted) {
      els.swSaveDeleted.addEventListener("click", function () {
        state.isDeleted = !state.isDeleted;
        setActiveHotspot("history");
        applyDelete();
      });
    }
    if (els.swFloatingNav) {
      els.swFloatingNav.addEventListener("click", function () {
        state.floatingNav = !state.floatingNav;
        setSwitch(els.swFloatingNav, state.floatingNav);
        applyViews();
      });
    }

    applyStealth();
    applyDelete();
    applyCustomEmojis();
    applyDecoy(false);
    applyViews();
  }

  function initMagneticButtons() {
    if (reducedMotion || window.innerWidth < 900) {
      return;
    }
    var btns = document.querySelectorAll(".magnetic");
    for (var i = 0; i < btns.length; i++) {
      (function (btn) {
        btn.addEventListener("mousemove", function (e) {
          var r = btn.getBoundingClientRect();
          var x = (e.clientX - r.left - r.width / 2) * 0.14;
          var y = (e.clientY - r.top - r.height / 2) * 0.18;
          btn.style.transform = "translate(" + x.toFixed(1) + "px," + y.toFixed(1) + "px)";
        });
        btn.addEventListener("mouseleave", function () {
          btn.style.transform = "";
        });
      })(btns[i]);
    }
  }

  function initReveals() {
    var nodes = document.querySelectorAll(".reveal");
    if (reducedMotion || !("IntersectionObserver" in window)) {
      for (var i = 0; i < nodes.length; i++) {
        nodes[i].classList.add("is-visible");
      }
      return;
    }
    var obs = new IntersectionObserver(function (entries) {
      for (var k = 0; k < entries.length; k++) {
        if (entries[k].isIntersecting) {
          entries[k].target.classList.add("is-visible");
          obs.unobserve(entries[k].target);
        }
      }
    }, { threshold: 0.12 });
    for (var n = 0; n < nodes.length; n++) {
      obs.observe(nodes[n]);
    }
  }

  function formatMb(bytes) {
    if (!Number.isFinite(bytes) || bytes <= 0) {
      return "77.8 MB";
    }
    return (bytes / (1024 * 1024)).toFixed(1) + " MB";
  }

  function cleanVersion(tag) {
    if (!tag) {
      return "03.02.48";
    }
    return tag.replace(/^v/i, "").split("-")[0] || "03.02.48";
  }

  function initCopySha() {
    if (!els.copyShaBtn) {
      return;
    }
    els.copyShaBtn.addEventListener("click", function () {
      if (!latestSha || !navigator.clipboard) {
        return;
      }
      navigator.clipboard.writeText(latestSha).then(function () {
        els.copyShaBtn.textContent = "Copied";
        setTimeout(function () {
          els.copyShaBtn.textContent = "Copy";
        }, 1600);
      }).catch(function () {});
    });
  }

  function hydrateRelease() {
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

        if (els.navDownload) { els.navDownload.href = apkUrl; }
        if (els.installDownload) { els.installDownload.href = apkUrl; }
        if (els.installLabel) { els.installLabel.textContent = "Download Vayu " + ver; }
        if (els.navVersion) { els.navVersion.textContent = "v" + ver; }
        if (els.menuVersion) { els.menuVersion.textContent = "v" + ver; }
        if (els.heroTitle) { els.heroTitle.textContent = "Vayu " + ver + " is live"; }
        if (els.heroMeta) { els.heroMeta.textContent = sizeLabel + " \u00B7 arm64-v8a \u00B7 Android 7.0+"; }
        if (els.channelVerPreview) { els.channelVerPreview.textContent = ver; }
        if (els.prefVersionLabel) { els.prefVersionLabel.textContent = "Vayu \u00B7 " + ver; }

        var match = (release.body || "").match(/\b[a-fA-F0-9]{64}\b/);
        if (match) {
          latestSha = match[0].toLowerCase();
          if (els.shaValue) { els.shaValue.textContent = latestSha; }
          if (els.copyShaBtn) { els.copyShaBtn.disabled = false; }
        } else if (shaAsset && shaAsset.browser_download_url) {
          fetch(shaAsset.browser_download_url)
            .then(function (r) { return r.ok ? r.text() : ""; })
            .then(function (txt) {
              var m = txt.match(/\b[a-fA-F0-9]{64}\b/);
              if (m) {
                latestSha = m[0].toLowerCase();
                if (els.shaValue) { els.shaValue.textContent = latestSha; }
                if (els.copyShaBtn) { els.copyShaBtn.disabled = false; }
              }
            })
            .catch(function () {});
        }
      })
      .catch(function () {
        if (els.shaValue) {
          els.shaValue.textContent = "Visit GitHub Releases to verify the latest SHA-256 digest.";
        }
      });
  }

  function initCapFilters() {
    var btns = document.querySelectorAll(".cap-filter-pill[data-cap-filter]");
    var rows = document.querySelectorAll(".cap-row[data-cap-cat]");
    if (!btns.length || !rows.length) { return; }
    for (var i = 0; i < btns.length; i++) {
      btns[i].addEventListener("click", function () {
        var cat = this.getAttribute("data-cap-filter") || "all";
        for (var k = 0; k < btns.length; k++) {
          var active = btns[k] === this;
          btns[k].classList.toggle("is-active", active);
          btns[k].setAttribute("aria-selected", active ? "true" : "false");
        }
        var shown = 0;
        for (var r = 0; r < rows.length; r++) {
          var match = cat === "all" || rows[r].getAttribute("data-cap-cat") === cat;
          rows[r].hidden = !match;
          if (match) {
            shown++;
            rows[r].classList.add("is-visible");
            var numEl = rows[r].querySelector(".cap-num");
            if (numEl) {
              numEl.textContent = shown < 10 ? "0" + shown : String(shown);
            }
          }
        }
      });
    }
  }

  initCursorGalaxy();
  initSkyCanvas();
  initScrollChrome();
  initMenu();
  initInteractiveStage();
  initMagneticButtons();
  initReveals();
  initCapFilters();
  initCopySha();
  hydrateRelease();
})();
