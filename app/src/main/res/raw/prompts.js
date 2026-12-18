(function () {
  'use strict';

  if (window.__dshPrompts) {
    return;
  }

  var enabled = false;
  var label = '';
  var buttonId = 'dsh-prompt-button';
  var styleId = 'dsh-prompt-style';
  var ensureTimer = null;
  var observing = false;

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
        + '#dsh-prompt-button:active { background: rgba(128, 128, 128, 0.18); }';
    (document.head || document.documentElement).appendChild(style);
  }

  function removeButton() {
    var button = document.getElementById(buttonId);
    if (button && button.parentNode) {
      button.parentNode.removeChild(button);
    }
  }

  function ensureButton() {
    if (!enabled || document.getElementById(buttonId)) {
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
    button.title = label;
    button.innerHTML = '<svg width="20" height="20" viewBox="0 0 24 24"'
        + ' fill="none" stroke="currentColor" stroke-width="2"'
        + ' stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">'
        + '<path d="M4 6h16"/><path d="M4 12h10"/><path d="M4 18h7"/>'
        + '<path d="M18 14v6"/><path d="M15 17h6"/></svg>';
    button.addEventListener('click', function (event) {
      event.preventDefault();
      event.stopPropagation();
      try {
        if (window.DSHNotify
            && typeof window.DSHNotify.postMessage === 'function') {
          window.DSHNotify.postMessage(JSON.stringify({ type: 'openPromptLibrary' }));
        }
      } catch (error) {
        console.log('[DSHPrompts] ponte indisponível: ' + error);
      }
    });
    slot.appendChild(button);
  }

  function scheduleEnsureButton() {
    if (!enabled || document.getElementById(buttonId)) {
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

  var observer = new MutationObserver(scheduleEnsureButton);
  window.addEventListener('pagehide', function () {
    if (ensureTimer !== null) {
      clearTimeout(ensureTimer);
      ensureTimer = null;
    }
  });

  function updateButtonLabel() {
    var button = document.getElementById(buttonId);
    if (button) {
      button.setAttribute('aria-label', label);
      button.title = label;
    }
  }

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
        observer.disconnect();
        observing = false;
        removeButton();
        var style = document.getElementById(styleId);
        if (style && style.parentNode) {
          style.parentNode.removeChild(style);
        }
      }
    }
  };
})();
