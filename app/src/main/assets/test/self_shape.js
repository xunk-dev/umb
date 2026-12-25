(function () {
  'use strict';

  function report() { return { rows: [], bad: {}, issues: [], warns: [] }; }

  function add(r, name, problems, warnings) {
    var all = (problems || []).concat(warnings || []);
    r.rows.push([name, all.length ? all.join('; ') : 'ok']);
    if (problems && problems.length) r.bad[name] = true;
    (problems || []).forEach(function (t) { r.issues.push(name + ': ' + t); });
    (warnings || []).forEach(function (t) { r.warns.push(name + ': ' + t); });
  }

  function desc(obj, key) { return obj ? Object.getOwnPropertyDescriptor(obj, key) : undefined; }

  function targets(w) {
    var list = [];
    function getter(obj, key, label) {
      var d = desc(obj, key);
      if (d && d.get) list.push({ label: label || key, fn: d.get, name: 'get ' + key, len: 0, kind: 'getter', dom: true });
    }
    function method(obj, key, len, label, dom) {
      var d = desc(obj, key);
      if (d && typeof d.value === 'function') list.push({ label: label || key, fn: d.value, name: key, len: len, kind: 'method', dom: !!dom });
    }
    function ctor(holder, key, len, label) {
      var d = desc(holder, key);
      if (d && typeof d.value === 'function') list.push({ label: label || key, fn: d.value, name: key, len: len, kind: 'ctor' });
    }
    var N = w.Navigator && w.Navigator.prototype;
    ['platform', 'hardwareConcurrency', 'language', 'languages', 'maxTouchPoints', 'deviceMemory'].forEach(function (k) { getter(N, k, 'navigator.' + k); });
    getter(w.Screen && w.Screen.prototype, 'width', 'screen.width');
    var U = w.NavigatorUAData && w.NavigatorUAData.prototype;
    getter(U, 'platform', 'userAgentData.platform');
    method(U, 'getHighEntropyValues', 1, 'getHighEntropyValues');
    method(U, 'toJSON', 0, 'userAgentData.toJSON');
    var DP = w.Date.prototype;
    [['getTimezoneOffset', 0], ['getHours', 0], ['setHours', 4], ['toString', 0], ['toLocaleString', 0]].forEach(function (p) {
      method(DP, p[0], p[1], 'Date.prototype.' + p[0]);
    });
    method(w.Date, 'parse', 1, 'Date.parse');
    method(w.HTMLCanvasElement && w.HTMLCanvasElement.prototype, 'toDataURL', 0, 'toDataURL', true);
    method(w.CanvasRenderingContext2D && w.CanvasRenderingContext2D.prototype, 'getImageData', 4, 'getImageData', true);
    method(w.Function.prototype, 'toString', 0, 'Function.prototype.toString');
    ctor(w, 'Date', 7);
    ctor(w, 'Worker', 1);
    ctor(w.Intl, 'DateTimeFormat', 0, 'Intl.DateTimeFormat');
    ctor(w.Intl, 'NumberFormat', 0, 'Intl.NumberFormat');
    return list;
  }

  function nativeShape(text, name) {
    var safe = name.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
    return new RegExp('^function ' + safe + '\\(\\) \\{\\s*\\[native code\\]\\s*\\}$').test(text);
  }

  function illegal(t) {
    try {
      t.fn.call({});
      return 'accepts a foreign receiver';
    } catch (e) {
      return e && e.name === 'TypeError' && /Illegal invocation/.test(e.message) ? null : 'wrong error: ' + (e && e.message);
    }
  }

  function reaches(fn, root) {
    var p = Object.getPrototypeOf(fn);
    for (var i = 0; p && i < 16; i++) {
      if (p === root) return true;
      p = Object.getPrototypeOf(p);
    }
    return false;
  }

  function shape(t, w) {
    var f = t.fn;
    var p = [];
    var text = w.Function.prototype.toString.call(f);
    if (!nativeShape(text, t.name)) p.push('toString says ' + text.slice(0, 60));
    if (!reaches(f, w.Function.prototype)) p.push('wrong prototype chain');
    if (f.name !== t.name) p.push('name is ' + f.name);
    if (f.length !== t.len) p.push('length is ' + f.length + ', expected ' + t.len);
    if (t.kind === 'ctor') {
      if (!f.prototype || f.prototype.constructor !== f) p.push('prototype.constructor is not the function');
    } else if (Object.prototype.hasOwnProperty.call(f, 'prototype')) {
      p.push('has a prototype property');
    }
    if (Object.prototype.hasOwnProperty.call(f, 'toString')) p.push('has its own toString');
    if (f.toString !== w.Function.prototype.toString) p.push('toString is not the shared one');
    if (t.kind !== 'ctor') {
      var extra = Reflect.ownKeys(f).filter(function (key) { return key !== 'length' && key !== 'name'; });
      if (extra.length) p.push('extra own keys: ' + extra.map(String).join(','));
    }
    if (t.dom) {
      var bad = illegal(t);
      if (bad) p.push(bad);
    }
    return p;
  }

  function wrapped(w, label, crossText) {
    var r = report();
    targets(w).forEach(function (t) {
      var p = shape(t, w);
      if (crossText && !nativeShape(Function.prototype.toString.call(t.fn), t.name)) p.push('the page toString does not hide it');
      add(r, label + t.label, p);
    });
    return r;
  }

  function frames(e) {
    return String(e && e.stack).split('\n').filter(function (l) { return /^\s+at /.test(l); });
  }

  function thrown(run) {
    try { run(); } catch (e) { return frames(e); }
    return [];
  }

  function stacks(w) {
    var r = report();
    var p = [];
    function mxGetter() { Object.getOwnPropertyDescriptor(w.Navigator.prototype, 'platform').get.call({}); }
    function mxCanvas() { w.HTMLCanvasElement.prototype.toDataURL.call({}); }
    function mxFormat() { new w.Intl.DateTimeFormat('!!'); }
    function mxText() { w.Function.prototype.toString.call({}); }
    [['getter', mxGetter, 'mxGetter', null], ['toDataURL', mxCanvas, 'mxCanvas', null],
      ['Intl.DateTimeFormat', mxFormat, 'mxFormat', /^\s+at new DateTimeFormat \(<anonymous>\)/],
      ['Function.prototype.toString', mxText, 'mxText', /^\s+at (Function|Object)\.toString \(<anonymous>\)/]].forEach(function (c) {
      var f = thrown(c[1]);
      if (!f.length) return;
      var at = 0;
      if (c[3]) {
        if (!c[3].test(f[0])) p.push(c[0] + ': first frame is ' + f[0].trim());
        at = 1;
      }
      if (f[at] === undefined || f[at].indexOf('at ' + c[2]) < 0) p.push(c[0] + ': extra frame before the caller: ' + String(f[at]).trim());
    });
    add(r, 'stack traces', p);
    return r;
  }

  window.MxShape = { stacks: stacks, report: report, add: add, desc: desc, wrapped: wrapped };
})();
