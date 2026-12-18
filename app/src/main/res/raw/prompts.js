(function () {
  'use strict';

  if (window.__dshPrompts) {
    return;
  }

  var enabled = false;
  var label = '';
  var buttonId = 'dsh-prompt-button';
  var menuId = 'dsh-prompts-menu';
  var styleId = 'dsh-prompt-style';
  var ensureTimer = null;
  var observing = false;
  var activeToken = null;
  var menuData = null;
  var menu = null;
  var currentPane = 'root';
  var listening = false;

  var iconPlus = '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor"'
      + ' stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">'
      + '<path d="M12 5v14"/><path d="M5 12h14"/></svg>';
  var iconBack = '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor"'
      + ' stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">'
      + '<path d="M15 18l-6-6 6-6"/></svg>';
  var iconTrash = '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor"'
      + ' stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">'
      + '<path d="M4 7h16"/><path d="M9 7V4h6v3"/>'
      + '<path d="M6 7l1 13h10l1-13"/><path d="M10 11v5"/>'
      + '<path d="M14 11v5"/></svg>';

  function ensureStyle() {
    if (document.getElementById(styleId)) {
      return;
    }
    var style = document.createElement('style');
    style.id = styleId;
    style.textContent = '#dsh-prompt-button {'
        + 'display: inline-flex; align-items: center; justify-content: center;'
        + 'width: 36px; height: 36px; padding: 0; margin: 0;'
        + 'border: 0; border-radius: 50%; background: transparent;'
        + 'color: inherit; cursor: pointer; vertical-align: middle; }'
        + '#dsh-prompt-button:active,'
        + '#dsh-prompt-button[aria-expanded="true"] {'
        + 'background: rgba(128, 128, 128, 0.18); }'
        + '#dsh-prompts-menu {'
        + 'position: fixed; z-index: 1100; box-sizing: border-box;'
        + 'display: flex; flex-direction: column; padding: 4px;'
        + 'width: max-content; min-width: min(240px, calc(100vw - 24px));'
        + 'max-width: min(360px, calc(100vw - 24px));'
        + 'overflow-y: auto; overscroll-behavior: contain;'
        + 'border-radius: var(--dsw-radius-lg, 16px);'
        + 'background: var(--dsw-menu-surface-fill, Canvas);'
        + '-webkit-backdrop-filter: var(--dsw-menu-backdrop-filter, blur(20px));'
        + 'backdrop-filter: var(--dsw-menu-backdrop-filter, blur(20px));'
        + 'box-shadow: var(--dsw-elevation-prominent,'
        + ' 0 10px 30px rgba(0, 0, 0, 0.18));'
        + 'color: var(--dsw-alias-label-primary, CanvasText);'
        + 'font-family: inherit; -webkit-tap-highlight-color: transparent;'
        + 'animation: dsh-prompts-in 100ms ease-out; }'
        + '#dsh-prompts-menu * { box-sizing: border-box; }'
        + '#dsh-prompts-menu button[role="menuitem"] {'
        + 'display: flex; align-items: center; gap: 8px; width: 100%;'
        + 'min-height: 44px; margin: 0; padding: 8px 10px;'
        + 'border: 0; border-radius: var(--dsw-radius-md, 8px);'
        + 'background: transparent; color: inherit; font: inherit;'
        + 'font-size: 13px; line-height: 20px; text-align: left;'
        + 'cursor: pointer; -webkit-appearance: none; appearance: none; }'
        + '#dsh-prompts-menu button[role="menuitem"]:active {'
        + 'background: var(--dsw-alias-interactive-bg-hover,'
        + ' rgba(128, 128, 128, 0.14)); }'
        + '@media (hover: hover) {'
        + '#dsh-prompts-menu button[role="menuitem"]:hover {'
        + 'background: var(--dsw-alias-interactive-bg-hover,'
        + ' rgba(128, 128, 128, 0.08)); } }'
        + '#dsh-prompts-menu button[role="menuitem"]:focus-visible {'
        + 'outline: 2px solid var(--dsw-focus-ring-color,'
        + ' var(--dsw-alias-state-business-primary, #4d6bfe));'
        + 'outline-offset: -2px;'
        + 'background: var(--dsw-alias-interactive-bg-hover,'
        + ' rgba(128, 128, 128, 0.08)); }'
        + '#dsh-prompts-menu [data-dsh-prompts-part="icon"] {'
        + 'display: inline-flex; flex: none; align-items: center;'
        + 'justify-content: center; width: 16px; height: 16px; }'
        + '#dsh-prompts-menu [data-dsh-prompts-part="icon"] svg {'
        + 'display: block; width: 16px; height: 16px; }'
        + '#dsh-prompts-menu [data-dsh-prompts-part="label"] {'
        + 'display: block; flex: 1; min-width: 0; overflow: hidden;'
        + 'text-overflow: ellipsis; white-space: nowrap; }'
        + '#dsh-prompts-menu [data-dsh-prompts-part="title"] {'
        + 'padding: 6px 8px; font-size: 11px; line-height: 15px;'
        + 'font-weight: 500;'
        + 'color: var(--dsw-alias-label-tertiary, GrayText); }'
        + '#dsh-prompts-menu [data-dsh-prompts-part="empty"] {'
        + 'padding: 8px 10px; font-size: 12px; line-height: 18px;'
        + 'color: var(--dsw-alias-label-tertiary, GrayText); }'
        + '#dsh-prompts-menu [data-dsh-prompts-part="separator"] {'
        + 'flex: none; height: 0.5px; margin: 3px 8px;'
        + 'background: var(--dsw-alias-border-l2, rgba(128, 128, 128, 0.25)); }'
        + '#dsh-prompts-menu button[data-dsh-prompts-part="delete"] {'
        + 'color: var(--dsw-alias-state-error-primary, #d92d20); }'
        + '#dsh-prompts-menu button[data-dsh-prompts-part="delete"]:active {'
        + 'background: var(--dsw-alias-interactive-bg-hover-danger,'
        + ' rgba(236, 19, 19, 0.08)); }'
        + '@media (hover: hover) {'
        + '#dsh-prompts-menu button[data-dsh-prompts-part="delete"]:hover {'
        + 'background: var(--dsw-alias-interactive-bg-hover-danger,'
        + ' rgba(236, 19, 19, 0.08)); } }'
        + '@keyframes dsh-prompts-in { from { opacity: 0; } to { opacity: 1; } }'
        + '@media (prefers-reduced-motion: reduce) {'
        + '#dsh-prompts-menu { animation-duration: 0ms; } }';
    (document.head || document.documentElement).appendChild(style);
  }

  function notifyNative(message) {
    try {
      if (window.DSHNotify
          && typeof window.DSHNotify.postMessage === 'function') {
        window.DSHNotify.postMessage(JSON.stringify(message));
      }
    } catch (error) {
      console.log('[DSHPrompts] ponte indisponível: ' + error);
    }
  }

  function buttonElement() {
    return document.getElementById(buttonId);
  }

  function composerElement() {
    return document.querySelector('[data-composer-input]');
  }

  function isComposerFocused(input) {
    var el = input || composerElement();
    return !!(el && (document.activeElement === el
        || el.contains(document.activeElement)));
  }

  function updateExpanded(open) {
    var button = buttonElement();
    if (!button) {
      return;
    }
    button.setAttribute('aria-expanded', open ? 'true' : 'false');
    if (open) {
      button.setAttribute('aria-controls', menuId);
    } else {
      button.removeAttribute('aria-controls');
    }
  }

  function removeButton() {
    var button = buttonElement();
    if (button && button.parentNode) {
      button.parentNode.removeChild(button);
    }
  }

  function ensureButton() {
    if (!enabled || buttonElement()) {
      return;
    }
    var card = document.querySelector(
        '[data-composer-seat] [data-composer-card]');
    var slot = card && card.querySelector(
        '[data-slot="conversation.input.left"]');
    if (!slot) {
      return;
    }
    ensureStyle();
    var button = document.createElement('button');
    button.id = buttonId;
    button.type = 'button';
    button.setAttribute('data-dsh-prompts', 'true');
    button.setAttribute('aria-label', label);
    button.setAttribute('aria-haspopup', 'menu');
    button.setAttribute('aria-expanded', 'false');
    button.title = label;
    button.innerHTML = '<svg width="20" height="20" viewBox="0 0 24 24"'
        + ' fill="none" stroke="currentColor" stroke-width="2"'
        + ' stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">'
        + '<path d="M4 6h16"/><path d="M4 12h10"/><path d="M4 18h7"/>'
        + '<path d="M18 14v6"/><path d="M15 17h6"/></svg>';
    var pressHadFocus = false;
    button.addEventListener('mousedown', function (event) {
      event.preventDefault();
    });
    button.addEventListener('pointerdown', function (event) {
      pressHadFocus = isComposerFocused();
      event.preventDefault();
    });
    button.addEventListener('click', function (event) {
      event.preventDefault();
      event.stopPropagation();
      var hadFocus = pressHadFocus || isComposerFocused();
      pressHadFocus = false;
      if (menu) {
        closeMenu(true);
      } else {
        notifyNative({ type: 'openPromptLibrary' });
      }
      if (hadFocus && !isComposerFocused()) {
        var input = composerElement();
        if (input) {
          try {
            input.focus({ preventScroll: true });
          } catch (error) {
            input.focus();
          }
        }
      }
    });
    slot.appendChild(button);
  }

  function scheduleEnsureButton() {
    if (!enabled) {
      return;
    }
    if (menu && !buttonElement()) {
      closeMenu(true);
    }
    if (buttonElement()) {
      return;
    }
    if (ensureTimer !== null) {
      clearTimeout(ensureTimer);
    }
    ensureTimer = setTimeout(function () {
      ensureTimer = null;
      ensureButton();
    }, 200);
  }

  function makeLabel(text) {
    var span = document.createElement('span');
    span.setAttribute('data-dsh-prompts-part', 'label');
    span.textContent = text;
    return span;
  }

  function makeRow(part, icon, text, destructive) {
    var button = document.createElement('button');
    button.type = 'button';
    button.setAttribute('role', 'menuitem');
    if (part) {
      button.setAttribute('data-dsh-prompts-part', part);
    }
    if (destructive) {
      button.setAttribute('data-dsh-prompts-part', 'delete');
    }
    if (icon) {
      var glyph = document.createElement('span');
      glyph.setAttribute('data-dsh-prompts-part', 'icon');
      glyph.setAttribute('aria-hidden', 'true');
      glyph.innerHTML = icon;
      button.appendChild(glyph);
    }
    button.appendChild(makeLabel(text));
    return button;
  }

  function makeSeparator() {
    var separator = document.createElement('div');
    separator.setAttribute('role', 'separator');
    separator.setAttribute('data-dsh-prompts-part', 'separator');
    return separator;
  }

  function renderContent() {
    if (!menu || !menuData) {
      return;
    }
    while (menu.firstChild) {
      menu.removeChild(menu.firstChild);
    }
    var entries = menuData.entries;
    if (currentPane === 'remove' && entries.length === 0) {
      currentPane = 'root';
    }
    if (currentPane === 'root') {
      var title = document.createElement('div');
      title.setAttribute('data-dsh-prompts-part', 'title');
      title.setAttribute('aria-hidden', 'true');
      title.textContent = menuData.title;
      menu.appendChild(title);
      if (entries.length === 0) {
        var empty = document.createElement('div');
        empty.setAttribute('data-dsh-prompts-part', 'empty');
        empty.setAttribute('role', 'status');
        empty.textContent = menuData.empty;
        menu.appendChild(empty);
      } else {
        entries.forEach(function (entry) {
          var row = makeRow('', '', entry.name, false);
          row.title = entry.name;
          row.addEventListener('mousedown', function (event) {
            event.preventDefault();
          });
          row.addEventListener('click', function (event) {
            event.preventDefault();
            event.stopPropagation();
            choosePrompt(entry.id);
          });
          menu.appendChild(row);
        });
      }
      menu.appendChild(makeSeparator());
      var add = makeRow('add', iconPlus, menuData.add, false);
      add.addEventListener('mousedown', function (event) {
        event.preventDefault();
      });
      add.addEventListener('click', function (event) {
        event.preventDefault();
        event.stopPropagation();
        requestAdd();
      });
      menu.appendChild(add);
      if (entries.length > 0) {
        var remove = makeRow('', iconTrash, menuData.remove, true);
        remove.addEventListener('mousedown', function (event) {
          event.preventDefault();
        });
        remove.addEventListener('click', function (event) {
          event.preventDefault();
          event.stopPropagation();
          currentPane = 'remove';
          renderContent();
          positionMenu();
        });
        menu.appendChild(remove);
      }
      return;
    }
    var back = makeRow('back', iconBack, menuData.back, false);
    back.addEventListener('mousedown', function (event) {
      event.preventDefault();
    });
    back.addEventListener('click', function (event) {
      event.preventDefault();
      event.stopPropagation();
      currentPane = 'root';
      renderContent();
      positionMenu();
    });
    menu.appendChild(back);
    menu.appendChild(makeSeparator());
    entries.forEach(function (entry) {
      var row = makeRow('', '', entry.name, true);
      row.title = entry.name;
      row.addEventListener('mousedown', function (event) {
        event.preventDefault();
      });
      row.addEventListener('click', function (event) {
        event.preventDefault();
        event.stopPropagation();
        requestRemove(entry.id);
      });
      menu.appendChild(row);
    });
  }

  function choosePrompt(id) {
    var token = activeToken;
    if (!token) {
      return;
    }
    closeMenu(false);
    var input = composerElement();
    var focused = isComposerFocused(input);
    if (!input || focused) {
      notifyNative({ type: 'promptLibrarySelect', token: token, id: id });
      return;
    }
    // Abrir o menu não mexe no teclado. Só a escolha de um prompt foca o
    // compositor; espere o IME assentar antes de pedir a inserção.
    try {
      input.focus();
    } catch (error) {
      // A inserção nativa ainda tenta focar o campo e avisa se falhar.
    }
    setTimeout(function () {
      if (!input.isConnected) {
        return;
      }
      notifyNative({ type: 'promptLibrarySelect', token: token, id: id });
    }, 300);
  }

  function requestAdd() {
    var token = activeToken;
    if (!token) {
      return;
    }
    closeMenu(false);
    notifyNative({
      type: 'promptLibraryAction',
      token: token,
      action: 'add',
      id: ''
    });
  }

  function requestRemove(id) {
    if (!activeToken) {
      return;
    }
    notifyNative({
      type: 'promptLibraryAction',
      token: activeToken,
      action: 'remove',
      id: id
    });
  }

  function clamp(value, min, max) {
    return Math.min(Math.max(value, min), Math.max(min, max));
  }

  function positionMenu() {
    if (!menu) {
      return;
    }
    var button = buttonElement();
    if (!button) {
      closeMenu(true);
      return;
    }
    var rect = button.getBoundingClientRect();
    if (rect.width <= 0 || rect.height <= 0) {
      return;
    }
    var viewport = window.visualViewport;
    var leftEdge = viewport ? viewport.offsetLeft : 0;
    var topEdge = viewport ? viewport.offsetTop : 0;
    var width = viewport ? viewport.width
        : (window.innerWidth || document.documentElement.clientWidth || 0);
    var height = viewport ? viewport.height
        : (window.innerHeight || document.documentElement.clientHeight || 0);
    var margin = 12;
    var gap = 6;
    var maxWidth = Math.max(120, Math.min(360, width - margin * 2));
    menu.style.minWidth = Math.min(240, maxWidth) + 'px';
    menu.style.maxWidth = maxWidth + 'px';
    menu.style.maxHeight = Math.max(96, Math.min(360, height - margin * 2)) + 'px';
    var size = menu.getBoundingClientRect();
    var maxLeft = leftEdge + width - margin - size.width;
    var left = clamp(rect.left, leftEdge + margin, maxLeft);
    var maxHeight = topEdge + height - margin;
    var spaceAbove = rect.top - topEdge - margin - gap;
    var spaceBelow = maxHeight - rect.bottom - gap;
    var top;
    if (spaceAbove >= Math.min(size.height, 180) || spaceAbove >= spaceBelow) {
      top = Math.max(topEdge + margin, rect.top - gap - size.height);
    } else {
      top = Math.min(maxHeight - size.height, rect.bottom + gap);
    }
    top = clamp(top, topEdge + margin, maxHeight - size.height);
    menu.style.left = Math.round(left) + 'px';
    menu.style.top = Math.round(top) + 'px';
  }

  function onOutsidePointerDown(event) {
    if (!menu) {
      return;
    }
    var target = event.target;
    if (target && menu.contains(target)) {
      return;
    }
    var button = buttonElement();
    if (button && target && (button === target || button.contains(target))) {
      return;
    }
    closeMenu(true);
  }

  function onDocumentKeyDown(event) {
    if (!menu) {
      return;
    }
    if (event.key === 'Escape') {
      event.preventDefault();
      var token = activeToken;
      closeMenu(false);
      if (token) {
        notifyNative({ type: 'promptLibraryDismissed', token: token });
      }
      var button = buttonElement();
      if (button) {
        try {
          button.focus({ preventScroll: true });
        } catch (error) {
          button.focus();
        }
      }
      return;
    }
    var active = document.activeElement;
    if (!active || !menu.contains(active)) {
      return;
    }
    if (event.key !== 'ArrowDown' && event.key !== 'ArrowUp'
        && event.key !== 'Home' && event.key !== 'End') {
      return;
    }
    var rows = menu.querySelectorAll('button[role="menuitem"]:not([disabled])');
    if (rows.length === 0) {
      return;
    }
    var index = Array.prototype.indexOf.call(rows, active);
    var next;
    if (event.key === 'Home') {
      next = 0;
    } else if (event.key === 'End') {
      next = rows.length - 1;
    } else if (event.key === 'ArrowDown') {
      next = index < 0 ? 0 : (index + 1) % rows.length;
    } else {
      next = index < 0 ? rows.length - 1
          : (index - 1 + rows.length) % rows.length;
    }
    event.preventDefault();
    rows[next].focus();
  }

  function onViewportChange() {
    positionMenu();
  }

  function attachOpenListeners() {
    if (listening) {
      return;
    }
    document.addEventListener('pointerdown', onOutsidePointerDown, true);
    document.addEventListener('keydown', onDocumentKeyDown);
    window.addEventListener('resize', onViewportChange);
    window.addEventListener('scroll', onViewportChange, true);
    if (window.visualViewport) {
      window.visualViewport.addEventListener('resize', onViewportChange);
      window.visualViewport.addEventListener('scroll', onViewportChange);
    }
    listening = true;
  }

  function detachOpenListeners() {
    if (!listening) {
      return;
    }
    document.removeEventListener('pointerdown', onOutsidePointerDown, true);
    document.removeEventListener('keydown', onDocumentKeyDown);
    window.removeEventListener('resize', onViewportChange);
    window.removeEventListener('scroll', onViewportChange, true);
    if (window.visualViewport) {
      window.visualViewport.removeEventListener('resize', onViewportChange);
      window.visualViewport.removeEventListener('scroll', onViewportChange);
    }
    listening = false;
  }

  function closeMenu(notifyNative) {
    var token = activeToken;
    detachOpenListeners();
    if (menu && menu.parentNode) {
      menu.parentNode.removeChild(menu);
    }
    menu = null;
    menuData = null;
    activeToken = null;
    currentPane = 'root';
    updateExpanded(false);
    if (notifyNative && token) {
      notifyNative({ type: 'promptLibraryDismissed', token: token });
    }
  }

  function normalizeData(data) {
    var source = data && typeof data === 'object' ? data : {};
    var entries = [];
    if (Array.isArray(source.entries)) {
      source.entries.forEach(function (entry) {
        if (!entry || typeof entry !== 'object') {
          return;
        }
        if (typeof entry.id !== 'string' || entry.id.length === 0
            || typeof entry.name !== 'string') {
          return;
        }
        entries.push({ id: entry.id, name: entry.name });
      });
    }
    return {
      title: typeof source.title === 'string' ? source.title : '',
      empty: typeof source.empty === 'string' ? source.empty : '',
      add: typeof source.add === 'string' ? source.add : '',
      remove: typeof source.remove === 'string' ? source.remove : '',
      back: typeof source.back === 'string' ? source.back : '',
      entries: entries
    };
  }

  function openMenu(token, data) {
    var button = buttonElement();
    if (!button) {
      closeMenu(false);
      return;
    }
    ensureStyle();
    var card = document.createElement('div');
    card.id = menuId;
    card.setAttribute('data-dsh-prompts-menu', 'true');
    card.setAttribute('role', 'menu');
    card.setAttribute('aria-label', data.title);
    card.setAttribute('tabindex', '-1');
    card.addEventListener('mousedown', function (event) {
      event.preventDefault();
    });
    (document.body || document.documentElement).appendChild(card);
    menu = card;
    activeToken = token;
    menuData = data;
    currentPane = 'root';
    renderContent();
    attachOpenListeners();
    updateExpanded(true);
    positionMenu();
  }

  function setMenu(token, data) {
    if (!enabled || typeof token !== 'string' || token.length === 0) {
      return;
    }
    var normalized = normalizeData(data);
    if (menu && activeToken === token) {
      menuData = normalized;
      if (currentPane === 'remove' && normalized.entries.length === 0) {
        currentPane = 'root';
      }
      menu.setAttribute('aria-label', normalized.title);
      renderContent();
      positionMenu();
      return;
    }
    if (menu) {
      closeMenu(false);
    }
    openMenu(token, normalized);
  }

  function updateButtonLabel() {
    var button = buttonElement();
    if (button) {
      button.setAttribute('aria-label', label);
      button.title = label;
    }
  }

  var observer = new MutationObserver(scheduleEnsureButton);
  window.addEventListener('pagehide', function () {
    if (ensureTimer !== null) {
      clearTimeout(ensureTimer);
      ensureTimer = null;
    }
    closeMenu(false);
  });

  window.__dshPrompts = {
    setEnabled: function (value, nextLabel) {
      enabled = !!value;
      if (typeof nextLabel === 'string' && nextLabel.length > 0) {
        label = nextLabel;
      }
      if (ensureTimer !== null) {
        clearTimeout(ensureTimer);
        ensureTimer = null;
      }
      if (enabled) {
        ensureButton();
        updateButtonLabel();
        if (!observing) {
          observer.observe(document.documentElement, {
            childList: true,
            subtree: true
          });
          observing = true;
        }
      } else {
        closeMenu(false);
        observer.disconnect();
        observing = false;
        removeButton();
        var style = document.getElementById(styleId);
        if (style && style.parentNode) {
          style.parentNode.removeChild(style);
        }
      }
    },
    setMenu: setMenu
  };
})();
