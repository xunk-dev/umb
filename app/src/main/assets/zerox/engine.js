(function () {
  var K = window.__mxk;
  if (!K) return;
  var S = K.s;
  var LEAD = K.c.LEAD;
  var TAIL = K.c.TAIL;
  var AUTO_STOP = K.c.AUTO_STOP;
  var BASE_GAIN = K.c.BASE_GAIN;
  var BASE_FROM = K.c.BASE_FROM;
  var BASE_TO = K.c.BASE_TO;
  var RESUME_MS = K.c.RESUME_MS;
  var GUARD_MS = K.c.GUARD_MS;
  var STALL_BUDGET_MS = K.c.STALL_BUDGET_MS;
  var FADE = 0.006;
  var NOISE_FLOOR = 0.0004;
  var pick = K.pick;
  var emit = K.emit;
  var profileOf = K.profileOf;
  var build = K.build;

  function ensure(wanted) {
    if (S.ctx && (S.profile === wanted.key || S.live > 0)) return;
    if (S.ctx) {
      halt();
      try { S.ctx.close(); } catch (e) {}
    }
    S.ctx = build(wanted.rate);
    S.dest = S.ctx.createMediaStreamDestination();
    try { S.dest.channelCount = wanted.channels; } catch (e) {}
    S.gain = S.ctx.createGain();
    S.gain.gain.value = 0;
    S.gain.connect(limiter(S.ctx, S.dest));
    var osc = S.ctx.createOscillator();
    var mute = S.ctx.createGain();
    mute.gain.value = 0;
    osc.connect(mute);
    mute.connect(S.dest);
    osc.start();
    floor(S.ctx, S.dest);
    S.profile = wanted.key;
    S.buffer = null;
    S.decoding = null;
  }

  function limiter(ctx, dest) {
    if (!ctx.createDynamicsCompressor) return dest;
    try {
      var comp = ctx.createDynamicsCompressor();
      comp.threshold.value = -3;
      comp.knee.value = 0;
      comp.ratio.value = 20;
      comp.attack.value = 0.002;
      comp.release.value = 0.12;
      comp.connect(dest);
      return comp;
    } catch (e) {
      return dest;
    }
  }

  function floor(ctx, dest) {
    if (!ctx.createBuffer || !ctx.createBufferSource) return;
    try {
      var frames = Math.max(1, Math.round(ctx.sampleRate));
      var noise = ctx.createBuffer(1, frames, ctx.sampleRate);
      var data = noise.getChannelData(0);
      for (var i = 0; i < frames; i++) data[i] = (Math.random() * 2 - 1) * NOISE_FLOOR;
      var hiss = ctx.createBufferSource();
      hiss.buffer = noise;
      hiss.loop = true;
      hiss.connect(dest);
      hiss.start();
    } catch (e) {}
  }

  function resumed() {
    if (S.ctx.state === 'running') return Promise.resolve();
    var timeout = new Promise(function (done) { setTimeout(done, RESUME_MS); });
    var opened;
    try { opened = Promise.resolve(S.ctx.resume()).catch(function () {}); } catch (e) { opened = timeout; }
    return Promise.race([opened, timeout]);
  }

  function decoded() {
    if (S.buffer) return Promise.resolve(S.buffer);
    if (!S.raw) return Promise.resolve(null);
    if (!S.decoding) S.decoding = attempt(S.rawId, 2);
    return S.decoding;
  }

  function attempt(id, left) {
    var owner = S.ctx;
    return owner.decodeAudioData(new Uint8Array(S.raw).buffer).then(function (result) {
      if (id === S.rawId) S.buffer = result;
      return result;
    }, function () {
      if (id !== S.rawId || !S.raw) return null;
      if (owner !== S.ctx) {
        S.decoding = null;
        return decoded();
      }
      if (left > 1) {
        return new Promise(function (done) { setTimeout(done, 150); }).then(function () {
          return attempt(id, left - 1);
        });
      }
      S.decoding = null;
      emit('error|decode');
      return null;
    });
  }

  function predecode() {
    try {
      if (!S.ctx) ensure(profileOf(null));
      decoded();
    } catch (e) {}
  }

  function halt() {
    if (K.dropClip) K.dropClip();
    S.playToken++;
    clearInterval(S.guardTimer);
    if (!S.source) return;
    var current = S.source;
    S.source = null;
    current.onended = null;
    fadeOut(current);
  }

  function fadeOut(current) {
    try {
      var now = S.ctx.currentTime;
      S.gain.gain.cancelScheduledValues(now);
      S.gain.gain.setValueAtTime(S.gain.gain.value, now);
      S.gain.gain.linearRampToValueAtTime(0, now + FADE);
      current.onended = function () { try { current.disconnect(); } catch (e) {} };
      current.stop(now + FADE + 0.004);
    } catch (e) {
      try { current.stop(); } catch (e2) {}
      try { current.disconnect(); } catch (e3) {}
      try { S.gain.gain.value = 0; } catch (e4) {}
    }
  }

  function stopTracks() {
    S.tracks.slice().forEach(function (track) {
      track.stop();
      try { track.dispatchEvent(new Event('ended')); } catch (e) {}
    });
  }

  function finish() {
    emit('end');
    if (AUTO_STOP) stopTracks();
  }

  function span(sound, from, to) {
    var offset = Math.min(Math.max(0, from), Math.max(0, sound.duration - 0.05));
    var stop = to > offset ? Math.min(to, sound.duration) : sound.duration;
    return { offset: offset, length: stop - offset };
  }

  function guard(current, length) {
    clearInterval(S.guardTimer);
    var deadline = Date.now() + (LEAD + length + TAIL) * 1000 + GUARD_MS;
    var budget = STALL_BUDGET_MS;
    S.guardTimer = setInterval(function () {
      if (S.source !== current) {
        clearInterval(S.guardTimer);
        return;
      }
      if (S.ctx.state !== 'running' && budget > 0) {
        try { S.ctx.resume(); } catch (e) {}
        deadline += 500;
        budget -= 500;
      }
      if (Date.now() < deadline) return;
      clearInterval(S.guardTimer);
      current.onended = null;
      S.source = null;
      try { current.disconnect(); } catch (e) {}
      finish();
    }, 500);
  }

  function begin(sound, level, from, to, again) {
    halt();
    var cut = span(sound, from, to);
    var current = S.ctx.createBufferSource();
    current.buffer = sound;
    current.connect(S.gain);
    current.onended = function () {
      if (S.source !== current) return;
      S.source = null;
      clearInterval(S.guardTimer);
      setTimeout(finish, TAIL * 1000);
    };
    var now = S.ctx.currentTime;
    var quiet = now + FADE + 0.004;
    var at = Math.max(now + LEAD, quiet + 0.01);
    var end = at + cut.length;
    S.gain.gain.cancelScheduledValues(quiet);
    S.gain.gain.setValueAtTime(0, quiet);
    S.gain.gain.setValueAtTime(0, at);
    S.gain.gain.linearRampToValueAtTime(level, at + 0.01);
    S.gain.gain.setValueAtTime(level, Math.max(at + 0.01, end - 0.02));
    S.gain.gain.linearRampToValueAtTime(0, end);
    S.source = current;
    current.start(at, cut.offset, cut.length);
    S.last = { at: at };
    if (!again) S.replay = { level: level, from: from, to: to, used: false };
    guard(current, cut.length);
    emit('play|' + cut.length.toFixed(3));
  }

  function playLocal(level, from, to) {
    if (K.takeClip && K.takeClip(function () { playSound(level, from, to); })) return Promise.resolve();
    return playSound(level, from, to);
  }

  function playSound(level, from, to) {
    if (!S.ctx) ensure(profileOf(null));
    var token = ++S.playToken;
    return Promise.all([decoded(), resumed()]).then(function (done) {
      if (token !== S.playToken) return;
      var sound = done[0];
      if (sound) begin(sound, typeof level === 'number' ? level : BASE_GAIN, pick(from, BASE_FROM), pick(to, BASE_TO), false);
      else emit('error|nosound');
    });
  }

  K.begin = begin;
  K.decoded = decoded;
  K.ensure = ensure;
  K.finish = finish;
  K.halt = halt;
  K.playLocal = playLocal;
  K.predecode = predecode;
})();
