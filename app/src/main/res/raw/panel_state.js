(function () {
  if (window.__dshPanelStateReady) {
    return;
  }
  window.__dshPanelStateReady = true;
  var last = '';

  function leftOpen() {
    var buttons = document.querySelectorAll('[data-sidebar-toggle]');
    for (var i = 0; i < buttons.length; i++) {
      if (buttons[i].closest('[aria-modal="true"]')) {
        return true;
      }
    }
    return false;
  }

  function rightOpen() {
    var panels = document.querySelectorAll(
      '[data-sidebar-right-session][data-sidebar-right-open]');
    for (var i = 0; i < panels.length; i++) {
      var panel = panels[i];
      if (panel.hidden) {
        continue;
      }
      var rect = panel.getBoundingClientRect();
      if (rect.width > 0 && rect.height > 0) {
        return true;
      }
    }
    return false;
  }

  function report(force) {
    var left = leftOpen();
    var right = rightOpen();
    var key = (left ? '1' : '0') + (right ? '1' : '0');
    if (!force && key === last) {
      return;
    }
    last = key;
    try {
      window.DSHNotify.panelState(left, right);
    } catch (error) {
      // A ponte pode não existir em uma página de erro.
    }
  }

  function isWideElement(node) {
    if (!node || node.nodeType !== 1) {
      return false;
    }
    var style = window.getComputedStyle(node);
    var overflowX = style ? style.overflowX : '';
    if ((overflowX === 'auto' || overflowX === 'scroll' || overflowX === 'overlay')
        && node.scrollWidth > node.clientWidth + 2) {
      return true;
    }
    var rect = node.getBoundingClientRect();
    return rect.width > window.innerWidth + 2;
  }

  function hasHorizontalContent(target) {
    var node = target;
    while (node && node !== document.documentElement) {
      if (isWideElement(node)) {
        return true;
      }
      node = node.parentElement;
    }
    return false;
  }

  function reportHorizontal(horizontal) {
    try {
      if (window.DSHNotify
          && typeof window.DSHNotify.horizontalScroll === 'function') {
        window.DSHNotify.horizontalScroll(!!horizontal);
      }
    } catch (error) {
      // A ponte pode não existir em uma página de erro.
    }
  }

  document.addEventListener('touchstart', function (event) {
    if (!event.touches || event.touches.length !== 1) {
      reportHorizontal(false);
      return;
    }
    reportHorizontal(hasHorizontalContent(event.target));
  }, { capture: true, passive: true });
  document.addEventListener('touchend', function () {
    reportHorizontal(false);
  }, { capture: true, passive: true });
  document.addEventListener('touchcancel', function () {
    reportHorizontal(false);
  }, { capture: true, passive: true });

  var observer = new MutationObserver(function () {
    report(false);
  });
  observer.observe(document.documentElement, {
    subtree: true,
    attributes: true,
    attributeFilter: ['aria-modal', 'data-sidebar-right-open', 'hidden']
  });
  window.addEventListener('pagehide', function () {
    try {
      window.DSHNotify.panelState(false, false);
      if (typeof window.DSHNotify.horizontalScroll === 'function') {
        window.DSHNotify.horizontalScroll(false);
      }
    } catch (error) {
      // Nada a fazer ao sair da página.
    }
  });
  report(true);
})();
