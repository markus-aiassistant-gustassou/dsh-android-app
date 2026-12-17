(function () {
  'use strict';

  if (window.__dshNotifyHooks) {
    return;
  }
  window.__dshNotifyHooks = true;

  var bridge = window.DSHNotify;
  if (!bridge) {
    console.log('[DSHNotify] ponte ausente');
    return;
  }

  var lastApproval = null;
  var lastQuestion = null;
  var lastPlan = null;
  var running = false;
  var lastActivity = null;
  var scanTimer = null;
  var scanPending = false;
  var lastScanAt = 0;
  var SCAN_INTERVAL_MS = 200;

  function textOf(element, max) {
    if (!element) {
      return '';
    }
    var text = '';
    try {
      text = element.innerText || element.textContent || '';
    } catch (error) {
      text = '';
    }
    text = String(text).replace(/\s+/g, ' ').trim();
    if (text.length > max) {
      text = text.slice(0, max - 1) + '…';
    }
    return text;
  }

  function post(kind, id, title, body) {
    try {
      bridge.post(kind, String(id || ''), title, body);
    } catch (error) {
      console.log('[DSHNotify] post falhou: ' + error);
    }
  }

  function dismiss(kind) {
    try {
      bridge.dismiss(kind);
    } catch (error) {
      // A notificação pode já ter sido removida.
    }
  }

  function haptic(code) {
    if (window.__dshHapticEnabled === false) {
      return;
    }
    try {
      if (typeof bridge.haptic === 'function') {
        bridge.haptic(code);
      }
    } catch (error) {
      // A ponte pode não ter o método em versões antigas.
    }
  }

  function scanApproval() {
    var card = document.querySelector('[data-approval-key]');
    if (card) {
      var key = card.getAttribute('data-approval-key') || 'approval';
      if (key !== lastApproval) {
        lastApproval = key;
        var body = textOf(document.querySelector('[data-approval-scroll]') || card, 180);
        post('approval', key, '', body);
      }
      return;
    }
    if (lastApproval !== null) {
      lastApproval = null;
      dismiss('approval');
    }
  }

  function scanQuestion() {
    var card = document.querySelector('[data-question-key]');
    if (card) {
      var key = card.getAttribute('data-question-key') || 'question';
      if (key !== lastQuestion) {
        lastQuestion = key;
        var body = textOf(document.querySelector('[data-question-scroll]') || card, 180);
        post('question', key, '', body);
      }
      return;
    }
    if (lastQuestion !== null) {
      lastQuestion = null;
      dismiss('question');
    }
  }

  function scanPlan() {
    var card = document.querySelector('[data-plan-review-key]');
    if (card) {
      var key = card.getAttribute('data-plan-review-key') || 'plan';
      if (key !== lastPlan) {
        lastPlan = key;
        post('plan', key, '', textOf(card, 180));
      }
      return;
    }
    if (lastPlan !== null) {
      lastPlan = null;
      dismiss('plan');
    }
  }

  function lastAnswerText() {
    var nodes = document.querySelectorAll('[data-chat-flow-kind]');
    for (var index = nodes.length - 1; index >= 0; index -= 1) {
      var kind = nodes[index].getAttribute('data-chat-flow-kind');
      if (kind === 'user' || kind === 'steering' || kind === 'turn-process') {
        continue;
      }
      var text = textOf(nodes[index], 180);
      if (text) {
        return text;
      }
    }
    return '';
  }

  function scanRunning() {
    var active = document.querySelector('[data-chat-running]') !== null;
    if (active) {
      running = true;
      return;
    }
    if (!running) {
      return;
    }
    running = false;
    post('turn', String(Date.now()), '', lastAnswerText());
    haptic(1);
  }

  function reportActivity() {
    var active = running || lastApproval !== null
        || lastQuestion !== null || lastPlan !== null;
    if (active === lastActivity) {
      return;
    }
    lastActivity = active;
    try {
      if (typeof bridge.sessionState === 'function') {
        bridge.sessionState(active);
      }
    } catch (error) {
      // A ponte pode não ter o método em versões antigas.
    }
  }

  function scan() {
    scanApproval();
    scanQuestion();
    scanPlan();
    scanRunning();
    reportActivity();
  }

  function runScan() {
    if (scanTimer !== null) {
      clearTimeout(scanTimer);
      scanTimer = null;
    }
    scanPending = false;
    lastScanAt = Date.now();
    scan();
  }

  function scheduleScan() {
    var elapsed = Date.now() - lastScanAt;
    if (elapsed < 0) {
      elapsed = 0;
    }
    if (elapsed >= SCAN_INTERVAL_MS) {
      runScan();
      return;
    }
    scanPending = true;
    if (scanTimer === null) {
      // O timer é criado uma vez por janela e nunca reiniciado a cada
      // mutação; o trailing captura o estado estável quando o fluxo para.
      scanTimer = setTimeout(function () {
        scanTimer = null;
        if (scanPending) {
          runScan();
        }
      }, SCAN_INTERVAL_MS - elapsed);
    }
  }

  try {
    var root = document.body || document.documentElement;
    if (!root) {
      console.log('[DSHNotify] documento ainda vazio');
      return;
    }
    new MutationObserver(scheduleScan).observe(root, {
      childList: true,
      subtree: true,
      attributes: true,
      attributeFilter: [
        'data-approval-key',
        'data-question-key',
        'data-plan-review-key',
        'data-chat-running'
      ]
    });
    window.addEventListener('pagehide', function () {
      if (scanTimer !== null) {
        clearTimeout(scanTimer);
        scanTimer = null;
      }
    });
    console.log('[DSHNotify] pronto');
    scan();
  } catch (error) {
    console.log('[DSHNotify] falhou: ' + error);
  }
})();
