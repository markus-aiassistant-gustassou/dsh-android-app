(function () {
  'use strict';

  if (window.__dshVoice) {
    return;
  }

  var enabled = false;
  var label = '';
  var buttonId = 'dsh-voice-button';
  var styleId = 'dsh-voice-style';
  var ensureTimer = null;
  var observing = false;

  function ensureStyle() {
    if (document.getElementById(styleId)) {
      return;
    }
    var style = document.createElement('style');
    style.id = styleId;
    style.textContent = '#dsh-voice-button {'
        + 'display: inline-flex; align-items: center; justify-content: center;'
        + 'width: 36px; height: 36px; padding: 0; margin: 0;'
        + 'border: 0; border-radius: 50%; background: transparent;'
        + 'color: inherit; cursor: pointer; vertical-align: middle; }'
        + '#dsh-voice-button:active { background: rgba(128, 128, 128, 0.18); }';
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
    var seat = document.querySelector('[data-composer-seat]');
    if (!seat) {
      return;
    }
    ensureStyle();
    var button = document.createElement('button');
    button.id = buttonId;
    button.type = 'button';
    button.setAttribute('data-dsh-voice', 'true');
    button.setAttribute('aria-label', label);
    button.title = label;
    button.innerHTML = '<svg width="20" height="20" viewBox="0 0 24 24"'
        + ' fill="none" stroke="currentColor" stroke-width="2"'
        + ' stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">'
        + '<path d="M12 1a3 3 0 0 0-3 3v8a3 3 0 0 0 6 0V4a3 3 0 0 0-3-3z"/>'
        + '<path d="M19 10v2a7 7 0 0 1-14 0v-2"/>'
        + '<line x1="12" y1="19" x2="12" y2="23"/>'
        + '<line x1="8" y1="23" x2="16" y2="23"/></svg>';
    button.addEventListener('click', function (event) {
      event.preventDefault();
      event.stopPropagation();
      try {
        if (window.DSHNotify
            && typeof window.DSHNotify.postMessage === 'function') {
          window.DSHNotify.postMessage(JSON.stringify({ type: 'startVoice' }));
        }
      } catch (error) {
        console.log('[DSHVoice] ponte indisponível: ' + error);
      }
    });
    seat.appendChild(button);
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
    observer.disconnect();
    observing = false;
  });
  window.addEventListener('pageshow', function (event) {
    if (event.persisted && enabled) {
      window.__dshVoice.setEnabled(true, label);
    }
  });

  function updateButtonLabel() {
    var button = document.getElementById(buttonId);
    if (button) {
      button.setAttribute('aria-label', label);
      button.title = label;
    }
  }

  window.__dshVoice = {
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
