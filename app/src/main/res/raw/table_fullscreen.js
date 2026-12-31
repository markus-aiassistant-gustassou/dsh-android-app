(function () {
  'use strict';

  if (window.__dshTableFullscreen) {
    return;
  }

  var TABLE_SELECTOR = '[data-chat-flow-kind="assistant-step"] table';
  var BTN_CLASS = 'dsh-table-fs-btn';
  var OVERLAY_ID = 'dsh-table-fs-overlay';
  var EXPAND_SVG = '<svg width="24" height="24" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true" focusable="false"><path d="M7 14H5v5h5v-2H7v-3zm-2-4h2V7h3V5H5v5zm12 7h-3v2h5v-5h-2v3zM14 5v2h3v3h2V5h-5z"/></svg>';
  var CLOSE_SVG = '<svg width="24" height="24" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true" focusable="false"><path d="M19 6.41 17.59 5 12 10.59 6.41 5 5 6.41 10.59 12 5 17.59 6.41 19 12 13.41 17.59 19 19 17.59 13.41 12z"/></svg>';

  var enabled = false;
  var labels = { open: '', close: '' };
  var observer = null;
  var refreshQueued = false;
  var refreshFrame = 0;
  var refreshTimer = 0;
  var listenersAttached = false;
  var overlay = null;
  var openButton = null;
  var prevBodyOverflow = null;
  var prevDocOverflow = null;

  function notify(open) {
    if (window.DSHNotify && typeof window.DSHNotify.postMessage === 'function') {
      try {
        window.DSHNotify.postMessage(JSON.stringify({
          type: 'tableFullscreen',
          open: !!open
        }));
      } catch (e) {
        // A ponte pode ter sido encerrada com a página.
      }
    }
  }

  function wrapOf(table) {
    return table ? table.parentElement : null;
  }

  function createButton(table) {
    var button = document.createElement('button');
    button.type = 'button';
    button.className = BTN_CLASS;
    button.innerHTML = EXPAND_SVG;
    button.addEventListener('click', function () {
      openFullscreen(table, button);
    });
    return button;
  }

  function ensureButton(wrap, table) {
    var button = wrap.__dshFsBtn || null;
    if (!button || !button.parentNode) {
      button = createButton(table);
      wrap.__dshFsBtn = button;
      button.__dshFsWrap = wrap;
      document.body.appendChild(button);
    }
    if (labels.open) {
      button.setAttribute('aria-label', labels.open);
      button.setAttribute('title', labels.open);
    }
    return button;
  }

  function removeButton(wrap) {
    var button = wrap.__dshFsBtn || null;
    if (button && button.parentNode) {
      button.parentNode.removeChild(button);
    }
    wrap.__dshFsBtn = null;
  }

  function removeAllButtons() {
    var buttons = document.querySelectorAll('.' + BTN_CLASS);
    for (var i = 0; i < buttons.length; i++) {
      var button = buttons[i];
      if (button.parentNode) {
        button.parentNode.removeChild(button);
      }
      if (button.__dshFsWrap) {
        button.__dshFsWrap.__dshFsBtn = null;
      }
    }
  }

  function visibleBoundsFor(el) {
    var bounds = {
      left: 0,
      top: 0,
      right: window.innerWidth,
      bottom: window.innerHeight
    };
    var scroller = el && typeof el.closest === 'function'
      ? el.closest('[data-conversation-scroll]') : null;
    if (scroller) {
      var sr = scroller.getBoundingClientRect();
      bounds.left = Math.max(0, sr.left);
      bounds.top = Math.max(0, sr.top);
      bounds.right = Math.min(window.innerWidth, sr.right);
      bounds.bottom = Math.min(window.innerHeight, sr.bottom);
    }
    return bounds;
  }

  function positionButtons() {
    if (!enabled || !document.body) {
      return;
    }
    var tables = document.querySelectorAll(TABLE_SELECTOR);
    var seen = [];
    for (var i = 0; i < tables.length; i++) {
      var wrap = wrapOf(tables[i]);
      if (!wrap) {
        continue;
      }
      seen.push(wrap);
      var button = ensureButton(wrap, tables[i]);
      var rect = wrap.getBoundingClientRect();
      var bounds = visibleBoundsFor(wrap);
      var fits = (bounds.right - bounds.left >= 52)
          && (bounds.bottom - bounds.top >= 52);
      var visible = fits && rect.width > 0 && rect.height > 0
          && rect.bottom > bounds.top && rect.top < bounds.bottom
          && rect.right > bounds.left && rect.left < bounds.right;
      button.style.display = visible ? '' : 'none';
      if (visible) {
        button.style.left = Math.min(
          Math.max(bounds.left + 8, rect.right - 52),
          Math.max(bounds.left + 8, bounds.right - 52)) + 'px';
        button.style.top = Math.min(
          Math.max(bounds.top + 8, rect.top + 8),
          Math.max(bounds.top + 8, bounds.bottom - 52)) + 'px';
      }
    }
    var buttons = document.querySelectorAll('.' + BTN_CLASS);
    for (var j = 0; j < buttons.length; j++) {
      var candidate = buttons[j];
      var wrapRef = candidate.__dshFsWrap || null;
      if (!wrapRef || seen.indexOf(wrapRef) === -1) {
        if (candidate.parentNode) {
          candidate.parentNode.removeChild(candidate);
        }
        if (wrapRef) {
          wrapRef.__dshFsBtn = null;
        }
      }
    }
  }

  function queueRefresh() {
    if (refreshQueued) {
      return;
    }
    refreshQueued = true;
    var run = function () {
      refreshQueued = false;
      refreshFrame = 0;
      refreshTimer = 0;
      positionButtons();
    };
    if (typeof window.requestAnimationFrame === 'function') {
      refreshFrame = window.requestAnimationFrame(run);
    } else {
      refreshTimer = setTimeout(run, 50);
    }
  }

  function cancelRefresh() {
    if (refreshFrame && typeof window.cancelAnimationFrame === 'function') {
      window.cancelAnimationFrame(refreshFrame);
    }
    if (refreshTimer) {
      clearTimeout(refreshTimer);
    }
    refreshFrame = 0;
    refreshTimer = 0;
    refreshQueued = false;
  }

  function startObserver() {
    if (observer || !document.body || typeof MutationObserver !== 'function') {
      return;
    }
    observer = new MutationObserver(queueRefresh);
    observer.observe(document.body, { childList: true, subtree: true });
  }

  function stopObserver() {
    if (observer) {
      observer.disconnect();
      observer = null;
    }
  }

  function attachListeners() {
    if (listenersAttached) {
      return;
    }
    listenersAttached = true;
    window.addEventListener('scroll', queueRefresh, true);
    window.addEventListener('resize', queueRefresh);
  }

  function openFullscreen(table, button) {
    if (overlay) {
      closeFullscreen(false);
    }
    var wrap = wrapOf(table);
    if (!wrap || !document.body) {
      return;
    }
    overlay = document.createElement('div');
    overlay.id = OVERLAY_ID;
    overlay.className = 'dsh-table-fs-overlay';
    overlay.setAttribute('role', 'dialog');
    overlay.setAttribute('aria-modal', 'true');
    if (labels.open) {
      overlay.setAttribute('aria-label', labels.open);
    }

    var bar = document.createElement('div');
    bar.className = 'dsh-table-fs-bar';
    var closeButton = document.createElement('button');
    closeButton.type = 'button';
    closeButton.className = 'dsh-table-fs-close';
    closeButton.innerHTML = CLOSE_SVG;
    if (labels.close) {
      closeButton.setAttribute('aria-label', labels.close);
      closeButton.setAttribute('title', labels.close);
    }
    closeButton.addEventListener('click', function () {
      closeFullscreen(true);
    });
    bar.appendChild(closeButton);

    var scroller = document.createElement('div');
    scroller.className = 'dsh-table-fs-scroller';
    var clone = wrap.cloneNode(true);
    clone.classList.add('dsh-table-fs-open');
    clone.removeAttribute('tabindex');
    scroller.appendChild(clone);

    overlay.appendChild(bar);
    overlay.appendChild(scroller);
    document.body.appendChild(overlay);

    prevBodyOverflow = document.body.style.overflow;
    prevDocOverflow = document.documentElement.style.overflow;
    document.body.style.overflow = 'hidden';
    document.documentElement.style.overflow = 'hidden';

    openButton = button;
    if (typeof closeButton.focus === 'function') {
      closeButton.focus();
    }
    notify(true);
  }

  function closeFullscreen(notifyNative) {
    if (!overlay) {
      return;
    }
    var wasButton = openButton;
    if (overlay.parentNode) {
      overlay.parentNode.removeChild(overlay);
    }
    overlay = null;
    openButton = null;
    if (prevBodyOverflow !== null && document.body) {
      document.body.style.overflow = prevBodyOverflow;
    }
    if (prevDocOverflow !== null && document.documentElement) {
      document.documentElement.style.overflow = prevDocOverflow;
    }
    prevBodyOverflow = null;
    prevDocOverflow = null;
    if (wasButton && document.contains(wasButton)
        && typeof wasButton.focus === 'function') {
      wasButton.focus();
    }
    positionButtons();
    if (notifyNative) {
      notify(false);
    }
  }

  function setEnabled(next, openLabel, closeLabel) {
    labels.open = openLabel || '';
    labels.close = closeLabel || '';
    enabled = !!next;
    if (!enabled) {
      stopObserver();
      if (overlay) {
        closeFullscreen(false);
      }
      removeAllButtons();
      return;
    }
    attachListeners();
    startObserver();
    queueRefresh();
  }

  document.addEventListener('keydown', function (event) {
    if (overlay && (event.key === 'Escape' || event.keyCode === 27)) {
      closeFullscreen(true);
    }
  });

  window.addEventListener('pagehide', function () {
    cancelRefresh();
    stopObserver();
    if (overlay) {
      closeFullscreen(false);
    }
    removeAllButtons();
  });

  window.addEventListener('pageshow', function (event) {
    if (!enabled || !event.persisted) {
      return;
    }
    // O histórico pode restaurar a página sem recarregar o script. Nesse
    // caso o observador foi desligado no pagehide e precisa voltar junto
    // com os botões, sem depender de uma rolagem ou de um toque.
    cancelRefresh();
    attachListeners();
    startObserver();
    queueRefresh();
  });

  window.__dshTableFullscreen = {
    setEnabled: setEnabled,
    close: function (notifyNative) {
      closeFullscreen(notifyNative !== false);
    }
  };
})();
