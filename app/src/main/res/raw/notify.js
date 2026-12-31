(function () {
  'use strict';

  if (window.__dshNotifyHooks) {
    return;
  }

  var bridge = window.DSHNotify;
  if (!bridge || typeof bridge.postMessage !== 'function') {
    console.log('[DSHNotify] ponte ausente');
    return;
  }

  var lastApproval = null;
  var lastQuestion = null;
  var lastPlan = null;
  var running = false;
  var lastChatName = '';
  var runningSession = '';
  var lastActivity = null;
  var scanTimer = null;
  var scanPending = false;
  var lastScanAt = 0;
  var SCAN_INTERVAL_MS = 200;

  function send(message) {
    try {
      window.DSHNotify.postMessage(JSON.stringify(message));
      return true;
    } catch (error) {
      console.log('[DSHNotify] post falhou: ' + error);
      return false;
    }
  }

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

  function post(kind, id, title, body, chat) {
    send({
      type: 'post',
      kind: kind,
      id: String(id || ''),
      title: title,
      body: body,
      chat: chat || ''
    });
  }

  function dismiss(kind) {
    send({ type: 'dismiss', kind: kind });
  }

  function haptic(code) {
    if (window.__dshHapticEnabled === false) {
      return;
    }
    send({ type: 'haptic', kind: code });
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

  function titleName() {
    var title = String(document.title || '').replace(/\s+/g, ' ').trim();
    var suffix = ' \u2014 DeepSeek Harness';
    if (title.length > suffix.length
        && title.slice(title.length - suffix.length) === suffix) {
      title = title.slice(0, title.length - suffix.length).trim();
    }
    var cut = title.lastIndexOf(' \u00b7 ');
    if (cut >= 0) {
      title = title.slice(cut + 3).trim();
    }
    if (!title || title === 'DeepSeek Harness') {
      return '';
    }
    if (title.length > 80) {
      title = title.slice(0, 79) + '\u2026';
    }
    return title;
  }

  function chatName(runningElement) {
    // O chat embutido na barra lateral direita não tem cabeçalho próprio:
    // o cabeçalho visível seria o da conversa ao redor, então o nome
    // capturado fica vazio e o aviso usa o título genérico.
    if (runningElement && runningElement.closest
        && runningElement.closest('[data-sidebar-chat]')) {
      return '';
    }
    var headers = document.querySelectorAll('header[data-window-drag]');
    for (var h = 0; h < headers.length; h += 1) {
      var header = headers[h];
      if (!header.querySelector('[data-conversation-header-corner]')) {
        continue;
      }
      var rect = header.getBoundingClientRect();
      if (rect.width <= 0 || rect.height <= 0) {
        continue;
      }
      var style = window.getComputedStyle(header);
      if (style && (style.visibility === 'hidden' || style.display === 'none')) {
        continue;
      }
      var nav = header.querySelector('nav');
      if (!nav || !nav.children.length) {
        continue;
      }
      var seg = nav.children[nav.children.length - 1];
      if (!seg.children || !seg.children.length) {
        continue;
      }
      var subButton = seg.querySelector('[data-subagent-action] > button');
      if (subButton) {
        var subText = textOf(subButton, 80);
        if (subText) {
          return subText;
        }
      }
      for (var c = 0; c < seg.children.length; c += 1) {
        var kid = seg.children[c];
        if (kid.tagName !== 'SPAN' && kid.tagName !== 'BUTTON') {
          continue;
        }
        var text = textOf(kid, 80);
        if (text && text !== '/') {
          return text;
        }
      }
    }
    return titleName();
  }

  function sessionOf(element) {
    var host = element && element.closest
        ? element.closest('[data-conversation-session]') : null;
    return host ? String(host.getAttribute('data-conversation-session') || '') : '';
  }

  function isVisibleElement(element) {
    if (!element) {
      return false;
    }
    var rect = element.getBoundingClientRect();
    if (rect.width <= 0 || rect.height <= 0) {
      return false;
    }
    var style = window.getComputedStyle(element);
    return !style || (style.visibility !== 'hidden' && style.display !== 'none');
  }

  function currentConversationSession() {
    var nodes = document.querySelectorAll('[data-conversation-session]');
    var fallback = '';
    for (var n = 0; n < nodes.length; n += 1) {
      var node = nodes[n];
      if (node.closest && node.closest('[data-sidebar-chat]')) {
        continue;
      }
      if (!isVisibleElement(node)) {
        continue;
      }
      var id = String(node.getAttribute('data-conversation-session') || '');
      if (!id) {
        continue;
      }
      if (node.hasAttribute && node.hasAttribute('data-conversation-content')) {
        return id;
      }
      if (!fallback) {
        fallback = id;
      }
    }
    return fallback;
  }

  function lastAnswerText(sessionId) {
    var scope = null;
    if (sessionId) {
      var hosts = document.querySelectorAll('[data-conversation-session]');
      for (var h = 0; h < hosts.length; h += 1) {
        if (String(hosts[h].getAttribute('data-conversation-session') || '') === sessionId
            && !(hosts[h].closest && hosts[h].closest('[data-sidebar-chat]'))) {
          scope = hosts[h];
          break;
        }
      }
    } else {
      scope = document;
    }
    if (!scope) {
      return '';
    }
    var nodes = scope.querySelectorAll('[data-chat-flow-kind]');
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
    var runningElement = document.querySelector('[data-chat-running]');
    if (runningElement !== null) {
      var session = sessionOf(runningElement);
      if (!running || session !== runningSession) {
        running = true;
        runningSession = session;
        lastChatName = chatName(runningElement);
      } else if (!lastChatName) {
        lastChatName = chatName(runningElement);
      }
      return;
    }
    if (!running) {
      return;
    }
    var finishedSession = runningSession;
    running = false;
    runningSession = '';
    var finishedChat = lastChatName;
    lastChatName = '';
    var activeSession = currentConversationSession();
    if (finishedSession && activeSession && finishedSession !== activeSession) {
      // Troca de conversa na SPA: o indicador sumiu porque outra sessão
      // está na tela, não porque o turno desta sessão acabou.
      return;
    }
    post('turn', String(Date.now()), '', lastAnswerText(finishedSession), finishedChat);
    haptic(1);
  }

  function reportActivity() {
    var active = running || lastApproval !== null
        || lastQuestion !== null || lastPlan !== null;
    if (active === lastActivity) {
      return;
    }
    lastActivity = active;
    send({ type: 'sessionState', active: active });
  }

  function scan() {
    scanApproval();
    scanQuestion();
    scanPlan();
    scanRunning();
    reportActivity();
  }

  // Ao sair da frente, um cartao que apareceu enquanto o app estava visivel
  // ainda nao foi avisado: zera a memoria dos cartoes e deixa o scan reenviar
  // o que estiver aberto para o lado nativo postar agora.
  function rescanForBackground() {
    lastApproval = null;
    lastQuestion = null;
    lastPlan = null;
    scan();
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
        'data-chat-running',
        'data-conversation-session'
      ]
    });
    window.addEventListener('pagehide', function () {
      if (scanTimer !== null) {
        clearTimeout(scanTimer);
        scanTimer = null;
      }
      running = false;
      runningSession = '';
      lastChatName = '';
      lastActivity = false;
      send({ type: 'sessionState', active: false });
      if (lastApproval !== null) {
        lastApproval = null;
        dismiss('approval');
      }
      if (lastQuestion !== null) {
        lastQuestion = null;
        dismiss('question');
      }
      if (lastPlan !== null) {
        lastPlan = null;
        dismiss('plan');
      }
    });
    window.addEventListener('pageshow', function (event) {
      if (event.persisted) {
        scan();
      }
    });
    document.addEventListener('visibilitychange', function () {
      if (document.hidden) {
        rescanForBackground();
      }
    });
    window.__dshNotifyHooks = true;
    window.__dshNotifyRescan = rescanForBackground;
    console.log('[DSHNotify] pronto');
    scan();
  } catch (error) {
    console.log('[DSHNotify] falhou: ' + error);
  }
})();
