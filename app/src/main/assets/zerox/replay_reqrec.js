(function () {
  var R = window.__mxr;
  var T = R && R.tok;
  var X = R && R.reqx;
  if (!T || !X) return;

  var MAX_BODY = 65536;
  var MAX_REQ = 300;
  var DROP = /^(cookie|origin|referer|host|user-agent|content-length|connection|accept-encoding|set-cookie|proxy-authorization|if-none-match|if-modified-since|if-unmodified-since|if-range)$|^sec-/i;
  var KEEP = /^(accept|accept-language|content-type|x-requested-with|cache-control|pragma)$/i;
  var rec = { on: false, wrapped: null, n: 0, resps: [], last: 0, chain: Promise.resolve(), hist: null };

  function headersOf(h) {
    var out = {};
    if (!h) return out;
    if (Array.isArray(h)) h.forEach(function (p) { out[String(p[0]).toLowerCase()] = String(p[1]); });
    else if (typeof h.forEach === 'function') h.forEach(function (v, k) { out[String(k).toLowerCase()] = String(v); });
    else Object.keys(h).forEach(function (k) { out[k.toLowerCase()] = String(h[k]); });
    return out;
  }

  function parseXhr(raw) {
    var out = {};
    String(raw || '').trim().split(/[\r\n]+/).forEach(function (line) {
      var at = line.indexOf(':');
      if (at > 0) out[line.slice(0, at).trim().toLowerCase()] = line.slice(at + 1).trim();
    });
    return out;
  }

  function entriesOf(body) {
    var list = [];
    var bad = false;
    body.forEach(function (v, k) {
      if (typeof v !== 'string') bad = true;
      else list.push([k, v]);
    });
    return bad ? null : list;
  }

  function shape(raw, ct) {
    if (raw == null) return { bk: 'none' };
    if (typeof raw === 'string') return { bk: /json/i.test(ct) || /^\s*[\[{]/.test(raw) ? 'json' : /x-www-form/i.test(ct) ? 'form' : 'text', bd: raw };
    if (typeof URLSearchParams !== 'undefined' && raw instanceof URLSearchParams) return { bk: 'form', bd: raw.toString() };
    if (typeof FormData !== 'undefined' && raw instanceof FormData) {
      var list = entriesOf(raw);
      return list ? { bk: 'multi', bd: JSON.stringify(list) } : { bad: 'binary' };
    }
    return { bad: 'binary' };
  }

  function take(r, cl, w, n, num) {
    if (cl.cant) r.cant = cl.cant;
    else if (cl.nat) r.nat = cl.nat;
    else if (cl.sig) (r.sg = r.sg || []).push({ w: w, n: n, v: cl.sig });
    else r.b.push(num ? { w: w, n: n, s: cl.src, num: true } : { w: w, n: n, s: cl.src });
  }

  function pairs(list, where, r, ctx) {
    var keep = [];
    list.forEach(function (p) {
      var cl = T.classify(p[0], p[1], ctx);
      if (!cl) return keep.push(p);
      take(r, cl, where, p[0]);
    });
    return keep;
  }

  function jsonBody(text, r, ctx) {
    var data;
    try { data = JSON.parse(text); } catch (e) { return text; }
    T.leaves(data).forEach(function (leaf) {
      var name = leaf[0].split('.').pop();
      var cl = T.classify(name, leaf[1], ctx);
      if (!cl) return;
      take(r, cl, 'j', leaf[0], typeof leaf[1] === 'number');
      X.setPath(data, leaf[0], null);
    });
    return JSON.stringify(data);
  }

  function successKey(json) {
    var hit = T.leaves(json).filter(function (p) { return /^(success|ok|status)$/i.test(p[0]) && typeof p[1] === 'boolean'; })[0];
    if (hit) return { p: hit[0], v: hit[1] };
    return json && json.error === false ? { p: 'error', v: false } : null;
  }

  function build(info, body, ctx) {
    var url = new URL(info.u, location.href);
    var r = { id: rec.n, m: info.m, page: location.href, h: {}, bk: 'none', b: [], s: info.s, ms: info.ms, d: info.d, ct: info.h['content-type'] || '', pv: info.pv, ok: true, c: info.c, ca: info.ca, ini: info.ini };
    var query = pairs(Array.from(url.searchParams.entries()), 'q', r, ctx);
    var extra = new URLSearchParams(query).toString();
    r.u = url.origin + url.pathname + (extra ? '?' + extra : '');
    Object.keys(info.h).forEach(function (k) {
      var v = info.h[k];
      if (DROP.test(k)) return;
      if (KEEP.test(k)) return void (r.h[k] = v);
      var cl = T.classify(k, v, ctx);
      if (cl) take(r, cl, 'h', k);
      else r.h[k] = v;
    });
    var kind = shape(body, r.ct);
    r.rw = { m: info.m, u: info.u, bk: kind.bk, bd: kind.bd, h: info.h };
    if (kind.bad || (kind.bd && kind.bd.length > MAX_BODY)) {
      r.ok = false;
      r.why = kind.bad || 'big';
      return r;
    }
    r.bk = kind.bk;
    if (kind.bk === 'json') r.bd = jsonBody(kind.bd, r, ctx);
    else if (kind.bk === 'form') r.bd = new URLSearchParams(pairs(Array.from(new URLSearchParams(kind.bd).entries()), 'f', r, ctx)).toString();
    else if (kind.bk === 'multi') r.bd = JSON.stringify(pairs(JSON.parse(kind.bd), 'm', r, ctx));
    else if (kind.bd != null) r.bd = kind.bd;
    return r;
  }

  function family(url) {
    var h = url.hostname;
    return url.host === location.host || (R.bases || []).some(function (b) {
      return h === b || h.slice(-b.length - 1) === '.' + b;
    });
  }

  function trackCookies(id) {
    var jar = T.cookies();
    Object.keys(jar).forEach(function (k) { if (rec.hist.cookies[k] !== jar[k]) rec.hist.setBy[k] = id; });
    rec.hist.cookies = jar;
  }

  async function finish(info, body, res) {
    var url;
    try { url = new URL(info.u, location.href); } catch (e) { return; }
    var sock = /^wss?:$/.test(url.protocol);
    if (!(sock || /^https?:$/.test(url.protocol)) || rec.n >= MAX_REQ) return;
    if (sock ? !family(url) : url.origin !== location.origin) return R.send({ t: 'req', r: { id: -1, m: info.m, u: url.origin + url.pathname, skip: 'foreign', s: info.s } });
    var ctx = { resps: rec.resps };
    var json = null;
    try { json = /json/i.test(res.type) ? JSON.parse(res.text) : null; } catch (e) { json = null; }
    info.pv = info.ws ? info.pvs || '' : /json|text/i.test(res.type) ? String(res.text).slice(0, 2000) : '';
    var r = build(info, body, ctx);
    if (info.ws) Object.assign(r, { m: 'WS', ws: 1, dir: info.dir });
    var sk = successKey(json);
    if (sk) r.sk = sk;
    await X.post(r, ctx, rec.hist);
    rec.n++;
    rec.resps.push({ i: r.id, headers: res.headers, json: json, u: r.u });
    trackCookies(r.id);
    R.send(info.ws ? { t: 'wsFrame', f: r } : { t: 'req', r: r });
  }

  function capture(info, bodyP, resP) {
    rec.chain = rec.chain.then(function () { return Promise.all([bodyP, resP]); }).then(function (all) {
      return finish(info, all[0], all[1]);
    }, function () {});
  }

  function readFetch(res) {
    if (!res) return Promise.resolve({ headers: {}, type: '', text: '' });
    var copy = res.clone();
    return copy.text().then(function (text) {
      return { headers: headersOf(copy.headers), type: copy.headers.get('content-type') || '', text: text };
    }, function () { return { headers: headersOf(copy.headers), type: '', text: '' }; });
  }

  function gap() {
    var now = R.now();
    var d = rec.last ? now - rec.last : 0;
    rec.last = now;
    return Math.round(Math.min(d, 60000));
  }

  function wrap() {
    if (rec.wrapped) return;
    var of = window.fetch;
    var open = XMLHttpRequest.prototype.open;
    var send = XMLHttpRequest.prototype.send;
    var setHeader = XMLHttpRequest.prototype.setRequestHeader;
    rec.wrapped = { f: of, o: open, s: send, h: setHeader };
    if (of) window.fetch = function (input, init) {
      var t0 = R.now();
      var req = typeof Request !== 'undefined' && input instanceof Request ? input : null;
      var copy = req ? req.clone() : null;
      var info = { m: String((init && init.method) || (req && req.method) || 'GET').toUpperCase(), u: String(req ? req.url : input), d: gap(), ini: 'fetch',
        h: Object.assign(headersOf(req && req.headers), headersOf(init && init.headers)) };
      Object.assign(info, X.link());
      var bodyP = init && init.body != null ? Promise.resolve(init.body) : copy && !/^(GET|HEAD)$/.test(info.m) ? copy.text() : Promise.resolve(null);
      return of.apply(this, arguments).then(function (res) {
        info.s = res.status;
        info.ms = Math.round(R.now() - t0);
        capture(info, bodyP, readFetch(res));
        return res;
      }, function (err) { throw err; });
    };
    XMLHttpRequest.prototype.open = function (method, url) { this.__mxq = { m: String(method).toUpperCase(), u: String(url), h: {} }; return open.apply(this, arguments); };
    XMLHttpRequest.prototype.setRequestHeader = function (k, v) { if (this.__mxq) this.__mxq.h[String(k).toLowerCase()] = String(v); return setHeader.apply(this, arguments); };
    XMLHttpRequest.prototype.send = function (body) {
      var xhr = this;
      var t0 = R.now();
      var info = xhr.__mxq;
      if (info) {
        info.d = gap();
        info.ini = 'xhr';
        Object.assign(info, X.link());
        xhr.addEventListener('loadend', function () {
          info.s = xhr.status;
          info.ms = Math.round(R.now() - t0);
          var headers = parseXhr(xhr.getAllResponseHeaders());
          var text = xhr.responseType === '' || xhr.responseType === 'text' ? xhr.responseText : xhr.responseType === 'json' ? JSON.stringify(xhr.response) : '';
          capture(info, Promise.resolve(body), Promise.resolve({ headers: headers, type: headers['content-type'] || '', text: text }));
        }, { once: true });
      }
      return send.apply(this, arguments);
    };
    rec.wrapped.m = { f: window.fetch, o: XMLHttpRequest.prototype.open, s: XMLHttpRequest.prototype.send, h: XMLHttpRequest.prototype.setRequestHeader };
  }

  function unwrap() {
    var w = rec.wrapped;
    if (!w) return;
    var proto = XMLHttpRequest.prototype;
    if (w.f && window.fetch === w.m.f) window.fetch = w.f;
    if (proto.open === w.m.o) proto.open = w.o;
    if (proto.send === w.m.s) proto.send = w.s;
    if (proto.setRequestHeader === w.m.h) proto.setRequestHeader = w.h;
    rec.wrapped = null;
  }

  R.recx = { on: function () { return rec.on; }, capture: capture, gap: gap };

  R.on('recReq', function (msg) {
    if (rec.on) return;
    rec.on = true;
    rec.n = Math.max(0, Math.min(MAX_REQ, (msg && msg.count) | 0));
    rec.hist = { inc: {}, gql: {}, setBy: {}, cookies: T.cookies() };
    rec.resps = [];
    rec.last = 0;
    wrap();
  });

  R.on('stopReq', function () {
    if (!rec.on) return;
    rec.on = false;
    unwrap();
    rec.chain.then(function () { R.send({ t: 'recStopped' }); });
  });
})();
