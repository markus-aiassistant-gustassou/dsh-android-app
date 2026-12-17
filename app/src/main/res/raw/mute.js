(function (muted) {
  'use strict';
  try {
    window.__dshMuted = !!muted;

    function muteElement(el) {
      try {
        el.muted = true;
        el.volume = 0;
        if (el.pause) el.pause();
      } catch (e) {}
    }

    function unmuteElement(el) {
      try {
        el.muted = false;
        el.volume = 1;
      } catch (e) {}
    }

    function eachMedia(fn) {
      try {
        var nodes = document.querySelectorAll('audio,video');
        for (var i = 0; i < nodes.length; i++) fn(nodes[i]);
      } catch (e) {}
    }

    if (!window.__dshMuteHooks) {
      window.__dshMuteHooks = true;

      var trackedGains = [];
      var weakRefAvailable = typeof WeakRef === 'function';

      function trackGain(gain) {
        if (weakRefAvailable) {
          try {
            trackedGains.push(new WeakRef(gain));
            return;
          } catch (e) {}
        }
        trackedGains.push(gain);
      }

      function syncAudioGains() {
        var mutedNow = !!window.__dshMuted;
        for (var i = trackedGains.length - 1; i >= 0; i--) {
          var entry = trackedGains[i];
          var gain = entry;
          if (entry && typeof entry.deref === 'function') {
            gain = entry.deref();
          }
          if (!gain) {
            trackedGains.splice(i, 1);
            continue;
          }
          try {
            gain.gain.value = mutedNow ? 0 : 1;
          } catch (e) {}
        }
      }

      window.__dshSyncAudioGains = syncAudioGains;

      var proto = window.HTMLMediaElement && HTMLMediaElement.prototype;
      if (proto && proto.play && !proto.__dshMutedPlay) {
        proto.__dshMutedPlay = true;
        var originalPlay = proto.play;
        proto.play = function () {
          if (window.__dshMuted) {
            try {
              this.muted = true;
              this.volume = 0;
            } catch (e) {}
            return Promise.resolve();
          }
          return originalPlay.apply(this, arguments);
        };
      }

      if (window.MutationObserver && document.documentElement) {
        new MutationObserver(function (mutations) {
          for (var i = 0; i < mutations.length; i++) {
            var added = mutations[i].addedNodes;
            for (var j = 0; j < added.length; j++) {
              var node = added[j];
              if (!node || node.nodeType !== 1) continue;
              if (node.tagName === 'AUDIO' || node.tagName === 'VIDEO') {
                if (window.__dshMuted) muteElement(node); else unmuteElement(node);
              } else if (node.querySelectorAll) {
                var inner = node.querySelectorAll('audio,video');
                for (var k = 0; k < inner.length; k++) {
                  if (window.__dshMuted) muteElement(inner[k]); else unmuteElement(inner[k]);
                }
              }
            }
          }
        }).observe(document.documentElement, { childList: true, subtree: true });
      }

      var audioNode = window.AudioNode && AudioNode.prototype;
      if (audioNode && audioNode.connect && !audioNode.__dshMutedConnect) {
        audioNode.__dshMutedConnect = true;
        var silent = new WeakMap();
        var originalConnect = audioNode.connect;
        audioNode.connect = function (destination) {
          try {
            if (destination === this.context.destination) {
              var gain = silent.get(this.context);
              if (!gain) {
                gain = this.context.createGain();
                gain.gain.value = window.__dshMuted ? 0 : 1;
                originalConnect.call(gain, this.context.destination);
                silent.set(this.context, gain);
                trackGain(gain);
              }
              var args = [gain];
              for (var i = 1; i < arguments.length; i++) args.push(arguments[i]);
              return originalConnect.apply(this, args);
            }
          } catch (e) {}
          return originalConnect.apply(this, arguments);
        };
      }
    }

    if (window.__dshMuted) eachMedia(muteElement); else eachMedia(unmuteElement);
    if (typeof window.__dshSyncAudioGains === 'function') {
      window.__dshSyncAudioGains();
    }
  } catch (e) {}
})(__MUTED__);
