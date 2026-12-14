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
  var NativeWorker = window.Worker;
  var OPEN_MS = 8000;
  var MAX_RECOVER = 3;
  var cameras = 0;

  function bounded(value, fallback) {
    if (typeof value === 'number') return value;
    if (!value || typeof value !== 'object') return fallback;
    if (typeof value.exact === 'number') return value.exact;
    var out = typeof value.ideal === 'number' ? value.ideal : fallback;
    if (typeof value.min === 'number') out = Math.max(out, value.min);
    if (typeof value.max === 'number') out = Math.min(out, value.max);
    return out;
  }

  function fit(value) {
    return Math.round(Math.min(1920, Math.max(160, value)));
  }

  function size(spec) {
    var c = spec && typeof spec === 'object' ? spec : {};
    var tall = window.innerHeight > window.innerWidth;
    var ratio = bounded(c.aspectRatio, 0);
    var w = bounded(c.width, 0);
    var h = bounded(c.height, 0);
    if (!w && !h) {
      if (ratio > 0) w = ratio >= 1 ? 640 : 640 * ratio;
      else w = tall ? 480 : 640;
      h = ratio > 0 ? w / ratio : (tall ? 640 : 480);
    }
    if (!w) w = ratio > 0 ? h * ratio : h * (tall ? 3 / 4 : 4 / 3);
    if (!h) h = ratio > 0 ? w / ratio : w * (tall ? 4 / 3 : 3 / 4);
    return {
      w: fit(bounded(c.width, w)),
      h: fit(bounded(c.height, h)),
      fps: Math.min(60, Math.max(5, bounded(c.frameRate, 30) || 30))
    };
  }

  function ticker(ms, fn) {
    var worker = null;
    var timer = 0;
    function fallback() {
      if (worker) worker.terminate();
      worker = null;
      if (!timer) timer = setInterval(fn, ms);
    }
    try {
      var url = URL.createObjectURL(new Blob(['setInterval(function(){postMessage(0)},' + ms + ')'], { type: 'text/javascript' }));
      worker = new NativeWorker(url);
      worker.onmessage = fn;
      worker.onerror = fallback;
    } catch (e) {
      fallback();
    }
    return function () {
      if (worker) worker.terminate();
      clearInterval(timer);
      worker = null;
    };
  }

  function soundOf(el) {
    if (!(S.live > 0) || !S.ctx || !S.dest) return null;
    try {
      var node = S.ctx.createMediaElementSource(el);
      node.connect(S.dest);
      el.muted = false;
      return node;
    } catch (e) {
      return null;
    }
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
        resolve({ el: el, video: isVideo, close: close });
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
        el.loop = !(C && C.loop === false);
        var rate = Number(C && C.speed);
        el.defaultPlaybackRate = rate >= 0.25 && rate <= 4 ? rate : 1;
        el.playbackRate = el.defaultPlaybackRate;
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
      flip: !!(C && C.mirror),
      zoom: zoom >= 1 && zoom <= 4 ? zoom : 1,
      turn: turn === 90 || turn === 180 || turn === 270 ? turn : 0
    };
  }

  function paint(canvas, g, from) {
    var w = canvas.width;
    var h = canvas.height;
    if (!from) {
      g.fillStyle = '#000';
      g.fillRect(0, 0, w, h);
      return;
    }
    if (from.video && from.el.readyState < 2) return;
    var sw = from.video ? from.el.videoWidth : from.el.naturalWidth;
    var sh = from.video ? from.el.videoHeight : from.el.naturalHeight;
    if (!sw || !sh) return;
    var v = look();
    var sideways = v.turn === 90 || v.turn === 270;
    var scale = Math.max(w / (sideways ? sh : sw), h / (sideways ? sw : sh)) * v.zoom;
    var moved = (v.flip || v.zoom !== 1 || v.turn !== 0) && !!g.scale;
    try {
      if (moved) {
        g.save();
        g.translate(w / 2, h / 2);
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
    if (!from || !from.video || !from.el.paused || from.el.ended) return;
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

  function capture(spec, from) {
    var shape = size(spec);
    var canvas = document.createElement('canvas');
    canvas.width = shape.w;
    canvas.height = shape.h;
    var g = canvas.getContext('2d');
    var beat = 0;
    function draw() {
      if (++beat % Math.max(1, Math.round(shape.fps)) === 0) revive(from);
      paint(canvas, g, from);
    }
    draw();
    var stop = ticker(1000 / shape.fps, draw);
    var stream = canvas.captureStream(shape.fps);
    var left = 0;
    function taken(track) {
      left++;
      describe(track, canvas, shape);
      track.applyConstraints = function (next) {
        var wanted = size(next);
        canvas.width = wanted.w;
        canvas.height = wanted.h;
        draw();
        return Promise.resolve();
      };
    }
    function released() {
      if (--left > 0) return;
      stop();
      if (from) from.close();
      if (--cameras === 0) emit('camclose');
    }
    stream.getVideoTracks().forEach(function (track) { adopt(track, taken, released); });
    if (++cameras === 1) emit('camopen');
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

  K.cam.stream = function (video, audio, openMic) {
    return waitData().then(function (media) { return join(video, audio, openMic, media); });
  };
  K.cam.blank = function (video, audio, openMic) {
    return join(video, audio, openMic, null);
  };
})();
