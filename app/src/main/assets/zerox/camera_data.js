(function () {
  var K = window.__mxk;
  if (!K) return;
  var C = K.c.cam;
  var isTop = K.c.isTop;
  var LOAD_STALL_MS = K.c.LOAD_STALL_MS;
  var trusted = K.trusted;
  var WAIT_MS = 15000;
  var ASK_MS = 500;
  var FLUSH = 4 * 1024 * 1024;
  var D = { raw: null, id: null, parts: [], pending: [], held: 0, size: 0, a: 1, b: 0, next: 0, total: 0, loading: null, timer: 0, touched: 0 };

  function active() {
    return !!(C && C.on && typeof C.id === 'string');
  }

  function unreadable() {
    try { return new DOMException('Could not start video source', 'NotReadableError'); } catch (e) {}
    return new Error('Could not start video source');
  }

  function toBytes(data) {
    var text = atob(data);
    var out = new Uint8Array(text.length);
    for (var i = 0; i < text.length; i++) out[i] = text.charCodeAt(i);
    return out;
  }

  function count(bytes) {
    var a = D.a;
    var b = D.b;
    var i = 0;
    var n = bytes.length;
    while (i < n) {
      var end = Math.min(i + 3800, n);
      for (; i < end; i++) {
        a += bytes[i];
        b += a;
      }
      a %= 65521;
      b %= 65521;
    }
    D.a = a;
    D.b = b;
    D.size += n;
  }

  function flush() {
    if (!D.pending.length) return;
    D.parts.push(new Blob(D.pending));
    D.pending = [];
    D.held = 0;
  }

  function reset() {
    clearTimeout(D.timer);
    D.parts = [];
    D.pending = [];
    D.held = 0;
    D.size = 0;
    D.a = 1;
    D.b = 0;
    D.loading = null;
    D.next = 0;
    D.total = 0;
  }

  function fail(reason) {
    reset();
    return 'bad:' + reason;
  }

  function load(id, index, total, data, size, sum) {
    if (index === 0) {
      reset();
      D.loading = id;
      D.total = total;
    }
    if (D.loading !== id || index !== D.next || total !== D.total) return fail('seq');
    var part;
    try { part = toBytes(data); } catch (e) { return fail('data'); }
    count(part);
    D.pending.push(part);
    D.held += part.length;
    if (D.held >= FLUSH) flush();
    D.touched = Date.now();
    D.next++;
    clearTimeout(D.timer);
    if (index < total - 1) {
      D.timer = setTimeout(reset, LOAD_STALL_MS);
      return 'ok';
    }
    flush();
    var parts = D.parts;
    var got = D.size;
    var check = ((D.b << 16) | D.a) >>> 0;
    reset();
    if (typeof size === 'number' && got !== size) return 'bad:size';
    if (typeof sum === 'number' && check !== sum) return 'bad:sum';
    D.raw = new Blob(parts);
    D.id = id;
    return 'done';
  }

  function ready(id) {
    return D.id === id && !!D.raw;
  }

  function waitData() {
    return new Promise(function (resolve, reject) {
      var started = Date.now();
      var asked = 0;
      (function poll() {
        if (ready(C.id)) return resolve(D.raw);
        var now = Date.now();
        if (now - Math.max(started, D.touched) > WAIT_MS) return reject(unreadable());
        if (!isTop && now - asked >= ASK_MS) {
          asked = now;
          try { window.top.postMessage({ __mx: 'needcam' }, '*'); } catch (e) {}
        }
        setTimeout(poll, 100);
      })();
    });
  }

  function apply(next) {
    Object.keys(C).forEach(function (key) { delete C[key]; });
    Object.keys(next || {}).forEach(function (key) { C[key] = next[key]; });
    if (K.cam.refresh) K.cam.refresh();
  }

  function spread(win, message) {
    var list = win.frames || [];
    for (var i = 0; i < list.length; i++) {
      try {
        list[i].postMessage(message, '*');
        spread(list[i], message);
      } catch (e) {}
    }
  }

  function set(next) {
    apply(next);
    if (isTop) spread(window, { __mx: 'camset', cfg: next });
  }

  function onMessage(event) {
    var data = event.data;
    if (!data) return;
    if (data.__mx === 'camset' && !isTop && event.source === window.top) apply(data.cfg);
    if (!active()) return;
    if (data.__mx === 'needcam' && isTop && event.source !== window && ready(C.id) && trusted(event.origin)) {
      event.source.postMessage({ __mx: 'camdata', id: D.id, blob: D.raw }, event.origin);
    }
    if (data.__mx === 'camdata' && !isTop && event.source === window.top && data.id === C.id && data.blob) {
      D.raw = data.blob;
      D.id = data.id;
    }
  }

  window.addEventListener('message', onMessage);
  K.cam = { set: set, active: active, load: load, ready: ready, wait: waitData, unreadable: unreadable };
})();
