(function () {
  var K = window.__mxk;
  if (!K) return;
  var C = K.c.cam;
  var isTop = K.c.isTop;
  var LOAD_STALL_MS = K.c.LOAD_STALL_MS;
  var trusted = K.trusted;
  var WAIT_MS = 15000;
  var ASK_MS = 500;
  var D = { raw: null, id: null, chunks: [], next: 0, total: 0, loading: null, timer: 0, touched: 0 };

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

  function join(parts) {
    var size = 0;
    parts.forEach(function (part) { size += part.length; });
    var out = new Uint8Array(size);
    var at = 0;
    parts.forEach(function (part) { out.set(part, at); at += part.length; });
    return out;
  }

  function adler(bytes) {
    var a = 1;
    var b = 0;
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
    return ((b << 16) | a) >>> 0;
  }

  function reset() {
    clearTimeout(D.timer);
    D.chunks = [];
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
    D.chunks.push(part);
    D.touched = Date.now();
    D.next++;
    clearTimeout(D.timer);
    if (index < total - 1) {
      D.timer = setTimeout(reset, LOAD_STALL_MS);
      return 'ok';
    }
    var bytes = join(D.chunks);
    reset();
    if (typeof size === 'number' && bytes.length !== size) return 'bad:size';
    if (typeof sum === 'number' && adler(bytes) !== sum) return 'bad:sum';
    D.raw = bytes;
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

  function onMessage(event) {
    var data = event.data;
    if (!data || !active()) return;
    if (data.__mx === 'needcam' && isTop && event.source !== window && ready(C.id) && trusted(event.origin)) {
      var copy = new Uint8Array(D.raw).buffer;
      event.source.postMessage({ __mx: 'camdata', id: D.id, bytes: copy }, event.origin, [copy]);
    }
    if (data.__mx === 'camdata' && !isTop && event.source === window.top && data.id === C.id && data.bytes) {
      D.raw = new Uint8Array(data.bytes);
      D.id = data.id;
    }
  }

  window.addEventListener('message', onMessage);
  K.cam = { active: active, load: load, ready: ready, wait: waitData, unreadable: unreadable };
})();
