(function () {
  var K = window.__mxk;
  if (!K) return;
  var S = K.s;
  var isTop = K.c.isTop;
  var BASE_GAIN = K.c.BASE_GAIN;
  var BASE_FROM = K.c.BASE_FROM;
  var BASE_TO = K.c.BASE_TO;
  var WAIT_MS = K.c.WAIT_MS;
  var ARM_MS = K.c.ARM_MS;
  var TRUST = K.c.TRUST;
  var LOAD_STALL_MS = K.c.LOAD_STALL_MS;
  var pick = K.pick;
  var emit = K.emit;
  var predecode = K.predecode;
  var playLocal = K.playLocal;
  var relay = K.relay;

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

  function resetLoad() {
    clearTimeout(S.loadTimer);
    S.chunks = [];
    S.loadingId = null;
    S.nextIndex = 0;
    S.expectedTotal = 0;
  }

  function failLoad(reason) {
    resetLoad();
    return 'bad:' + reason;
  }

  function store(bytes, id) {
    S.raw = bytes;
    S.rawId = id;
    S.buffer = null;
    S.decoding = null;
  }

  function fetchThenPlay(id, level, from, to) {
    if (S.raw && id !== null && S.rawId === id) return playLocal(level, from, to);
    S.waiting = true;
    S.waitLevel = typeof level === 'number' ? level : BASE_GAIN;
    S.waitFrom = pick(from, BASE_FROM);
    S.waitTo = pick(to, BASE_TO);
    clearTimeout(S.waitTimer);
    S.waitTimer = setTimeout(function () {
      S.waiting = false;
      emit('error|data');
    }, WAIT_MS);
    try { window.top.postMessage({ __mx: 'need' }, '*'); } catch (e) {}
    return Promise.resolve();
  }

  function setArmed(level, from, to) {
    S.armed = { level: level, from: from, to: to };
    clearTimeout(S.armTimer);
    S.armTimer = setTimeout(function () { S.armed = null; }, ARM_MS);
  }

  function disarm() {
    S.armed = null;
    clearTimeout(S.armTimer);
  }

  function autoPlay() {
    var a = S.armed || {};
    disarm();
    if (isTop) playLocal(a.level, a.from, a.to);
    else fetchThenPlay(null, a.level, a.from, a.to);
  }

  function trusted(origin) {
    if (origin === location.origin && origin !== 'null') return true;
    var match = /^https:\/\/([^\/:]+)(:\d+)?$/.exec(origin || '');
    if (!match) return false;
    return TRUST.some(function (base) {
      return match[1] === base || match[1].slice(-base.length - 1) === '.' + base;
    });
  }

  function onMessage(event) {
    var data = event.data;
    if (!data || typeof data.__mx !== 'string') return;
    var own = event.source === window;
    if (data.__mx === 'ev' && isTop && !own && trusted(event.origin) && typeof data.m === 'string') emit(data.m);
    if (data.__mx === 'need' && isTop && !own && S.raw && trusted(event.origin)) {
      var copy = new Uint8Array(S.raw).buffer;
      event.source.postMessage({ __mx: 'data', id: S.rawId, bytes: copy }, event.origin, [copy]);
    }
    if (data.__mx === 'data' && !isTop && S.waiting && event.source === window.top && data.bytes) {
      S.waiting = false;
      clearTimeout(S.waitTimer);
      store(new Uint8Array(data.bytes), data.id);
      playLocal(S.waitLevel, S.waitFrom, S.waitTo);
    }
    if (data.__mx === 'arm' && !isTop && event.source === window.parent) {
      relay(data);
      setArmed(data.level, data.from, data.to);
    }
    if (data.__mx === 'stop' && !isTop && event.source === window.parent) {
      relay(data);
      S.waiting = false;
      K.halt();
    }
    if (data.__mx === 'play' && !isTop && event.source === window.parent) {
      relay(data);
      if (S.live > 0) fetchThenPlay(typeof data.id === 'string' ? data.id : null, data.gain, data.from, data.to);
    }
  }

  function receive(id, index, total, data, size, sum) {
    if (index === 0) {
      resetLoad();
      S.loadingId = id;
      S.expectedTotal = total;
    }
    if (S.loadingId !== id || index !== S.nextIndex || total !== S.expectedTotal) return failLoad('seq');
    var part;
    try { part = toBytes(data); } catch (e) { return failLoad('data'); }
    S.chunks.push(part);
    S.nextIndex++;
    clearTimeout(S.loadTimer);
    if (index < total - 1) {
      S.loadTimer = setTimeout(resetLoad, LOAD_STALL_MS);
      return 'ok';
    }
    var bytes = join(S.chunks);
    resetLoad();
    if (typeof size === 'number' && bytes.length !== size) return 'bad:size';
    if (typeof sum === 'number' && adler(bytes) !== sum) return 'bad:sum';
    store(bytes, id);
    predecode();
    return 'done';
  }

  K.trusted = trusted;
  K.autoPlay = autoPlay;
  K.disarm = disarm;
  K.onMessage = onMessage;
  K.receive = receive;
  K.setArmed = setArmed;
})();
