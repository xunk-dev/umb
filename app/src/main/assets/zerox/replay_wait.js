(function () {
  var R = window.__mxr;
  var T = R && R.tok;
  if (!T) return;

  var MAX_WAIT = 60000;
  var DEF_WAIT = 10000;
  var CELLS = 8;
  var W = {};

  if (window.performance && performance.setResourceTimingBufferSize) performance.setResourceTimingBufferSize(5000);

  function find(sel) {
    try { return sel ? document.querySelector(sel) : null; } catch (e) { return null; }
  }

  function shown(el) {
    if (!el) return false;
    var r = el.getBoundingClientRect();
    var st = window.getComputedStyle ? window.getComputedStyle(el) : null;
    return r.width > 0 && r.height > 0 && (!st || (st.visibility !== 'hidden' && st.display !== 'none'));
  }

  function textOf(sel) {
    var el = sel ? find(sel) : document.body;
    return el ? String(el.innerText || el.textContent || '') : '';
  }

  function reqDone(spec, since) {
    var list = window.performance && performance.getEntriesByType ? performance.getEntriesByType('resource') : [];
    return list.some(function (e) {
      return e.startTime >= since && e.responseEnd > 0 && /^(fetch|xmlhttprequest)$/.test(e.initiatorType) && e.name.indexOf(spec.pt || '') >= 0;
    });
  }

  function respHas(spec, ctx) {
    var id = spec.i >= 0 ? spec.i : ctx.prev;
    var got = ctx.live && ctx.live.resp && ctx.live.resp[id];
    return !!got && !!got.json && T.pick(got.json, spec.p || '') != null;
  }

  W.sig = function (spec, node) {
    var cv = node || (spec.sel ? find(spec.sel) : document.querySelector('canvas'));
    if (!cv || cv.tagName !== 'CANVAS' || !cv.width || !cv.height) return null;
    try {
      var tiny = document.createElement('canvas');
      tiny.width = CELLS;
      tiny.height = CELLS;
      var cx = tiny.getContext('2d');
      var sw = Math.max(1, Math.floor(cv.width * spec.w / 1000));
      var sh = Math.max(1, Math.floor(cv.height * spec.h / 1000));
      cx.drawImage(cv, Math.floor(cv.width * spec.x / 1000), Math.floor(cv.height * spec.y / 1000), sw, sh, 0, 0, CELLS, CELLS);
      var data = cx.getImageData(0, 0, CELLS, CELLS).data;
      var out = [];
      for (var i = 0; i < data.length; i += 4) out.push(Math.round(0.299 * data[i] + 0.587 * data[i + 1] + 0.114 * data[i + 2]));
      return out;
    } catch (e) { return null; }
  };

  W.region = function (el, sel) {
    var at = function (v) { return Math.max(0, Math.min(750, Math.round(v * 1000 - 125))); };
    var spec = { k: 'region', x: at(sel.ox == null ? 0.5 : sel.ox), y: at(sel.oy == null ? 0.5 : sel.oy), w: 250, h: 250, tol: 12, to: DEF_WAIT };
    spec.sig = W.sig(spec, el);
    return spec.sig ? spec : null;
  };

  function regionMet(spec) {
    var cur = W.sig(spec);
    var ref = spec.sig;
    if (!cur || !ref || ref.length !== cur.length) return false;
    var sum = 0;
    for (var i = 0; i < cur.length; i++) sum += Math.abs(cur[i] - ref[i]);
    return sum / cur.length <= (Math.max(0, Math.min(100, +spec.tol || 12)) * 255) / 100;
  }

  W.met = function (spec, ctx) {
    if (spec.k === 'visible') return shown(find(spec.sel));
    if (spec.k === 'text') return !!spec.text && textOf(spec.sel).indexOf(spec.text) >= 0;
    if (spec.k === 'req') return reqDone(spec, ctx.since);
    if (spec.k === 'resp') return respHas(spec, ctx);
    if (spec.k === 'region') return regionMet(spec);
    return true;
  };

  W.cond = function (spec) {
    if (!spec) return true;
    if (spec.k === 'visible') return shown(find(spec.sel));
    if (spec.k === 'gone') return !shown(find(spec.sel));
    if (spec.k === 'text') return textOf(spec.sel).indexOf(spec.text || '') >= 0;
    if (spec.k === 'notext') return textOf(spec.sel).indexOf(spec.text || '') < 0;
    return true;
  };

  W.until = function (spec, ctx) {
    var limit = Math.min(MAX_WAIT, Math.max(200, +spec.to || DEF_WAIT));
    var start = R.now();
    var env = ctx || {};
    if (env.since == null) env.since = start;
    return new Promise(function (resolve) {
      (function tick() {
        if (env.alive && !env.alive()) return resolve({ stop: true });
        if (env.paused && env.paused()) {
          start += 80;
          return setTimeout(tick, 80);
        }
        if (W.met(spec, env)) return resolve({ ok: true });
        if (R.now() - start > limit) return resolve({ ok: false, why: spec.k });
        setTimeout(tick, 80);
      })();
    });
  };

  R.wait = W;
})();
