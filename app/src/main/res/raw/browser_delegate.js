(function () {
  'use strict';

  if (window.__dshBrowserDelegate) {
    return;
  }

  var SELECTOR = 'iframe[data-sidebar-browser-frame="iframe"]';
  var delegated = new WeakSet();
  var scanPending = false;

  function enabled() {
    return window.__dshInAppBrowserEnabled === true;
  }

  function send(url) {
    try {
      if (window.DSHNotify
          && typeof window.DSHNotify.postMessage === 'function') {
        window.DSHNotify.postMessage(JSON.stringify({
          type: 'openBrowser',
          url: url
        }));
        return true;
      }
    } catch (error) {
      // A ponte pode não estar pronta nesta página: o quadro fica para a
      // próxima varredura, sem marcar como delegado.
    }
    return false;
  }

  function showNotice(frame) {
    try {
      var label = String(window.__dshBrowserDelegateLabel || '');
      var host = frame.parentElement;
      if (!host || !label) {
        return;
      }
      if (host.querySelector('[data-dsh-browser-delegate-notice]')) {
        return;
      }
      if (window.getComputedStyle(host).position === 'static') {
        host.style.position = 'relative';
      }
      var box = document.createElement('div');
      box.setAttribute('data-dsh-browser-delegate-notice', 'true');
      box.textContent = label;
      box.style.cssText = 'position:absolute;inset:0;display:flex;'
        + 'align-items:center;justify-content:center;padding:24px;'
        + 'text-align:center;font:14px sans-serif;z-index:1;'
        + 'pointer-events:none;';
      host.appendChild(box);
    } catch (error) {
      // O aviso é decorativo: falhar nele não impede a delegação.
    }
  }

  function handle(frame) {
    if (!enabled() || delegated.has(frame)) {
      return;
    }
    var src = frame.src || '';
    if (!/^https?:\/\//i.test(src)) {
      return;
    }
    delegated.add(frame);
    if (!send(src)) {
      delegated.delete(frame);
      return;
    }
    showNotice(frame);
    try {
      frame.setAttribute('src', 'about:blank');
    } catch (error) {
      // O navegador nativo já recebeu o endereço.
    }
  }

  function scan() {
    if (!enabled()) {
      return;
    }
    var frames = document.querySelectorAll(SELECTOR);
    for (var i = 0; i < frames.length; i++) {
      handle(frames[i]);
    }
  }

  function scheduleScan() {
    if (scanPending) {
      return;
    }
    scanPending = true;
    setTimeout(function () {
      scanPending = false;
      scan();
    }, 200);
  }

  window.__dshBrowserDelegate = { scan: scan };
  scan();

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
})();
