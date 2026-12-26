(function () {
  'use strict';

  if (window.__dshDownload) {
    return;
  }

  var MAX_BYTES = 100 * 1024 * 1024;
  // Múltiplo de 3 bytes: cada bloco vira Base64 sem padding no meio do arquivo.
  var CHUNK_BYTES = 258 * 1024;
  var REQUEST_TIMEOUT_MS = 15000;
  var pending = {};
  var blobPrefetch = {};
  var requestSeq = 0;

  function blobToBase64(part) {
    return new Promise(function (resolve, reject) {
      var reader = new FileReader();
      reader.onload = function () {
        var result = String(reader.result || '');
        var comma = result.indexOf(',');
        resolve(comma >= 0 ? result.slice(comma + 1) : result);
      };
      reader.onerror = function () {
        reject(reader.error || new Error('leitura falhou'));
      };
      reader.readAsDataURL(part);
    });
  }

  function send(message) {
    try {
      if (!window.DSHNotify
          || typeof window.DSHNotify.postMessage !== 'function') {
        return false;
      }
      window.DSHNotify.postMessage(JSON.stringify(message));
      return true;
    } catch (error) {
      return false;
    }
  }

  function settle(reqId, ok, error) {
    var key = String(reqId);
    var entry = pending[key];
    if (!entry) {
      return;
    }
    delete pending[key];
    if (entry.timer !== null) {
      clearTimeout(entry.timer);
      entry.timer = null;
    }
    if (error) {
      entry.reject(error);
    } else {
      entry.resolve(!!ok);
    }
  }

  function handleReply(event) {
    var data = event && event.data;
    if (!data) {
      return;
    }
    var message = data;
    if (typeof data === 'string') {
      try {
        message = JSON.parse(data);
      } catch (error) {
        return;
      }
    }
    if (!message || message.reqId === undefined || message.reqId === null) {
      return;
    }
    var key = String(message.reqId);
    if (!pending[key]) {
      return;
    }
    settle(key, !!message.ok, null);
  }

  var replyListenerRegistered = false;

  function ensureOnMessage() {
    if (!window.DSHNotify || replyListenerRegistered) {
      return;
    }
    replyListenerRegistered = true;
    if (typeof window.DSHNotify.addEventListener === 'function') {
      window.DSHNotify.addEventListener('message', handleReply);
    } else {
      window.DSHNotify.onmessage = handleReply;
    }
  }

  function nextReqId() {
    requestSeq += 1;
    return 'r' + Date.now() + '-' + requestSeq + '-'
        + Math.floor(Math.random() * 1000000000);
  }

  function request(message) {
    if (!window.DSHNotify
        || typeof window.DSHNotify.postMessage !== 'function') {
      return Promise.reject(new Error('ponte ausente'));
    }
    ensureOnMessage();
    var reqId = nextReqId();
    message.reqId = reqId;
    return new Promise(function (resolve, reject) {
      var timer = setTimeout(function () {
        settle(reqId, false, new Error('tempo esgotado'));
      }, REQUEST_TIMEOUT_MS);
      pending[reqId] = { resolve: resolve, reject: reject, timer: timer };
      try {
        window.DSHNotify.postMessage(JSON.stringify(message));
      } catch (error) {
        settle(reqId, false, new Error('post falhou'));
      }
    });
  }

  function sendChunks(token, blob, offset) {
    if (offset >= blob.size) {
      return Promise.resolve();
    }
    var end = Math.min(offset + CHUNK_BYTES, blob.size);
    var part = blob.slice(offset, end);
    return blobToBase64(part).then(function (base64) {
      return request({
        type: 'downloadChunk',
        token: token,
        base64: base64
      }).then(function (ok) {
        if (!ok) {
          throw new Error('bloco recusado');
        }
        return sendChunks(token, blob, end);
      });
    });
  }

  // O DSH revoga URLs blob: logo depois de a.click() (por exemplo no
  // exportTree do timeline). Iniciar o fetch no clique em captura preserva o
  // blob antes da revogação e entrega a mesma promessa ao start.
  function prefetchBlob(url) {
    if (!url || url.indexOf('blob:') !== 0 || blobPrefetch[url]) {
      return;
    }
    try {
      var promise = fetch(url, { credentials: 'same-origin' })
          .then(function (response) {
            if (!response.ok) {
              throw new Error('HTTP ' + response.status);
            }
            return response.blob();
          });
      blobPrefetch[url] = promise;
      promise.catch(function () {});
      setTimeout(function () {
        if (blobPrefetch[url] === promise) {
          delete blobPrefetch[url];
        }
      }, REQUEST_TIMEOUT_MS);
    } catch (error) {
      // Sem fetch disponível o start tenta o caminho normal.
    }
  }

  function consumePrefetchedBlob(url) {
    var promise = url && blobPrefetch[url];
    if (promise) {
      delete blobPrefetch[url];
      return promise;
    }
    return null;
  }

  function start(url, suggestedName) {
    if (!window.DSHNotify
        || typeof window.DSHNotify.postMessage !== 'function') {
      return;
    }
    if (window.__dshDownloadEnabled === false) {
      return;
    }
    ensureOnMessage();
    var token = 'd' + Date.now() + '-' + Math.floor(Math.random() * 1000000000);
    var tooLarge = false;
    var source = consumePrefetchedBlob(url);
    if (!source) {
      source = fetch(url, { credentials: 'same-origin' })
          .then(function (response) {
            if (!response.ok) {
              throw new Error('HTTP ' + response.status);
            }
            return response.blob();
          });
    }
    source
        .then(function (blob) {
          if (blob.size > MAX_BYTES) {
            tooLarge = true;
            throw new Error('grande demais');
          }
          var mime = blob.type || 'application/octet-stream';
          return request({
            type: 'downloadStart',
            token: token,
            name: suggestedName || 'download',
            mime: mime,
            size: blob.size
          }).then(function (ok) {
            if (!ok) {
              throw new Error('início recusado');
            }
            return sendChunks(token, blob, 0).then(function () {
              return request({
                type: 'downloadFinish',
                token: token
              }).then(function (finished) {
                if (!finished) {
                  throw new Error('finalização recusada');
                }
              });
            });
          });
        })
        .catch(function (error) {
          console.log('[DSHDownload] ' + error);
          try {
            var failure = { type: 'downloadFailed', token: token };
            if (tooLarge) {
              failure.reason = 'too_large';
            }
            if (!send(failure)) {
              send({ type: 'downloadCancel', token: token });
            }
          } catch (ignored) {
            // A ponte pode não existir em uma página de erro.
          }
        });
  }

  window.__dshDownload = {
    start: start
  };

  window.addEventListener('pagehide', function () {
    var keys = [];
    for (var key in pending) {
      if (Object.prototype.hasOwnProperty.call(pending, key)) {
        keys.push(key);
      }
    }
    for (var i = 0; i < keys.length; i += 1) {
      settle(keys[i], false, new Error('página fechada'));
    }
  });

  document.addEventListener('click', function (event) {
    if (window.__dshDownloadEnabled === false) {
      return;
    }
    var target = event.target;
    var anchor = target && target.closest ? target.closest('a[download]') : null;
    if (!anchor) {
      return;
    }
    var name = anchor.getAttribute('download');
    if (!name) {
      return;
    }
    var href = anchor.href || anchor.getAttribute('href') || '';
    if (href && href.indexOf('blob:') === 0) {
      prefetchBlob(href);
    }
    try {
      send({ type: 'downloadName', name: name });
    } catch (error) {
      // A ponte pode não existir em uma página de erro.
    }
  }, true);
})();
