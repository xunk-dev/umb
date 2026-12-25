(function ghostKit() {
  'use strict';
  var G = self.__mxGhost;
  try { delete self.__mxGhost; } catch (e) {}
  if (!G || typeof G !== 'object') return;
  var texts = new WeakMap();
  var done = new WeakSet();
  var K = { G: G, parts: [], files: [ghostKit], texts: texts };
  var nativeText = Function.prototype.toString;
  var busy = false;

  function foreign(fn, home) {
    try {
      var p = Object.getPrototypeOf(fn);
      for (var i = 0; p && i < 64; i++) {
        var up = Object.getPrototypeOf(p);
        if (!up || !Object.getPrototypeOf(up)) break;
        p = up;
      }
      if (!p || p === home) return null;
      var d = Object.getOwnPropertyDescriptor(p, 'toString');
      return d && typeof d.value === 'function' && !texts.has(d.value) ? d.value : null;
    } catch (e) {
      return null;
    }
  }
  K.source = function (fn) { return nativeText.call(fn); };

  K.hash = function (text) {
    var h = 2166136261;
    for (var i = 0; i < text.length; i++) {
      h ^= text.charCodeAt(i);
      h = Math.imul(h, 16777619);
    }
    return h >>> 0;
  };

  K.mix = function (salt, a, b) {
    var h = (salt ^ Math.imul(a | 0, 0x9E3779B1) ^ Math.imul(b | 0, 0x85EBCA77)) | 0;
    h = Math.imul(h ^ (h >>> 15), 0x2C1B3C6D);
    h = Math.imul(h ^ (h >>> 12), 0x297A2D39);
    return (h ^ (h >>> 15)) >>> 0;
  };

  K.host = function (win) {
    try {
      var h = win.location && win.location.hostname;
      if (h) return h;
      var o = win.origin;
      if (o && o !== 'null') return new win.URL(o).hostname;
    } catch (e) {}
    return '';
  };

  K.salt = function (win, cfg) {
    return typeof cfg.seed === 'number' ? K.hash(String(cfg.seed) + '|' + K.host(win)) : 0;
  };

  K.mask = function (e) {
    try {
      if (!e || typeof e !== 'object' || typeof e.stack !== 'string') return e;
      var lines = e.stack.split('\n');
      var from = 0;
      while (from < lines.length && !/^\s+at /.test(lines[from])) from++;
      if (from >= lines.length) return e;
      var here = new Error().stack.split('\n');
      var callers = here.slice(here.findIndex(function (l, i) { return i > 0 && /^\s+at /.test(l); }) + 2);
      var cut = callers.length ? lines.indexOf(callers[0], from) : -1;
      var inner = (cut < 0 ? lines.slice(from) : lines.slice(from, cut)).filter(function (l) { return !/:\d+:\d+\)?$/.test(l); });
      e.stack = lines.slice(0, from).concat(inner, callers).join('\n');
    } catch (x) {}
    return e;
  };

  K.make = function (win) {
    var FP = win.Function.prototype;
    var own = Object.getOwnPropertyDescriptor;
    var k = { win: win };

    function note(fn, name, proto) {
      texts.set(fn, 'function ' + name + '() { [native code] }');
      try { Object.setPrototypeOf(fn, proto || FP); } catch (e) {}
      return fn;
    }

    function size(fn, n) {
      try { Object.defineProperty(fn, 'length', { value: n || 0 }); } catch (e) {}
      return fn;
    }

    k.note = note;

    k.method = function (obj, key, wrap) {
      try {
        var d = obj && own(obj, key);
        if (!d || typeof d.value !== 'function') return;
        var impl = wrap(d.value);
        var holder = { [key]() { try { return impl.apply(this, arguments); } catch (e) { throw K.mask(e); } } };
        var fn = note(size(holder[key], d.value.length), key);
        Object.defineProperty(obj, key, { value: fn, writable: d.writable, enumerable: d.enumerable, configurable: d.configurable });
      } catch (e) {}
    };

    k.getter = function (obj, key, wrap) {
      try {
        var d = obj && own(obj, key);
        if (!d || !d.get) return;
        var impl = wrap(d.get);
        var fn = note(own({ get [key]() { try { return impl.call(this); } catch (e) { throw K.mask(e); } } }, key).get, 'get ' + key);
        Object.defineProperty(obj, key, { get: fn, set: d.set, enumerable: d.enumerable, configurable: d.configurable });
      } catch (e) {}
    };

    k.setter = function (obj, key, wrap) {
      try {
        var d = obj && own(obj, key);
        if (!d || !d.set) return;
        var impl = wrap(d.set);
        var fn = note(own({ set [key](v) { try { impl.call(this, v); } catch (e) { throw K.mask(e); } } }, key).set, 'set ' + key);
        Object.defineProperty(obj, key, { get: d.get, set: fn, enumerable: d.enumerable, configurable: d.configurable });
      } catch (e) {}
    };

    k.value = function (obj, key, value) {
      k.getter(obj, key, function (orig) {
        return function () { orig.call(this); return value; };
      });
    };

    k.ctor = function (Native, impl) {
      var name = Native.name;
      var holder = { [name]: function () { try { return impl.call(this, arguments, new.target); } catch (e) { throw K.mask(e); } } };
      var fn = holder[name];
      size(fn, Native.length);
      Object.defineProperty(fn, 'prototype', { value: Native.prototype, writable: false, enumerable: false, configurable: false });
      Reflect.ownKeys(Native).forEach(function (key) {
        if (key === 'length' || key === 'name' || key === 'prototype') return;
        try { Object.defineProperty(fn, key, own(Native, key)); } catch (e) {}
      });
      note(fn, name, Object.getPrototypeOf(Native));
      var c = own(Native.prototype, 'constructor');
      if (c) {
        try { Object.defineProperty(Native.prototype, 'constructor', { value: fn, writable: c.writable, enumerable: c.enumerable, configurable: c.configurable }); } catch (e) {}
      }
      return fn;
    };

    k.global = function (holder, key, value) {
      try {
        var d = own(holder, key);
        if (!d) return;
        Object.defineProperty(holder, key, { value: value, writable: d.writable !== false, enumerable: !!d.enumerable, configurable: d.configurable !== false });
      } catch (e) {}
    };

    k.list = function (items) {
      var out = new win.Array();
      for (var i = 0; i < items.length; i++) out.push(items[i]);
      return out;
    };

    k.family = function (platform) {
      if (!platform) return '';
      if (/^Win/.test(platform)) return 'windows';
      if (/^Mac/.test(platform)) return 'mac';
      if (/armv|aarch/i.test(platform)) return 'android';
      return 'linux';
    };

    var holder = { toString() {
      if (typeof this === 'function') {
        var t = texts.get(this);
        if (t !== undefined) return t;
        var other = busy ? null : foreign(this, FP);
        if (other) {
          busy = true;
          try { return other.call(this); } catch (e) { throw K.mask(e); } finally { busy = false; }
        }
      }
      try { return nativeText.call(this); } catch (e) { throw K.mask(e); }
    } };
    var current = own(FP, 'toString');
    if (current && !texts.has(current.value)) {
      Object.defineProperty(FP, 'toString', { value: note(holder.toString, 'toString'), writable: true, enumerable: false, configurable: true });
    }
    return k;
  };

  K.run = function (win) {
    var realm = win && win.Function;
    if (!realm || done.has(realm)) return null;
    done.add(realm);
    if (win !== self && !/\[native code\]/.test(nativeText.call(realm.prototype.toString))) return null;
    var k = K.make(win);
    K.parts.forEach(function (part) {
      try { part(win, k, G); } catch (e) {}
    });
    return k;
  };

  K.text = function (extra) {
    var cfg = Object.assign({}, G, extra || {});
    return 'self.__mxGhost=' + JSON.stringify(cfg) + ';\n' +
      K.files.map(function (f) { return '(' + nativeText.call(f) + ')();'; }).join('\n') + '\n';
  };

  try {
    Object.defineProperty(self, '__mxGhostKit', { value: K, writable: true, enumerable: false, configurable: true });
  } catch (e) {}
})();
