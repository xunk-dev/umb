(function () {
  var K = window.__mxk;
  if (!K) return;
  var S = K.s;
  var AUTO = K.c.AUTO;
  var BASE_GAIN = K.c.BASE_GAIN;
  var BASE_FROM = K.c.BASE_FROM;
  var BASE_TO = K.c.BASE_TO;
  var RESTART_WINDOW = K.c.RESTART_WINDOW;
  var md = K.c.md;
  var device = K.c.device;
  var pick = K.pick;
  var disguise = K.disguise;
  var emit = K.emit;
  var profileOf = K.profileOf;
  var ensure = K.ensure;
  var decoded = K.decoded;
  var halt = K.halt;
  var begin = K.begin;
  var playLocal = K.playLocal;
  var setArmed = K.setArmed;
  var disarm = K.disarm;
  var autoPlay = K.autoPlay;
  var relay = K.relay;
  var onMessage = K.onMessage;
  var receive = K.receive;

  function onRecorder(recorder) {
    var stream = recorder && recorder.stream;
    var heardHere = stream && stream.getAudioTracks ? stream.getAudioTracks() : [];
    if (!heardHere.some(function (track) { return S.tracks.indexOf(track) >= 0; })) return;
    if (K.rollClip && !K.inCall()) K.rollClip(recorder);
    if (!S.source || !S.replay || S.replay.used || !S.last || !S.ctx) return;
    var heard = S.ctx.currentTime - S.last.at;
    if (heard < 0 || heard > RESTART_WINDOW) return;
    var again = S.replay;
    again.used = true;
    halt();
    decoded().then(function (sound) {
      if (sound && S.ctx) begin(sound, again.level, again.from, again.to, true);
    });
  }

  function hookRecorder() {
    var MR = window.MediaRecorder;
    if (!MR || !MR.prototype || !MR.prototype.start) return;
    var origStart = MR.prototype.start;
    MR.prototype.start = disguise(function start() {
      try { onRecorder(this); } catch (e) {}
      return origStart.apply(this, arguments);
    }, 'start');
  }

  function taken(track) {
    S.live++;
    S.tracks.push(track);
    report();
  }

  function released(track) {
    S.live--;
    S.tracks = S.tracks.filter(function (item) { return item !== track; });
    if (S.live === 0) {
      halt();
      emit('close');
    }
    report();
  }

  var sentToPeer = new WeakSet();
  var peers = [], remote = [];

  function report() {
    if (K.c.isTop) return;
    try { window.top.postMessage({ __mx: 'mics', n: S.live }, '*'); } catch (e) {}
  }

  function heardInFrames() {
    remote = remote.filter(function (item) { return !item.win.closed && item.n > 0; });
    return remote.reduce(function (sum, item) { return sum + item.n; }, 0);
  }

  function onFrameMics(event) {
    var data = event.data;
    if (!data || data.__mx !== 'mics' || !K.c.isTop || event.source === window || !K.trusted(event.origin)) return;
    remote = remote.filter(function (item) { return item.win !== event.source; });
    remote.push({ win: event.source, n: Number(data.n) || 0 });
  }

  function mark(track) {
    if (track && S.tracks.indexOf(track) >= 0) sentToPeer.add(track);
  }

  function hookMethod(Type, name, seen) {
    var proto = Type && Type.prototype;
    var orig = proto && proto[name];
    if (typeof orig !== 'function') return;
    proto[name] = function (first) {
      try { seen(first, this); } catch (e) {}
      return orig.apply(this, arguments);
    };
  }

  function hookPeers() {
    var Peer = window.RTCPeerConnection;
    function joined(track, peer) {
      if (peers.indexOf(peer) < 0) peers.push(peer);
      mark(track);
    }
    hookMethod(Peer, 'addTrack', joined);
    hookMethod(Peer, 'addTransceiver', joined);
    hookMethod(Peer, 'addStream', function (stream, peer) {
      joined(null, peer);
      stream.getAudioTracks().forEach(mark);
    });
    hookMethod(window.RTCRtpSender, 'replaceTrack', mark);
  }

  function watch(stream) {
    stream.getAudioTracks().forEach(function (track) { K.adopt(track, taken, released); K.describeAudio(track); });
    return K.cloneable(stream);
  }

  function speaking(peer) {
    return peer.getSenders().some(function (sender) {
      return !!sender.track && sender.track.kind === 'audio' && sender.track.readyState === 'live';
    });
  }

  function inPeerCall() {
    peers = peers.filter(function (peer) { return peer.signalingState !== 'closed'; });
    return peers.some(speaking);
  }

  function revive() {
    var ctx = S.ctx;
    if (!ctx || !(S.live > 0) || ctx.state === 'running' || ctx.state === 'closed') return;
    try { Promise.resolve(ctx.resume()).catch(function () {}); } catch (e) {}
  }

  var api = {
    ready: function (id) {
      return S.rawId === id;
    },
    load: function (id, index, total, data, size, sum) {
      return receive(id, index, total, data, size, sum);
    },
    play: function (level, from, to) {
      var peak = typeof level === 'number' && level >= 0 && level <= 2 ? level : BASE_GAIN;
      var a = pick(from, BASE_FROM);
      var b = pick(to, BASE_TO);
      relay({ __mx: 'play', id: S.rawId, gain: peak, from: a, to: b });
      if (S.live === 0 && heardInFrames() > 0) return Promise.resolve();
      return playLocal(peak, a, b);
    },
    stop: function () {
      relay({ __mx: 'stop' });
      halt();
    },
    live: function () {
      return S.live + heardInFrames();
    },
    peerCall: function () {
      return heardInFrames() > 0 || inPeerCall();
    },
    call: function () {
      return heardInFrames() > 0 || inPeerCall() || S.tracks.some(function (track) { return sentToPeer.has(track); });
    },
    listen: function (fn) {
      S.listeners.push(fn);
      return function () {
        S.listeners = S.listeners.filter(function (item) { return item !== fn; });
      };
    },
    note: emit,
    arm: function (level, from, to) {
      var peak = typeof level === 'number' && level >= 0 && level <= 2 ? level : BASE_GAIN;
      var a = pick(from, BASE_FROM);
      var b = pick(to, BASE_TO);
      setArmed(peak, a, b);
      relay({ __mx: 'arm', level: peak, from: a, to: b });
    },
    disarm: disarm,
    camSet: function (next) {
      if (K.cam) K.cam.set(next);
    },
    camLoad: function (id, index, total, data, size, sum) {
      return K.cam ? K.cam.load(id, index, total, data, size, sum) : 'bad:none';
    },
    camReady: function (id) {
      return K.cam ? K.cam.ready(id) : false;
    },
    semi: function (level, from, to) {
      if (api.live() > 0) {
        api.play(level, from, to);
        return 'played';
      }
      api.arm(level, from, to);
      return 'armed';
    }
  };

  var origGet = md.getUserMedia.bind(md);
  var ask = typeof window.prompt === 'function' ? window.prompt.bind(window) : null;
  var checked = false;
  function precall(video) {
    if (checked || !ask) return true;
    var answer = ask('__mx_precall', video ? 'video' : 'audio');
    if (answer === 'stop') return false;
    checked = answer === 'go';
    return true;
  }

  function openMic(audio) {
    try {
      ensure(profileOf(audio));
    } catch (e) {
      emit('error|context');
      return origGet({ audio: audio });
    }
    S.ctx.onstatechange = revive;
    if (S.ctx.state !== 'running') S.ctx.resume();
    var stream = watch(S.dest.stream.clone());
    emit('open');
    if (AUTO || S.armed) setTimeout(autoPlay, 0);
    return Promise.resolve(stream);
  }

  function asCall(stream) {
    stream.getAudioTracks().forEach(mark);
    return stream;
  }

  md.getUserMedia = disguise(function getUserMedia(constraints) {
    var audio = constraints && constraints.audio;
    var video = constraints && constraints.video;
    var cam = K.cam;
    if ((audio || video) && !precall(!!video)) return Promise.reject(new DOMException('Permission denied', 'NotAllowedError'));
    if (video && cam && cam.active()) return cam.stream(video, audio, openMic).then(asCall);
    if (video && cam) return cam.blank(video, audio, openMic).then(asCall);
    if (!audio || video) return origGet(constraints);
    return openMic(audio);
  }, 'getUserMedia');

  if (window.MediaDevices) window.MediaDevices.prototype.getUserMedia = md.getUserMedia;
  ['getUserMedia', 'webkitGetUserMedia'].forEach(function (name) {
    if (typeof navigator[name] !== 'function') return;
    navigator[name] = function (constraints, done, failed) { md.getUserMedia(constraints).then(done, failed); };
  });

  function camOn() {
    return !!(K.cam && K.cam.active());
  }

  if (md.enumerateDevices) {
    var origList = md.enumerateDevices.bind(md);
    var lens = {
      deviceId: 'default',
      kind: 'videoinput',
      label: 'Camera',
      groupId: device.groupId,
      toJSON: function () {
        return { deviceId: 'default', kind: 'videoinput', label: 'Camera', groupId: device.groupId };
      }
    };
    var mine = function (list) {
      var kept = list.filter(function (d) { return d.kind !== 'audioinput' && !(camOn() && d.kind === 'videoinput'); });
      return kept.concat(camOn() ? [device, lens] : [device]);
    };
    md.enumerateDevices = disguise(function enumerateDevices() {
      return origList().then(mine, function () { return mine([]); });
    }, 'enumerateDevices');
  }

  try {
    var perms = navigator.permissions;
    var origQuery = perms.query.bind(perms);
    perms.query = disguise(function query(descriptor) {
      var name = descriptor && descriptor.name;
      if (name === 'microphone' || (name === 'camera' && camOn())) {
        var status = new EventTarget();
        status.state = 'granted';
        status.name = name;
        status.onchange = null;
        return Promise.resolve(status);
      }
      return origQuery(descriptor);
    }, 'query');
  } catch (e) {}

  K.inCall = api.peerCall;
  hookRecorder();
  hookPeers();
  document.addEventListener('visibilitychange', revive);
  window.addEventListener('message', onMessage);
  window.addEventListener('message', onFrameMics);
  report();
  Object.defineProperty(window, '__mx', { value: api, enumerable: false });
  try { delete window.__mxk; } catch (e) {}
})();
