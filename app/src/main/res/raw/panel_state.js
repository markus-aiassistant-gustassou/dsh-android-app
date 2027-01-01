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
  var lastComposerTrigger = null;
  var lastPickerOutsideCloseAt = -10000;
  var REOPEN_GUARD_MS = 600;
  var lastSessionId = null;
  var lastPluginBackKey = null;
  var pluginBackTransitionActive = false;
  var pluginDragBlocked = false;
  var pluginDragActive = false;
  var pluginDragPanel = null;
  var pluginDragProgress = 0;
  var pluginDragSeq = 0;
  var pluginDragSaved = null;
  var conversationSnapshot = null;
  var conversationSnapshotHost = null;
  var conversationSnapshotCenter = null;
  var conversationSnapshotCenterPosition = '';
  var conversationScroll = [];
  var lastPluginDismissAt = -10000;
  var PLUGIN_DISMISS_GUARD_MS = 600;

  function send(message) {
    try {
      window.DSHNotify.postMessage(JSON.stringify(message));
    } catch (error) {
      // A ponte pode não existir em uma página de erro.
    }
  }

  function isVisibleElement(element) {
    if (!element || element.hidden) {
      return false;
    }
    var rect = element.getBoundingClientRect();
    if (rect.width <= 0 || rect.height <= 0) {
      return false;
    }
    var style = window.getComputedStyle(element);
    return !style || (style.visibility !== 'hidden'
      && style.display !== 'none');
  }

  function updateLastSeenSession() {
    var nodes = document.querySelectorAll('[data-conversation-session]');
    for (var i = 0; i < nodes.length; i++) {
      var element = nodes[i];
      if (!isVisibleElement(element)) {
        continue;
      }
      var id = element.getAttribute('data-conversation-session');
      if (id) {
        lastSessionId = String(id);
        return;
      }
    }
  }

  function settingsDialog() {
    var dialogs = document.querySelectorAll(
      '[data-shortcut-modal="settings"][aria-modal="true"]');
    for (var i = 0; i < dialogs.length; i++) {
      if (isVisibleElement(dialogs[i])) {
        return dialogs[i];
      }
    }
    return null;
  }

  function globalPanelElement() {
    var panels = document.querySelectorAll('[data-global-panel]');
    for (var i = 0; i < panels.length; i++) {
      if (isVisibleElement(panels[i])) {
        return panels[i];
      }
    }
    return null;
  }

  function blockingOverlay() {
    var overlays = document.querySelectorAll(
      '[role="dialog"][aria-modal="true"], [data-menu-popup], [role="menu"]');
    for (var i = 0; i < overlays.length; i++) {
      if (isVisibleElement(overlays[i])) {
        return overlays[i];
      }
    }
    return null;
  }

  function notifyPluginBackState(settingsOpen, pluginPageOpen,
                                 previousSessionAvailable, swipeAvailable) {
    send({
      type: 'pluginBackState',
      settingsOpen: !!settingsOpen,
      pluginPageOpen: !!pluginPageOpen,
      previousSessionAvailable: !!previousSessionAvailable,
      swipeAvailable: !!swipeAvailable
    });
  }

  function reportPluginBackState(force) {
    updateLastSeenSession();
    var settings = settingsDialog() !== null;
    var pluginPage = globalPanelElement() !== null;
    var previous = !!lastSessionId;
    var swipe = pluginPage && previous && !settings
      && !pluginBackTransitionActive && !blockingOverlay();
    var key = (settings ? '1' : '0') + (pluginPage ? '1' : '0')
      + (previous ? '1' : '0') + (swipe ? '1' : '0');
    if (!force && key === lastPluginBackKey) {
      return;
    }
    lastPluginBackKey = key;
    notifyPluginBackState(settings, pluginPage, previous, swipe);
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

  function composerIsWorkspaceTrigger(composer) {
    return !!composer && composer.getAttribute('aria-haspopup') === 'menu';
  }

  function expandedWorkspaceChip() {
    var buttons = document.querySelectorAll(
      'button[aria-haspopup="menu"][aria-expanded="true"]');
    for (var i = 0; i < buttons.length; i++) {
      if (!buttons[i].closest('[data-composer-card]')) {
        return buttons[i];
      }
    }
    return null;
  }

  function syncWorkspacePickerAfterResolve() {
    var composer = document.querySelector('[data-composer-input]');
    var trigger = composerIsWorkspaceTrigger(composer);
    var becameEditable = lastComposerTrigger === true && !trigger
      && !!composer && composer.contentEditable === 'true'
      && document.activeElement === composer;
    lastComposerTrigger = trigger;
    if (!becameEditable || !expandedWorkspaceChip() || !document.body) {
      return;
    }
    // O toque que abriu o seletor começou quando a caixa ainda era o
    // gatilho de espaço (a lista de espaços terminou de carregar depois
    // do clique). Com o editor focado e editável, o seletor não deve
    // continuar aberto por cima da digitação: um pointerdown sintético
    // fora do menu pede o fechamento pelo handler do próprio DSH.
    document.body.dispatchEvent(new PointerEvent('pointerdown', {
      bubbles: true,
      cancelable: true
    }));
  }

  function refreshPanels() {
    refreshTimer = null;
    refreshFrame = null;
    var rightState = rightPanelState();
    report(false, rightState);
    reportBack(false);
    reportSidebarChat(false, rightState);
    reportPluginBackState(false);
    syncPlanSelection();
    syncWorkspacePickerAfterResolve();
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

  function dispatchEscapeKey() {
    document.dispatchEvent(new KeyboardEvent('keydown', {
      key: 'Escape',
      code: 'Escape',
      keyCode: 27,
      bubbles: true,
      cancelable: true
    }));
  }

  function usableRightToggle() {
    var toggles = document.querySelectorAll(
      PANEL_SELECTOR + ' [data-sidebar-right-toggle]');
    for (var i = 0; i < toggles.length; i++) {
      var toggle = toggles[i];
      if (!toggle.disabled && isVisibleElement(toggle)) {
        return toggle;
      }
    }
    return null;
  }

  function findSessionRow() {
    var rows = document.querySelectorAll('[data-row-key^="session:"]');
    var selected = null;
    for (var i = 0; i < rows.length; i++) {
      var row = rows[i];
      if (row.getAttribute('aria-selected') === 'true' && !selected) {
        selected = row;
      }
      if (lastSessionId
          && row.getAttribute('data-row-key') === 'session:' + lastSessionId) {
        return row;
      }
    }
    return selected;
  }

  function reducedMotionPreferred() {
    return typeof window.matchMedia === 'function'
      && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  }

  function pluginExitReady() {
    return !globalPanelElement()
      && !!document.querySelector('[data-conversation-session]');
  }

  function waitForPluginExit() {
    return new Promise(function (resolve) {
      if (pluginExitReady()) {
        resolve();
        return;
      }
      var startedAt = Date.now();
      var settled = false;
      var observer = null;
      var timer = null;
      var finish = function () {
        if (settled) {
          return;
        }
        settled = true;
        if (observer !== null) {
          observer.disconnect();
        }
        if (timer !== null) {
          clearTimeout(timer);
        }
        resolve();
      };
      var onExitMutation = function () {
        if (pluginExitReady() || Date.now() - startedAt >= 600) {
          finish();
        }
      };
      observer = new MutationObserver(onExitMutation);
      observer.observe(document.documentElement, {
        subtree: true,
        childList: true,
        attributes: true,
        attributeFilter: [
          'data-global-panel',
          'data-conversation-session',
          'hidden',
          'class',
          'style'
        ]
      });
      timer = setTimeout(function () {
        if (pluginExitReady() || Date.now() - startedAt >= 600) {
          finish();
        }
      }, 600);
    });
  }

  function animatePluginBack(row) {
    if (pluginBackTransitionActive) {
      return true;
    }
    if (typeof document.startViewTransition !== 'function'
        || reducedMotionPreferred()) {
      return false;
    }
    var root = document.documentElement;
    try {
      pluginBackTransitionActive = true;
      root.classList.add('dsh-plugin-back-transition');
      void root.offsetWidth;
      var transition = document.startViewTransition(function () {
        row.click();
        return waitForPluginExit();
      });
      var finish = function () {
        pluginBackTransitionActive = false;
        root.classList.remove('dsh-plugin-back-transition');
        reportPluginBackState(false);
      };
      if (transition && transition.finished
          && typeof transition.finished.then === 'function') {
        transition.finished.then(finish, finish);
      } else {
        finish();
      }
      return true;
    } catch (error) {
      pluginBackTransitionActive = false;
      root.classList.remove('dsh-plugin-back-transition');
      return false;
    }
  }

  function closePluginToSession(row) {
    if (!row) {
      return false;
    }
    if (animatePluginBack(row)) {
      return true;
    }
    row.click();
    return true;
  }

  function rememberConversationScroll() {
    var nodes = document.querySelectorAll('[data-conversation-scroll]');
    var positions = [];
    for (var i = 0; i < nodes.length; i++) {
      if (nodes[i].closest
          && nodes[i].closest('[data-dsh-conversation-cache]')) {
        continue;
      }
      positions.push({ top: nodes[i].scrollTop, left: nodes[i].scrollLeft });
    }
    conversationScroll = positions;
  }

  function sanitizeConversationSnapshot(root) {
    if (!root) {
      return;
    }
    var overlays = root.querySelectorAll
      ? root.querySelectorAll('[role="dialog"][aria-modal="true"], '
          + '[data-menu-popup], [role="menu"]')
      : [];
    for (var o = overlays.length - 1; o >= 0; o--) {
      if (overlays[o].parentNode) {
        overlays[o].parentNode.removeChild(overlays[o]);
      }
    }
    var remove = [
      'data-conversation-session',
      'data-composer-input',
      'data-composer-seat',
      'data-composer-card',
      'data-composer-overlay',
      'data-approval-key',
      'data-approval-scroll',
      'data-question-key',
      'data-question-scroll',
      'data-plan-review-key',
      'data-chat-running',
      'data-row-key',
      'data-sidebar-chat',
      'data-shortcut-modal',
      'data-menu-popup',
      'aria-modal'
    ];
    var elements = [root];
    var nodes = root.querySelectorAll ? root.querySelectorAll('*') : [];
    for (var i = 0; i < nodes.length; i++) {
      elements.push(nodes[i]);
    }
    for (var j = 0; j < elements.length; j++) {
      var element = elements[j];
      if (!element || element.nodeType !== 1) {
        continue;
      }
      for (var k = 0; k < remove.length; k++) {
        element.removeAttribute(remove[k]);
      }
    }
    root.setAttribute('aria-hidden', 'true');
    root.setAttribute('inert', '');
  }

  function hideConversationSnapshot() {
    if (conversationSnapshotHost && conversationSnapshotHost.parentNode) {
      conversationSnapshotHost.parentNode.removeChild(conversationSnapshotHost);
    }
    if (conversationSnapshotCenter) {
      conversationSnapshotCenter.style.position = conversationSnapshotCenterPosition;
    }
    conversationSnapshotHost = null;
    conversationSnapshotCenter = null;
    conversationSnapshotCenterPosition = '';
  }

  function clearConversationSnapshot() {
    hideConversationSnapshot();
    conversationSnapshot = null;
    conversationScroll = [];
  }

  function showConversationSnapshot(panel) {
    if (!conversationSnapshot || !panel || !panel.parentNode) {
      return;
    }
    if (conversationSnapshotHost && conversationSnapshotHost.parentNode) {
      return;
    }
    var center = panel.parentElement;
    if (!center) {
      return;
    }
    var host = document.createElement('div');
    host.setAttribute('data-dsh-conversation-cache', '');
    host.setAttribute('aria-hidden', 'true');
    host.setAttribute('inert', '');
    host.style.cssText = 'position:absolute;left:0;top:0;width:100%;'
      + 'height:100%;overflow:hidden;pointer-events:none;'
      + 'background:var(--dsw-alias-bg-base);z-index:0;';
    var wrap = document.createElement('div');
    wrap.style.cssText = 'display:flex;flex-direction:column;flex:1;'
      + 'min-width:0;min-height:0;width:100%;height:100%;';
    wrap.appendChild(conversationSnapshot);
    host.appendChild(wrap);
    conversationSnapshotCenter = center;
    conversationSnapshotCenterPosition = center.style.position;
    if (center.style.position !== 'relative'
        && center.style.position !== 'absolute') {
      center.style.position = 'relative';
    }
    center.insertBefore(host, panel);
    var scrollNodes = host.querySelectorAll('[data-conversation-scroll]');
    for (var i = 0; i < scrollNodes.length && i < conversationScroll.length; i++) {
      scrollNodes[i].scrollTop = conversationScroll[i].top;
      scrollNodes[i].scrollLeft = conversationScroll[i].left;
    }
    conversationSnapshotHost = host;
  }

  function restorePluginDragStyles(panel) {
    if (!panel || !pluginDragSaved) {
      return;
    }
    panel.style.position = pluginDragSaved.position;
    panel.style.zIndex = pluginDragSaved.zIndex;
    panel.style.backgroundColor = pluginDragSaved.background;
    panel.style.transition = pluginDragSaved.transition;
    panel.style.transform = pluginDragSaved.transform;
    panel.style.willChange = pluginDragSaved.willChange;
    pluginDragSaved = null;
  }

  function resetPluginDragPanel(panel) {
    if (!panel) {
      return;
    }
    var seq = ++pluginDragSeq;
    panel.style.transition = 'transform 140ms cubic-bezier(0.2, 0, 0, 1)';
    panel.style.transform = 'translate3d(0px, 0px, 0px)';
    setTimeout(function () {
      if (seq !== pluginDragSeq) {
        return;
      }
      if (panel.parentNode) {
        restorePluginDragStyles(panel);
      }
      hideConversationSnapshot();
    }, 180);
  }

  window.__dshPluginDrag = function (progress) {
    var value = Number(progress);
    if (!isFinite(value)) {
      return false;
    }
    value = Math.max(0, Math.min(1, value));
    if (!pluginDragActive) {
      if (pluginBackTransitionActive || pluginDragBlocked
          || Date.now() - lastPluginDismissAt < PLUGIN_DISMISS_GUARD_MS
          || settingsDialog() !== null || !globalPanelElement()
          || blockingOverlay()) {
        return false;
      }
      pluginDragPanel = globalPanelElement();
      if (!pluginDragPanel) {
        return false;
      }
      pluginDragActive = true;
      pluginDragProgress = 0;
      pluginDragSeq++;
      pluginDragSaved = {
        position: pluginDragPanel.style.position,
        zIndex: pluginDragPanel.style.zIndex,
        background: pluginDragPanel.style.backgroundColor,
        transition: pluginDragPanel.style.transition,
        transform: pluginDragPanel.style.transform,
        willChange: pluginDragPanel.style.willChange
      };
      pluginDragPanel.style.transition = 'none';
      pluginDragPanel.style.willChange = 'transform';
      pluginDragPanel.style.position = 'relative';
      pluginDragPanel.style.zIndex = '1';
      pluginDragPanel.style.backgroundColor = 'var(--dsw-alias-bg-base)';
      showConversationSnapshot(pluginDragPanel);
    }
    pluginDragProgress = value;
    pluginDragPanel.style.transform =
      'translate3d(' + (-value * window.innerWidth) + 'px, 0px, 0px)';
    return true;
  };

  window.__dshPluginDragEnd = function (commit) {
    if (!pluginDragActive || !pluginDragPanel) {
      return false;
    }
    var panel = pluginDragPanel;
    var progress = pluginDragProgress;
    pluginDragActive = false;
    pluginDragPanel = null;
    pluginDragProgress = 0;
    if (!commit) {
      resetPluginDragPanel(panel);
      return false;
    }
    updateLastSeenSession();
    if (pluginBackTransitionActive
        || Date.now() - lastPluginDismissAt < PLUGIN_DISMISS_GUARD_MS
        || settingsDialog() !== null || blockingOverlay()) {
      resetPluginDragPanel(panel);
      return false;
    }
    var row = findSessionRow();
    if (!row) {
      resetPluginDragPanel(panel);
      return false;
    }
    lastPluginDismissAt = Date.now();
    pluginBackTransitionActive = true;
    reportPluginBackState(false);
    var remaining = Math.max(0, 1 - progress);
    var duration = reducedMotionPreferred() ? 0
      : Math.max(54, Math.min(110, Math.round(110 * remaining)));
    panel.style.transition = duration > 0
      ? 'transform ' + duration + 'ms cubic-bezier(0.2, 0, 0, 1)'
      : 'none';
    panel.style.transform = 'translate3d(-100%, 0px, 0px)';
    var seq = ++pluginDragSeq;
    var clickDelay = duration > 0 ? 16 : 0;
    setTimeout(function () {
      if (seq !== pluginDragSeq) {
        return;
      }
      row.click();
      waitForPluginExit().then(function () {
        if (seq !== pluginDragSeq) {
          return;
        }
        if (globalPanelElement()) {
          resetPluginDragPanel(panel);
        } else {
          if (panel.parentNode) {
            restorePluginDragStyles(panel);
          }
          hideConversationSnapshot();
          conversationSnapshot = null;
        }
        pluginBackTransitionActive = false;
        reportPluginBackState(false);
      });
    }, clickDelay);
    return true;
  };

  window.__dshReturnToSession = function () {
    updateLastSeenSession();
    if (pluginBackTransitionActive) {
      return true;
    }
    var settings = settingsDialog();
    var pluginPage = globalPanelElement();
    if (!settings && !pluginPage && !isRightOpen) {
      return true;
    }
    var modals = document.querySelectorAll(
      '[role="dialog"][aria-modal="true"], [data-menu-popup], [role="menu"]');
    if (modals.length > 0) {
      var topModal = modals[modals.length - 1];
      if (!settings || !settings.contains(topModal)) {
        dispatchEscapeKey();
        return true;
      }
    }
    if (settings) {
      dispatchEscapeKey();
      return true;
    }
    if (isRightOpen) {
      var toggle = usableRightToggle();
      if (toggle) {
        toggle.click();
        return true;
      }
      if (!pluginPage) {
        return false;
      }
    }
    if (pluginPage) {
      var row = findSessionRow();
      return closePluginToSession(row);
    }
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

  function pluginContentOwnsDrag(target, pluginRoot) {
    if (!pluginRoot || !target || typeof target.closest !== 'function') {
      return false;
    }
    if (target.closest('[data-menu-popup], [role="menu"], '
        + '[role="dialog"][aria-modal="true"]')) {
      return true;
    }
    var editable = target.closest(
      'input, textarea, select, [role="textbox"], [contenteditable]');
    if (editable
        && editable.getAttribute('contenteditable') !== 'false') {
      return true;
    }
    var selection = window.getSelection();
    if (!selection || selection.isCollapsed || selection.rangeCount === 0) {
      return false;
    }
    var range = selection.getRangeAt(0);
    return !!range && pluginRoot.contains(range.commonAncestorContainer);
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
    pluginDragBlocked = false;
    if (!event.touches || event.touches.length !== 1) {
      reportHorizontal(false);
      reportPlanHandle(false);
      return;
    }
    var pluginRoot = null;
    if (!isLeftOpen && !isRightOpen) {
      pluginRoot = globalPanelElement();
      if (!pluginRoot) {
        reportHorizontal(false);
        reportPlanHandle(false);
        return;
      }
    }
    var horizontal = hasHorizontalContent(event.target);
    if (pluginRoot) {
      horizontal = horizontal
        || pluginContentOwnsDrag(event.target, pluginRoot);
      pluginDragBlocked = horizontal;
    }
    reportHorizontal(horizontal);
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

  document.addEventListener('pointerdown', function (event) {
    var chip = expandedWorkspaceChip();
    if (!chip) {
      return;
    }
    var target = event.target;
    if (!target || typeof target.closest !== 'function') {
      return;
    }
    if (target.closest('[role="menu"]') || chip.contains(target)) {
      return;
    }
    lastPickerOutsideCloseAt = performance.now();
  }, true);
  document.addEventListener('click', function (event) {
    if (performance.now() - lastPickerOutsideCloseAt > REOPEN_GUARD_MS) {
      return;
    }
    var target = event.target;
    if (!target || typeof target.closest !== 'function') {
      return;
    }
    var composer = target.closest('[data-composer-input]');
    if (!composerIsWorkspaceTrigger(composer)) {
      return;
    }
    // O seletor acabou de fechar por um toque fora dele; o clique do
    // mesmo gesto não deve reabri-lo pela caixa ainda em modo gatilho.
    // O chip do espaço continua abrindo o seletor na hora.
    event.preventDefault();
    event.stopPropagation();
  }, true);

  var observer = new MutationObserver(scheduleRefresh);
  observer.observe(document.documentElement, {
    subtree: true,
    childList: true,
    attributes: true,
    attributeFilter: [
      'aria-modal',
      'data-sidebar-right-open',
      'data-sidebar-right-panel',
      'data-global-panel',
      'data-menu-popup',
      'hidden',
      'data-conversation-session',
      'aria-haspopup'
    ]
  });
  // Abrir ou fechar a página de plugin precisa armar ou desarmar o gesto
  // nativo na hora, sem esperar os 200 ms do agrupamento do estado dos painéis.
  var pluginStateObserver = new MutationObserver(reportPluginStateNow);
  function reportPluginStateNow() {
    reportPluginBackState(false);
  }
  pluginStateObserver.observe(document.documentElement, {
    subtree: true,
    attributes: true,
    attributeFilter: [
      'aria-modal',
      'data-menu-popup',
      'data-global-panel',
      'hidden',
      'data-conversation-session'
    ]
  });
  document.addEventListener('scroll', function (event) {
    var target = event.target;
    if (!target || typeof target.matches !== 'function'
        || !target.matches('[data-conversation-scroll]')
        || (target.closest
        && target.closest('[data-dsh-conversation-cache]'))) {
      return;
    }
    rememberConversationScroll();
  }, true);
  function onConversationCacheMutation(mutations) {
    for (var i = 0; i < mutations.length; i++) {
      var mutation = mutations[i];
      if (mutation.type !== 'childList') {
        continue;
      }
      var added = mutation.addedNodes;
      for (var a = 0; a < added.length; a++) {
        var addedNode = added[a];
        if (addedNode.nodeType !== 1) {
          continue;
        }
        if ((addedNode.matches
            && addedNode.matches('[data-conversation-session]'))
            || (addedNode.querySelector
            && addedNode.querySelector('[data-conversation-session]'))) {
          clearConversationSnapshot();
        }
      }
      var removed = mutation.removedNodes;
      for (var r = 0; r < removed.length; r++) {
        var removedNode = removed[r];
        if (removedNode.nodeType !== 1) {
          continue;
        }
        if ((removedNode.matches
            && removedNode.matches('[data-conversation-session]'))
            || (removedNode.querySelector
            && removedNode.querySelector('[data-conversation-session]'))) {
          if (document.querySelector('[data-global-panel]')) {
            sanitizeConversationSnapshot(removedNode);
            hideConversationSnapshot();
            conversationSnapshot = removedNode;
          }
        }
      }
    }
  }
  var conversationCacheObserver = new MutationObserver(onConversationCacheMutation);
  conversationCacheObserver.observe(document.documentElement, {
    subtree: true,
    childList: true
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
    lastPluginBackKey = '0000';
    notifyPluginBackState(false, false, false, false);
    isLeftOpen = false;
    isRightOpen = false;
    last = '00';
    lastPlanFullscreen = false;
    lastComposerTrigger = null;
    lastPickerOutsideCloseAt = -10000;
    lastPluginDismissAt = -10000;
    pluginBackTransitionActive = false;
    pluginDragBlocked = false;
    pluginDragActive = false;
    pluginDragSeq++;
    if (pluginDragPanel) {
      restorePluginDragStyles(pluginDragPanel);
    }
    hideConversationSnapshot();
    conversationSnapshot = null;
    conversationScroll = [];
    pluginDragPanel = null;
    pluginDragProgress = 0;
    var root = document.documentElement;
    if (root && root.classList) {
      root.classList.remove('dsh-plan-preview-fullscreen');
      root.classList.remove('dsh-plugin-back-transition');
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
    reportPluginBackState(true);
    syncPlanSelection();
    syncWorkspacePickerAfterResolve();
  });
  rememberConversationScroll();
  var initialRightState = rightPanelState();
  report(true, initialRightState);
  reportBack(true);
  reportSidebarChat(true, initialRightState);
  reportPluginBackState(true);
  syncPlanSelection();
})();
