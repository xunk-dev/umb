(function ghostAudio() {
  'use strict';
  var K = self.__mxGhostKit;
  if (!K) return;
  K.files.push(ghostAudio);

  function unit(salt, a, b) {
    return K.mix(salt, a, b) / 4294967296;
  }

  function stepOf(length) {
    return Math.max(1, Math.floor(length / 64));
  }

  function bump(salt, tag, channel, index, size) {
    return (unit(salt ^ tag, channel, index) - 0.5) * size;
  }

  K.parts.push(function audioPart(win, k, G) {
    if (!G.noise || typeof G.seed !== 'number') return;
    var salt = K.salt(win, G);
    buffers(win, k, salt);
    analyser(win, k, salt);
    compressor(win, k, salt);
  });

  function buffers(win, k, salt) {
    var AB = win.AudioBuffer && win.AudioBuffer.prototype;
    var touched = new WeakMap();
    var done = function (buffer, channel) { var s = touched.get(buffer); return !!(s && s[channel]); };

    function tune(data, channel, offset, total) {
      var step = stepOf(total);
      var first = Math.ceil(offset / step) * step;
      for (var at = first; at < offset + data.length; at += step) {
        var i = at - offset;
        if (data[i] !== 0) data[i] += bump(salt, total, channel, at, 2e-7);
      }
    }

    k.method(AB, 'getChannelData', function (orig) {
      return function (channel) {
        var data = orig.apply(this, arguments);
        if (data && data.length && !done(this, channel)) {
          var seen = touched.get(this) || {};
          seen[channel] = true;
          touched.set(this, seen);
          tune(data, channel, 0, data.length);
        }
        return data;
      };
    });
    k.method(AB, 'copyFromChannel', function (orig) {
      return function (dest, channel, start) {
        var out = orig.apply(this, arguments);
        if (dest && dest.length && !done(this, channel)) tune(dest, channel, start >>> 0, this.length);
        return out;
      };
    });
  }

  function analyser(win, k, salt) {
    var A = win.AnalyserNode && win.AnalyserNode.prototype;
    function span(node, array) { return Math.min(array.length, node.frequencyBinCount); }
    function bytes(array, count, tag) {
      for (var i = 0; i < count; i++) {
        var v = array[i];
        if (v === 0 || v === 255 || unit(salt ^ tag, i, 0x41) >= 0.0625) continue;
        array[i] = v + (K.mix(salt, i, tag) & 1 ? 1 : -1);
      }
    }
    function floats(array, count, tag, size, sparse) {
      var step = sparse ? stepOf(count) : 1;
      for (var i = 0; i < count; i += step) {
        if (isFinite(array[i]) && array[i] !== 0) array[i] += bump(salt, tag, count, i, size);
      }
    }
    k.method(A, 'getFloatFrequencyData', function (orig) {
      return function (array) {
        var out = orig.apply(this, arguments);
        if (array && array.length) floats(array, span(this, array), 7, 2e-4, false);
        return out;
      };
    });
    k.method(A, 'getByteFrequencyData', function (orig) {
      return function (array) {
        var out = orig.apply(this, arguments);
        if (array && array.length) bytes(array, span(this, array), 11);
        return out;
      };
    });
    k.method(A, 'getFloatTimeDomainData', function (orig) {
      return function (array) {
        var out = orig.apply(this, arguments);
        if (array && array.length) floats(array, Math.min(array.length, this.fftSize), 13, 2e-7, true);
        return out;
      };
    });
    k.method(A, 'getByteTimeDomainData', function (orig) {
      return function (array) {
        var out = orig.apply(this, arguments);
        if (array && array.length) bytes(array, Math.min(array.length, this.fftSize), 17);
        return out;
      };
    });
  }

  function compressor(win, k, salt) {
    var C = win.DynamicsCompressorNode && win.DynamicsCompressorNode.prototype;
    k.getter(C, 'reduction', function (orig) {
      return function () {
        var real = orig.call(this);
        if (typeof real !== 'number' || !isFinite(real) || real === 0) return real;
        return real + bump(salt, 19, 0, Math.round(real * 1e6), 2e-6);
      };
    });
  }
})();
