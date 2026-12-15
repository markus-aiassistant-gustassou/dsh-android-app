(function () {
  'use strict';

  if (window.__dshCompatInstalled) {
    return;
  }

  try {
    if (typeof crypto !== 'undefined' && crypto
        && typeof crypto.randomUUID !== 'function') {
      var randomUUID = function () {
        var bytes = new Uint8Array(16);
        if (typeof crypto.getRandomValues === 'function') {
          crypto.getRandomValues(bytes);
        } else {
          for (var i = 0; i < 16; i += 1) {
            bytes[i] = Math.floor(Math.random() * 256);
          }
        }
        bytes[6] = (bytes[6] & 15) | 64;
        bytes[8] = (bytes[8] & 63) | 128;
        var hex = '';
        for (var j = 0; j < 16; j += 1) {
          hex += (bytes[j] + 256).toString(16).slice(1);
        }
        return hex.slice(0, 8) + '-' + hex.slice(8, 12) + '-'
            + hex.slice(12, 16) + '-' + hex.slice(16, 20) + '-'
            + hex.slice(20);
      };
      try {
        crypto.randomUUID = randomUUID;
      } catch (assignError) {
        Object.defineProperty(crypto, 'randomUUID', {
          value: randomUUID,
          configurable: true,
          writable: true
        });
      }
    }
  } catch (error) {
    console.log('[DSHCompat] randomUUID falhou: ' + error);
  }

  try {
    if (typeof AbortSignal !== 'undefined'
        && typeof AbortController !== 'undefined'
        && typeof AbortSignal.any !== 'function') {
      var any = function (signals) {
        var controller = new AbortController();
        var list = Array.prototype.slice.call(signals || []);
        var index;
        for (index = 0; index < list.length; index += 1) {
          var signal = list[index];
          if (signal && signal.aborted) {
            controller.abort(signal.reason);
            return controller.signal;
          }
        }
        var listeners = [];
        function abort(reason) {
          for (var i = 0; i < listeners.length; i += 1) {
            try {
              listeners[i].signal.removeEventListener(
                  'abort', listeners[i].handler);
            } catch (removeError) {
              // O sinal pode já ter sido descartado.
            }
          }
          controller.abort(reason);
        }
        for (index = 0; index < list.length; index += 1) {
          (function (item) {
            if (!item) {
              return;
            }
            var handler = function () {
              abort(item.reason);
            };
            listeners.push({ signal: item, handler: handler });
            item.addEventListener('abort', handler, { once: true });
          })(list[index]);
        }
        return controller.signal;
      };
      try {
        AbortSignal.any = any;
      } catch (assignError) {
        Object.defineProperty(AbortSignal, 'any', {
          value: any,
          configurable: true,
          writable: true
        });
      }
    }
  } catch (error) {
    console.log('[DSHCompat] AbortSignal.any falhou: ' + error);
  }

  window.__dshCompatInstalled = true;
})();
