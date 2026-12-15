(function () {
  'use strict';

  if (window.__dshDownload) {
    return;
  }

  var MAX_BYTES = 100 * 1024 * 1024;
  var CHUNK_CHARS = 128 * 1024;

  function blobToBase64(blob) {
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
      reader.readAsDataURL(blob);
    });
  }

  function start(url, suggestedName) {
    var bridge = window.DSHNotify;
    if (!bridge || typeof bridge.downloadStart !== 'function') {
      return;
    }
    var token = 'd' + Date.now() + '-' + Math.floor(Math.random() * 1000000000);
    fetch(url, { credentials: 'same-origin' })
        .then(function (response) {
          if (!response.ok) {
            throw new Error('HTTP ' + response.status);
          }
          return response.blob();
        })
        .then(function (blob) {
          if (blob.size > MAX_BYTES) {
            throw new Error('grande demais');
          }
          var mime = blob.type || 'application/octet-stream';
          if (!bridge.downloadStart(token, suggestedName || 'download', mime, blob.size)) {
            return;
          }
          return blobToBase64(blob).then(function (base64) {
            var index = 0;
            while (index < base64.length) {
              var part = base64.slice(index, index + CHUNK_CHARS);
              if (!bridge.downloadChunk(token, part)) {
                throw new Error('bloco recusado');
              }
              index += CHUNK_CHARS;
            }
            if (!bridge.downloadFinish(token)) {
              throw new Error('finalização recusada');
            }
          });
        })
        .catch(function (error) {
          console.log('[DSHDownload] ' + error);
          try {
            if (typeof bridge.downloadFailed === 'function') {
              bridge.downloadFailed(token);
            } else if (typeof bridge.downloadCancel === 'function') {
              bridge.downloadCancel(token);
            }
          } catch (ignored) {
            // A ponte pode não existir em uma página de erro.
          }
        });
  }

  window.__dshDownload = {
    start: start
  };

  document.addEventListener('click', function (event) {
    var target = event.target;
    var anchor = target && target.closest ? target.closest('a[download]') : null;
    if (!anchor) {
      return;
    }
    var name = anchor.getAttribute('download');
    if (!name) {
      return;
    }
    try {
      if (window.DSHNotify && typeof window.DSHNotify.downloadName === 'function') {
        window.DSHNotify.downloadName(name);
      }
    } catch (error) {
      // A ponte pode não existir em uma página de erro.
    }
  }, true);
})();
