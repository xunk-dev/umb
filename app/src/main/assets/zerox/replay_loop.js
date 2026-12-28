(function () {
  var R = window.__mxr;
  var T = R && R.tok;
  if (!T) return;

  var CAP_REQ = 1000;
  var MIN_GAP = 300;
  var HARD_ITER = 200;
  var DEF_ITER = 20;
  var HARD_LEFT = 3600000;
  var DEF_LEFT = 600000;
  var MAX_HELPS = 3;
  var BLOCK = 'iframe[src*="captcha"],iframe[src*="turnstile"],.g-recaptcha,.h-captcha,.cf-turnstile';
  var L = {};

  function find(sel) {
    try { return sel ? document.querySelector(sel) : null; } catch (e) { return null; }
  }

  function fail(Q, why, s, d) {
    R.send({ t: 'reqFail', i: Q.i, why: why, s: s | 0, d: d || '' });
    return false;
  }

  L.clean = function (spec, size) {
    if (!spec || spec.on === false || !(size > 0)) return null;
    var from = Math.max(0, spec.from | 0);
    var to = Math.min(size - 1, spec.to | 0);
    if (to < from) return null;
    var max = Math.max(1, Math.min(HARD_ITER, (spec.max | 0) || DEF_ITER));
    var left = Math.min(HARD_LEFT, +spec.left > 0 ? +spec.left : DEF_LEFT);
    return { from: from, to: to, max: max, gap: +spec.gap || 0, left: left, stop: spec.stop || null };
  };

  L.challenge = function () { return !!find(BLOCK); };

  L.stopStart = function (spec) {
    var s = spec && spec.stop;
    if (!s) return false;
    if (s.k === 'miss') return !find(s.sel);
    if (s.k === 'text') {
      var el = find(s.sel);
      return !!el && String(el.textContent || '').trim() === String(s.text);
    }
    return false;
  };

  L.stopEnd = function (spec, live, last) {
    var s = spec && spec.stop;
    if (!s || s.k !== 'resp') return false;
    var got = live && live.resp && live.resp[s.i >= 0 ? s.i : last];
    return !!got && !!got.json && T.pick(got.json, s.p || '') === String(s.v);
  };

  L.gap = function (spec) { return Math.max(MIN_GAP, +spec.gap || 0); };

  async function waited(Z, r, token) {
    var Q = Z.Q;
    var w = await R.wait.until(r.wu, { alive: function () { return token === Q.token; }, paused: function () { return Q.paused; }, live: Q.live, prev: Q.prev, since: Q.lastAt });
    if (w.stop) return false;
    if (!w.ok) R.send({ t: 'waitFail', i: Q.i, why: 'wait_' + w.why });
    return w.ok;
  }

  function helper(Q, r) {
    return Q.reqs.some(function (o) { return o.on !== false && o.br && o.br.do === 'run' && o.br.to === r.id; });
  }

  function send(Z, r, token) {
    return r.ws && R.wsrun ? R.wsrun.play(Z, r, Z.Q.i, token) : Z.attempt(r, Z.Q.i, token);
  }

  function capped(Q) {
    if (Q.sent >= CAP_REQ) return 'reqcap';
    return Q.loop && Date.now() > Q.end ? 'timecap' : '';
  }

  async function step(Z, r, token) {
    var Q = Z.Q;
    var out = await send(Z, r, token);
    if (token !== Q.token || out === false) return null;
    if (out.why) return fail(Q, out.why, out.s, out.d) || null;
    Q.sent++;
    return out;
  }

  async function help(Z, r, token) {
    var Q = Z.Q;
    var other = Q.reqs[r.br.to];
    if (!other || other === r || other.on === false) return fail(Q, 'branch');
    if (!(await Z.wait(Z.gapOf(other), token)) || !(await Z.gate(token))) return false;
    if (capped(Q)) return fail(Q, capped(Q));
    if (!(await step(Z, Object.assign({}, other, { br: null }), token))) return false;
    return (await Z.wait(Z.gapOf(r), token)) && Z.gate(token);
  }

  async function settle(Z, r, token) {
    var Q = Z.Q;
    for (var helps = 0; ; helps++) {
      if (capped(Q)) return fail(Q, capped(Q)) || null;
      var out = await step(Z, r, token);
      if (!out || !out.branch || r.br.do !== 'run') return out;
      if (helps >= MAX_HELPS) return fail(Q, 'branch', out.s) || null;
      if (!(await help(Z, r, token))) return null;
    }
  }

  function route(Q, r, out) {
    var kind = out.branch ? r.br.do : '';
    var next = kind === 'skip' && r.br.to > Q.i ? Math.min(r.br.to, Q.reqs.length) : Q.i + 1;
    R.send({ t: 'reqDid', i: next - 1, s: out.s, ms: out.ms });
    Q.i = next - 1;
    if (kind !== 'stop') return true;
    Q.token++;
    R.send({ t: 'reqDone', n: Q.reqs.length });
    return false;
  }

  async function one(Z, token) {
    var Q = Z.Q;
    var r = Q.reqs[Q.i];
    if (r.on === false || helper(Q, r)) return true;
    R.send({ t: 'reqProg', i: Q.i, n: Q.reqs.length });
    if (capped(Q)) return fail(Q, capped(Q));
    if (!(await Z.wait(Z.gapOf(r), token)) || !(await Z.gate(token))) return false;
    if (r.cd && !R.wait.cond(r.cd)) return true;
    if (r.wu && !(await waited(Z, r, token))) return false;
    Q.lastAt = R.now();
    var out = await settle(Z, r, token);
    if (!out) return false;
    Q.prev = r.id;
    return route(Q, r, out);
  }

  async function lead(Z, token, spec) {
    var Q = Z.Q;
    if (Q.iter > 0) R.send({ t: 'loopWait', i: Q.i });
    if (Q.iter > 0 && !(await Z.wait(L.gap(spec), token))) return false;
    if (L.stopStart(spec)) return 'stop';
    if (Date.now() > Q.end) {
      fail(Q, 'timecap');
      return false;
    }
    if (L.challenge() && !(await Z.ask(Q.i, 'challenge', token))) return false;
    return 'ok';
  }

  async function cycle(Z, token, spec) {
    var Q = Z.Q;
    for (; Q.iter < spec.max; Q.iter++) {
      if (Q.i <= spec.from) {
        var go = await lead(Z, token, spec);
        if (go === false || token !== Q.token) return false;
        if (go === 'stop') break;
      }
      R.send({ t: 'loopProg', i: Q.i, k: Q.iter, n: spec.max });
      for (; Q.i <= spec.to; Q.i++) {
        if (!(await one(Z, token))) return false;
      }
      if (L.stopEnd(spec, Q.live, spec.to)) {
        Q.iter++;
        break;
      }
      Q.i = spec.from;
    }
    R.send({ t: 'loopDone', k: Q.iter, n: spec.max });
    return true;
  }

  L.run = async function (Z, token) {
    var Q = Z.Q;
    var spec = Q.loop;
    while (Q.i < Q.reqs.length) {
      if (spec && Q.i >= spec.from && Q.i <= spec.to) {
        if (!(await cycle(Z, token, spec))) return;
        Q.i = spec.to + 1;
      } else {
        if (!(await one(Z, token))) return;
        Q.i++;
      }
    }
    Q.token++;
    R.send({ t: 'reqDone', n: Q.reqs.length });
  };

  R.loop = L;
})();
