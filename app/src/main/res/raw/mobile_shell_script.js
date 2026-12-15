(function () {
  'use strict';

  if (window.__dshMobileShell) {
    return;
  }

  var state = {
    enabled: false,
    enterNewline: false,
    keyboardOpen: false
  };
  var expandedClass = 'dsh-composer-expanded';

  function composerOf(target) {
    if (!target || typeof target.closest !== 'function') {
      return null;
    }
    return target.closest('[data-composer-input]');
  }

  function syncClasses() {
    var root = document.documentElement;
    if (!root) {
      return;
    }
    if (state.enabled) {
      root.classList.add('dsh-mobile-shell');
    } else {
      root.classList.remove('dsh-mobile-shell');
    }
    if (state.enabled && state.keyboardOpen) {
      root.classList.add('dsh-keyboard-open');
    } else {
      root.classList.remove('dsh-keyboard-open');
    }
  }

  function insertNewline(composer) {
    if (!composer) {
      return false;
    }
    if (composer.isContentEditable) {
      try {
        // O compositor do DSH usa Lexical. Enter com Shift cria a nova linha
        // pelo próprio editor, sem enviar a mensagem.
        var synthetic = new KeyboardEvent('keydown', {
          key: 'Enter',
          code: 'Enter',
          keyCode: 13,
          which: 13,
          shiftKey: true,
          bubbles: true,
          cancelable: true
        });
        composer.dispatchEvent(synthetic);
        return true;
      } catch (error) {
        return false;
      }
    }
    if (composer.tagName === 'TEXTAREA' || composer.tagName === 'INPUT') {
      var start = composer.selectionStart;
      var end = composer.selectionEnd;
      if (typeof start === 'number' && typeof end === 'number') {
        var value = composer.value || '';
        composer.value = value.slice(0, start) + '\n' + value.slice(end);
        var next = start + 1;
        try {
          composer.setSelectionRange(next, next);
        } catch (error) {
          // Campo sem seleção programável.
        }
        composer.dispatchEvent(new Event('input', { bubbles: true }));
        return true;
      }
    }
    return false;
  }

  function onKeyDown(event) {
    if (!state.enabled || !state.enterNewline || !state.keyboardOpen) {
      return;
    }
    if (event.key !== 'Enter' || event.shiftKey || event.ctrlKey
        || event.metaKey || event.altKey) {
      return;
    }
    if (event.isComposing || event.keyCode === 229) {
      return;
    }
    var composer = composerOf(event.target);
    if (!composer) {
      return;
    }
    event.preventDefault();
    event.stopPropagation();
    event.stopImmediatePropagation();
    insertNewline(composer);
  }

  function onFocusIn(event) {
    if (!state.enabled) {
      return;
    }
    var composer = composerOf(event.target);
    if (composer) {
      composer.classList.add(expandedClass);
    }
  }

  function onFocusOut(event) {
    if (!state.enabled) {
      return;
    }
    var composer = composerOf(event.target);
    if (composer) {
      composer.classList.remove(expandedClass);
    }
  }

  document.addEventListener('keydown', onKeyDown, true);
  document.addEventListener('focusin', onFocusIn, true);
  document.addEventListener('focusout', onFocusOut, true);

  window.__dshMobileShell = {
    set: function (enabled, enterNewline, keyboardOpen) {
      state.enabled = !!enabled;
      state.enterNewline = !!enterNewline;
      state.keyboardOpen = !!keyboardOpen;
      syncClasses();
      if (!state.enabled) {
        var expanded = document.querySelectorAll('.' + expandedClass);
        for (var i = 0; i < expanded.length; i += 1) {
          expanded[i].classList.remove(expandedClass);
        }
      }
    },
    setKeyboardOpen: function (open) {
      state.keyboardOpen = !!open;
      syncClasses();
    }
  };
  syncClasses();
})();
