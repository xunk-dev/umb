(function () {
  var R = window.__mxr;
  var T = R && R.tok;
  var O = window.WebSocket;
  if (!T || !O || !R.recx) return;

  var MAX_FRAMES = 300;
  var MAX_FRAME = 65536;
  var MAX_SOCKETS = 20;
  var MAX_INBOX = 50;
  var BEAT = /^\s*(ping|pong|heartbeat|hb|keepalive|2|3|\{\s*"(type|op|event|action)"\s*:\s*"(ping|pong|heartbeat)"[^}]*\})\s*$/i;
  var reg = [];
  var seen = typeof WeakSet !== 'undefined' ? new WeakSet() : null;
  var rec = { on: false, ws: false, frames: 0, hook: null, send0: null, send1: null };
  var S = {};

  function hostOf(url) {
    try { return new URL(url, location.href).host; } catch (e) { return ''; }
  }

  function note(sock) {
    reg.push(sock);
    if (reg.length > MAX_SOCKETS) reg.shift();
    if (rec.on && rec.ws) hook(sock);
  }

  function Wrapped(url, protocols) {
    var sock = arguments.length > 1 ? new O(url, protocols) : new O(url);
    note(sock);
    return sock;
  }

  Wrapped.prototype = O.prototype;
  ['CONNECTING', 'OPEN', 'CLOSING', 'CLOSED'].forEach(function (k) { Wrapped[k] = O[k]; });
  window.WebSocket = Wrapped;

  function listen(sock, fn) {
    EventTarget.prototype.addEventListener.call(sock, 'message', fn);
  }

  function skeleton(node, depth) {
    if (node && typeof node === 'object') {
      if (depth > 4) return '...';
      if (Array.isArray(node)) return node.slice(0, 3).map(function (n) { return skeleton(n, depth + 1); });
      var out = {};
      Object.keys(node).slice(0, 20).forEach(function (k) { out[k] = skeleton(node[k], depth + 1); });
      return out;
    }
    return typeof node === 'string' ? 's' : typeof node === 'number' ? 'n' : typeof node === 'boolean' ? 'b' : null;
  }

  function shape(text) {
    try { return JSON.stringify(skeleton(JSON.parse(text), 0)).slice(0, 300); } catch (e) { return ''; }
  }

  function frame(dir, data, sock) {
    if (!rec.on || !rec.ws || rec.frames >= MAX_FRAMES || !R.recx.on()) return;
    var text = typeof data === 'string' ? data : null;
    if (text != null && (BEAT.test(text) || text.length > MAX_FRAME)) return;
    var json = text != null && dir === 'in' && /^\s*[\[{]/.test(text);
    var info = { m: 'WS', u: sock.url, h: {}, d: R.recx.gap(), s: 0, ms: 0, ws: 1, dir: dir, ini: 'ws', pvs: json ? shape(text) : '' };
    var body = text != null ? (dir === 'out' ? text : null) : data || {};
    var res = { headers: {}, type: json ? 'application/json' : 'text/plain', text: text == null || dir === 'out' ? '' : text };
    rec.frames++;
    R.recx.capture(info, Promise.resolve(body), Promise.resolve(res));
  }

  function hook(sock) {
    if (seen) {
      if (seen.has(sock)) return;
      seen.add(sock);
    }
    listen(sock, function (event) {
      if (rec.on && rec.ws) frame('in', typeof event.data === 'string' ? event.data : { bin: 1 }, sock);
    });
  }

  function wrapSend() {
    var orig = O.prototype.send;
    rec.send0 = orig;
    O.prototype.send = function (data) {
      hook(this);
      frame('out', data, this);
      return orig.apply(this, arguments);
    };
    rec.send1 = O.prototype.send;
  }

  function unwrapSend() {
    if (rec.send1 && O.prototype.send === rec.send1) O.prototype.send = rec.send0;
    rec.send0 = null;
    rec.send1 = null;
  }

  function chain(cmd, fn) {
    var prev = R.handlers[cmd];
    R.on(cmd, function (msg) {
      if (prev) prev(msg);
      fn(msg);
    });
  }

  chain('recReq', function (msg) {
    if (rec.on) return;
    rec.on = true;
    rec.ws = !!(msg && msg.ws);
    R.bases = (msg && msg.bases) || [];
    rec.frames = Math.max(0, Math.min(MAX_FRAMES, (msg && msg.frames) | 0));
    if (rec.ws) {
      wrapSend();
      reg.forEach(hook);
    }
  });

  chain('stopReq', function () {
    rec.on = false;
    rec.ws = false;
    unwrapSend();
  });

  S.live = function (url) {
    var path = '';
    try { path = new URL(url).pathname; } catch (e) { return null; }
    var host = hostOf(url);
    var open = reg.filter(function (sock) { return sock.readyState === 1 && hostOf(sock.url) === host; });
    var exact = open.filter(function (sock) { return new URL(sock.url).pathname === path; });
    return exact.length ? exact[exact.length - 1] : open.length === 1 ? open[0] : null;
  };

  S.watch = function (sock) {
    if (sock.__mxi) return sock.__mxi;
    var box = [];
    Object.defineProperty(sock, '__mxi', { value: box, enumerable: false });
    listen(sock, function (event) {
      if (typeof event.data !== 'string' || BEAT.test(event.data)) return;
      box.push(event.data);
      if (box.length > MAX_INBOX) box.shift();
    });
    return box;
  };

  S.next = function (box, limit, alive) {
    var end = Date.now() + limit;
    return new Promise(function (resolve) {
      (function tick() {
        if (!alive()) return resolve(false);
        if (box.length) return resolve(box.shift());
        if (Date.now() > end) return resolve(null);
        setTimeout(tick, 40);
      })();
    });
  };

  R.ws = S;
})();
