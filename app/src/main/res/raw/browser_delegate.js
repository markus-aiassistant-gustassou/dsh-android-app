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

  // key -> { tabEl, frameHandled: WeakSet } ; frameHandled fica por entrada.
  var entries = new Map();
  var handledFrames = new WeakSet();
  var attachedKey = null;
  var lastFrameJson = '';
  var lastSentAt = 0;
  var scanPending = false;
  var loopStarted = false;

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

  function keyFor(tabEl) {
    var sessionEl = tabEl.closest(SESSION);
    var session = sessionEl
      ? String(sessionEl.getAttribute('data-sidebar-right-session') || '')
      : '';
    var tabId = String(tabEl.getAttribute('data-sidebar-right-tab') || '');
    if (!tabId) {
      tabId = String(tabEl.getAttribute('data-sidebar-right-occurrence') || '');
    }
    return (session || 'session') + '|' + (tabId || 'tab');
  }

  function isBrowserBody(tabEl) {
    return tabEl.querySelector(BROWSER_FRAME)
      || tabEl.querySelector('input[placeholder*="HTTP(S)"]')
      || tabEl.querySelector('input[aria-label*="HTTP(S)"]');
  }

  function mark(tabEl) {
    if (!tabEl || !tabEl.isConnected) return null;
    var key = keyFor(tabEl);
    var entry = entries.get(key);
    if (!entry || entry.tabEl !== tabEl) {
      entry = {
        tabEl: tabEl,
        tabId: String(tabEl.getAttribute('data-sidebar-right-tab') || ''),
        missingSince: 0
      };
      entries.set(key, entry);
    }
    entry.missingSince = 0;
    return entry;
  }

  function frameOf(tabEl) {
    var rect = tabEl.getBoundingClientRect();
    if (!(rect.width > 0) || !(rect.height > 0)) return null;
    return {
      x: rect.x,
      y: rect.y,
      width: rect.width,
      height: rect.height,
      dpr: window.devicePixelRatio || 1
    };
  }

  function handleFrame(frameEl) {
    if (handledFrames.has(frameEl)) return;
    var src = frameEl.src || '';
    if (!/^https?:\/\//i.test(src)) return;
    var tabEl = frameEl.closest(TAB_BODY);
    if (!tabEl) return;
    var entry = mark(tabEl);
    if (!entry) return;
    handledFrames.add(frameEl);
    var key = keyFor(tabEl);
    var frame = frameOf(tabEl);
    if (frame) {
      send('attach', key, src, frame);
      attachedKey = key;
      lastFrameJson = JSON.stringify(frame);
      lastSentAt = Date.now();
    } else {
      send('navigate', key, src, null);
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
      if (rect.width > 0 && rect.height > 0) visible.push(el);
    }
    return visible;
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
    if (scanPending) return;
    scanPending = true;
    setTimeout(function () {
      scanPending = false;
      scan();
    }, 200);
  }

  function update() {
    if (!enabled()) {
      if (attachedKey) {
        send('hide', attachedKey, null, null);
        attachedKey = null;
        lastFrameJson = '';
      }
      return;
    }
    // Abas marcadas removidas do DOM: encerra a sessão nativa. O DSH troca
    // o nó da aba ao alternar entre abas, então antes de encerrar procura a
    // aba nova com o mesmo identificador e tolera a troca por um instante.
    entries.forEach(function (entry, key) {
      if (entry.tabEl.isConnected) {
        entry.missingSince = 0;
        return;
      }
      var replacement = null;
      if (entry.tabId) {
        var selector = '[data-sidebar-right-tab="'
          + entry.tabId.replace(/\\/g, '\\\\').replace(/"/g, '\\"') + '"]';
        try {
          replacement = document.querySelector(selector);
        } catch (error) {
          replacement = null;
        }
      }
      if (replacement && replacement !== entry.tabEl && replacement.isConnected) {
        entry.tabEl = replacement;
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

    var visible = visibleBrowserTabs();
    var currentKey = null;
    var currentFrame = null;
    for (var i = 0; i < visible.length; i++) {
      var el = visible[i];
      var entry = mark(el);
      if (!entry) continue;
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
  }

  function loop() {
    update();
    window.requestAnimationFrame(loop);
  }

  window.__dshBrowserDelegate = { scan: scan };
  scan();

  if (!loopStarted) {
    loopStarted = true;
    window.requestAnimationFrame(loop);
  }

  try {
    document.addEventListener('click', function (event) {
      var target = event.target;
      var button = target && target.closest
        ? target.closest(GUIDE_ENTRY) : null;
      if (button) {
        window.requestAnimationFrame(function () {
          scan();
          update();
        });
        scheduleScan();
      }
    }, true);
  } catch (error) {
    // Sem o clique no guia, a varredura por mutação cobre a abertura.
  }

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
    // O laço de animação já acompanha a geometria.
  }
})();
