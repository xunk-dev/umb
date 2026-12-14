(function ghostNav() {
  'use strict';
  var K = self.__mxGhostKit;
  if (!K) return;
  K.files.push(ghostNav);

  K.parts.push(function webdriverPart(win, k) {
    var nav = (win.Navigator || win.WorkerNavigator || {}).prototype;
    if (!nav) return;
    var own = Object.getOwnPropertyDescriptor;
    try {
      var inst = win.navigator && own(win.navigator, 'webdriver');
      if (inst && inst.configurable) delete win.navigator.webdriver;
    } catch (e) {}
    var d = own(nav, 'webdriver');
    if (!win.Navigator) {
      try { if (d && d.configurable) delete nav.webdriver; } catch (e) {}
      return;
    }
    if (d && d.get) return k.value(nav, 'webdriver', false);
    if (!win.document || (d && !d.configurable)) return;
    var made = own({ get webdriver() { return false; } }, 'webdriver').get;
    k.note(made, 'get webdriver');
    try { Object.defineProperty(nav, 'webdriver', { get: made, set: undefined, enumerable: true, configurable: true }); } catch (e) {}
  });

  K.parts.push(function navigatorPart(win, k, G) {
    var nav = (win.Navigator || win.WorkerNavigator || {}).prototype;
    if (G.platform) k.value(nav, 'platform', G.platform);
    if (G.cores) {
      var real = win.navigator && win.navigator.hardwareConcurrency;
      k.value(nav, 'hardwareConcurrency', real > 0 ? Math.min(G.cores, real) : G.cores);
    }
    if (G.memory) k.value(nav, 'deviceMemory', G.memory);
    if (G.lang) {
      var langs = [G.lang];
      var base = G.lang.split('-')[0];
      if (base !== G.lang) langs.push(base);
      k.value(nav, 'language', G.lang);
      k.value(nav, 'languages', Object.freeze(k.list(langs)));
    }
    var fam = k.family(G.platform);
    if (fam && win.Navigator) k.value(nav, 'maxTouchPoints', fam === 'android' ? 5 : 0);
    if (fam && win.NavigatorUAData) clientHints(win, k, G, fam);
  });

  function clientHints(win, k, G, fam) {
    var name = { windows: 'Windows', mac: 'macOS', android: 'Android', linux: 'Linux' }[fam];
    var mobile = fam === 'android';
    var H = G.hints || {};
    var U = win.NavigatorUAData.prototype;
    k.value(U, 'platform', name);
    k.value(U, 'mobile', mobile);
    function fix(r) {
      if (!r || typeof r !== 'object') return r;
      if ('platform' in r) r.platform = name;
      if ('mobile' in r) r.mobile = mobile;
      if ('platformVersion' in r && H.platformVersion) r.platformVersion = H.platformVersion;
      if ('architecture' in r && H.architecture !== undefined) r.architecture = H.architecture;
      if ('bitness' in r && H.bitness !== undefined) r.bitness = H.bitness;
      if ('model' in r) r.model = H.model || '';
      if ('wow64' in r) r.wow64 = false;
      if ('formFactors' in r) r.formFactors = k.list([mobile ? 'Mobile' : 'Desktop']);
      return r;
    }
    k.method(U, 'getHighEntropyValues', function (orig) {
      return function () { return orig.apply(this, arguments).then(fix); };
    });
    k.method(U, 'toJSON', function (orig) {
      return function () { return fix(orig.apply(this, arguments)); };
    });
  }

  K.parts.push(function screenPart(win, k, G) {
    if (!win.Screen || !G.width || !G.height) return;
    var S = win.Screen.prototype;
    var fam = k.family(G.platform);
    var bar = fam === 'windows' ? 40 : fam === 'mac' ? 25 : 0;
    k.value(S, 'width', G.width);
    k.value(S, 'height', G.height);
    k.value(S, 'availWidth', G.width);
    k.value(S, 'availHeight', G.height - bar);
    var O = win.ScreenOrientation && win.ScreenOrientation.prototype;
    var wide = G.width >= G.height;
    k.value(O, 'type', wide ? 'landscape-primary' : 'portrait-primary');
    k.value(O, 'angle', 0);
  });

  K.parts.push(function devicesPart(win, k, G) {
    if (!G.name) return;
    var tails = { audioinput: ' Microphone', videoinput: ' Camera', audiooutput: ' Speakers', audio: ' Microphone', video: ' Camera' };
    function relabel(kind, value) { return value && tails[kind] ? G.name + tails[kind] : value; }
    var I = win.MediaDeviceInfo && win.MediaDeviceInfo.prototype;
    k.getter(I, 'label', function (orig) {
      return function () { return relabel(this.kind, orig.call(this)); };
    });
    k.method(I, 'toJSON', function (orig) {
      return function () {
        var r = orig.apply(this, arguments);
        if (r && r.label) r.label = relabel(r.kind, r.label);
        return r;
      };
    });
    var T = win.MediaStreamTrack && win.MediaStreamTrack.prototype;
    k.getter(T, 'label', function (orig) {
      return function () { return relabel(this.kind, orig.call(this)); };
    });
  });

  K.parts.push(function rtcBlockPart(win, k, G) {
    if (!G.rtcBlock) return;
    ['RTCPeerConnection', 'webkitRTCPeerConnection', 'RTCDataChannel'].forEach(function (key) {
      try { delete win[key]; } catch (e) {}
    });
  });

  K.parts.push(function rtcRelayPart(win, k, G) {
    if (!G.rtcRelay || G.rtcBlock || !win.Proxy || !win.Reflect) return;
    ['RTCPeerConnection', 'webkitRTCPeerConnection'].forEach(function (key) {
      var Real = win[key];
      if (typeof Real !== 'function') return;
      var Wrapped = new win.Proxy(Real, {
        construct: function (target, args, next) {
          var cfg = args[0] && typeof args[0] === 'object' ? win.Object.assign({}, args[0]) : {};
          cfg.iceTransportPolicy = 'relay';
          var rest = Array.prototype.slice.call(args, 1);
          return win.Reflect.construct(target, [cfg].concat(rest), next);
        }
      });
      try { win.Object.defineProperty(win, key, { value: Wrapped, writable: true, configurable: true, enumerable: false }); } catch (e) {}
    });
  });

  K.parts.push(function rtcStatsPart(win, k, G) {
    var R = win.RTCStatsReport && win.RTCStatsReport.prototype;
    if (!G.rtc || !R) return;
    var read = R.forEach;
    function clean(s) {
      if (!s || s.type !== 'local-candidate' || s.candidateType !== 'host') return s;
      ['address', 'ip', 'relatedAddress'].forEach(function (key) {
        if (s[key] && !/\.local$/i.test(s[key])) s[key] = '';
      });
      return s;
    }
    function copy(report) {
      var out = new win.Map();
      read.call(report, function (value, key) { out.set(key, clean(value)); });
      return out;
    }
    k.method(R, 'get', function (orig) {
      return function () { return clean(orig.apply(this, arguments)); };
    });
    k.method(R, 'forEach', function (orig) {
      return function (fn, that) {
        var report = this;
        if (typeof fn !== 'function') return orig.apply(this, arguments);
        return orig.call(this, function (value, key) { fn.call(that, clean(value), key, report); });
      };
    });
    ['entries', 'values'].forEach(function (name) {
      k.method(R, name, function () { return function () { return copy(this)[name](); }; });
    });
    var d = Object.getOwnPropertyDescriptor(R, Symbol.iterator);
    if (d) Object.defineProperty(R, Symbol.iterator, { value: R.entries, writable: d.writable, enumerable: d.enumerable, configurable: d.configurable });
  });

  K.parts.push(function rtcPart(win, k, G) {
    if (!G.rtc || !win.RTCPeerConnection || !win.EventTarget) return;
    var P = win.RTCPeerConnection.prototype;
    function leaks(text) {
      var parts = String(text || '').replace(/^a=/, '').split(' ');
      return parts[0].indexOf('candidate:') === 0 && parts[7] === 'host' && !/\.local$/i.test(parts[4] || '');
    }
    function clean(sdp) {
      return String(sdp).split('\r\n').filter(function (line) {
        return !(line.indexOf('a=candidate:') === 0 && leaks(line));
      }).join('\r\n');
    }
    ['localDescription', 'currentLocalDescription', 'pendingLocalDescription'].forEach(function (prop) {
      k.getter(P, prop, function (orig) {
        return function () {
          var desc = orig.call(this);
          if (!desc || !desc.sdp) return desc;
          try { return new win.RTCSessionDescription({ type: desc.type, sdp: clean(desc.sdp) }); } catch (e) { return desc; }
        };
      });
    });
    var guards = new WeakMap();
    var users = new WeakMap();
    function guard(fn) {
      if (typeof fn !== 'function') return fn;
      if (guards.has(fn)) return guards.get(fn);
      var safe = function (event) {
        if (event && event.candidate && leaks(event.candidate.candidate)) return undefined;
        return fn.apply(this, arguments);
      };
      guards.set(fn, safe);
      users.set(safe, fn);
      return safe;
    }
    var E = win.EventTarget.prototype;
    function isPeer(self, type) { return type === 'icecandidate' && self instanceof win.RTCPeerConnection; }
    k.method(E, 'addEventListener', function (orig) {
      return function (type, fn) {
        if (!isPeer(this, type)) return orig.apply(this, arguments);
        var args = Array.prototype.slice.call(arguments);
        args[1] = guard(fn);
        return orig.apply(this, args);
      };
    });
    k.method(E, 'removeEventListener', function (orig) {
      return function (type, fn) {
        if (!isPeer(this, type) || !guards.has(fn)) return orig.apply(this, arguments);
        var args = Array.prototype.slice.call(arguments);
        args[1] = guards.get(fn);
        return orig.apply(this, args);
      };
    });
    var on = Object.getOwnPropertyDescriptor(P, 'onicecandidate');
    if (!on || !on.set) return;
    var setter = Object.getOwnPropertyDescriptor({ set onicecandidate(fn) { on.set.call(this, guard(fn)); } }, 'onicecandidate').set;
    k.note(setter, 'set onicecandidate');
    var getter = Object.getOwnPropertyDescriptor({ get onicecandidate() { var v = on.get.call(this); return users.get(v) || v; } }, 'onicecandidate').get;
    k.note(getter, 'get onicecandidate');
    try { Object.defineProperty(P, 'onicecandidate', { get: getter, set: setter, enumerable: on.enumerable, configurable: true }); } catch (e) {}
  });
})();
