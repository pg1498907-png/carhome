"use strict";

/* CarHome site behaviour. External script only (CSP: script-src 'self').
   No network calls, no tracking, no data leaves the device.
   Checklist state is kept in localStorage on this device only. */

(function () {
  var reducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)");

  /* ---------- Live clock / date / greeting ---------- */
  var clockEl = document.getElementById("huClock");
  var dateEl = document.getElementById("huDate");
  var greetEl = document.getElementById("huGreeting");

  function updateClock() {
    var d = new Date();
    var hh = String(d.getHours()).padStart(2, "0");
    var mm = String(d.getMinutes()).padStart(2, "0");
    if (clockEl) clockEl.textContent = hh + ":" + mm;
    var days = ["SUNDAY", "MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY"];
    var months = ["JANUARY", "FEBRUARY", "MARCH", "APRIL", "MAY", "JUNE",
                  "JULY", "AUGUST", "SEPTEMBER", "OCTOBER", "NOVEMBER", "DECEMBER"];
    if (dateEl) {
      dateEl.textContent = days[d.getDay()] + "  " + d.getDate() + " " + months[d.getMonth()];
    }
    if (greetEl) {
      var h = d.getHours();
      greetEl.textContent =
        (h < 12 ? "Good morning" : (h < 18 ? "Good afternoon" : "Good evening")) + ", GAHLOT";
    }
  }
  updateClock();
  window.setInterval(updateClock, 15000);

  /* ---------- Day / night preview ---------- */
  var canvasWrap = document.getElementById("huCanvas");
  var btnNight = document.getElementById("btnNight");
  var btnDay = document.getElementById("btnDay");
  var pillSun = document.getElementById("pillSun");
  var nightMode = true;

  function setTheme(night) {
    nightMode = night;
    if (canvasWrap) canvasWrap.classList.toggle("day", !night);
    if (btnNight) {
      btnNight.classList.toggle("is-active", night);
      btnNight.setAttribute("aria-pressed", String(night));
    }
    if (btnDay) {
      btnDay.classList.toggle("is-active", !night);
      btnDay.setAttribute("aria-pressed", String(!night));
    }
    drawGauge();
  }
  if (btnNight) btnNight.addEventListener("click", function () { setTheme(true); });
  if (btnDay) btnDay.addEventListener("click", function () { setTheme(false); });
  if (pillSun) pillSun.addEventListener("click", function () { setTheme(!nightMode); });

  /* ---------- BMW-style speedometer (0-220 km/h) ---------- */
  var gauge = document.getElementById("gaugeCanvas");
  var topSpeedEl = document.getElementById("telTopSpeed");
  var ctx = gauge ? gauge.getContext("2d") : null;
  var currentSpeed = 0;
  var targetSpeed = 0;
  var topSpeed = 0;
  var rafId = null;

  function drawGauge() {
    if (!ctx || !gauge) return;
    var dpr = window.devicePixelRatio || 1;
    var size = 290;
    if (gauge.width !== size * dpr) {
      gauge.width = size * dpr;
      gauge.height = size * dpr;
    }
    ctx.save();
    ctx.scale(dpr, dpr);
    ctx.clearRect(0, 0, size, size);

    var cx = size / 2;
    var cy = size / 2 + 4;
    var rOuter = size * 0.45;
    var rArc = rOuter - 10;
    var rBezel = size * 0.195;
    var START = 135 * Math.PI / 180;
    var SWEEP = 270 * Math.PI / 180;
    var MAX = 220;
    var fontStack = "-apple-system, 'Segoe UI', Roboto, sans-serif";

    var rg = ctx.createRadialGradient(cx, cy, 0, cx, cy, rOuter * 1.15);
    rg.addColorStop(0, nightMode ? "rgba(255, 95, 40, 0.18)" : "rgba(56, 189, 248, 0.16)");
    rg.addColorStop(1, "rgba(0,0,0,0)");
    ctx.fillStyle = rg;
    ctx.beginPath();
    ctx.arc(cx, cy, rOuter * 1.15, 0, Math.PI * 2);
    ctx.fill();

    ctx.lineCap = "round";
    ctx.lineWidth = 8.5;
    ctx.strokeStyle = nightMode ? "rgba(255,255,255,0.12)" : "rgba(255,255,255,0.18)";
    ctx.beginPath();
    ctx.arc(cx, cy, rArc, START, START + SWEEP);
    ctx.stroke();

    var sweepNow = SWEEP * (currentSpeed / MAX);
    if (sweepNow > 0.015) {
      var lg = ctx.createLinearGradient(cx - rArc, cy + rArc, cx + rArc, cy - rArc);
      lg.addColorStop(0, nightMode ? "#FF6B2B" : "#38BDF8");
      lg.addColorStop(1, nightMode ? "#FF2E4C" : "#FFFFFF");
      ctx.strokeStyle = lg;
      ctx.beginPath();
      ctx.arc(cx, cy, rArc, START, START + sweepNow);
      ctx.stroke();
    }

    ctx.lineCap = "butt";
    ctx.textAlign = "center";
    ctx.textBaseline = "middle";
    ctx.font = "500 10.5px " + fontStack;
    for (var s = 0; s <= MAX; s += 5) {
      var rad = START + SWEEP * (s / MAX);
      var cos = Math.cos(rad);
      var sin = Math.sin(rad);
      var major = s % 20 === 0;
      var mid = s % 10 === 0;
      var len = major ? 13 : (mid ? 9 : 5.5);
      var rIn = rOuter - len;
      var active = s <= currentSpeed;
      ctx.lineWidth = major ? 2.2 : 1.1;
      ctx.strokeStyle = active
        ? (nightMode ? "#FF7B3B" : "#7AD7F0")
        : (major ? "rgba(255,255,255,0.82)" : "rgba(255,255,255,0.30)");
      ctx.beginPath();
      ctx.moveTo(cx + rIn * cos, cy + rIn * sin);
      ctx.lineTo(cx + rOuter * cos, cy + rOuter * sin);
      ctx.stroke();
      if (major) {
        var rLbl = rOuter - 26;
        ctx.fillStyle = active ? "#FFFFFF" : "rgba(255,255,255,0.68)";
        ctx.fillText(String(s), cx + rLbl * cos, cy + rLbl * sin);
      }
    }

    ctx.fillStyle = nightMode ? "rgba(8, 11, 18, 0.14)" : "rgba(18, 32, 50, 0.16)";
    ctx.beginPath();
    ctx.arc(cx, cy, rBezel, 0, Math.PI * 2);
    ctx.fill();
    ctx.lineWidth = 1.2;
    ctx.strokeStyle = nightMode ? "rgba(255,255,255,0.21)" : "rgba(255,255,255,0.32)";
    ctx.stroke();

    var nRad = START + sweepNow;
    var nCos = Math.cos(nRad);
    var nSin = Math.sin(nRad);
    ctx.lineCap = "round";
    ctx.lineWidth = 3.6;
    ctx.strokeStyle = nightMode ? "#FF3B30" : "#FF453A";
    ctx.beginPath();
    ctx.moveTo(cx + (rBezel + 4) * nCos, cy + (rBezel + 4) * nSin);
    ctx.lineTo(cx + (rOuter - 5) * nCos, cy + (rOuter - 5) * nSin);
    ctx.stroke();

    ctx.fillStyle = "#FFFFFF";
    ctx.font = "300 62px " + fontStack;
    ctx.fillText(String(Math.round(currentSpeed)), cx, cy - 2);
    ctx.fillStyle = nightMode ? "#FF8C42" : "#7AD7F0";
    ctx.font = "600 11px " + fontStack;
    ctx.fillText("KM / H", cx, cy + 36);

    ctx.restore();
  }

  function tickSpeed() {
    var diff = targetSpeed - currentSpeed;
    if (Math.abs(diff) < 0.25) {
      currentSpeed = targetSpeed;
      drawGauge();
      rafId = null;
      return;
    }
    currentSpeed += diff * 0.16;
    var rounded = Math.round(currentSpeed);
    if (rounded > topSpeed) {
      topSpeed = rounded;
      if (topSpeedEl) topSpeedEl.textContent = topSpeed + " km/h";
    }
    drawGauge();
    rafId = window.requestAnimationFrame(tickSpeed);
  }

  function setSpeedTarget(v) {
    targetSpeed = v;
    if (reducedMotion.matches) {
      currentSpeed = v;
      if (v > topSpeed) {
        topSpeed = v;
        if (topSpeedEl) topSpeedEl.textContent = topSpeed + " km/h";
      }
      drawGauge();
      return;
    }
    if (!rafId) rafId = window.requestAnimationFrame(tickSpeed);
  }

  var btnSweep = document.getElementById("btnSweep");
  var sweepTimer = null;
  if (btnSweep) {
    btnSweep.addEventListener("click", function () {
      if (sweepTimer) window.clearTimeout(sweepTimer);
      setSpeedTarget(128);
      sweepTimer = window.setTimeout(function () { setSpeedTarget(0); }, 1100);
    });
  }

  drawGauge();
  if (!reducedMotion.matches) {
    window.setTimeout(function () { setSpeedTarget(64); }, 350);
    window.setTimeout(function () { setSpeedTarget(0); }, 1350);
  }

  /* ---------- Setup checklist (localStorage, this device only) ---------- */
  var STORAGE_KEY = "carhome-setup-checklist-v1";
  var boxes = Array.prototype.slice.call(
    document.querySelectorAll('.step-check input[type="checkbox"][data-step]')
  );
  var statusEl = document.getElementById("checklistStatus");

  function loadChecklist() {
    try {
      var raw = window.localStorage.getItem(STORAGE_KEY);
      return raw ? JSON.parse(raw) : {};
    } catch (e) {
      return {};
    }
  }

  function saveChecklist(state) {
    try {
      window.localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
    } catch (e) { /* private mode etc. — checklist still works for the session */ }
  }

  function renderChecklistStatus() {
    var done = boxes.filter(function (b) { return b.checked; }).length;
    if (statusEl) {
      statusEl.textContent = done === boxes.length && boxes.length > 0
        ? "All " + boxes.length + " done — instant wake setup complete."
        : done + " of " + boxes.length + " done";
    }
  }

  var saved = loadChecklist();
  boxes.forEach(function (box) {
    box.checked = saved[box.getAttribute("data-step")] === true;
    box.addEventListener("change", function () {
      var state = loadChecklist();
      state[box.getAttribute("data-step")] = box.checked;
      saveChecklist(state);
      renderChecklistStatus();
    });
  });
  renderChecklistStatus();

  /* ---------- Reveal on scroll ---------- */
  var revealEls = document.querySelectorAll(".reveal");
  if ("IntersectionObserver" in window && !reducedMotion.matches) {
    var observer = new IntersectionObserver(function (entries) {
      entries.forEach(function (entry) {
        if (entry.isIntersecting) {
          entry.target.classList.add("is-visible");
          observer.unobserve(entry.target);
        }
      });
    }, { threshold: 0.12 });
    revealEls.forEach(function (el) { observer.observe(el); });
  } else {
    revealEls.forEach(function (el) { el.classList.add("is-visible"); });
  }

  /* ---------- PWA install prompt ---------- */
  var installBtn = document.getElementById("installBtn");
  var deferredPrompt = null;

  window.addEventListener("beforeinstallprompt", function (event) {
    event.preventDefault();
    deferredPrompt = event;
    if (installBtn) installBtn.hidden = false;
  });

  if (installBtn) {
    installBtn.addEventListener("click", function () {
      if (!deferredPrompt) return;
      deferredPrompt.prompt();
      deferredPrompt.userChoice.then(function () {
        deferredPrompt = null;
        installBtn.hidden = true;
      }).catch(function () {
        deferredPrompt = null;
        installBtn.hidden = true;
      });
    });
  }

  window.addEventListener("appinstalled", function () {
    deferredPrompt = null;
    if (installBtn) installBtn.hidden = true;
  });

  /* ---------- Service worker (same-origin static shell only) ---------- */
  if ("serviceWorker" in navigator) {
    window.addEventListener("load", function () {
      navigator.serviceWorker.register("./sw.js").catch(function () {
        /* offline support is optional; page works without it */
      });
    });
  }
})();
