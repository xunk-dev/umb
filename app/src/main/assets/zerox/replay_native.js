(function () {
  var R = window.__mxr;
  if (!R) return;

  function norm(path) { return String(path).replace(/[0-9a-f]{8,}|\d+/gi, '#'); }

  function lower(h) {
    var out = {};
    if (h && h.forEach) h.forEach(function (v, k) { out[String(k).toLowerCase()] = v; });
    return out;
  }

  function parseRaw(raw) {
    var out = {};
    String(raw || '').trim().split(/[\r\n]+/).forEach(function (line) {
      var at = line.indexOf(':');
      if (at > 0) out[line.slice(0, at).trim().toLowerCase()] = line.slice(at + 1).trim();
    });
    return out;
  }

  function watch(method, path) {
    var hit = null;
    var dead = false;
    var wake = null;
    var done = new Promise(function (resolve) { wake = resolve; });
    var of = window.fetch;
    var proto = XMLHttpRequest.prototype;
    var open = proto.open;
    var send = proto.send;
    var match = function (m, u) {
      try {
        var url = new URL(u, location.href);
        return !dead && url.origin === location.origin && String(m).toUpperCase() === method && norm(url.pathname) === path;
      } catch (e) { return false; }
    };
    var finish = function (s, headers, text, t0) {
      if (hit) return;
      var json = null;
      try { json = /json/i.test(headers['content-type'] || '') ? JSON.parse(text) : null; } catch (e) { json = null; }
      hit = { s: s, headers: headers, json: json, text: text, ms: Math.round(R.now() - t0) };
      wake(hit);
    };
    if (of) window.fetch = function (input, init) {
      var t0 = R.now();
      var m = (init && init.method) || (input && input.method) || 'GET';
      var u = input && input.url ? input.url : input;
      var p = of.apply(this, arguments);
      if (match(m, u)) {
        p.then(function (res) {
          var copy = res.clone();
          copy.text().then(function (text) { finish(res.status, lower(copy.headers), text, t0); }, function () { finish(res.status, lower(copy.headers), '', t0); });
        }, function () { finish(0, {}, '', t0); });
      }
      return p;
    };
    var mine = { f: window.fetch };
    proto.open = function (m, u) { this.__mxn = match(m, u); return open.apply(this, arguments); };
    proto.send = function () {
      var xhr = this;
      var t0 = R.now();
      if (xhr.__mxn) {
        xhr.addEventListener('loadend', function () {
          var text = xhr.responseType === '' || xhr.responseType === 'text' ? xhr.responseText : '';
          finish(xhr.status, parseRaw(xhr.getAllResponseHeaders()), text, t0);
        });
      }
      return send.apply(this, arguments);
    };
    mine.o = proto.open;
    mine.s = proto.send;
    return {
      wait: function (limit) {
        return Promise.race([done, new Promise(function (resolve) { setTimeout(function () { resolve(null); }, limit); })]);
      },
      stop: function () {
        dead = true;
        if (window.fetch === mine.f) window.fetch = of;
        if (proto.open === mine.o) proto.open = open;
        if (proto.send === mine.s) proto.send = send;
      }
    };
  }

  R.native = {
    run: async function (r, step, limit) {
      if (!R.stepRun || !step || step.t === 'nav' || step.t === 'manual') return { why: 'nolink' };
      var w = watch(String(r.m).toUpperCase(), norm(new URL(r.u, location.href).pathname));
      try {
        var res = await R.stepRun(step);
        if (res === false) return { why: 'stopped' };
        if (res !== 'ok') return { why: res };
        var got = await w.wait(limit);
        return got || { why: 'nativemiss' };
      } finally {
        w.stop();
      }
    }
  };
})();
