(function ghostRects() {
  'use strict';
  var K = self.__mxGhostKit;
  if (!K) return;
  K.files.push(ghostRects);

  var METRICS = ['width', 'actualBoundingBoxLeft', 'actualBoundingBoxRight', 'actualBoundingBoxAscent', 'actualBoundingBoxDescent',
    'fontBoundingBoxAscent', 'fontBoundingBoxDescent', 'emHeightAscent', 'emHeightDescent', 'hangingBaseline', 'alphabeticBaseline',
    'ideographicBaseline'];
  var SIDES = ['x', 'y', 'width', 'height'];

  K.parts.push(function rectsPart(win, k, G) {
    if (!G.noise || typeof G.seed !== 'number') return;
    var salt = K.salt(win, G) ^ 0x7C3A9B15;

    function layout(v) {
      if (typeof v !== 'number' || !isFinite(v) || v === Math.round(v)) return v;
      var step = (K.mix(salt, Math.round(v * 64), 0x5E1) % 5) - 2;
      return v + step / 64;
    }

    function drawn(v) {
      if (typeof v !== 'number' || !isFinite(v) || v === 0) return v;
      var unit = K.mix(salt, Math.round(v * 10000), 0x7A3) / 4294967296;
      return v + (unit - 0.5) * 0.04;
    }

    function fixRect(rect) {
      if (!rect) return rect;
      try {
        SIDES.forEach(function (key) {
          var v = layout(rect[key]);
          rect[key] = key === 'width' || key === 'height' ? Math.max(0, v) : v;
        });
      } catch (e) {}
      return rect;
    }

    function fixList(list) {
      if (list && typeof list.length === 'number') for (var i = 0; i < list.length; i++) fixRect(list[i]);
      return list;
    }

    [[win.Element, 'getBoundingClientRect', fixRect], [win.Element, 'getClientRects', fixList],
      [win.Range, 'getBoundingClientRect', fixRect], [win.Range, 'getClientRects', fixList],
      [win.SVGGraphicsElement, 'getBBox', fixRect]].forEach(function (row) {
      k.method(row[0] && row[0].prototype, row[1], function (orig) {
        return function () { return row[2](orig.apply(this, arguments)); };
      });
    });
    k.method(win.SVGTextContentElement && win.SVGTextContentElement.prototype, 'getComputedTextLength', function (orig) {
      return function () { return layout(orig.apply(this, arguments)); };
    });
    var T = win.TextMetrics && win.TextMetrics.prototype;
    METRICS.forEach(function (key) {
      k.getter(T, key, function (orig) {
        return function () { return drawn(orig.call(this)); };
      });
    });
  });
})();
