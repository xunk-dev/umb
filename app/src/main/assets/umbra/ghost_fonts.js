(function ghostFonts() {
  'use strict';
  var K = self.__mxGhostKit;
  if (!K) return;
  K.files.push(ghostFonts);

  var LISTS = {
    windows: ['Arial', 'Arial Black', 'Bahnschrift', 'Calibri', 'Cambria', 'Cambria Math', 'Candara', 'Comic Sans MS', 'Consolas', 'Constantia', 'Corbel',
      'Courier New', 'Ebrima', 'Franklin Gothic Medium', 'Gabriola', 'Gadugi', 'Georgia', 'Impact', 'Ink Free', 'Javanese Text', 'Leelawadee UI',
      'Lucida Console', 'Lucida Sans Unicode', 'Malgun Gothic', 'Microsoft JhengHei', 'Microsoft Sans Serif', 'Microsoft YaHei', 'MingLiU-ExtB',
      'Mongolian Baiti', 'MS Gothic', 'MV Boli', 'Myanmar Text', 'Nirmala UI', 'Palatino Linotype', 'Segoe MDL2 Assets', 'Segoe Print', 'Segoe Script',
      'Segoe UI', 'Segoe UI Emoji', 'Segoe UI Symbol', 'SimSun', 'Sitka Text', 'Sylfaen', 'Symbol', 'Tahoma', 'Times New Roman', 'Trebuchet MS',
      'Verdana', 'Webdings', 'Wingdings', 'Yu Gothic'],
    mac: ['American Typewriter', 'Andale Mono', 'Arial', 'Arial Black', 'Arial Narrow', 'Arial Rounded MT Bold', 'Avenir', 'Avenir Next', 'Baskerville',
      'Big Caslon', 'Bodoni 72', 'Brush Script MT', 'Chalkboard', 'Chalkduster', 'Charter', 'Cochin', 'Comic Sans MS', 'Copperplate', 'Courier',
      'Courier New', 'Didot', 'DIN Alternate', 'Futura', 'Geneva', 'Georgia', 'Gill Sans', 'Helvetica', 'Helvetica Neue', 'Hoefler Text', 'Impact',
      'Lucida Grande', 'Marker Felt', 'Menlo', 'Monaco', 'Noteworthy', 'Optima', 'Palatino', 'Papyrus', 'PingFang SC', 'Rockwell', 'Skia',
      'Snell Roundhand', 'Tahoma', 'Times', 'Times New Roman', 'Trebuchet MS', 'Verdana', 'Zapfino', 'Apple Color Emoji', 'Hiragino Sans'],
    linux: ['DejaVu Sans', 'DejaVu Sans Mono', 'DejaVu Serif', 'Liberation Sans', 'Liberation Serif', 'Liberation Mono', 'Ubuntu', 'Ubuntu Mono',
      'Noto Sans', 'Noto Serif', 'Noto Sans Mono', 'Noto Color Emoji', 'FreeSans', 'FreeSerif', 'FreeMono', 'Cantarell', 'Nimbus Sans', 'Nimbus Roman',
      'Nimbus Mono PS', 'Arimo', 'Cousine', 'Tinos']
  };
  var FOREIGN = ['Droid Sans', 'Droid Serif', 'Droid Sans Mono', 'Droid Sans Fallback', 'Cutive Mono', 'Coming Soon', 'Carrois Gothic SC',
    'DejaVu Sans', 'DejaVu Sans Mono', 'DejaVu Serif', 'Liberation Sans', 'Liberation Serif', 'Liberation Mono', 'FreeSans', 'FreeSerif', 'FreeMono',
    'Cantarell', 'Nimbus Sans', 'Nimbus Roman', 'Nimbus Mono PS', 'Noto Color Emoji'];
  var TARGETS = {
    sans: ['Roboto', 'Roboto Regular', 'Noto Sans', 'Noto Sans Regular', 'Open Sans', 'DejaVu Sans', 'Liberation Sans', 'Arimo', 'FreeSans'],
    serif: ['Noto Serif', 'Noto Serif Regular', 'DejaVu Serif', 'Liberation Serif', 'Tinos', 'Droid Serif', 'FreeSerif'],
    mono: ['Droid Sans Mono', 'DroidSansMono', 'Roboto Mono', 'DejaVu Sans Mono', 'Liberation Mono', 'Cousine', 'Noto Sans Mono', 'FreeMono'],
    emoji: ['Noto Color Emoji', 'NotoColorEmoji']
  };
  var MONO = /Mono|Console|Courier|Menlo|Monaco|Andale|Typewriter|Cousine|MS Gothic|SimSun|MingLiU/i;
  var SERIF = /Times|Georgia|Cambria|Palatino|Garamond|Book|Bodoni|Didot|Baskerville|Hoefler|Cochin|Constantia|Sitka|Rockwell|Charter|Caslon|Serif|Roman|Tinos|Sylfaen|Optima|Copperplate/i;
  var EMOJI = /Emoji/i;
  var ABSENT = 'local("Qxv Absent Face")';
  var SAMPLE = 'mmmmmmmmmmlli';
  var BASES = ['monospace', 'sans-serif', 'serif'];
  var LOCAL = /local\(\s*(?:"([^"]*)"|'([^']*)'|([^)"'\s][^)]*?))\s*\)/g;

  function classOf(name) {
    if (EMOJI.test(name)) return 'emoji';
    if (MONO.test(name)) return 'mono';
    return SERIF.test(name) ? 'serif' : 'sans';
  }

  function source(name) {
    return TARGETS[classOf(name)].map(function (t) { return 'local("' + t + '")'; }).join(', ');
  }

  K.parts.push(function fontsPart(win, k, G) {
    var fam = k.family(G.platform);
    var claimed = LISTS[fam];
    if (!claimed) return;
    var Face = win.FontFace;
    var set = (win.document && win.document.fonts) || win.fonts;
    var Set_ = win.FontFaceSet && win.FontFaceSet.prototype;
    if (!Face || !set || !Set_) return;
    var seed = typeof G.seed === 'number' ? String(G.seed) : [G.platform, G.name].join('|');
    var mine = new WeakSet();
    var own = [];
    var plan = decide(win, fam, claimed);

    function factor(name) {
      var f = 0.94 + (K.hash(seed + '|font|' + name) % 1200) / 10000;
      if (Math.abs(f - 1) < 0.02) f += 0.04;
      return Math.round(f * 10000) / 100 + '%';
    }

    function make(name, src, extra) {
      try {
        var face = new Face(name, src, extra || {});
        mine.add(face);
        set.add(face);
        own.push(face);
        face.load().catch(function () {});
      } catch (e) {}
    }

    plan.alias.forEach(function (name) { make(name, source(name), { sizeAdjust: factor(name) }); });
    plan.hide.forEach(function (name) { make(name, source(''), { unicodeRange: 'U+10FFFF' }); });
    hideFaces(win, k, Set_, mine, own, set);
    rewriteLocal(win, k, plan, source);
    if (win.document) listFonts(win, k);
  });

  function decide(win, fam, claimed) {
    var out = { alias: [], hide: [], has: {} };
    var ctx = null;
    try {
      var canvas = win.OffscreenCanvas ? new win.OffscreenCanvas(16, 16) : win.document.createElement('canvas');
      ctx = canvas.getContext('2d');
    } catch (e) {}
    if (!ctx) return out;
    var base = {};
    function width(family) {
      ctx.font = '72px ' + family;
      return ctx.measureText(SAMPLE).width;
    }
    BASES.forEach(function (b) { base[b] = width(b); });
    function real(name) {
      return BASES.some(function (b) { return Math.abs(width('"' + name + '", ' + b) - base[b]) > 0.001; });
    }
    claimed.forEach(function (name) { if (!real(name)) out.alias.push(name); });
    var others = [];
    Object.keys(LISTS).forEach(function (key) { if (LISTS[key] !== claimed) others = others.concat(LISTS[key]); });
    FOREIGN.concat(others).forEach(function (name) {
      if (claimed.indexOf(name) < 0 && out.hide.indexOf(name) < 0 && real(name)) out.hide.push(name);
    });
    out.alias.forEach(function (n) { out.has[n.toLowerCase()] = 1; });
    out.hide.forEach(function (n) { out.has[n.toLowerCase()] = 0; });
    return out;
  }

  function rewriteLocal(win, k, plan, source) {
    var Face = win.FontFace;
    if (typeof Face !== 'function') return;
    function swap(text) {
      return String(text).replace(LOCAL, function (all, a, b, c) {
        var name = a || b || c || '';
        var verdict = plan.has[name.toLowerCase()];
        if (verdict === 1) return source(name);
        return verdict === 0 ? ABSENT : all;
      });
    }
    var Fake = k.ctor(Face, function (args, target) {
      if (!target) return Reflect.apply(Face, this, Array.prototype.slice.call(args));
      var list = Array.prototype.slice.call(args);
      if (typeof list[1] === 'string' && list[1].indexOf('local') >= 0) list[1] = swap(list[1]);
      return Reflect.construct(Face, list, target);
    });
    k.global(win, 'FontFace', Fake);
  }

  function hideFaces(win, k, S, mine, own, set) {
    function visible(that, orig) {
      var all = [];
      orig.call(that, function (face) { if (!mine.has(face)) all.push(face); });
      return all;
    }
    var read = S.forEach;
    k.getter(S, 'size', function (orig) {
      return function () { return Math.max(0, orig.call(this) - own.length); };
    });
    k.method(S, 'has', function (orig) {
      return function (face) { return mine.has(face) ? false : orig.apply(this, arguments); };
    });
    k.method(S, 'delete', function (orig) {
      return function (face) { return mine.has(face) ? false : orig.apply(this, arguments); };
    });
    k.method(S, 'clear', function (orig) {
      return function () {
        var out = orig.apply(this, arguments);
        own.forEach(function (face) { try { set.add(face); } catch (e) {} });
        return out;
      };
    });
    k.method(S, 'forEach', function (orig) {
      return function (fn, that) {
        if (typeof fn !== 'function') return orig.apply(this, arguments);
        var self = this;
        visible(this, read).forEach(function (face) { fn.call(that, face, face, self); });
        return undefined;
      };
    });
    k.method(S, 'values', function () {
      return function () { return visible(this, read).values(); };
    });
    k.method(S, 'entries', function () {
      return function () { return visible(this, read).map(function (f) { return [f, f]; }).values(); };
    });
    var values = Object.getOwnPropertyDescriptor(S, 'values');
    if (values) {
      ['keys', Symbol.iterator].forEach(function (key) {
        var d = Object.getOwnPropertyDescriptor(S, key);
        if (d) Object.defineProperty(S, key, { value: values.value, writable: d.writable, enumerable: d.enumerable, configurable: d.configurable });
      });
    }
    var E = win.FontFaceSetLoadEvent && win.FontFaceSetLoadEvent.prototype;
    k.getter(E, 'fontfaces', function (orig) {
      return function () { return k.list(orig.call(this).filter(function (face) { return !mine.has(face); })); };
    });
  }

  function listFonts(win, k) {
    var active = function () { return win.navigator && win.navigator.userActivation && win.navigator.userActivation.isActive; };
    if (!win.isSecureContext || typeof win.queryLocalFonts === 'function') return;
    var holder = { queryLocalFonts() {
      try {
        var code = active() ? 'NotAllowedError' : 'SecurityError';
        var text = active() ? 'Permission denied.' : 'Must be handling a user gesture to show a permission request.';
        var error = new win.DOMException(text, code);
        try { error.stack = error.name + ': ' + error.message; } catch (e) {}
        return win.Promise.reject(error);
      } catch (e) { throw K.mask(e); }
    } };
    var fn = k.note(holder.queryLocalFonts, 'queryLocalFonts');
    Object.defineProperty(fn, 'length', { value: 0 });
    try { Object.defineProperty(win, 'queryLocalFonts', { value: fn, writable: true, enumerable: true, configurable: true }); } catch (e) {}
  }
})();
