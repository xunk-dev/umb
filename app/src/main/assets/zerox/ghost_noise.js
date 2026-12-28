(function ghostNoise() {
  'use strict';
  var K = self.__mxGhostKit;
  if (!K) return;
  K.files.push(ghostNoise);
  var MAX_PX = 2000000;

  function edge(data, p, w) {
    var i = p * 4;
    if (data[i + 3] !== 255) return false;
    var j = (p % w) + 1 < w ? i + 4 : i - 4;
    if (j < 0) return false;
    return (data[i] >> 1) !== (data[j] >> 1) || (data[i + 1] >> 1) !== (data[j + 1] >> 1) || (data[i + 2] >> 1) !== (data[j + 2] >> 1);
  }

  function mix(salt, a, b) {
    var h = (salt ^ Math.imul(a, 0x9E3779B1) ^ Math.imul(b, 0x85EBCA77)) | 0;
    h = Math.imul(h ^ (h >>> 15), 0x2C1B3C6D);
    h = Math.imul(h ^ (h >>> 12), 0x297A2D39);
    return (h ^ (h >>> 15)) >>> 0;
  }

  function origin(start, size) {
    start = start | 0;
    size = size | 0;
    return size < 0 ? start + size : start;
  }

  function jitter(salt, data, w, h, ox, oy, flip) {
    if (!w || !h) return;
    var rows = Math.min(h, Math.floor(data.length / (4 * w)));
    for (var r = 0; r < rows; r++) {
      var y = flip ? flip - 1 - (oy + r) : oy + r;
      var shift = mix(salt, y, 0x51ED) & 127;
      var x = ox + ((128 - ((ox + shift) & 127)) & 127);
      for (; x < ox + w; x += 128) {
        var p = r * w + (x - ox);
        if (!edge(data, p, w)) continue;
        var bits = mix(salt, x, y);
        var i = p * 4 + bits % 3;
        data[i] = (data[i] & 254) | ((bits >>> 8) & 1);
      }
    }
  }

  K.parts.push(function canvasPart(win, k, G) {
    if (!G.noise || typeof G.seed !== 'number') return;
    var salt = K.salt(win, G);
    [win.CanvasRenderingContext2D, win.OffscreenCanvasRenderingContext2D].forEach(function (C) {
      k.method(C && C.prototype, 'getImageData', function (orig) {
        return function () {
          var img = orig.apply(this, arguments);
          if (img && img.data && img.width * img.height <= MAX_PX) {
            jitter(salt, img.data, img.width, img.height, origin(arguments[0], arguments[2]), origin(arguments[1], arguments[3]));
          }
          return img;
        };
      });
    });
    var C2D = win.CanvasRenderingContext2D && win.CanvasRenderingContext2D.prototype;
    var rawGet = C2D && C2D.getImageData;
    function shaded(canvas, make) {
      try {
        var w = canvas.width;
        var h = canvas.height;
        if (!w || !h || w * h > MAX_PX) return canvas;
        var copy = make(w, h);
        var c = copy.getContext('2d');
        c.drawImage(canvas, 0, 0);
        var img = c.getImageData(0, 0, w, h);
        c.putImageData(img, 0, 0);
        return copy;
      } catch (e) {
        return canvas;
      }
    }
    var CV = win.HTMLCanvasElement && win.HTMLCanvasElement.prototype;
    var doc = win.document;
    function pageCopy(w, h) {
      var copy = doc.createElement('canvas');
      copy.width = w;
      copy.height = h;
      return copy;
    }
    if (rawGet) {
      ['toDataURL', 'toBlob'].forEach(function (name) {
        k.method(CV, name, function (orig) {
          return function () { return orig.apply(shaded(this, pageCopy), arguments); };
        });
      });
    }
    var OC = win.OffscreenCanvas && win.OffscreenCanvas.prototype;
    k.method(OC, 'convertToBlob', function (orig) {
      return function () { return orig.apply(shaded(this, function (w, h) { return new win.OffscreenCanvas(w, h); }), arguments); };
    });
    glPart(win, k, G, salt);
  });

  function glPart(win, k, G, salt) {
    [win.WebGLRenderingContext, win.WebGL2RenderingContext].forEach(function (GL) {
      if (!GL || !GL.prototype) return;
      k.method(GL.prototype, 'readPixels', function (orig) {
        return function () {
          var out = orig.apply(this, arguments);
          var buf = arguments[6];
          if (buf && buf.length && buf.length <= MAX_PX * 4 && (buf instanceof win.Uint8Array || buf instanceof win.Uint8ClampedArray)) {
            jitter(salt, buf, arguments[2], arguments[3], arguments[0] | 0, arguments[1] | 0, this.drawingBufferHeight | 0);
          }
          return out;
        };
      });
    });
  }
})();
