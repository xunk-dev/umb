(function () {
  var all = window.__mxAdapters;
  var siteKey = window.__mxSite;
  try {
    delete window.__mxAdapters;
    delete window.__mxSite;
  } catch (e) {}
  var mx = window.__mx;
  if (!mx || window.top !== window || !all || !all.adapters) return;

  var DEFAULTS = {
    micWaitMs: 2500,
    openWaitMs: 3000,
    trialWaitMs: 1500,
    trials: 3,
    stopWaitMs: 1000,
    sendWaitMs: 3000,
    sendDelayMs: 100,
    verifyMs: 3000,
    runLimitMs: 300000
  };
  var POLL_MS = 100;
  var spec = choose(all.adapters) || {};
  var running = false;

  function choose(list) {
    var host = location.hostname.toLowerCase();
    for (var i = 0; i < list.length; i++) {
      if (list[i].key === siteKey) return list[i];
    }
    for (var j = 0; j < list.length; j++) {
      var hosts = list[j].hosts || [];
      for (var k = 0; k < hosts.length; k++) {
        if (host === hosts[k] || host.slice(-hosts[k].length - 1) === '.' + hosts[k]) return list[j];
      }
    }
    return null;
  }

  function num(name) {
    var value = spec[name];
    return typeof value === 'number' && value >= 0 ? value : DEFAULTS[name];
  }

  function visible(el) {
    var box = el.getBoundingClientRect();
    if (box.width <= 0 || box.height <= 0) return false;
    var style = getComputedStyle(el);
    return style.visibility !== 'hidden' && style.display !== 'none';
  }

  function usable(el) {
    return visible(el) && !el.disabled && el.getAttribute('aria-disabled') !== 'true';
  }

  function target(el) {
    return el.closest('button,[role="button"],a') || el;
  }

  function find(list) {
    for (var i = 0; i < list.length; i++) {
      var nodes;
      try {
        nodes = document.querySelectorAll(list[i]);
      } catch (e) {
        continue;
      }
      for (var j = 0; j < nodes.length; j++) {
        if (usable(nodes[j])) return nodes[j];
      }
    }
    return null;
  }

  function matches(el, selector) {
    try {
      return el.matches(selector);
    } catch (e) {
      return false;
    }
  }

  function waitFor(list, ms, done) {
    if (!list || !list.length) return done(null);
    var end = Date.now() + ms;
    (function poll() {
      var el = find(list);
      if (el) return done(el);
      if (Date.now() >= end) return done(null);
      setTimeout(poll, POLL_MS);
    })();
  }

  function wait(names, ms, done) {
    var finished = false;
    var timer = 0;
    var off = mx.listen(function (message) {
      var name = String(message).split('|')[0];
      if (names.indexOf(name) >= 0) finish(name);
    });
    if (ms > 0) timer = setTimeout(function () { finish(null); }, ms);
    function finish(name) {
      if (finished) return;
      finished = true;
      clearTimeout(timer);
      off();
      done(name);
    }
  }

  function make(type, x, y) {
    var init = { bubbles: true, cancelable: true, view: window, clientX: x, clientY: y, button: 0 };
    if (type.indexOf('pointer') === 0 && typeof PointerEvent === 'function') {
      init.pointerType = 'touch';
      init.isPrimary = true;
      return new PointerEvent(type, init);
    }
    return new MouseEvent(type, init);
  }

  function press(el) {
    var node = target(el);
    var box = node.getBoundingClientRect();
    var x = box.left + box.width / 2;
    var y = box.top + box.height / 2;
    try { node.focus(); } catch (e) {}
    ['pointerdown', 'mousedown', 'pointerup', 'mouseup', 'click'].forEach(function (type) {
      node.dispatchEvent(make(type, x, y));
    });
  }

  mx.cfg = { adapters: all, key: siteKey, spec: spec };
  mx.dom = { visible: visible, usable: usable, target: target, find: find, matches: matches };

  function memory() {
    return mx.mem || null;
  }

  function finder() {
    return mx.disc || null;
  }

  function release() {
    running = false;
  }

  function abort(note) {
    mx.disarm();
    mx.note(note);
    release();
  }

  function learned(kind) {
    var m = memory();
    return m ? m.get(kind) : null;
  }

  function knownList(kind, own) {
    var saved = learned(kind);
    return (saved ? [saved.sel] : []).concat(own || []);
  }

  function record(kind, el, source, ok) {
    var m = memory();
    if (!m) return;
    if (source === 'memory') return ok ? m.good(kind) : m.bad(kind);
    if (source !== 'found' || !ok) return;
    var selector = m.selectorOf(el);
    if (selector) m.put(kind, selector);
  }

  function sourceOf(el, kind) {
    var saved = learned(kind);
    return saved && matches(el, saved.sel) ? 'memory' : 'adapter';
  }

  function verify(el, source) {
    wait(['close'], num('verifyMs'), function (name) {
      record('send', el, source, !!name);
      mx.note(name || !el.isConnected || !usable(el) ? 'sent' : 'unsure');
      release();
    });
  }

  function pressSend(el, source) {
    setTimeout(function () {
      verify(el, source);
      press(el);
    }, num('sendDelayMs'));
  }

  function send(run) {
    waitFor(knownList('send', spec.send), num('sendWaitMs'), function (button) {
      if (button) return pressSend(button, sourceOf(button, 'send'));
      if (learned('send')) memory().bad('send');
      var guesses = finder() ? finder().sendCandidates(run.before) : [];
      if (!guesses.length) return abort('miss|send');
      pressSend(guesses[0].el, 'found');
    });
  }

  function stopThenSend(run) {
    waitFor(spec.stop, num('stopWaitMs'), function (button) {
      if (!button) return send(run);
      press(button);
      setTimeout(function () { send(run); }, num('sendDelayMs'));
    });
  }

  function afterPlay(run) {
    wait(['end', 'error', 'close'], num('runLimitMs'), function (name) {
      if (name === 'end') stopThenSend(run);
      else release();
    });
  }

  function attempt(el, run, ms, done) {
    mx.arm(run.level, run.from, run.to);
    wait(['open'], ms, function (name) {
      if (!name) mx.disarm();
      done(!!name);
    });
    press(el);
  }

  function tryList(list, index, run) {
    if (index >= list.length) return abort('miss|mic');
    attempt(list[index].el, run, num('trialWaitMs'), function (ok) {
      if (!ok) return tryList(list, index + 1, run);
      record('mic', list[index].el, 'found', true);
      afterPlay(run);
    });
  }

  function discover(run, skip) {
    if (!finder()) return abort('miss|mic');
    var skipped = skip ? target(skip) : null;
    var list = finder().rank().filter(function (item) { return item.el !== skipped; });
    tryList(list.slice(0, num('trials')), 0, run);
  }

  function findMic(run) {
    waitFor(knownList('mic', spec.mic), num('micWaitMs'), function (el) {
      if (!el) {
        if (learned('mic')) memory().bad('mic');
        return discover(run, null);
      }
      var source = sourceOf(el, 'mic');
      attempt(el, run, num('openWaitMs'), function (ok) {
        record('mic', el, source, ok);
        if (ok) return afterPlay(run);
        discover(run, el);
      });
    });
  }

  function sendFinished() {
    waitFor(knownList('send', spec.send), num('sendWaitMs'), function (button) {
      if (button) return pressSend(button, sourceOf(button, 'send'));
      release();
    });
  }

  mx.listen(function (message) {
    if (String(message) !== 'end' || running || mx.peerCall()) return;
    if (finder() && finder().draft()) return;
    running = true;
    sendFinished();
  });

  mx.auto = function (level, from, to) {
    if (running) return 'busy';
    if (mx.live() > 0 && mx.call()) {
      mx.play(level, from, to);
      return 'call';
    }
    if (mx.live() === 0 && finder() && finder().draft()) return 'draft';
    running = true;
    var run = { level: level, from: from, to: to, before: finder() ? finder().visible() : [] };
    if (mx.live() > 0) {
      afterPlay(run);
      mx.play(level, from, to);
      return 'started';
    }
    findMic(run);
    return 'started';
  };
})();
