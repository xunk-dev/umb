(function ghostMedia() {
  'use strict';
  var K = self.__mxGhostKit;
  if (!K) return;
  K.files.push(ghostMedia);

  var FEATURE = /\(\s*((?:-webkit-)?(?:min-|max-)?)(resolution|device-pixel-ratio|device-width|device-height)\s*:\s*(-?[\d.]+)\s*(dppx|x|dpi|dpcm|px)?\s*\)/gi;
  var TOUCH = /\b(?:any-)?(?:pointer|hover)\s*:/i;
  var YES = '(min-width: 0px)';
  var NO = '(max-width: 0px) and (min-width: 1px)';

  function toDppx(value, unit) {
    if (unit === 'dpi') return value / 96;
    if (unit === 'dpcm') return value * 2.54 / 96;
    return value;
  }

  function compare(prefix, actual, wanted) {
    if (/min-/i.test(prefix)) return actual >= wanted;
    if (/max-/i.test(prefix)) return actual <= wanted;
    return Math.abs(actual - wanted) < 0.01;
  }

  K.parts.push(function mediaPart(win, k, G) {
    if (!win.document || !win.matchMedia || !win.MediaQueryList) return;
    if (!k.family(G.platform) || !(G.ratio || (G.width && G.height))) return;
    var originals = new WeakMap();

    function settle(prefix, name, raw, unit) {
      var wanted = Number(raw);
      var feature = name.toLowerCase();
      if (feature === 'device-width' && G.width && (!unit || /^px$/i.test(unit))) return compare(prefix, G.width, wanted);
      if (feature === 'device-height' && G.height && (!unit || /^px$/i.test(unit))) return compare(prefix, G.height, wanted);
      var isRatio = feature === 'resolution' || feature === 'device-pixel-ratio';
      if (isRatio && G.ratio && !/^px$/i.test(unit || '')) return compare(prefix, G.ratio, toDppx(wanted, (unit || '').toLowerCase()));
      return null;
    }

    function rewrite(query) {
      return String(query).replace(FEATURE, function (all, prefix, name, raw, unit) {
        var verdict = settle(prefix, name, raw, unit);
        return verdict === null ? all : (verdict ? YES : NO);
      });
    }

    k.method(win, 'matchMedia', function (orig) {
      return function (query) {
        var args = Array.prototype.slice.call(arguments);
        var text = String(query);
        var changed = false;
        if (args.length) {
          args[0] = rewrite(text);
          changed = args[0] !== text || (G.hideTouch && TOUCH.test(text));
        }
        var list = orig.apply(this, args);
        if (changed && list && typeof list === 'object') originals.set(list, text);
        return list;
      };
    });
    k.getter(win.MediaQueryList.prototype, 'media', function (orig) {
      return function () {
        var real = orig.call(this);
        return originals.has(this) ? originals.get(this) : real;
      };
    });
  });
})();
