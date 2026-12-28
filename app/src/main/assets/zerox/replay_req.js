(function () {
  var R = window.__mxr;
  var T = R && R.tok;
  var X = R && R.reqx;
  if (!T || !X || !R.verdict || !R.native) return;

  var Q = { token: 0, paused: false, i: 0, reqs: [], steps: [], opts: {}, live: null, loop: null, vary: {}, iter: 0, sent: 0, end: 0, lastAt: 0, prev: -1 };
  var DEF = { timeout: 15000, minGap: 300, speed: 1, jitter: 0.1, mode: 'auto' };
  var CLOCKY = { s: 1, ms: 1, iso: 1, http: 1 };
  var SAFE = { GET: 1, HEAD: 1, OPTIONS: 1 };
  var MAX_TEXT = 200000;

  function opt(name) { return Q.opts[name] == null ? DEF[name] : Q.opts[name]; }

  function wait(ms, token) {
    return new Promise(function (resolve) {
      var left = ms;
      var last = Date.now();
      (function tick() {
        if (token !== Q.token) return resolve(false);
        var now = Date.now();
        if (!Q.paused) left -= now - last;
        last = now;
        if (left <= 0) return resolve(true);
        setTimeout(tick, Math.min(50, Math.max(4, left)));
      })();
    });
  }

  function gate(token) {
    return new Promise(function (resolve) {
      (function tick() {
        if (token !== Q.token) return resolve(false);
        if (!Q.paused) return resolve(true);
        setTimeout(tick, 60);
      })();
    });
  }

  function chain(cmd, fn) {
    var prev = R.handlers[cmd];
    R.on(cmd, function (msg) {
      if (prev) prev(msg);
      fn(msg);
    });
  }

  async function signIt(r, url, headers, bodies) {
    var f = r.sig;
    var text = bodies.json ? JSON.stringify(bodies.json) : bodies.form ? bodies.form.toString() : r.bd;
    var req = R.sign.parts(r.m, url.href, r.bk, text, headers, { w: f.w, n: f.n });
    var val = await R.sign.compute(f.f, req, Q.live);
    if (val == null) return false;
    if (f.w === 'q') url.searchParams.set(f.n, val);
    else if (f.w === 'h') headers[f.n] = val;
    else if (f.w === 'j') X.setPath(bodies.json, f.n, val);
    else if (f.w === 'f') bodies.form.set(f.n, val);
    else if (f.w === 'm') bodies.multi.push([f.n, val]);
    return true;
  }

  function setSegment(url, at, val) {
    var parts = url.pathname.split('/');
    if (!(at > 0 && at < parts.length) || !/^[A-Za-z0-9_~.-]{1,200}$/.test(val) || val === '.' || val === '..') return false;
    parts[at] = val;
    var path = parts.join('/');
    if (/checkout|payment|billing|\/pay(\/|$)/i.test(path)) return false;
    url.pathname = path;
    return true;
  }

  async function prepare(r, live) {
    var url = new URL(r.u, location.href);
    if (url.origin !== location.origin) return { why: 'foreign' };
    var headers = Object.assign({}, r.h);
    var bodies = { json: r.bk === 'json' ? JSON.parse(r.bd) : null, form: r.bk === 'form' ? new URLSearchParams(r.bd) : null, multi: r.bk === 'multi' ? JSON.parse(r.bd) : null };
    var inc = {};
    for (var i = 0; i < r.b.length; i++) {
      var b = r.b[i];
      var val = T.resolve(b.s, live);
      if (val == null) return b.s.pk ? { why: 'extract', field: b.n } : { need: b.n };
      if (b.s.k === 'inc') inc[b.s.key] = +val;
      if (b.w === 'q') url.searchParams.set(b.n, val);
      else if (b.w === 'h') headers[b.n] = val;
      else if (b.w === 'j') X.setPath(bodies.json, b.n, b.num || (b.s.pk && R.extract.numeric(bodies.json, b.n, val)) ? Number(val) : val);
      else if (b.w === 'f') bodies.form.set(b.n, val);
      else if (b.w === 'm') bodies.multi.push([b.n, val]);
      else if (b.w === 'p' && !setSegment(url, +b.n, val)) return { why: 'foreign' };
    }
    var vr = R.vary && Q.vary[r.id] ? R.vary.apply(Q.vary[r.id], { url: url, headers: headers, bodies: bodies }) : null;
    if (vr) return vr;
    if (bodies.json && r.gq && live.full[r.id]) {
      var ops = Array.isArray(bodies.json) ? bodies.json : [bodies.json];
      Object.keys(r.gq.full || {}).forEach(function (k) { if (ops[k]) ops[k].query = r.gq.full[k]; });
    }
    if (r.sig && !(await signIt(r, url, headers, bodies))) return { need: 'signature' };
    return { url: url.href, init: initOf(r, headers, bodies), inc: inc };
  }

  function initOf(r, headers, bodies) {
    var init = { method: r.m, headers: headers, credentials: 'include', mode: 'same-origin', redirect: 'follow' };
    try { if (new URL(r.page).origin === location.origin) init.referrer = r.page; } catch (e) {}
    if (bodies.json) init.body = JSON.stringify(bodies.json);
    else if (bodies.form) init.body = bodies.form.toString();
    else if (bodies.multi) {
      init.body = new FormData();
      bodies.multi.forEach(function (p) { init.body.append(p[0], p[1]); });
      delete headers['content-type'];
    } else if (r.bk === 'text') init.body = r.bd;
    if (bodies.form && !headers['content-type']) headers['content-type'] = 'application/x-www-form-urlencoded;charset=UTF-8';
    return init;
  }

  async function ask(i, field, token) {
    Q.paused = true;
    R.send({ t: 'reqManual', i: i, field: String(field).slice(0, 60) });
    return gate(token);
  }

  function headerMap(res) {
    var out = {};
    res.headers.forEach(function (v, k) { out[k.toLowerCase()] = v; });
    return out;
  }

  async function refresh(r) {
    Q.live.fresh = 1;
    try {
      var res = await window.fetch(r.page, { credentials: 'include', headers: { accept: 'text/html' } });
      var text = await res.text();
      Q.live.html = text;
      Q.live.doc = new DOMParser().parseFromString(text, 'text/html');
    } catch (e) {}
    for (var i = 0; i < r.b.length; i++) {
      var s = r.b[i].s;
      if (s.k !== 'resp' || s.h !== 'etag' || !s.u) continue;
      try {
        var tag = await window.fetch(s.u, { credentials: 'include' });
        Q.live.resp[s.i] = { headers: headerMap(tag), json: (Q.live.resp[s.i] || {}).json || null };
      } catch (e) {}
    }
  }

  async function clock(r) {
    var needs = r.b.some(function (b) { return b.s.k === 'gen' && CLOCKY[b.s.f]; });
    if (Q.live.clocked || !needs) return;
    Q.live.clocked = 1;
    try {
      var res = await window.fetch(location.href, { method: 'HEAD', credentials: 'include' });
      var at = Date.parse(res.headers.get('date'));
      if (!isNaN(at)) Q.live.offset = at - Date.now();
    } catch (e) {}
  }

  async function ready(r, i, token) {
    var man = r.b.filter(function (b) { return b.s && b.s.man; })[0];
    if (man && !Q.live.asked[r.id]) {
      Q.live.asked[r.id] = 1;
      if (!(await ask(i, man.n, token))) return false;
    }
    var prep = await prepare(r, Q.live);
    if (prep.need && !Q.live.fresh) {
      await refresh(r);
      prep = await prepare(r, Q.live);
    }
    for (var n = 0; prep.need && n < 2; n++) {
      if (!(await ask(i, prep.need, token))) return false;
      prep = await prepare(r, Q.live);
    }
    return prep.need ? { why: 'manual' } : prep;
  }

  async function once(prep) {
    var t0 = R.now();
    var ctl = window.AbortController ? new AbortController() : null;
    var timer = setTimeout(function () { if (ctl) ctl.abort(); }, opt('timeout'));
    if (ctl) prep.init.signal = ctl.signal;
    try {
      var res = await window.fetch(prep.url, prep.init);
      var text = await res.text();
      return { res: res, text: text, ms: Math.round(R.now() - t0) };
    } catch (e) {
      return { net: true };
    } finally {
      clearTimeout(timer);
    }
  }

  function keep(r, got) {
    var headers = headerMap(got.res);
    var json = null;
    try { json = /json/i.test(headers['content-type'] || '') ? JSON.parse(got.text) : null; } catch (e) { json = null; }
    Q.live.resp[r.id] = { headers: headers, json: json, text: got.text.slice(0, MAX_TEXT) };
    if (headers.date && !isNaN(Date.parse(headers.date))) Q.live.offset = Date.parse(headers.date) - Date.now();
    return { headers: headers, json: json };
  }

  function pqAgain(r) { return r.gq && !Q.live.full[r.id] && Object.keys(r.gq.full || {}).length > 0; }

  function branched(r, v, text, json) {
    return !!r.br && (v === 'ok' || v === 'rule' || v === 'status') && R.check.passes(r.br, text, json);
  }

  function backoff(n) { return Math.round(Math.min(8000, 500 * Math.pow(2, n - 1)) * (1 + Math.random() * 0.3)); }

  async function direct(r, i, token) {
    var safe = SAFE[r.m] === 1;
    var left = { refresh: 1, net: safe ? 2 : 0, slow: 3, busy: safe ? 3 : 0, chal: 1 };
    Q.live.fresh = 0;
    await clock(r);
    for (;;) {
      var prep = await ready(r, i, token);
      if (prep && prep.why === 'extract') prep.d = R.check.report(r, null, null) + '\nno value for field: ' + prep.field;
      if (!prep || prep.why) return prep;
      var got = await once(prep);
      if (token !== Q.token) return false;
      if (got.net) {
        if (left.net-- > 0 && (await wait(backoff(2 - left.net), token))) continue;
        return { why: 'network', d: R.check.report(r, prep, null) };
      }
      var s = got.res.status;
      var v = R.verdict(r, got, keep(r, got));
      if (branched(r, v, got.text, Q.live.resp[r.id].json)) return { s: s, ms: got.ms, branch: true };
      if (v === 'ok') {
        Object.assign(Q.live.inc, prep.inc);
        return { s: s, ms: got.ms };
      }
      if (v === 'persisted' && pqAgain(r)) { Q.live.full[r.id] = 1; continue; }
      if (v === 'persisted' && /PersistedQueryNotFound/.test(r.pv || '')) return { s: s, ms: got.ms };
      if (v === 'refresh' && left.refresh-- > 0) { await refresh(r); continue; }
      if (v === 'wait' && left.slow-- > 0 && (await wait(Math.max(R.retryAfter(got.res), backoff(3 - left.slow)), token))) continue;
      if (v === 'status' && s >= 500 && left.busy-- > 0 && (await wait(backoff(3 - left.busy), token))) continue;
      if (v === 'challenge' && left.chal-- > 0) {
        if (!(await ask(i, 'challenge', token))) return false;
        continue;
      }
      var seen = { s: s, text: got.text, json: Q.live.resp[r.id].json };
      return { why: v === 'refresh' || v === 'wait' ? 'status' : v, s: s, d: R.check.report(r, prep, seen) };
    }
  }

  async function viaPage(r, i, token) {
    var step = Q.steps[r.c];
    if (!step) return { why: 'cant' };
    try {
      if (new URL(r.page).pathname !== location.pathname && !(await ask(i, 'page', token))) return false;
    } catch (e) {}
    var got = await R.native.run(r, step, opt('timeout'));
    if (token !== Q.token) return false;
    if (got.why) return { why: got.why === 'nativemiss' ? 'native' : got.why === 'nolink' ? 'cant' : got.why };
    Q.live.resp[r.id] = { headers: got.headers, json: got.json, text: String(got.text || '').slice(0, MAX_TEXT) };
    if (branched(r, 'ok', got.text, got.json)) return { s: got.s, ms: got.ms, branch: true };
    var bad = r.s && Math.floor(got.s / 100) !== Math.floor(r.s / 100);
    var broke = r.ex ? !R.check.passes(r.ex, got.text, got.json) : r.sk && got.json && T.pick(got.json, r.sk.p) !== String(r.sk.v);
    if (bad || broke) return { why: bad || !r.ex ? 'status' : 'rule', s: got.s, d: R.check.report(r, null, got) };
    return { s: got.s, ms: got.ms };
  }

  async function attempt(r, i, token) {
    if (r.ok === false || r.skip) return { why: 'cant' };
    var mode = opt('mode');
    var linked = !!Q.steps[r.c];
    if (mode === 'native' || (mode === 'auto' && (r.nat || r.cant))) return linked ? viaPage(r, i, token) : { why: 'cant' };
    if (r.nat || r.cant) return { why: 'cant' };
    var out = await direct(r, i, token);
    var s = out && out.s | 0;
    var fall = out && out.why === 'status' && linked && mode === 'auto' && s >= 400 && s < 500 && s !== 429;
    return fall ? viaPage(r, i, token) : out;
  }

  function gapOf(r) {
    var speed = opt('speed') > 0 ? opt('speed') : 1;
    var base = Math.max(opt('minGap'), Math.min(r.d || 0, 30000) / speed);
    return Math.round(base * (1 + (Math.random() * 2 - 1) * opt('jitter')));
  }

  R.rq = { Q: Q, wait: wait, gate: gate, gapOf: gapOf, attempt: attempt, ask: ask, opt: opt };

  R.on('playReq', function (msg) {
    Q.token++;
    Q.paused = false;
    Q.reqs = msg.reqs || [];
    Q.steps = msg.steps || [];
    Q.opts = msg.opts || {};
    Q.i = msg.from | 0;
    Q.loop = R.loop ? R.loop.clean(msg.loops, Q.reqs.length) : null;
    Q.vary = msg.vary || {};
    Q.iter = msg.iter | 0;
    Q.sent = msg.sent | 0;
    Q.end = Date.now() + ((Q.loop && Q.loop.left) || 300000);
    Q.live = msg.keep && Q.live ? Q.live : { resp: {}, asked: {}, inc: {}, full: {}, offset: 0, fresh: 0, clocked: 0, doc: null, html: '' };
    R.loop.run(R.rq, Q.token);
  });
  chain('pause', function () { Q.paused = true; });
  chain('resume', function () { Q.paused = false; });
  chain('stop', function () { Q.token++; Q.paused = false; });
})();
