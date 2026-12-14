(function () {
  if (window.__mx) return;
  var cfg = window.__mxConfig || {};
  try { delete window.__mxConfig; } catch (e) {}
  var camCfg = window.__mxCam && typeof window.__mxCam === 'object' ? window.__mxCam : null;
  try { delete window.__mxCam; } catch (e) {}
  var TRUST = window.__mxTrust || [];
  try { delete window.__mxTrust; } catch (e) {}
  var AC = window.AudioContext || window.webkitAudioContext;
  var md = navigator.mediaDevices;
  if (!AC || !md || !md.getUserMedia) return;

  var isTop = window.top === window;
  var LEAD = pick(cfg.lead, 0.3);
  var TAIL = pick(cfg.tail, 0.25);
  var AUTO_STOP = !!cfg.autoStop;
  var AUTO = !!cfg.auto;
  var BASE_GAIN = Math.min(2, pick(cfg.gain, 1));
  var BASE_FROM = pick(cfg.from, 0);
  var BASE_TO = pick(cfg.to, 0);
  var NATIVE_RATE = 48000;
  var WAIT_MS = 9000;
  var ARM_MS = 20000;
  var RESUME_MS = 1500;
  var LOAD_STALL_MS = 15000;
  var GUARD_MS = 2500;
  var STALL_BUDGET_MS = 10000;
  var RESTART_WINDOW = 3;

  function groupHash(text) {
    var out = '';
    for (var round = 0; round < 8; round++) {
      var h = 2166136261 ^ Math.imul(round + 1, 16777619);
      for (var i = 0; i < text.length; i++) {
        h ^= text.charCodeAt(i);
        h = Math.imul(h, 16777619);
      }
      out += ('00000000' + (h >>> 0).toString(16)).slice(-8);
    }
    return out;
  }

  var GROUP = groupHash(location.origin + '|' + navigator.userAgent);
  var device = {
    deviceId: 'default',
    kind: 'audioinput',
    label: 'Default',
    groupId: GROUP,
    toJSON: function () {
      return { deviceId: 'default', kind: 'audioinput', label: 'Default', groupId: GROUP };
    }
  };

  var S = {
    ctx: null,
    dest: null,
    gain: null,
    profile: '',
    raw: null,
    rawId: null,
    loadingId: null,
    chunks: [],
    nextIndex: 0,
    expectedTotal: 0,
    loadTimer: 0,
    playToken: 0,
    guardTimer: 0,
    last: null,
    replay: null,
    buffer: null,
    decoding: null,
    source: null,
    tracks: [],
    live: 0,
    waiting: false,
    waitTimer: 0,
    waitLevel: BASE_GAIN,
    waitFrom: BASE_FROM,
    waitTo: BASE_TO,
    listeners: [],
    armed: null,
    armTimer: 0
  };
  var K = {
    s: S,
    c: {
      isTop: isTop,
      LEAD: LEAD,
      TAIL: TAIL,
      AUTO_STOP: AUTO_STOP,
      AUTO: AUTO,
      BASE_GAIN: BASE_GAIN,
      BASE_FROM: BASE_FROM,
      BASE_TO: BASE_TO,
      WAIT_MS: WAIT_MS,
      ARM_MS: ARM_MS,
      RESUME_MS: RESUME_MS,
      LOAD_STALL_MS: LOAD_STALL_MS,
      GUARD_MS: GUARD_MS,
      STALL_BUDGET_MS: STALL_BUDGET_MS,
      RESTART_WINDOW: RESTART_WINDOW,
      TRUST: TRUST,
      AC: AC,
      md: md,
      device: device,
      cam: camCfg
    }
  };

  function pick(value, fallback) {
    return typeof value === 'number' && isFinite(value) && value >= 0 ? value : fallback;
  }

  function disguise(fn, name) {
    var text = 'function ' + name + '() { [native code] }';
    try {
      Object.defineProperty(fn, 'name', { value: name });
      Object.defineProperty(fn, 'toString', { value: function () { return text; } });
    } catch (e) {}
    return fn;
  }

  function emit(message) {
    S.listeners.slice().forEach(function (fn) {
      try { fn(message); } catch (e) {}
    });
    try {
      if (window.MxBridge) {
        window.MxBridge.postMessage(message);
        return;
      }
    } catch (e) {}
    if (!isTop) {
      try { window.top.postMessage({ __mx: 'ev', m: message }, '*'); } catch (e) {}
    }
  }

  function numeric(value) {
    if (typeof value === 'number') return value;
    if (value && typeof value === 'object') {
      if (typeof value.exact === 'number') return value.exact;
      if (typeof value.ideal === 'number') return value.ideal;
    }
    return 0;
  }

  function profileOf(audio) {
    var c = audio && typeof audio === 'object' ? audio : {};
    var rate = numeric(c.sampleRate);
    if (rate < 8000 || rate > 96000) rate = 0;
    var channels = numeric(c.channelCount) >= 2 ? 2 : 1;
    return { rate: rate, channels: channels, key: rate + '/' + channels };
  }

  function build(rate) {
    var wanted = rate || NATIVE_RATE;
    try { return new AC({ sampleRate: wanted, latencyHint: 'interactive' }); } catch (e) {}
    try { return new AC({ latencyHint: 'interactive' }); } catch (e) {}
    return new AC();
  }

  function relay(message) {
    for (var i = 0; i < window.frames.length; i++) {
      try { window.frames[i].postMessage(message, '*'); } catch (e) {}
    }
  }

  function adopt(track, taken, released) {
    var nativeStop = track.stop.bind(track);
    var nativeClone = track.clone ? track.clone.bind(track) : null;
    var done = false;
    taken(track);
    track.stop = function () {
      if (done) return;
      done = true;
      nativeStop();
      released(track);
    };
    if (nativeClone) track.clone = function () {
      var copy = nativeClone();
      return done ? copy : adopt(copy, taken, released);
    };
    return track;
  }

  function cloneable(stream) {
    stream.clone = function () {
      return cloneable(new MediaStream(stream.getTracks().map(function (track) { return track.clone(); })));
    };
    return stream;
  }

  function describeAudio(track) {
    var native = track.getSettings ? track.getSettings.bind(track) : function () { return {}; };
    try { Object.defineProperty(track, 'label', { value: device.label, configurable: true }); } catch (e) {}
    track.getSettings = function () {
      var out = native() || {};
      out.deviceId = device.deviceId;
      out.groupId = device.groupId;
      if (!out.sampleRate && S.ctx) out.sampleRate = S.ctx.sampleRate;
      if (!out.channelCount) out.channelCount = 1;
      if (out.echoCancellation === undefined) out.echoCancellation = true;
      if (out.noiseSuppression === undefined) out.noiseSuppression = true;
      if (out.autoGainControl === undefined) out.autoGainControl = true;
      return out;
    };
    track.getCapabilities = function () {
      return {
        deviceId: device.deviceId,
        groupId: device.groupId,
        echoCancellation: [true, false],
        noiseSuppression: [true, false],
        autoGainControl: [true, false],
        channelCount: { min: 1, max: 2 },
        sampleRate: { min: 8000, max: 96000 }
      };
    };
    track.applyConstraints = function () { return Promise.resolve(); };
  }

  K.describeAudio = describeAudio;
  K.adopt = adopt;
  K.cloneable = cloneable;
  K.build = build;
  K.disguise = disguise;
  K.emit = emit;
  K.pick = pick;
  K.profileOf = profileOf;
  K.relay = relay;
  Object.defineProperty(window, '__mxk', { value: K, configurable: true });
})();
