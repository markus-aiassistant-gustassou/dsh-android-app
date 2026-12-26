(function () {
  if (window.__dshPanelStateReady) {
    return;
  }
  window.__dshPanelStateReady = true;
  var last = '';
  var lastBack = null;
  var lastSidebarChat = null;
  var lastPlanFullscreen = false;
  var REFRESH_DELAY_MS = 200;
  var PANEL_SELECTOR = '[data-sidebar-right-session][data-sidebar-right-open]';
  var refreshTimer = null;
  var refreshFrame = null;
  var isLeftOpen = false;
  var isRightOpen = false;
  var lastHorizontal = false;
  var lastPlanHandle = false;

  function send(message) {
    try {
      window.DSHNotify.postMessage(JSON.stringify(message));
    } catch (error) {
      // A ponte pode não existir em uma página de erro.
    }
  }

  function leftOpen() {
    var buttons = document.querySelectorAll('[data-sidebar-toggle]');
    for (var i = 0; i < buttons.length; i++) {
      if (buttons[i].closest('[aria-modal="true"]')) {
        return true;
      }
    }
    return false;
  }

  function rightPanelState() {
    var state = { open: false, chatOpen: false };
    var panels = document.querySelectorAll(PANEL_SELECTOR);
    for (var i = 0; i < panels.length; i++) {
      var panel = panels[i];
      if (panel.hidden) {
        continue;
      }
      var rect = panel.getBoundingClientRect();
      if (rect.width <= 0 || rect.height <= 0) {
        continue;
      }
      state.open = true;
      if (!state.chatOpen) {
        var chats = panel.querySelectorAll('[data-sidebar-chat]');
        for (var j = 0; j < chats.length; j++) {
          var chat = chats[j];
          var chatRect = chat.getBoundingClientRect();
          if (chatRect.width <= 0 || chatRect.height <= 0) {
            continue;
          }
          var style = window.getComputedStyle(chat);
          if (style && (style.visibility === 'hidden'
              || style.display === 'none')) {
            continue;
          }
          state.chatOpen = true;
          break;
        }
      }
      if (state.chatOpen) {
        break;
      }
    }
    return state;
  }

  function report(force, rightState) {
    var left = leftOpen();
    var state = rightState || rightPanelState();
    var right = state.open;
    isLeftOpen = left;
    isRightOpen = right;
    var key = (left ? '1' : '0') + (right ? '1' : '0');
    if (!force && key === last) {
      return;
    }
    last = key;
    send({ type: 'panelState', leftOpen: left, rightOpen: right });
  }

  function conversationBackButton() {
    var headers = document.querySelectorAll('header[data-window-drag]');
    for (var h = 0; h < headers.length; h++) {
      var header = headers[h];
      if (!header.querySelector('[data-conversation-header-corner]')) {
        continue;
      }
      var headerRect = header.getBoundingClientRect();
      if (headerRect.width <= 0 || headerRect.height <= 0) {
        continue;
      }
      var buttons = header.querySelectorAll('nav button');
      var parent = null;
      for (var i = 0; i < buttons.length; i++) {
        var button = buttons[i];
        if (button.disabled
            || button.getAttribute('aria-haspopup') === 'dialog') {
          continue;
        }
        parent = button;
      }
      if (parent) {
        return parent;
      }
    }
    return null;
  }

  function pluginBackButton() {
    var panels = document.querySelectorAll('[data-plugin-panel]');
    for (var p = 0; p < panels.length; p++) {
      var panel = panels[p];
      var panelRect = panel.getBoundingClientRect();
      if (panelRect.width <= 0 || panelRect.height <= 0) {
        continue;
      }
      var rows = panel.querySelectorAll('[data-window-drag]');
      for (var r = 0; r < rows.length; r++) {
        var first = rows[r].firstElementChild;
        if (!first || first.tagName !== 'BUTTON' || first.disabled) {
          continue;
        }
        return first;
      }
    }
    return null;
  }

  function backButton() {
    return conversationBackButton() || pluginBackButton();
  }

  function notifyBack(available) {
    send({ type: 'pageBackAvailable', available: !!available });
  }

  function reportBack(force) {
    var available = backButton() !== null;
    if (!force && available === lastBack) {
      return;
    }
    lastBack = available;
    notifyBack(available);
  }

  function notifySidebarChat(open) {
    send({ type: 'sidebarChatOpen', open: !!open });
  }

  function reportSidebarChat(force, rightState) {
    var state = rightState || rightPanelState();
    var open = state.chatOpen;
    if (!force && open === lastSidebarChat) {
      return;
    }
    lastSidebarChat = open;
    notifySidebarChat(open);
  }

  function hasVisiblePlanPreview() {
    var previews = document.querySelectorAll(
      PANEL_SELECTOR +
      '[data-sidebar-right-panel="fullscreen"] [data-plan-preview]');
    for (var i = 0; i < previews.length; i += 1) {
      var preview = previews[i];
      var rect = preview.getBoundingClientRect();
      if (rect.width <= 0 || rect.height <= 0) {
        continue;
      }
      var style = window.getComputedStyle(preview);
      if (!style || style.visibility === 'hidden' || style.display === 'none') {
        continue;
      }
      return true;
    }
    return false;
  }

  function syncPlanSelection() {
    var root = document.documentElement;
    if (!root || !root.classList) {
      return;
    }
    var plan = isRightOpen && hasVisiblePlanPreview();
    if (plan) {
      root.classList.add('dsh-plan-preview-fullscreen');
    } else {
      root.classList.remove('dsh-plan-preview-fullscreen');
    }
    if (plan !== lastPlanFullscreen) {
      lastPlanFullscreen = plan;
      send({ type: 'panelState', leftOpen: isLeftOpen, rightOpen: isRightOpen });
      if (!plan) {
        reportPlanHandle(false);
      }
    }
  }

  function refreshPanels() {
    refreshTimer = null;
    refreshFrame = null;
    var rightState = rightPanelState();
    report(false, rightState);
    reportBack(false);
    reportSidebarChat(false, rightState);
    syncPlanSelection();
  }

  function scheduleRefresh() {
    if (refreshTimer !== null || refreshFrame !== null) {
      return;
    }
    refreshTimer = setTimeout(function () {
      refreshTimer = null;
      if (typeof window.requestAnimationFrame === 'function') {
        refreshFrame = window.requestAnimationFrame(function () {
          refreshFrame = null;
          refreshPanels();
        });
      } else {
        refreshPanels();
      }
    }, REFRESH_DELAY_MS);
  }

  window.__dshBack = function () {
    var button = backButton();
    if (!button) {
      reportBack(true);
      return false;
    }
    button.click();
    return true;
  };

  function isWideElement(node) {
    if (!node || node.nodeType !== 1) {
      return false;
    }
    if (node.scrollWidth > node.clientWidth + 2) {
      var style = window.getComputedStyle(node);
      var overflowX = style ? style.overflowX : '';
      if (overflowX === 'auto' || overflowX === 'scroll'
          || overflowX === 'overlay') {
        return true;
      }
    }
    var rect = node.getBoundingClientRect();
    return rect.width > window.innerWidth + 2;
  }

  function hasHorizontalContent(target) {
    if (target && typeof target.closest === 'function'
        && target.closest('[data-review-view]')) {
      return false;
    }
    var node = target;
    while (node && node !== document.documentElement) {
      if (isWideElement(node)) {
        return true;
      }
      node = node.parentElement;
    }
    return false;
  }

  function reportHorizontal(horizontal, force) {
    if (!force && !!horizontal === lastHorizontal) {
      return;
    }
    lastHorizontal = !!horizontal;
    send({ type: 'horizontalScroll', horizontal: lastHorizontal });
  }

  function reportPlanHandle(blocked, force) {
    var value = !!blocked;
    if (!force && value === lastPlanHandle) {
      return;
    }
    lastPlanHandle = value;
    send({ type: 'planHandleDrag', blocked: value });
  }

  function planHandleBlocked(target, touch) {
    if (!isRightOpen || !lastPlanFullscreen || !touch
        || !target || typeof target.closest !== 'function') {
      return false;
    }
    var preview = target.closest('[data-plan-preview]');
    if (!preview) {
      return false;
    }
    var selection = window.getSelection();
    if (!selection || selection.isCollapsed || selection.rangeCount === 0) {
      return false;
    }
    var range = selection.getRangeAt(0);
    if (!range || !preview.contains(range.commonAncestorContainer)) {
      return false;
    }
    var rect = range.getBoundingClientRect();
    if (!rect || (rect.width <= 0 && rect.height <= 0)) {
      return false;
    }
    var nearEdge = Math.min(Math.abs(touch.clientX - rect.left),
      Math.abs(touch.clientX - rect.right)) <= 48;
    var nearSelection = touch.clientY >= rect.top - 24
      && touch.clientY <= rect.bottom + 24;
    return nearEdge && nearSelection;
  }

  document.addEventListener('touchstart', function (event) {
    if (!event.touches || event.touches.length !== 1) {
      reportHorizontal(false);
      reportPlanHandle(false);
      return;
    }
    if (!isLeftOpen && !isRightOpen) {
      reportHorizontal(false);
      reportPlanHandle(false);
      return;
    }
    reportHorizontal(hasHorizontalContent(event.target));
    reportPlanHandle(planHandleBlocked(event.target, event.touches[0]));
  }, { capture: true, passive: true });
  document.addEventListener('touchend', function () {
    reportHorizontal(false);
    reportPlanHandle(false);
  }, { capture: true, passive: true });
  document.addEventListener('touchcancel', function () {
    reportHorizontal(false);
    reportPlanHandle(false);
  }, { capture: true, passive: true });

  var observer = new MutationObserver(scheduleRefresh);
  observer.observe(document.documentElement, {
    subtree: true,
    childList: true,
    attributes: true,
    attributeFilter: [
      'aria-modal',
      'data-sidebar-right-open',
      'data-sidebar-right-panel',
      'hidden',
      'data-conversation-session',
      'aria-haspopup'
    ]
  });
  window.addEventListener('pagehide', function () {
    if (refreshTimer !== null) {
      clearTimeout(refreshTimer);
      refreshTimer = null;
    }
    if (refreshFrame !== null
        && typeof window.cancelAnimationFrame === 'function') {
      window.cancelAnimationFrame(refreshFrame);
      refreshFrame = null;
    }
    lastBack = false;
    notifyBack(false);
    lastSidebarChat = false;
    notifySidebarChat(false);
    isLeftOpen = false;
    isRightOpen = false;
    last = '00';
    lastPlanFullscreen = false;
    var root = document.documentElement;
    if (root && root.classList) {
      root.classList.remove('dsh-plan-preview-fullscreen');
    }
    send({ type: 'panelState', leftOpen: false, rightOpen: false });
    reportHorizontal(false, true);
    reportPlanHandle(false, true);
  });
  window.addEventListener('pageshow', function (event) {
    if (!event.persisted) {
      return;
    }
    var rightState = rightPanelState();
    report(true, rightState);
    reportBack(true);
    reportSidebarChat(true, rightState);
    syncPlanSelection();
  });
  var initialRightState = rightPanelState();
  report(true, initialRightState);
  reportBack(true);
  reportSidebarChat(true, initialRightState);
  syncPlanSelection();
})();
