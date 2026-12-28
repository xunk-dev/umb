(function () {
  var K = window.__mxk;
  if (!K || !K.cam || !K.cam.shots) return;
  var TICK_MS = 100;
  var SETTLE_MS = 15000;
  var RECORDER_MS = 4000;
  var HEARD_MS = 500;
  var NOTE_MAX_S = 59.5;
  var END_SLACK_S = 0.05;
  var LATE_MS = 10000;
  var recorder = null;
  var take = null;

  function quiet(promise) {
    if (promise && promise.catch) promise.catch(function () {});
  }

  K.cam.source = function () {
    var shots = K.cam.shots;
    for (var i = shots.length - 1; i >= 0; i--) {
      if (shots[i].from && shots[i].from.video) return shots[i].from;
    }
    return null;
  };

  K.cam.filming = function () {
    return K.cam.active() && K.c.cam.kind === 'video' && (K.cam.opening() || !!K.cam.source());
  };

  function drop() {
    var old = take;
    if (!old) return;
    take = null;
    old.stop();
    if (!old.from) return;
    old.from.held = false;
    K.cam.tune(old.from);
    if (old.from.el.paused) quiet(old.from.el.play());
  }

  function every(fn) {
    var stop = K.camTicker(TICK_MS, fn);
    return function () { stop(); };
  }

  function silent(from) {
    return !from.heard || from.el.webkitAudioDecodedByteCount === 0;
  }

  function decline() {
    var fallback = take.fallback;
    drop();
    fallback();
  }

  function hold(from) {
    take.from = from;
    from.held = true;
    from.el.pause();
    from.el.loop = false;
    from.el.currentTime = 0;
  }

  function settle() {
    var mine = take;
    var started = Date.now();
    var found = 0;
    mine.stop = every(function () {
      if (take !== mine) return;
      var now = Date.now();
      var from = K.cam.source();
      if (!from) {
        if (!K.cam.opening() || now - started > SETTLE_MS) decline();
        return;
      }
      if (!found) found = now;
      if (silent(from)) {
        if (!from.heard || now - found >= HEARD_MS) decline();
        return;
      }
      mine.stop();
      hold(from);
      if (recorder) return roll();
      var waiting = setTimeout(function () { if (take === mine) decline(); }, RECORDER_MS);
      mine.stop = function () { clearTimeout(waiting); };
    });
  }

  function length(el) {
    var seconds = el.duration / (el.playbackRate || 1);
    if (!isFinite(seconds) || seconds <= 0) seconds = 0;
    var note = /(^|\.)telegram\.org$/.test(location.hostname);
    if (note && (!seconds || seconds > NOTE_MAX_S)) seconds = NOTE_MAX_S;
    return seconds;
  }

  function finish(mine) {
    mine.stop();
    mine.over = true;
    mine.from.el.pause();
    setTimeout(function () { if (take === mine) K.finish(); }, K.c.TAIL * 1000);
  }

  function watch(mine) {
    var el = mine.from.el;
    var played = 0;
    var last = Date.now();
    var began = last;
    mine.stop = every(function () {
      if (take !== mine) return;
      if (K.cam.source() !== mine.from) return drop();
      var now = Date.now();
      if (!mine.paused) played += now - last;
      last = now;
      var spent = played / 1000;
      var over = el.ended || (mine.seconds && spent >= mine.seconds - END_SLACK_S && el.currentTime >= el.duration - END_SLACK_S);
      var capped = mine.seconds === NOTE_MAX_S && spent >= NOTE_MAX_S;
      var stuck = !mine.paused && mine.seconds && now - began > mine.seconds * 1000 + LATE_MS;
      if (over || capped || stuck) finish(mine);
    });
  }

  function roll() {
    var mine = take;
    mine.stop();
    mine.rolling = true;
    var el = mine.from.el;
    el.currentTime = 0;
    quiet(el.play());
    mine.seconds = length(el);
    K.emit('play|' + (mine.seconds || NOTE_MAX_S).toFixed(3));
    watch(mine);
  }

  function pause() {
    if (!take || !take.rolling || take.over) return;
    take.paused = true;
    take.from.el.pause();
    K.emit('play|600');
  }

  function resume() {
    if (!take || !take.paused) return;
    take.paused = false;
    quiet(take.from.el.play());
    K.emit('play|' + Math.max(0, (take.seconds || NOTE_MAX_S) - take.from.el.currentTime).toFixed(3));
  }

  function ended() {
    recorder = null;
    drop();
  }

  K.takeClip = function (fallback) {
    if (!K.cam.filming() || (K.inCall && K.inCall())) return false;
    if (take) return true;
    take = { from: null, rolling: false, over: false, paused: false, seconds: 0, fallback: fallback, stop: function () {} };
    settle();
    return true;
  };

  K.dropClip = drop;

  K.rollClip = function (started) {
    if (!K.cam.filming()) return;
    if (recorder && recorder.state !== 'inactive') return;
    recorder = started;
    if (started.addEventListener) {
      started.addEventListener('pause', pause);
      started.addEventListener('resume', resume);
      started.addEventListener('stop', ended);
    }
    if (take) {
      if (take.from && !take.rolling) roll();
      return;
    }
    var from = K.cam.source();
    if (from) {
      from.el.currentTime = 0;
      quiet(from.el.play());
    }
  };
})();
