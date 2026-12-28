(function ghostDevice() {
  'use strict';
  var K = self.__mxGhostKit;
  if (!K) return;
  K.files.push(ghostDevice);
  var HEAP_LIMIT = 4294705152;
  var DISKS = { windows: [256, 512, 1024], mac: [256, 512, 1024], linux: [256, 512, 1024], android: [128, 256] };
  var BUFFER = { windows: 0, mac: 128, linux: 512 };

  function hash(text) {
    var h = 2166136261;
    for (var i = 0; i < text.length; i++) {
      h ^= text.charCodeAt(i);
      h = Math.imul(h, 16777619);
    }
    return h >>> 0;
  }

  function seedOf(G) {
    return typeof G.seed === 'number' ? String(G.seed) : [G.platform, G.name, G.width, G.height].join('|');
  }

  function desktop(k, G) {
    var fam = k.family(G.platform);
    return fam && fam !== 'android' ? fam : '';
  }

  function quotaOf(fam, seed) {
    var list = DISKS[fam];
    var size = list[hash(seed + '|disk') % list.length];
    var used = 0.92 + (hash(seed + '|free') % 6000) / 100000;
    return Math.floor(size * 1e9 * used * 0.6);
  }

  K.parts.push(function storagePart(win, k, G) {
    var fam = k.family(G.platform);
    if (!fam) return;
    var quota = quotaOf(fam, seedOf(G));
    var S = win.StorageManager && win.StorageManager.prototype;
    k.method(S, 'estimate', function (orig) {
      return function () {
        return orig.apply(this, arguments).then(function (r) {
          if (r && typeof r === 'object' && 'quota' in r) r.quota = quota;
          return r;
        });
      };
    });
    var Q = win.DeprecatedStorageQuota && win.DeprecatedStorageQuota.prototype;
    k.method(Q, 'queryUsageAndQuota', function (orig) {
      return function (done) {
        var args = Array.prototype.slice.call(arguments);
        if (typeof done === 'function') args[0] = function (usage) { return done.call(this, usage, quota); };
        return orig.apply(this, args);
      };
    });
  });

  K.parts.push(function heapPart(win, k, G) {
    if (!desktop(k, G) || !win.document || !win.performance) return;
    var info = null;
    try { info = win.performance.memory; } catch (e) {}
    if (!info || typeof info !== 'object') return;
    k.value(Object.getPrototypeOf(info), 'jsHeapSizeLimit', HEAP_LIMIT);
  });

  K.parts.push(function latencyPart(win, k, G) {
    var fam = desktop(k, G);
    var A = fam && win.AudioContext && win.AudioContext.prototype;
    if (!A) return;
    k.getter(A, 'baseLatency', function (orig) {
      return function () {
        var real = orig.call(this);
        var rate = this.sampleRate;
        if (!rate) return real;
        var frames = BUFFER[fam] || Math.round(rate / 100);
        return frames / rate;
      };
    });
  });

  K.parts.push(function sensorPart(win, k, G) {
    if (!desktop(k, G) || !win.document) return;
    ['devicemotion', 'deviceorientation', 'deviceorientationabsolute'].forEach(function (type) {
      try {
        win.addEventListener(type, function (event) { event.stopImmediatePropagation(); }, true);
      } catch (e) {}
    });
    ['orientation', 'onorientationchange'].forEach(function (key) {
      try { delete win[key]; } catch (e) {}
      try { if (win.Window) delete win.Window.prototype[key]; } catch (e) {}
    });
    var S = win.Sensor && win.Sensor.prototype;
    if (S) refuseSensors(win, k, S);
  });

  function refuseSensors(win, k, S) {
    var pending = new WeakSet();
    k.method(S, 'start', function (orig) {
      return function () {
        if (!(this instanceof win.Sensor)) return orig.apply(this, arguments);
        var sensor = this;
        if (pending.has(sensor)) return undefined;
        pending.add(sensor);
        win.setTimeout(function () {
          pending.delete(sensor);
          try {
            var error = new win.DOMException('Could not connect to a sensor', 'NotReadableError');
            sensor.dispatchEvent(new win.SensorErrorEvent('error', { error: error }));
          } catch (e) {}
        }, 0);
        return undefined;
      };
    });
  }

  K.parts.push(function cameraListPart(win, k, G) {
    if (!desktop(k, G) || !win.MediaDevices) return;
    function trim(list) {
      if (!list || typeof list.filter !== 'function') return list;
      var seen = false;
      return list.filter(function (d) {
        if (!d || d.kind !== 'videoinput') return true;
        if (seen) return false;
        seen = true;
        return true;
      });
    }
    function wrap(orig) {
      return function () { return orig.apply(this, arguments).then(trim); };
    }
    var md = win.navigator && win.navigator.mediaDevices;
    if (md) k.method(md, 'enumerateDevices', wrap);
    k.method(win.MediaDevices.prototype, 'enumerateDevices', wrap);
  });
})();
