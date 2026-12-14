(function () {
  var R = window.__mxr;
  var T = R && R.tok;
  var X = R && R.reqx;
  if (!T || !X) return;

  var V = {};

  function rnd(n) {
    var buf = window.crypto && crypto.getRandomValues ? crypto.getRandomValues(new Uint32Array(1)) : null;
    return Math.floor((buf ? buf[0] / 4294967296 : Math.random()) * n);
  }

  var bags = {};

  function fromList(s) {
    var key = JSON.stringify([s.w, s.n, s.vals]);
    var bag = bags[key] || (bags[key] = { left: [], last: null });
    if (!bag.left.length) bag.left = s.vals.map(String);
    var at = rnd(bag.left.length);
    if (bag.left[at] === bag.last && bag.left.length > 1) at = (at + 1 + rnd(bag.left.length - 1)) % bag.left.length;
    bag.last = bag.left.splice(at, 1)[0];
    return bag.last;
  }

  function byRule(s) {
    var got = T.dom ? T.dom.read({ n: s.sel, a: s.a || 'text' }) : null;
    if (got == null) return null;
    var hit = !!s.has && got.toLowerCase().indexOf(String(s.has).toLowerCase()) >= 0;
    return String(hit ? s.yes : s.no);
  }

  function byRange(s) {
    var lo = Math.ceil(+s.lo);
    var hi = Math.floor(+s.hi);
    if (!isFinite(lo) || !isFinite(hi) || hi < lo) return null;
    return String(lo + rnd(hi - lo + 1));
  }

  V.pick = function (s) {
    if (s.m === 'list') return s.vals && s.vals.length ? fromList(s) : null;
    if (s.m === 'range') return byRange(s);
    if (s.m === 'rule') return byRule(s);
    return null;
  };

  function put(s, val, c) {
    if (s.w === 'q') c.url.searchParams.set(s.n, val);
    else if (s.w === 'h') c.headers[s.n] = val;
    else if (s.w === 'j' && c.bodies.json) X.setPath(c.bodies.json, s.n, s.num ? Number(val) : val);
    else if (s.w === 'f' && c.bodies.form) c.bodies.form.set(s.n, val);
    else if (s.w === 'm' && c.bodies.multi) {
      c.bodies.multi = c.bodies.multi.filter(function (p) { return p[0] !== s.n; });
      c.bodies.multi.push([s.n, val]);
    }
  }

  V.apply = function (list, c) {
    for (var i = 0; i < list.length; i++) {
      var val = V.pick(list[i]);
      if (val == null) return { need: 'vary:' + list[i].n };
      try { put(list[i], val, c); } catch (e) { return { need: 'vary:' + list[i].n }; }
    }
    return null;
  };

  R.vary = V;
})();
