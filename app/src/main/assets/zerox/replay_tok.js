(function () {
  var R = window.__mxr;
  if (!R || !R.sel) return;

  var TOKEN_NAME = /csrf|xsrf|token|nonce|authenticity|signature|^sig$|^sign$|hmac|^auth|session|request.?id|correlation|^ts$|^time|timestamp|^if-match$|etag|device|visitor|fingerprint|client.?id|trace|idempot|^b3$|sentry|^x-request/i;
  var GEN_NAME = /nonce|rand|salt|(^|[-_])u?id$|uuid|trace|span|idempot|request|correlation|^b3$|^x-b3|sentry|seq/i;
  var ANTIBOT = /^(x-bogus|a_bogus|mstoken|verifyfp|x-s|x-t|x-s-common|x-csrf-challenge|x-client-data|dpop|x-gorgon|x-argus|x-ladon|x-khronos|x-device-sign)$/i;
  var SIGN_NAME = /^(sig|sign|signature|hmac|checksum|digest|hash|x-sig|x-sign|x-signature|x-hmac|x-checksum)$|signature/i;
  var EXEMPT = /^(operationname|query|sha256hash|persistedquery|variables|version)$/i;
  var ISO = /^\d{4}-\d\d-\d\dT\d\d:\d\d:\d\d(\.\d+)?(Z|[+-]\d\d:?\d\d)$/;
  var TRACE = /^([0-9a-f]{2}-)?[0-9a-f]{32}-[0-9a-f]{16}(-[0-9a-z]{1,2})?$/i;
  var ULID = /^[0-9A-HJKMNP-TV-Z]{26}$/;
  var CROCK = '0123456789ABCDEFGHJKMNPQRSTVWXYZ';
  var B64 = 'ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/';
  var NAMES = 'abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789_-';
  var TIMEY = { s: 1, ms: 1, iso: 1, http: 1 };
  var SECRET_NAME = /pass|pwd|secret|card|cc-|cvv|cvc|csc|iban|otp|2fa|ssn|security.?code|payment/i;
  var SCHEME = /^(Bearer|Token|Basic) /i;
  var UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;
  var T = {};

  function all(selector, root) {
    try { return Array.prototype.slice.call((root || document).querySelectorAll(selector)); } catch (e) { return []; }
  }

  function quote(name) { return String(name).replace(/\\/g, '\\\\').replace(/"/g, '\\"'); }

  function cookies() {
    var out = {};
    String(document.cookie || '').split(';').forEach(function (part) {
      var at = part.indexOf('=');
      if (at < 1) return;
      var value = part.slice(at + 1).trim();
      try { value = decodeURIComponent(value); } catch (e) {}
      out[part.slice(0, at).trim()] = value;
    });
    return out;
  }

  function leaves(node, path, out) {
    if (node && typeof node === 'object') {
      Object.keys(node).forEach(function (k) { leaves(node[k], path ? path + '.' + k : k, out); });
    } else if (node != null) {
      out.push([path, node]);
    }
    return out;
  }

  function pick(node, path) {
    var cur = node;
    var parts = String(path).split('.');
    for (var i = 0; i < parts.length; i++) {
      if (cur == null || typeof cur !== 'object') return null;
      cur = cur[parts[i]];
    }
    return cur == null || typeof cur === 'object' ? null : String(cur);
  }

  function store(kind) {
    try { return kind === 'ls' ? window.localStorage : window.sessionStorage; } catch (e) { return null; }
  }

  function fromStore(kind, name, path) {
    var area = store(kind);
    var raw = null;
    try { raw = area ? area.getItem(name) : null; } catch (e) {}
    if (raw == null || !path) return raw;
    try { return pick(JSON.parse(raw), path); } catch (e) { return null; }
  }

  function inStore(kind, v) {
    var area = store(kind);
    if (!area) return null;
    for (var i = 0; i < area.length; i++) {
      var key = area.key(i);
      var raw = area.getItem(key);
      if (raw === v) return { k: kind, n: key };
      var hit = null;
      try { hit = leaves(JSON.parse(raw), '', []).filter(function (p) { return String(p[1]) === v; })[0]; } catch (e) {}
      if (hit) return { k: kind, n: key, p: hit[0] };
    }
    return null;
  }

  function escRe(text) { return text.replace(/[.*+?^${}()|[\]\\\/]/g, '\\$&'); }

  function inHtml(v) {
    var html = document.documentElement.outerHTML;
    var at = html.indexOf(v);
    if (at < 1) return null;
    var re = escRe(html.slice(Math.max(0, at - 20), at)) + '([A-Za-z0-9_\\-.=+/%]{8,})';
    var m = new RegExp(re).exec(html);
    return m && m[1] === v ? { k: 'html', re: re } : null;
  }

  function inResponses(v, ctx) {
    var list = (ctx && ctx.resps) || [];
    for (var i = list.length - 1; i >= 0; i--) {
      var one = list[i];
      var names = Object.keys(one.headers || {}).filter(function (h) { return one.headers[h] === v; });
      if (names.length) return { k: 'resp', i: one.i, h: names[0], u: one.u };
      var hit = leaves(one.json, '', []).filter(function (p) { return String(p[1]) === v; })[0];
      if (hit) return { k: 'resp', i: one.i, p: hit[0] };
    }
    return null;
  }

  function generated(v, name) {
    var now = Date.now();
    var win = /time|^ts$|stamp|date|^t$/i.test(name || '') ? 86400000 : 300000;
    if (/^\d{10}$/.test(v) && Math.abs(+v * 1000 - now) < win) return { k: 'gen', f: 's' };
    if (/^\d{13}$/.test(v) && Math.abs(+v - now) < win) return { k: 'gen', f: 'ms' };
    if (ISO.test(v) && Math.abs(Date.parse(v) - now) < win) return { k: 'gen', f: 'iso', fr: /\./.test(v) ? 1 : 0 };
    if (/GMT$/.test(v) && Math.abs(Date.parse(v) - now) < win) return { k: 'gen', f: 'http' };
    if (UUID.test(v)) return { k: 'gen', f: 'uuid' };
    if (TRACE.test(v)) return { k: 'gen', f: 'tmpl', t: v.replace(/[0-9a-f]{32}/i, '{32}').replace(/[0-9a-f]{16}/i, '{16}') };
    if (ULID.test(v)) return { k: 'gen', f: 'ulid' };
    var idLike = GEN_NAME.test(name || '');
    if (!idLike) return null;
    if (/^[0-9a-f]{16,64}$/i.test(v)) return { k: 'gen', f: 'hex', l: v.length };
    if (/^[A-Za-z0-9_-]{21}$/.test(v)) return { k: 'gen', f: 'nano', l: 21 };
    if (/^[A-Za-z0-9+/]{16,}={0,2}$/.test(v)) return { k: 'gen', f: 'b64', l: v.length, pd: (/=*$/.exec(v)[0] || '').length };
    return null;
  }

  function locate(v, name, ctx) {
    var early = generated(v, name);
    if (early && TIMEY[early.f]) return early;
    var meta = all('meta[content]').filter(function (n) { return n.getAttribute('content') === v && (n.getAttribute('name') || n.getAttribute('property')); })[0];
    if (meta) return { k: 'meta', n: meta.getAttribute('name') || meta.getAttribute('property') };
    var jar = cookies();
    var ck = Object.keys(jar).filter(function (k) { return jar[k] === v; })[0];
    if (ck) return { k: 'cookie', n: ck };
    var field = all('input,textarea').filter(function (n) { return n.value === v && n.type !== 'password' && (n.name || n.id); })[0];
    if (field) return { k: 'input', n: field.name || field.id };
    return inResponses(v, ctx) || inStore('ls', v) || inStore('ss', v) || (T.dom && T.dom.find(v, name)) || inHtml(v) || early;
  }

  function uuid() {
    if (window.crypto && crypto.randomUUID) return crypto.randomUUID();
    return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, function (c) {
      var r = Math.floor(Math.random() * 16);
      return (c === 'x' ? r : (r & 3) | 8).toString(16);
    });
  }

  function hex(len) {
    var out = '';
    while (out.length < len) out += Math.floor(Math.random() * 16).toString(16);
    return out.slice(0, len);
  }

  function rnd(n, set) {
    var buf = window.crypto && crypto.getRandomValues ? crypto.getRandomValues(new Uint8Array(n)) : null;
    var out = '';
    for (var i = 0; i < n; i++) out += set.charAt((buf ? buf[i] : Math.floor(Math.random() * 256)) % set.length);
    return out;
  }

  function ulid(now) {
    var t = '';
    for (var i = 0, n = now; i < 10; i++, n = Math.floor(n / 32)) t = CROCK.charAt(n % 32) + t;
    return t + rnd(16, CROCK);
  }

  T.tokenName = function (name) { return TOKEN_NAME.test(name || ''); };
  T.secretName = function (name) { return SECRET_NAME.test(name || ''); };
  T.leaves = function (node) { return leaves(node, '', []); };
  T.cookies = cookies;

  T.scan = function (ctx) {
    var out = [];
    var add = function (v, src) { if (typeof v === 'string' && v.length >= 8 && v.length <= 512) out.push({ v: v, s: src }); };
    all('meta[content]').forEach(function (n) {
      var nm = n.getAttribute('name') || n.getAttribute('property');
      if (nm) add(n.getAttribute('content'), { k: 'meta', n: nm });
    });
    var jar = cookies();
    Object.keys(jar).forEach(function (k) { add(jar[k], { k: 'cookie', n: k }); });
    all('input,textarea').forEach(function (n) { if (n.type !== 'password' && (n.name || n.id)) add(n.value, { k: 'input', n: n.name || n.id }); });
    ['ls', 'ss'].forEach(function (kind) {
      var area = store(kind);
      for (var i = 0; area && i < area.length; i++) {
        var key = area.key(i);
        var raw = area.getItem(key);
        add(raw, { k: kind, n: key });
        try { leaves(JSON.parse(raw), '', []).forEach(function (p) { add(String(p[1]), { k: kind, n: key, p: p[0] }); }); } catch (e) {}
      }
    });
    ((ctx && ctx.resps) || []).forEach(function (one) {
      Object.keys(one.headers || {}).forEach(function (h) { add(one.headers[h], { k: 'resp', i: one.i, h: h, u: one.u }); });
      leaves(one.json, '', []).forEach(function (p) { add(String(p[1]), { k: 'resp', i: one.i, p: p[0] }); });
    });
    return out;
  };
  T.pick = pick;

  T.find = function (value, name, ctx) {
    var v = String(value);
    var m = SCHEME.exec(v);
    var src = locate(m ? v.slice(m[0].length) : v, name, ctx);
    if (src && m) src.pre = m[0];
    return src;
  };

  T.classify = function (name, value, ctx) {
    var v = String(value);
    var last = String(name || '').split('.').pop();
    if (T.secretName(name)) return { src: { k: 'input', n: name, man: 1 } };
    if (EXEMPT.test(last)) return null;
    if (ANTIBOT.test(last)) return { nat: 'antibot:' + last };
    if (SIGN_NAME.test(last) && v.length >= 8) return { sig: v };
    var src = null;
    if (!(v.length >= 8 || (T.tokenName(name) && v.length > 0))) {
      src = T.dom && T.dom.find(v, last);
      return src ? { src: src } : null;
    }
    src = T.find(v, name, ctx);
    if (src) return { src: src };
    if (/^[0-9a-f]+$/i.test(v) && [32, 40, 64, 96, 128].indexOf(v.length) >= 0) return { sig: v };
    return T.tokenName(name) && v.length >= 8 ? { cant: 'unbound:' + name } : null;
  };

  T.gen = function (src, live) {
    var now = Date.now() + ((live && live.offset) || 0);
    if (src.f === 's') return String(Math.floor(now / 1000));
    if (src.f === 'ms') return String(now);
    if (src.f === 'iso') return src.fr ? new Date(now).toISOString() : new Date(now).toISOString().replace(/\.\d+Z$/, 'Z');
    if (src.f === 'http') return new Date(now).toUTCString();
    if (src.f === 'uuid') return uuid();
    if (src.f === 'tmpl') return src.t.replace(/\{(\d+)\}/g, function (m, n) { return hex(+n); });
    if (src.f === 'ulid') return ulid(now);
    if (src.f === 'nano') return rnd(src.l || 21, NAMES);
    if (src.f === 'b64') return rnd(src.l - (src.pd || 0), B64) + new Array((src.pd || 0) + 1).join('=');
    return hex(src.l || 32);
  };

  function lookup(src, live) {
    var doc = src.man ? document : live.doc || document;
    var key = quote(src.n);
    if (src.k === 'meta') {
      var meta = doc.querySelector('meta[name="' + key + '"],meta[property="' + key + '"]');
      return meta ? meta.getAttribute('content') : null;
    }
    if (src.k === 'cookie') return cookies()[src.n];
    if (src.k === 'input') {
      var field = doc.querySelector('input[name="' + key + '"],textarea[name="' + key + '"],input[id="' + key + '"]');
      return field ? field.value : null;
    }
    if (src.k === 'resp') {
      var got = live.resp && live.resp[src.i];
      if (!got) return null;
      if (src.pk) return R.extract.value(src, got);
      return src.h ? got.headers[src.h] : pick(got.json, src.p);
    }
    if (src.k === 'ls' || src.k === 'ss') return fromStore(src.k, src.n, src.p);
    if (src.k === 'html') {
      var m = new RegExp(src.re).exec(live.html || document.documentElement.outerHTML);
      return m ? m[1] : null;
    }
    if (src.k === 'gen') return T.gen(src, live);
    if (src.k === 'dom') return T.dom ? T.dom.read(src) : null;
    if (src.k === 'inc') {
      var last = live.inc && live.inc[src.key];
      return String(last != null ? last + src.st : src.v0);
    }
    return null;
  }

  T.resolve = function (src, live) {
    var got = lookup(src, live || {});
    return got == null || got === '' ? null : (src.pre || '') + got;
  };

  R.tok = T;
})();
