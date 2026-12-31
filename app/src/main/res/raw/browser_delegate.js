(function () {
  'use strict';

  if (window.__dshBrowserDelegate) {
    return;
  }

  var GUIDE_ENTRY = '[data-sidebar-right-guide-entry="browser"]';
  var BROWSER_FRAME = 'iframe[data-sidebar-browser-frame="iframe"]';
  var TAB_BODY = '[data-sidebar-right-tab]';
  var SESSION = '[data-sidebar-right-session]';
  var MAX_FRAME_AGE_MS = 3000;
  var IDLE_SYNC_MS = 1000;

  // key -> { tabEl, tabId, sessionEl, frameEl, url }.
  var entries = new Map();
  var handledFrames = new WeakSet();
  var attachedKey = null;
  var lastFrameJson = '';
  var lastSentAt = 0;
  var scanPending = false;
  var scanTimer = null;
  var frameHandle = 0;
  var idleTimer = null;
  var missingTimer = null;

  function enabled() {
    return window.__dshInAppBrowserEnabled === true;
  }

  function send(action, key, url, frame) {
    try {
      if (window.DSHNotify
          && typeof window.DSHNotify.postMessage === 'function') {
        var message = { type: 'browserPane', action: action, key: key };
        if (url) message.url = url;
        if (frame) message.frame = frame;
        window.DSHNotify.postMessage(JSON.stringify(message));
        return true;
      }
    } catch (error) {
      // A ponte pode não estar pronta nesta página: a próxima varredura
      // tenta de novo sem marcar nada como entregue.
    }
    return false;
  }

  function sessionKey(tabEl) {
    var sessionEl = tabEl ? tabEl.closest(SESSION) : null;
    var session = sessionEl
      ? String(sessionEl.getAttribute('data-sidebar-right-session') || '')
      : '';
    var tabId = String(tabEl ? (tabEl.getAttribute('data-sidebar-right-tab') || '') : '');
    if (!tabId) {
      tabId = String(tabEl ? (tabEl.getAttribute('data-sidebar-right-occurrence') || '') : '');
    }
    return { session: session || 'session', tabId: tabId || 'tab' };
  }

  function keyFor(tabEl) {
    var ids = sessionKey(tabEl);
    return ids.session + '|' + ids.tabId;
  }

  function attributeValue(value) {
    return String(value || '').replace(/\\/g, '\\\\').replace(/"/g, '\\"');
  }

  function tabChipOpen(entry) {
    if (!entry || !entry.sessionEl || !entry.sessionEl.isConnected
        || !entry.tabId) {
      return false;
    }
    try {
      var selector = '[data-dockkit-tab="'
        + attributeValue(entry.tabId) + '"]';
      return !!entry.sessionEl.querySelector(selector);
    } catch (error) {
      return false;
    }
  }

  function isBrowserBody(tabEl) {
    return tabEl.querySelector(BROWSER_FRAME)
      || tabEl.querySelector('input[placeholder*="HTTP(S)"]')
      || tabEl.querySelector('input[aria-label*="HTTP(S)"]');
  }

  function mark(tabEl) {
    if (!tabEl || !tabEl.isConnected) return null;
    var key = keyFor(tabEl);
    var ids = sessionKey(tabEl);
    var sessionEl = tabEl.closest(SESSION);
    var entry = entries.get(key);
    if (!entry || entry.tabEl !== tabEl) {
      entry = {
        tabEl: tabEl,
        tabId: ids.tabId,
        sessionEl: sessionEl,
        frameEl: null,
        url: '',
        handled: false,
        missingSince: 0
      };
      entries.set(key, entry);
    }
    entry.tabId = ids.tabId;
    entry.sessionEl = sessionEl || entry.sessionEl;
    entry.missingSince = 0;
    return entry;
  }

  function isCovered(tabEl, rect) {
    if (typeof document.elementFromPoint !== 'function') {
      return false;
    }
    var x = rect.left + rect.width / 2;
    var y = rect.top + rect.height / 2;
    if (x < 0 || y < 0 || x > (window.innerWidth || 0)
        || y > (window.innerHeight || 0)) {
      return true;
    }
    var hit = document.elementFromPoint(x, y);
    return !hit || (hit !== tabEl && !tabEl.contains(hit));
  }

  function frameFromRect(rect) {
    return {
      x: rect.x,
      y: rect.y,
      width: rect.width,
      height: rect.height,
      dpr: window.devicePixelRatio || 1
    };
  }

  function frameOf(tabEl) {
    var rect = tabEl.getBoundingClientRect();
    if (!(rect.width > 0) || !(rect.height > 0)) return null;
    return frameFromRect(rect);
  }

  function handleFrame(frameEl) {
    if (handledFrames.has(frameEl)) return;
    var src = frameEl.src || '';
    if (!/^https?:\/\//i.test(src)) return;
    var tabEl = frameEl.closest(TAB_BODY);
    if (!tabEl) return;
    var key = keyFor(tabEl);
    var prior = entries.get(key);
    var known = !!(prior && prior.handled && prior.tabId && tabChipOpen(prior));
    var entry = mark(tabEl);
    if (!entry) return;
    var frame = frameOf(tabEl);
    var delivered;
    if (frame) {
      delivered = send('attach', key, known ? null : src, frame);
    } else if (known) {
      // Corpo remontado de uma aba que ja tem sessao nativa: nao recarrega.
      delivered = true;
    } else {
      delivered = send('navigate', key, src, null);
    }
    if (!delivered) {
      return;
    }
    handledFrames.add(frameEl);
    entry.handled = true;
    entry.url = src;
    entry.frameEl = frameEl;
    if (frame) {
      attachedKey = key;
      lastFrameJson = JSON.stringify(frame);
      lastSentAt = Date.now();
    }
    try {
      frameEl.setAttribute('src', 'about:blank');
    } catch (error) {
      // O painel nativo já recebeu o endereço.
    }
  }

  function visibleBrowserTabs() {
    var tabs = document.querySelectorAll(TAB_BODY);
    var visible = [];
    for (var i = 0; i < tabs.length; i++) {
      var el = tabs[i];
      if (!isBrowserBody(el)) continue;
      var rect = el.getBoundingClientRect();
      if (rect.width > 0 && rect.height > 0 && !isCovered(el, rect)) {
        visible.push(el);
      }
    }
    return visible;
  }

  function restoreFrames() {
    entries.forEach(function (entry) {
      if (!entry.frameEl || !entry.frameEl.isConnected || !entry.url) {
        return;
      }
      try {
        entry.frameEl.setAttribute('src', entry.url);
      } catch (error) {
        // Sem o iframe restaurado, o DSH ainda pode recarregar a aba.
      }
      handledFrames.delete(entry.frameEl);
    });
    entries.clear();
    handledFrames = new WeakSet();
    attachedKey = null;
    lastFrameJson = '';
    lastSentAt = 0;
  }

  function scan() {
    if (!enabled()) return;
    var frames = document.querySelectorAll(BROWSER_FRAME);
    for (var i = 0; i < frames.length; i++) {
      handleFrame(frames[i]);
    }
    var visible = visibleBrowserTabs();
    for (var j = 0; j < visible.length; j++) {
      mark(visible[j]);
    }
  }

  function scheduleScan() {
    if (!enabled() || scanPending) return;
    scanPending = true;
    scanTimer = setTimeout(function () {
      scanPending = false;
      scanTimer = null;
      scan();
      update();
    }, 200);
  }

  function cancelScheduledScan() {
    if (scanTimer !== null) {
      clearTimeout(scanTimer);
      scanTimer = null;
    }
    scanPending = false;
  }

  function stopFrameTracking() {
    if (frameHandle && typeof window.cancelAnimationFrame === 'function') {
      window.cancelAnimationFrame(frameHandle);
    }
    frameHandle = 0;
  }

  function stopIdleSync() {
    if (idleTimer !== null) {
      clearTimeout(idleTimer);
      idleTimer = null;
    }
  }

  function stopMissingCleanup() {
    if (missingTimer !== null) {
      clearTimeout(missingTimer);
      missingTimer = null;
    }
  }

  function scheduleMissingCleanup() {
    if (missingTimer !== null || !enabled()) {
      return;
    }
    missingTimer = setTimeout(function () {
      missingTimer = null;
      if (!enabled()) {
        return;
      }
      scan();
      update();
    }, 2100);
  }

  function scheduleIdleSync() {
    if (idleTimer !== null || !enabled() || attachedKey || entries.size === 0) {
      return;
    }
    idleTimer = setTimeout(function () {
      idleTimer = null;
      if (!enabled() || attachedKey) return;
      scan();
      update();
    }, IDLE_SYNC_MS);
  }

  function stopTracking() {
    stopFrameTracking();
    stopIdleSync();
    stopMissingCleanup();
  }

  function startFrameTracking() {
    if (!enabled() || !attachedKey || frameHandle
        || typeof window.requestAnimationFrame !== 'function') {
      return;
    }
    stopIdleSync();
    frameHandle = window.requestAnimationFrame(trackFrame);
  }

  function trackFrame() {
    frameHandle = 0;
    if (!enabled()) {
      update();
      return;
    }
    var entry = attachedKey ? entries.get(attachedKey) : null;
    if (!entry || !entry.tabEl || !entry.tabEl.isConnected) {
      update();
      return;
    }
    var rect = entry.tabEl.getBoundingClientRect();
    if (!(rect.width > 0) || !(rect.height > 0) || isCovered(entry.tabEl, rect)) {
      update();
      return;
    }
    var frame = frameFromRect(rect);
    var json = JSON.stringify(frame);
    var now = Date.now();
    if (json !== lastFrameJson || now - lastSentAt > MAX_FRAME_AGE_MS) {
      if (send('attach', attachedKey, null, frame)) {
        lastFrameJson = json;
        lastSentAt = now;
      }
    }
    if (enabled() && attachedKey) {
      frameHandle = window.requestAnimationFrame(trackFrame);
    } else {
      update();
    }
  }

  function update() {
    if (!enabled()) {
      if (attachedKey) {
        send('hide', attachedKey, null, null);
        attachedKey = null;
        lastFrameJson = '';
      }
      if (entries.size > 0) {
        restoreFrames();
      }
      stopTracking();
      return;
    }
    // Corpo desmontado nao e aba fechada: o DSH desmonta a aba inativa no
    // WebView. So encerra a sessao quando a aba some de vez, depois de tolerar
    // a troca de no do DSH por um instante.
    entries.forEach(function (entry, key) {
      if (entry.tabEl.isConnected) {
        entry.missingSince = 0;
        return;
      }
      var replacement = null;
      if (entry.tabId && entry.sessionEl && entry.sessionEl.isConnected) {
        var selector = '[data-sidebar-right-tab="'
          + attributeValue(entry.tabId) + '"]';
        try {
          replacement = entry.sessionEl.querySelector(selector);
        } catch (error) {
          replacement = null;
        }
      }
      if (replacement && replacement !== entry.tabEl && replacement.isConnected) {
        entry.tabEl = replacement;
        entry.missingSince = 0;
        return;
      }
      if (tabChipOpen(entry)) {
        entry.missingSince = 0;
        return;
      }
      if (!entry.missingSince) {
        entry.missingSince = Date.now();
        return;
      }
      if (Date.now() - entry.missingSince > 2000) {
        send('dispose', key, null, null);
        entries.delete(key);
        if (attachedKey === key) {
          attachedKey = null;
          lastFrameJson = '';
        }
      }
    });
    var pendingMissing = false;
    entries.forEach(function (entry) {
      if (entry.missingSince) {
        pendingMissing = true;
      }
    });
    if (pendingMissing) {
      scheduleMissingCleanup();
    }

    var visible = visibleBrowserTabs();
    var currentKey = null;
    var currentFrame = null;
    for (var i = 0; i < visible.length; i++) {
      var el = visible[i];
      var entry = mark(el);
      if (!entry) continue;
      if (!entry.handled) {
        var frameEl = el.querySelector(BROWSER_FRAME);
        if (frameEl) {
          handleFrame(frameEl);
        }
        entry = mark(el);
        if (!entry || !entry.handled) {
          continue;
        }
      }
      currentKey = keyFor(el);
      currentFrame = frameOf(el);
      break;
    }

    if (currentKey && currentFrame) {
      var json = JSON.stringify(currentFrame);
      var now = Date.now();
      if (currentKey !== attachedKey || json !== lastFrameJson
          || now - lastSentAt > MAX_FRAME_AGE_MS) {
        if (send('attach', currentKey, null, currentFrame)) {
          attachedKey = currentKey;
          lastFrameJson = json;
          lastSentAt = now;
        }
      }
    } else if (attachedKey) {
      send('hide', attachedKey, null, null);
      attachedKey = null;
      lastFrameJson = '';
    }
    if (attachedKey) {
      startFrameTracking();
    } else {
      stopFrameTracking();
      if (entries.size > 0) {
        scheduleIdleSync();
      } else {
        stopIdleSync();
      }
    }
  }

  window.__dshBrowserDelegate = {
    scan: scan,
    sync: function () {
      if (enabled()) {
        scan();
      }
      update();
    }
  };
  scan();
  update();

  try {
    document.addEventListener('click', function (event) {
      if (!enabled()) {
        return;
      }
      var target = event.target;
      var button = target && target.closest
          ? target.closest(GUIDE_ENTRY) : null;
      if (button) {
        window.requestAnimationFrame(function () {
          scan();
          update();
        });
        scheduleScan();
        return;
      }
      if (entries.size > 0) {
        scheduleScan();
      }
    }, true);
  } catch (error) {
    // Sem o clique no guia, a varredura por mutação cobre a abertura.
  }

  window.addEventListener('scroll', function () {
    if (enabled() && entries.size > 0) {
      scheduleScan();
    }
  }, true);

  window.addEventListener('resize', function () {
    if (enabled() && entries.size > 0) {
      scheduleScan();
    }
  });

  window.addEventListener('pagehide', function () {
    cancelScheduledScan();
    stopTracking();
  });

  window.addEventListener('pageshow', function (event) {
    if (!event.persisted) {
      return;
    }
    cancelScheduledScan();
    stopTracking();
    attachedKey = null;
    lastFrameJson = '';
    lastSentAt = 0;
    if (enabled()) {
      scan();
    }
    update();
  });

  try {
    new MutationObserver(scheduleScan).observe(document.documentElement, {
      childList: true,
      subtree: true,
      attributes: true,
      attributeFilter: ['src']
    });
  } catch (error) {
    // Sem observador, a varredura de instalação cobre o painel já aberto.
  }

  try {
    if (window.ResizeObserver) {
      new ResizeObserver(scheduleScan).observe(document.documentElement);
    }
  } catch (error) {
    // O acompanhamento do quadro anexado cobre a geometria.
  }
})();
