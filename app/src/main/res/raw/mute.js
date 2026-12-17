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

      var observer = null;
      var mediaTimer = null;
      var MEDIA_REFRESH_MS = 150;

      function clearMediaTimer() {
        if (mediaTimer !== null) {
          clearTimeout(mediaTimer);
          mediaTimer = null;
        }
      }

      function refreshMutedMedia() {
        mediaTimer = null;
        if (!window.__dshMuted) {
          return;
        }
        eachMedia(muteElement);
      }

      function scheduleMutedMedia() {
        if (!window.__dshMuted) {
          return;
        }
        var audios = document.getElementsByTagName('audio');
        var videos = document.getElementsByTagName('video');
        if (audios.length === 0 && videos.length === 0) {
          return;
        }
        if (mediaTimer !== null) {
          return;
        }
        mediaTimer = setTimeout(refreshMutedMedia, MEDIA_REFRESH_MS);
      }

      function syncMuteObserver() {
        if (!window.__dshMuted) {
          clearMediaTimer();
          if (observer) {
            observer.disconnect();
          }
          return;
        }
        if (!observer && window.MutationObserver && document.documentElement) {
          observer = new MutationObserver(scheduleMutedMedia);
        }
        if (observer) {
          observer.disconnect();
          observer.observe(document.documentElement, {
            childList: true,
            subtree: true
          });
        }
      }

      window.__dshSyncMuteObserver = syncMuteObserver;
      window.addEventListener('pagehide', function () {
        clearMediaTimer();
        if (observer) {
          observer.disconnect();
        }
      });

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

    if (typeof window.__dshSyncMuteObserver === 'function') {
      window.__dshSyncMuteObserver();
    }
    if (window.__dshMuted) eachMedia(muteElement); else eachMedia(unmuteElement);
    if (typeof window.__dshSyncAudioGains === 'function') {
      window.__dshSyncAudioGains();
    }
  } catch (e) {}
})(__MUTED__);
