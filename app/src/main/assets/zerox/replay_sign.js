(function () {
  var R = window.__mxr;
  var T = R && R.tok;
  if (!T || !R.md5) return;

  var SUB = window.crypto && crypto.subtle;
  var HASH = { sha1: 'SHA-1', sha256: 'SHA-256', sha384: 'SHA-384', sha512: 'SHA-512' };
  var BY_LEN = { 16: ['md5'], 20: ['sha1'], 32: ['sha256'], 48: ['sha384'], 64: ['sha512'] };
  var BASE = ['m', 'path', 'query', 'sorted', 'sortedq', 'body', 'url'];
  var NAMED = /time|^ts$|nonce|stamp|salt|rand|^t$|date/i;
  var SEPS = ['', '&', ':', '\n', '|', '.', ','];
  var BUDGET = 2500;
  var G = {};

  function bytes(text) { return new TextEncoder().encode(text); }

  async function digest(alg, text) {
    if (alg === 'md5') return R.md5(bytes(text));
    return new Uint8Array(await SUB.digest(HASH[alg], bytes(text)));
  }

  var MK = {};

  async function mac(alg, key, text) {
    var id = alg + '|' + key;
    MK[id] = MK[id] || SUB.importKey('raw', bytes(key), { name: 'HMAC', hash: HASH[alg] }, false, ['sign']);
    return new Uint8Array(await SUB.sign('HMAC', await MK[id], bytes(text)));
  }

  function encode(buf, e, up, pd) {
    if (e === 'hex') {
      var h = Array.prototype.map.call(buf, function (b) { return ('0' + b.toString(16)).slice(-2); }).join('');
      return up ? h.toUpperCase() : h;
    }
    var bin = '';
    for (var i = 0; i < buf.length; i++) bin += String.fromCharCode(buf[i]);
    var out = btoa(bin);
    if (e === 'b64u') out = out.replace(/\+/g, '-').replace(/\//g, '_');
    return pd ? out : out.replace(/=+$/, '');
  }

  function shapeOf(v) {
    if (/^[0-9a-f]+$/i.test(v) && v.length % 2 === 0 && BY_LEN[v.length / 2]) {
      return { e: 'hex', up: /[A-F]/.test(v) ? 1 : 0, pd: 0, algs: BY_LEN[v.length / 2] };
    }
    var core = v.replace(/=+$/, '');
    if (!/^[A-Za-z0-9+/_-]+$/.test(core)) return null;
    var algs = BY_LEN[Math.floor(core.length * 3 / 4)];
    return algs ? { e: /[-_]/.test(core) ? 'b64u' : 'b64', up: 0, pd: v.length > core.length ? 1 : 0, algs: algs } : null;
  }

  function sortBy(list) {
    return list.slice().sort(function (a, b) { return a[0] < b[0] ? -1 : a[0] > b[0] ? 1 : a[1] < b[1] ? -1 : a[1] > b[1] ? 1 : 0; });
  }

  G.parts = function (method, urlStr, bk, body, hdrs, skip) {
    var u = new URL(urlStr, location.href);
    var segs = u.search.replace(/^\?/, '').split('&').filter(function (s) {
      return s && !(skip && skip.w === 'q' && safe(s.split('=')[0]) === skip.n);
    });
    var f = {};
    var list = [];
    var put = function (v, k) { f[k] = String(v); list.push([k, String(v)]); };
    new URLSearchParams(segs.join('&')).forEach(put);
    var text = '';
    if (bk === 'json') {
      var data = null;
      try { data = JSON.parse(body); } catch (e) { data = null; }
      var top = data && typeof data === 'object' && !Array.isArray(data);
      if (top && skip && skip.w === 'j') delete data[skip.n];
      if (data != null && !(skip && skip.w === 'j' && !top)) text = JSON.stringify(data);
      if (top) Object.keys(data).forEach(function (k) { if (data[k] != null && typeof data[k] !== 'object') put(data[k], k); });
    } else if (bk === 'form') {
      var fp = new URLSearchParams(body || '');
      if (skip && skip.w === 'f') fp.delete(skip.n);
      text = fp.toString();
      fp.forEach(put);
    } else if (bk === 'text') {
      text = String(body || '');
    }
    Object.keys(hdrs || {}).forEach(function (k) {
      if (NAMED.test(k) && !(skip && skip.w === 'h' && skip.n === k)) f[k] = hdrs[k];
    });
    var sorted = sortBy(list);
    return {
      m: String(method).toUpperCase(), path: u.pathname, query: segs.join('&'), body: text, f: f,
      sorted: sorted.map(function (p) { return p[0] + '=' + p[1]; }).join('&'),
      sortedq: sorted.map(function (p) { return encodeURIComponent(p[0]) + '=' + encodeURIComponent(p[1]); }).join('&'),
      url: u.origin + u.pathname + (segs.length ? '?' + segs.join('&') : '')
    };
  };

  function safe(text) { try { return decodeURIComponent(text); } catch (e) { return text; } }

  function names(req) {
    var out = BASE.filter(function (n) { return req[n]; });
    Object.keys(req.f).forEach(function (k) { if (NAMED.test(k)) out.push('f:' + k); });
    return out;
  }

  function join(f, req) {
    return f.p.map(function (n) { return n.indexOf('f:') === 0 ? (req.f[n.slice(2)] != null ? req.f[n.slice(2)] : '') : req[n]; }).join(f.sp);
  }

  function combos(list) {
    var out = list.map(function (n) { return { p: [n], sp: '' }; });
    list.forEach(function (a) {
      list.forEach(function (b) { if (a !== b) SEPS.forEach(function (sp) { out.push({ p: [a, b], sp: sp }); }); });
    });
    list.forEach(function (a) {
      list.forEach(function (b) {
        list.forEach(function (c) { if (a !== b && b !== c && a !== c) ['', '&', ':'].forEach(function (sp) { out.push({ p: [a, b, c], sp: sp }); }); });
      });
    });
    return out;
  }

  function rank(key) { return /key|secret|salt|sign|csrf|token/i.test(key.s.n || '') ? 0 : 1; }

  G.detect = async function (target, req, ctx) {
    try { return await search(target, req, ctx); } finally { MK = {}; }
  };

  async function search(target, req, ctx) {
    var sh = SUB ? shapeOf(target) : null;
    if (!sh) return null;
    var end = Date.now() + BUDGET;
    var list = combos(names(req));
    var seen = {};
    var keys = T.scan(ctx).filter(function (k) { return !seen[k.v] && (seen[k.v] = 1); }).sort(function (a, b) { return rank(a) - rank(b); }).slice(0, 24);
    for (var a = 0; a < sh.algs.length; a++) {
      var alg = sh.algs[a];
      for (var c = 0; c < list.length; c++) {
        if (Date.now() > end) return null;
        var f = { a: alg, p: list[c].p, sp: list[c].sp, e: sh.e, up: sh.up, pd: sh.pd };
        var text = join(f, req);
        if (encode(await digest(alg, text), sh.e, sh.up, sh.pd) === target) return f;
      }
      if (alg === 'md5') continue;
      for (var k = 0; k < keys.length; k++) {
        for (var d = 0; d < list.length; d++) {
          if (Date.now() > end) return null;
          var g = { a: alg, k: keys[k].s, p: list[d].p, sp: list[d].sp, e: sh.e, up: sh.up, pd: sh.pd };
          var got = encode(await mac(alg, keys[k].v, join(g, req)), sh.e, sh.up, sh.pd);
          if (got === target) return g;
        }
      }
    }
    return null;
  }

  G.compute = async function (f, req, live) {
    var text = join(f, req);
    if (!f.k) return encode(await digest(f.a, text), f.e, f.up, f.pd);
    var key = T.resolve(f.k, live);
    try { return key == null ? null : encode(await mac(f.a, key, text), f.e, f.up, f.pd); } finally { MK = {}; }
  };

  R.sign = G;
})();
