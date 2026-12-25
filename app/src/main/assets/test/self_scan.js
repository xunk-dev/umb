(function () {
  'use strict';
  var nav = navigator, K = window.ZeroKit, esc = K.esc, soon = K.soon, attempt = K.attempt, hash = K.hash, GROUPS = K.GROUPS, ZeroProbe = window.ZeroProbe, ZeroBuild = window.ZeroBuild;

  function tamper() {
    if (!window.MxLies) return Promise.resolve(null);
    return soon(attempt(function () { return window.MxLies.run(); }), 6000).then(function (r) {
      if (!r) return null;
      var webview = /; wv\)/.test(nav.userAgent);
      var noise = function (line) { return webview && /brands lists .*WebView/i.test(line); };
      return { rows: r.rows, found: r.issues.concat(r.warns).filter(function (line) { return !noise(line); }) };
    });
  }

  function remember(items) {
    var keys = ['model', 'os', 'browser', 'css', 'ratio', 'cores', 'memory', 'gpu', 'languages', 'zone', 'canvas', 'webgl', 'audio', 'fonts'];
    var now = {};
    items.forEach(function (i) { if (keys.indexOf(i.id) >= 0) now[i.id] = i.value; });
    var id = hash(keys.map(function (k) { return now[k]; }).join('|'));
    var before = attempt(function () { return JSON.parse(localStorage.getItem('zerox_selfcheck')); });
    attempt(function () { localStorage.setItem('zerox_selfcheck', JSON.stringify({ id: id, values: now, at: Date.now() })); });
    var changed = before ? keys.filter(function (k) { return before.values[k] !== now[k]; }).map(function (k) {
      return items.filter(function (i) { return i.id === k; })[0].label;
    }) : null;
    return { id: id, first: !before, changed: changed, at: before ? before.at : null };
  }

  function scan() {
    return ZeroProbe.read().then(function (d) {
      return tamper().then(function (t) {
        var x = ZeroBuild.build(d);
        var taken = {};
        x.items.forEach(function (i) { taken[i.id] = true; });
        var add = function (g, id, label, value, why) {
          if (taken[id]) return;
          taken[id] = true;
          var has = !(value === null || value === undefined || value === '');
          x.items.push({ g: g, id: id, label: label, value: has ? String(value) : null, why: why, st: has ? 'seen' : 'hidden' });
        };
        return window.Zero.deep.collect(add, d, t).then(function () { return finish(d, t, x); });
      });
    });
  }

  function finish(d, t, x) {
        var list = ZeroBuild.clashes(x, d);
        if (t && t.found.length) list.push({ ids: [], title: 'آثار تعديل على المتصفح', detail: 'وجدنا ' + t.found.length + ' من العلامات التي تدل على أن قيماً في المتصفح استُبدلت.', raw: t.found });
        list.forEach(function (c) { x.items.forEach(function (i) { if (c.ids.indexOf(i.id) >= 0) i.st = 'clash'; }); });
        var by = {};
        x.items.forEach(function (i) { by[i.id] = i; });
        var seen = x.items.filter(function (i) { return i.st !== 'hidden'; }).length;
        return { items: x.items, by: by, groups: GROUPS.concat(window.Zero.deep.groups), clashes: list, tamperRan: t !== null, fp: remember(x.items),
          seen: seen, hidden: x.items.length - seen, raw: d };
  }

  function val(s, id) {
    var i = s.by[id];
    if (!i || i.value === null) return null;
    return '<bdi' + (i.value.length < 24 ? ' style="white-space:nowrap"' : '') + '>' + esc(i.value) + '</bdi>';
  }

  function memoryLine(s) {
    if (s.fp.first) return 'هذه أول زيارة محفوظة لهذا المتصفح. أعد الفحص بعد تغيير إعدادات الشبح لترى ما تغيّر.';
    if (!s.fp.changed.length) return 'بصمتك مطابقة للفحص السابق، فالموقع يستطيع أن يعرف أنك أنت.';
    return 'تغيّر منذ الفحص السابق: ' + s.fp.changed.join('، ') + '.';
  }


  window.Zero = { scan: scan, esc: esc, val: val, memoryLine: memoryLine };
})();
