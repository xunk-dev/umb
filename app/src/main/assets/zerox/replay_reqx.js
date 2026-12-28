(function () {
  var R = window.__mxr;
  var T = R && R.tok;
  if (!T) return;

  var COUNTER = /seq|count|counter|serial|msg.?id|revision|order|^n$|^c$|index|step|ctr/i;
  var X = {};

  X.setPath = function (obj, path, value) {
    var parts = path.split('.');
    var cur = obj;
    for (var i = 0; i < parts.length - 1; i++) cur = cur[parts[i]];
    cur[parts[parts.length - 1]] = value;
  };

  X.link = function () {
    var rec = R.rec;
    var ui = rec && rec.on && rec.count > 0 && R.now() - rec.last < 2000;
    return ui ? { c: rec.count - 1, ca: 'ui' } : { c: -1, ca: 'auto' };
  };

  X.status = function (r, linked) {
    if (r.skip) return { k: 'cant', why: 'foreign' };
    if (r.ok === false) return { k: 'cant', why: r.why || 'binary' };
    if (r.nat || r.cant) return linked ? { k: 'native', why: r.nat || r.cant } : { k: 'cant', why: r.nat || r.cant };
    var man = (r.b || []).filter(function (b) { return b.s && b.s.man; })[0];
    if (man) return { k: 'manual', why: man.n };
    return (r.b && r.b.length) || r.sig ? { k: 'live' } : { k: 'ready' };
  };

  async function sign(r, ctx) {
    var first = r.sg[0];
    var raw = r.rw;
    var req = R.sign ? R.sign.parts(raw.m, raw.u, raw.bk, raw.bd, raw.h, { w: first.w, n: first.n }) : null;
    var f = req ? await R.sign.detect(first.v, req, ctx) : null;
    if (f && r.sg.length === 1) r.sig = { w: first.w, n: first.n, f: f };
    else r.nat = 'unsignable:' + first.n;
  }

  function counters(r, hist) {
    var base = r.m + ' ' + r.u.split('?')[0];
    var take = function (w, name, raw) {
      if (!COUNTER.test(name.split('.').pop()) || !/^\d{1,12}$/.test(String(raw))) return false;
      var key = base + '|' + w + '|' + name;
      var v = +raw;
      var prev = hist.inc[key];
      hist.inc[key] = v;
      if (prev == null || v <= prev || v - prev > 1000) return false;
      r.b.push({ w: w, n: name, num: w === 'j', s: { k: 'inc', key: key, st: v - prev, v0: v } });
      return true;
    };
    var url = new URL(r.u);
    var keep = [];
    url.searchParams.forEach(function (v, k) { if (!take('q', k, v)) keep.push([k, v]); });
    var qs = new URLSearchParams(keep).toString();
    r.u = url.origin + url.pathname + (qs ? '?' + qs : '');
    if (r.bk === 'form') {
      var kept = [];
      new URLSearchParams(r.bd).forEach(function (v, k) { if (!take('f', k, v)) kept.push([k, v]); });
      r.bd = new URLSearchParams(kept).toString();
    } else if (r.bk === 'json') {
      var data = JSON.parse(r.bd);
      T.leaves(data).forEach(function (leaf) { if (typeof leaf[1] === 'number' && take('j', leaf[0], leaf[1])) X.setPath(data, leaf[0], null); });
      r.bd = JSON.stringify(data);
    }
  }

  function gql(r, hist) {
    if (r.bk !== 'json' || !r.bd) return;
    var data = JSON.parse(r.bd);
    var ops = Array.isArray(data) ? data : [data];
    ops.forEach(function (op, idx) {
      var pq = op && typeof op === 'object' && op.extensions && op.extensions.persistedQuery;
      if (!pq || !pq.sha256Hash) return;
      if (typeof op.query === 'string' && op.query) return void (hist.gql[pq.sha256Hash] = op.query.slice(0, 8000));
      r.gq = r.gq || { pq: 1, full: {} };
      if (hist.gql[pq.sha256Hash]) r.gq.full[idx] = hist.gql[pq.sha256Hash];
    });
  }

  function deps(r, hist) {
    var ids = {};
    var add = function (s) {
      if (s.k === 'resp') ids[s.i] = 1;
      if (s.k === 'cookie' && hist.setBy[s.n] != null) ids[hist.setBy[s.n]] = 1;
    };
    r.b.forEach(function (b) { add(b.s); });
    if (r.sig && r.sig.f.k) add(r.sig.f.k);
    delete ids[r.id];
    var list = Object.keys(ids).map(Number).sort(function (a, b) { return a - b; });
    if (list.length) r.dep = list;
  }

  X.post = async function (r, ctx, hist) {
    try {
      if (r.sg && r.sg.length) await sign(r, ctx);
      counters(r, hist);
      gql(r, hist);
      deps(r, hist);
    } catch (e) {
      r.nat = r.nat || 'error';
    }
    delete r.sg;
    delete r.rw;
    r.st = X.status(r, r.c >= 0);
  };

  R.reqx = X;
})();
