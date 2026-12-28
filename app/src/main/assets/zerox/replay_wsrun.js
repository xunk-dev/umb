(function () {
  var R = window.__mxr;
  var T = R && R.tok;
  var X = R && R.reqx;
  if (!T || !X || !R.ws) return;

  var IN_WAIT = 8000;
  var W = {};

  function mine(url) {
    try { return new URL(url).host === location.host; } catch (e) { return false; }
  }

  function payload(r, live, vary) {
    var json = r.bk === 'json' ? JSON.parse(r.bd) : null;
    for (var i = 0; i < r.b.length; i++) {
      var b = r.b[i];
      if (b.w !== 'j' || !json) continue;
      var val = T.resolve(b.s, live);
      if (val == null) return { need: b.n };
      X.setPath(json, b.n, b.num ? Number(val) : val);
    }
    var bodies = { json: json, form: null, multi: null };
    var vr = R.vary && vary ? R.vary.apply(vary, { url: new URL('https://x.invalid/'), headers: {}, bodies: bodies }) : null;
    if (vr) return vr;
    return { text: json ? JSON.stringify(json) : r.bd == null ? '' : r.bd };
  }

  async function opened(Z, url, token) {
    var end = Date.now() + 4000;
    var sock = R.ws.live(url);
    while (!sock && Date.now() < end && token === Z.Q.token) {
      await new Promise(function (resolve) { setTimeout(resolve, 200); });
      sock = R.ws.live(url);
    }
    return sock;
  }

  async function socket(Z, r, i, token) {
    for (var n = 0; n < 3; n++) {
      var sock = await opened(Z, r.u, token);
      if (token !== Z.Q.token) return false;
      if (sock) return sock;
      if (!(await Z.ask(i, 'nosocket', token))) return false;
    }
    return null;
  }

  async function sendOut(Z, r, i, token, sock) {
    var Q = Z.Q;
    var box = R.ws.watch(sock);
    var pay = payload(r, Q.live, Q.vary[r.id]);
    for (var n = 0; pay.need && n < 2; n++) {
      if (!(await Z.ask(i, pay.need, token))) return false;
      pay = payload(r, Q.live, Q.vary[r.id]);
    }
    if (pay.need) return { why: 'manual' };
    if (sock.readyState !== 1) return { why: 'nosocket' };
    box.length = 0;
    Q.live.wsOut = 1;
    sock.send(pay.text);
    return { s: 0, ms: 0 };
  }

  async function takeIn(Z, r, token, sock) {
    var Q = Z.Q;
    if (!Q.live.wsOut) return { s: 0, ms: 0 };
    var t0 = R.now();
    var text = await R.ws.next(R.ws.watch(sock), IN_WAIT, function () { return token === Q.token; });
    if (text === false) return false;
    if (text == null) return { why: 'wstimeout' };
    var json = null;
    try { json = /^\s*[\[{]/.test(text) ? JSON.parse(text) : null; } catch (e) { json = null; }
    Q.live.resp[r.id] = { headers: {}, json: json };
    return { s: 0, ms: Math.round(R.now() - t0) };
  }

  W.play = async function (Z, r, i, token) {
    if (r.ok === false || r.skip || r.dir === 'bin') return { why: 'cant' };
    if (!mine(r.u)) return { why: 'foreign' };
    var sock = await socket(Z, r, i, token);
    if (sock === false || token !== Z.Q.token) return false;
    if (!sock) return { why: 'nosocket' };
    return r.dir === 'out' ? sendOut(Z, r, i, token, sock) : takeIn(Z, r, token, sock);
  };

  R.wsrun = W;
})();
