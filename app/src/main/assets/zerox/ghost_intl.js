(function ghostIntl() {
  'use strict';
  var K = self.__mxGhostKit;
  if (!K) return;
  K.files.push(ghostIntl);

  var CTORS = ['DateTimeFormat', 'NumberFormat', 'Collator', 'PluralRules', 'RelativeTimeFormat', 'ListFormat', 'DisplayNames', 'Segmenter', 'DurationFormat'];

  K.parts.push(function intlPart(win, k, G) {
    var I = win.Intl;
    if (!I || !(G.lang || G.zone)) return;

    function zoned(options) {
      if (!G.zone) return options;
      if (options === undefined || options === null) return { timeZone: G.zone };
      if (typeof options === 'object' && options.timeZone === undefined) return Object.assign({}, options, { timeZone: G.zone });
      return options;
    }

    function locales(value) {
      return value === undefined && G.lang ? G.lang : value;
    }

    CTORS.forEach(function (name) {
      var Native = I[name];
      if (typeof Native !== 'function') return;
      var dated = name === 'DateTimeFormat';
      var Fake = k.ctor(Native, function (args, target) {
        var list = Array.prototype.slice.call(args);
        list[0] = locales(list[0]);
        if (dated) list[1] = zoned(list[1]);
        if (target) return Reflect.construct(Native, list, target);
        return Native.apply(this, list);
      });
      k.global(I, name, Fake);
    });

    var DP = win.Date && win.Date.prototype;
    ['toLocaleString', 'toLocaleDateString', 'toLocaleTimeString'].forEach(function (key) {
      k.method(DP, key, function (orig) {
        return function (loc, options) { return orig.call(this, locales(loc), zoned(options)); };
      });
    });
    if (!G.lang) return;
    [win.Number, win.BigInt].forEach(function (C) {
      k.method(C && C.prototype, 'toLocaleString', function (orig) {
        return function (loc, options) { return orig.call(this, locales(loc), options); };
      });
    });
    var SP = win.String.prototype;
    k.method(SP, 'localeCompare', function (orig) {
      return function (that, loc, options) { return orig.call(this, that, locales(loc), options); };
    });
    ['toLocaleUpperCase', 'toLocaleLowerCase'].forEach(function (key) {
      k.method(SP, key, function (orig) {
        return function (loc) { return orig.call(this, locales(loc)); };
      });
    });
  });
})();
