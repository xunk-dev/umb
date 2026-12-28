(function () {
  var K = window.__mxk;
  if (!K || !K.cam) return;
  var S = K.s;
  var C = K.c.cam;
  var emit = K.emit;
  var adopt = K.adopt;
  var cloneable = K.cloneable;
  var unreadable = K.cam.unreadable;
  var waitData = K.cam.wait;
  var OPEN_MS = 8000;
  var MAX_RECOVER = 3;
  var cameras = 0;
  var size = K.camSize;
  var ticker = K.camTicker;
  var captures = [];
  var opening = 0;

  function soundOf(el) {
    if (!(S.live > 0) || !S.ctx || !S.dest) return null;
    try {
      var node = S.ctx.createMediaElementSource(el);
      node.level = S.ctx.createGain ? S.ctx.createGain() : null;
      if (node.level) { node.level.gain.value = C && C.mute ? 0 : 1; node.level.connect(S.dest); }
      node.connect(node.level || S.dest);
      el.muted = false; return node;
    } catch (e) {
      return null;
    }
  }

  function tune(from) {
    if (!from || !from.video || from.held) return;
    var el = from.el;
    if (from.level) from.level.gain.value = C && C.mute ? 0 : 1;
    var rate = Number(C && C.speed);
    el.loop = !(C && C.loop === false);
    el.defaultPlaybackRate = rate >= 0.25 && rate <= 4 ? rate : 1;
    el.playbackRate = el.defaultPlaybackRate;
    if (el.loop && el.ended) {
      var again = el.play();
      if (again && again.catch) again.catch(function () {});
    }
  }

  function wanted() {
    return K.cam.active() ? C.id : null;
  }

  function replace(shot, from) {
    if (shot.from) shot.from.close();
    shot.from = from;
    shot.draw();
  }

  function swap(shot) {
    var want = wanted();
    if (want === shot.want) return tune(shot.from);
    shot.want = want;
    if (!want) return replace(shot, null);
    waitData().then(source).then(function (from) {
      if (shot.done || shot.want !== want) from.close();
      else replace(shot, from);
    }, function () {
      if (!shot.done && shot.want === want) replace(shot, null);
    });
  }

  function refresh() {
    captures.forEach(function (shot) {
      shot.resize();
      swap(shot);
    });
  }

  function source(media) {
    if (!media) return Promise.resolve(null);
    var url = URL.createObjectURL(new Blob([media], { type: C.mime || '' }));
    var isVideo = C.kind === 'video';
    var el = isVideo ? document.createElement('video') : new Image();
    var node = null;
    function close() {
      if (isVideo) { try { el.pause(); } catch (e) {} }
      if (node) { try { node.disconnect(); } catch (e) {} }
      el.onerror = null;
      try { URL.revokeObjectURL(url); } catch (e) {}
    }
    return new Promise(function (resolve, reject) {
      var guard = setTimeout(failed, OPEN_MS);
      function failed() {
        clearTimeout(guard);
        close();
        reject(unreadable());
      }
      var recovered = 0;
      function recover() {
        if (recovered++ >= MAX_RECOVER) return;
        try {
          el.load();
          var again = el.play();
          if (again && again.catch) again.catch(function () {});
        } catch (e) {}
      }
      function go() {
        clearTimeout(guard);
        if (isVideo) el.onerror = recover;
        resolve({ el: el, video: isVideo, heard: !!node, level: node && node.level, close: close });
      }
      function silent() {
        el.muted = true;
        var again = el.play();
        if (again && again.then) again.then(go, go);
        else go();
      }
      el.onerror = failed;
      if (isVideo) {
        el.muted = true;
        tune({ video: true, el: el });
        el.playsInline = true;
        el.preload = 'auto';
        if (el.setAttribute) el.setAttribute('playsinline', '');
        el.onloadeddata = function () {
          el.onloadeddata = null;
          node = soundOf(el);
          var played;
          try { played = el.play(); } catch (e) {}
          if (played && played.then) played.then(go, silent);
          else go();
        };
      } else {
        el.onload = go;
      }
      el.src = url;
    });
  }

  function look() {
    var zoom = Number(C && C.zoom);
    var turn = Number(C && C.turn);
    return {
      flip: !!(C && C.mirror), zoom: zoom >= 0.2 && zoom <= 4 ? zoom : 1,
      x: Number(C && C.panX) || 0, y: Number(C && C.panY) || 0,
      turn: turn === 90 || turn === 180 || turn === 270 ? turn : 0
    };
  }

  function paint(canvas, g, from) {
    var w = canvas.width;
    var h = canvas.height;
    if (!from) {
      g.fillStyle = '#000';
      g.fillRect(0, 0, w, h); return;
    }
    if (from.video && from.el.readyState < 2) return;
    var sw = from.video ? from.el.videoWidth : from.el.naturalWidth;
    var sh = from.video ? from.el.videoHeight : from.el.naturalHeight;
    if (!sw || !sh) return;
    var v = look();
    var sideways = v.turn === 90 || v.turn === 270;
    var scale = Math.max(w / (sideways ? sh : sw), h / (sideways ? sw : sh)) * v.zoom;
    var moved = (v.flip || v.zoom !== 1 || v.turn !== 0 || v.x !== 0 || v.y !== 0) && !!g.scale;
    if (v.zoom < 1 || v.x || v.y) { g.fillStyle = '#000'; g.fillRect(0, 0, w, h); }
    try {
      if (moved) {
        g.save();
        g.translate(w / 2 + v.x * w, h / 2 + v.y * h);
        if (v.flip) g.scale(-1, 1);
        if (v.turn && g.rotate) g.rotate(v.turn * Math.PI / 180);
        g.scale(scale, scale);
        g.drawImage(from.el, -sw / 2, -sh / 2, sw, sh);
      } else {
        g.drawImage(from.el, (w - sw * scale) / 2, (h - sh * scale) / 2, sw * scale, sh * scale);
      }
    } catch (e) {}
    if (moved) g.restore();
  }

  function revive(from) {
    if (!from || !from.video || from.held || !from.el.paused || from.el.ended) return;
    try {
      var again = from.el.play();
      if (again && again.catch) again.catch(function () {});
    } catch (e) {}
  }

  function describe(track, canvas, shape) {
    var native = track.getSettings ? track.getSettings.bind(track) : function () { return {}; };
    var group = K.c.device.groupId;
    try { Object.defineProperty(track, 'label', { value: 'Camera', configurable: true }); } catch (e) {}
    track.getSettings = function () {
      var out = native() || {};
      out.deviceId = 'default';
      out.groupId = group;
      out.facingMode = 'user';
      out.width = canvas.width;
      out.height = canvas.height;
      if (!out.frameRate) out.frameRate = shape.fps;
      out.aspectRatio = canvas.width / canvas.height;
      return out;
    };
    track.getCapabilities = function () {
      return {
        deviceId: 'default',
        groupId: group,
        facingMode: ['user'],
        width: { min: 160, max: 1920 },
        height: { min: 160, max: 1920 },
        frameRate: { min: 5, max: 60 },
        aspectRatio: { min: 0.1, max: 10 }
      };
    };
  }

  function canvasFor(shot) {
    var shape = size(shot.spec);
    var canvas = document.createElement('canvas');
    canvas.width = shape.w;
    canvas.height = shape.h;
    var g = canvas.getContext('2d');
    var beat = 0;
    shot.draw = function () {
      if (++beat % Math.max(1, Math.round(shape.fps)) === 0) revive(shot.from);
      paint(canvas, g, shot.from);
    };
    shot.resize = function () {
      var next = size(shot.spec);
      if (canvas.width === next.w && canvas.height === next.h) return;
      canvas.width = next.w;
      canvas.height = next.h;
      shot.draw();
    };
    shot.draw();
    return { el: canvas, shape: shape };
  }

  function capture(spec, from) {
    var shot = { spec: spec, from: from, want: from ? C.id : null, done: false };
    var canvas = canvasFor(shot);
    var stop = ticker(1000 / canvas.shape.fps, shot.draw);
    var stream = canvas.el.captureStream(canvas.shape.fps);
    var left = 0;
    function taken(track) {
      left++;
      describe(track, canvas.el, canvas.shape);
      track.applyConstraints = function (next) {
        shot.spec = next;
        shot.resize();
        return Promise.resolve();
      };
    }
    function released() {
      if (--left > 0) return;
      shot.done = true;
      captures.splice(captures.indexOf(shot), 1);
      stop();
      if (shot.from) shot.from.close();
      if (--cameras === 0) emit('camclose');
    }
    captures.push(shot);
    stream.getVideoTracks().forEach(function (track) { adopt(track, taken, released); });
    if (++cameras === 1) emit('camopen');
    swap(shot);
    return stream;
  }

  function join(video, audio, openMic, media) {
    var mic = audio ? openMic(audio) : Promise.resolve(null);
    return mic.then(function (voice) {
      var heard = voice ? voice.getAudioTracks() : [];
      return source(media).then(function (from) {
        var tracks = capture(video, from).getVideoTracks();
        return cloneable(new MediaStream(tracks.concat(heard)));
      }).catch(function (error) {
        heard.forEach(function (track) { track.stop(); });
        throw error;
      });
    });
  }

  K.cam.refresh = refresh;
  function settled(value) {
    opening--;
    return value;
  }

  K.cam.shots = captures;
  K.cam.tune = tune;
  K.cam.opening = function () { return opening > 0; };
  K.cam.stream = function (video, audio, openMic) {
    opening++;
    return waitData().then(function (media) { return join(video, audio, openMic, media); })
      .then(settled, function (error) {
        settled();
        throw error;
      });
  };
  K.cam.blank = function (video, audio, openMic) {
    return join(video, audio, openMic, null);
  };
})();
