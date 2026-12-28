(function () {
  var R = window.__mxr;
  var S = R && R.sel;
  var A = R && R.act;
  if (!A) return;

  var P = { token: 0, paused: false, i: 0, steps: [], opts: {}, ack: null, loop: null, iter: 0, end: 0, at: 0 };
  var DEFAULTS = { timeout: 8000, retries: 1, jitter: 0.15, speed: 1, maxWait: 30000, trusted: false, steady: 1500, quiet: 150, maxQuiet: 1000 };
  var SETTLE = { click: 1, tap: 1, input: 1, select: 1, change: 1 };
  var CAUSES = { click: 1, tap: 1, key: 1 };

  function opt(name) { return P.opts[name] == null ? DEFAULTS[name] : P.opts[name]; }

  function jitter(d, o) {
    var speed = o.speed > 0 ? o.speed : 1;
    var base = Math.min(d || 0, o.maxWait || DEFAULTS.maxWait) / speed;
    var f = o.jitter == null ? DEFAULTS.jitter : o.jitter;
    var spread = (Math.random() * 2 - 1) * f * base;
    return Math.max(0, Math.round(base + spread + (f > 0 ? Math.random() * 60 : 0)));
  }

  function wait(ms, token) {
    return new Promise(function (resolve) {
      var left = ms;
      var last = Date.now();
      (function tick() {
        if (token !== P.token) return resolve(false);
        var now = Date.now();
        if (!P.paused) left -= now - last;
        last = now;
        if (left <= 0) return resolve(true);
        setTimeout(tick, Math.min(50, Math.max(4, left)));
      })();
    });
  }

  function gate(token) {
    return new Promise(function (resolve) {
      (function tick() {
        if (token !== P.token) return resolve(false);
        if (!P.paused) return resolve(true);
        setTimeout(tick, 60);
      })();
    });
  }

  function nativeTap(el, step, token) {
    A.reveal(el);
    var c = A.point(el, step.sel);
    var vv = window.visualViewport;
    var offX = vv ? vv.offsetLeft : 0;
    var offY = vv ? vv.offsetTop : 0;
    var width = vv ? vv.width : window.innerWidth;
    return new Promise(function (resolve) {
      var timer = setTimeout(function () { P.ack = null; resolve(false); }, 4000);
      P.ack = function () { clearTimeout(timer); P.ack = null; resolve(true); };
      R.send({ t: 'tap', i: P.i, x: c.x - offX, y: c.y - offY, vw: width });
    });
  }

  function nap(ms, token) {
    return new Promise(function (resolve) {
      var over = false;
      var mo = null;
      var finish = function () {
        if (over) return;
        over = true;
        if (mo) mo.disconnect();
        resolve(token === P.token);
      };
      if (window.MutationObserver) {
        try {
          mo = new MutationObserver(finish);
          mo.observe(document.documentElement, { childList: true, subtree: true, attributes: true });
        } catch (e) { mo = null; }
      }
      setTimeout(finish, ms);
    });
  }

  async function locate(step, token) {
    if (!step.sel) return { el: null };
    var attempts = opt('retries') + 1;
    var blocked = false;
    for (var a = 0; a < attempts; a++) {
      var end = Date.now() + opt('timeout');
      while (Date.now() <= end) {
        var hit = S.find(step.sel, a > 0);
        if (hit) return hit;
        if (S.present(step.sel)) blocked = true;
        if (!(await nap(150, token))) return false;
        var held = Date.now();
        if (!(await wait(40, token))) return false;
        end += Math.max(0, Date.now() - held - 40);
      }
      if (a + 1 < attempts && !(await wait(250 * (a + 1), token))) return false;
    }
    return blocked ? 'blocked' : 'missing';
  }

  function covered(el) {
    var c = A.point(el);
    var top = document.elementFromPoint(c.x, c.y);
    if (!top || top === el || el.contains(top)) return false;
    var label = top.closest ? top.closest('label') : null;
    return !label || label.control !== el;
  }

  async function steady(el, token, typing) {
    A.reveal(el);
    var end = Date.now() + opt('steady');
    var last = '';
    var still = 0;
    while (Date.now() < end) {
      var r = el.getBoundingClientRect();
      var key = [r.left, r.top, r.width, r.height].map(Math.round).join();
      still = key === last ? still + 1 : 0;
      last = key;
      var open = !covered(el) && !(typing && el.readOnly);
      if (still >= 2 && open) return true;
      if (!(await wait(60, token))) return false;
    }
    return covered(el) || (typing && el.readOnly) ? 'blocked' : true;
  }

  function quiet(token) {
    var gap = opt('quiet');
    if (!(gap > 0) || !window.MutationObserver) return Promise.resolve(true);
    return new Promise(function (resolve) {
      var last = Date.now();
      var cap = last + opt('maxQuiet');
      var mo = new MutationObserver(function () { last = Date.now(); });
      mo.observe(document.documentElement, { childList: true, subtree: true, characterData: true, attributes: true, attributeFilter: ['class', 'hidden', 'disabled', 'aria-hidden', 'aria-expanded'] });
      (function tick() {
        var now = Date.now();
        var over = token !== P.token;
        if (over || now - last >= gap || now >= cap) { mo.disconnect(); return resolve(!over); }
        setTimeout(tick, 30);
      })();
    });
  }

  async function apply(step, hit, token) {
    var el = hit.el;
    switch (step.t) {
      case 'click': case 'tap':
        if (opt('trusted')) return (await nativeTap(el, step, token)) ? 'ok' : 'tapfail';
        A.click(el, step.sel, step.t === 'tap');
        return 'ok';
      case 'input': A.type(el, (step.pv && step.pv[P.iter % step.pv.length]) || step.v); return 'ok';
      case 'select': A.pick(el, step); return 'ok';
      case 'change': A.change(el, step); return 'ok';
      case 'key': A.key(el, step); return 'ok';
      case 'scroll': A.scroll(el, step); return 'ok';
    }
    return 'unknown';
  }

  var PAID = /lock|buy|price|premium|vip|paid|coin|gem|diamond|شراء|اشتر|مقفل|قفل|مدفوع|[$€£]|💎|🔒|🪙|💰/i;
  var lastPick = null;

  function kind(el) { return el.tagName + '.' + (el.classList[0] || ''); }

  function allowed(el) {
    return S.ready(el) && !PAID.test(el.outerHTML.slice(0, 2000));
  }

  function similar(el) {
    var path = [];
    var node = el;
    for (var up = 0; up < 4 && node.parentElement; up++) {
      var peers = Array.prototype.filter.call(node.parentElement.children, function (n) { return kind(n) === kind(node); });
      if (peers.length > 1) {
        var found = peers.map(function (peer) {
          return path.reduce(function (n, at) { return n && n.children[at]; }, peer);
        }).filter(function (n, at) { return n && allowed(peers[at]) && S.ready(n); });
        var fresh = found.filter(function (n) { return n !== lastPick; });
        var list = fresh.length ? fresh : found;
        lastPick = list.length ? list[Math.floor(Math.random() * list.length)] : el;
        return lastPick;
      }
      path.unshift(Array.prototype.indexOf.call(node.parentElement.children, node));
      node = node.parentElement;
    }
    return el;
  }

  async function exec(step, token) {
    if (step.t === 'nav') {
      R.send({ t: 'nav', url: step.url, i: P.i });
      return 'nav';
    }
    if (step.t === 'manual') {
      P.paused = true;
      R.send({ t: 'manual', i: P.i });
      return (await gate(token)) ? 'ok' : false;
    }
    var hit = await locate(step, token);
    if (hit === false) return false;
    if (typeof hit === 'string') return hit;
    if (step.rn && (step.t === 'click' || step.t === 'tap')) hit = { el: similar(hit.el) };
    var still = SETTLE[step.t] ? await steady(hit.el, token, step.t === 'input') : true;
    if (still !== true) return still;
    return apply(step, hit, token);
  }

  function fail(why) {
    var step = P.steps[P.i] || {};
    R.send({ t: 'fail', i: P.i, why: why, type: step.t || '', sel: S.describe(step.sel) });
  }

  async function stepWait(step, token) {
    var w = await R.wait.until(step.wu, { alive: function () { return token === P.token; }, paused: function () { return P.paused; }, since: P.at });
    if (w.stop) return false;
    if (!w.ok) R.send({ t: 'waitFail', i: P.i, why: 'wait_' + w.why });
    return w.ok;
  }

  async function leadIn(lp, token) {
    var L = R.loop;
    if (P.iter > 0) R.send({ t: 'loopWait', i: P.i });
    if (P.iter > 0 && !(await wait(L.gap(lp), token))) return false;
    if (L.stopStart(lp)) return 'stop';
    if (Date.now() > P.end) return 'timecap';
    if (L.challenge()) {
      P.paused = true;
      R.send({ t: 'manual', i: P.i, field: 'challenge' });
      if (!(await gate(token))) return false;
    }
    R.send({ t: 'loopProg', i: P.i, k: P.iter, n: lp.max });
    return 'ok';
  }

  async function run(token) {
    for (; P.i < P.steps.length; P.i++) {
      var step = P.steps[P.i];
      var lp = P.loop;
      if (lp && P.i === lp.from) {
        var lead = await leadIn(lp, token);
        if (lead === false || token !== P.token) return;
        if (lead === 'stop') {
          R.send({ t: 'loopDone', k: P.iter, n: lp.max });
          P.i = lp.to;
          continue;
        }
        if (lead !== 'ok') return fail(lead);
      }
      R.send({ t: 'prog', i: P.i, n: P.steps.length });
      if (!(await wait(jitter(step.d, P.opts), token))) return;
      if (!(await gate(token))) return;
      var skip = !!step.cd && !R.wait.cond(step.cd);
      if (!skip && step.wu && !(await stepWait(step, token))) return;
      P.at = R.now();
      var res = skip ? 'ok' : await exec(step, token);
      if (token !== P.token || res === false) return;
      if (res === 'nav') return;
      if (res !== 'ok') return fail(res);
      R.send({ t: 'did', i: P.i });
      if (!skip && CAUSES[step.t] && !(await quiet(token))) return;
      if (lp && P.i === lp.to) {
        P.iter++;
        if (P.iter < lp.max) P.i = lp.from - 1;
        else R.send({ t: 'loopDone', k: P.iter, n: lp.max });
      }
    }
    P.token++;
    R.send({ t: 'done', n: P.steps.length });
  }

  R.on('play', function (msg) {
    P.token++;
    P.paused = false;
    P.steps = msg.steps || [];
    P.opts = msg.opts || {};
    P.i = msg.from | 0;
    P.loop = R.loop ? R.loop.clean(msg.loops, P.steps.length) : null;
    P.iter = msg.iter | 0;
    P.end = Date.now() + ((P.loop && P.loop.left) || 300000);
    run(P.token);
  });
  R.on('pause', function () { P.paused = true; });
  R.on('resume', function () { P.paused = false; });
  R.on('stop', function () { P.token++; P.paused = false; });
  R.on('ack', function () { if (P.ack) P.ack(); });
  R.jitter = jitter;
  R.stepRun = function (step) { return exec(step, P.token); };
})();
