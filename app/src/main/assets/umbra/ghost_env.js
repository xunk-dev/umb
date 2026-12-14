(function ghostEnv() {
  'use strict';
  var K = self.__mxGhostKit;
  if (!K) return;
  K.files.push(ghostEnv);

  K.parts.push(function windowPart(win, k, G) {
    if (!win.document) return;
    if (G.ratio) k.value(win, 'devicePixelRatio', G.ratio);
    if (G.depth && win.Screen) {
      k.value(win.Screen.prototype, 'colorDepth', G.depth);
      k.value(win.Screen.prototype, 'pixelDepth', G.depth);
    }
    var fam = k.family(G.platform);
    if (G.width && G.height && fam) frame(win, k, fam);
  });

  var CHROME_TOP = { windows: 85, mac: 80, linux: 85, android: 56 };

  function frame(win, k, fam) {
    k.getter(win, 'outerWidth', function (orig) {
      return function () { orig.call(this); return win.innerWidth; };
    });
    k.getter(win, 'outerHeight', function (orig) {
      return function () { orig.call(this); return win.innerHeight + CHROME_TOP[fam]; };
    });
  }

  K.parts.push(function phonePowerPart(win, k, G) {
    var fam = k.family(G.platform);
    if (!G.mark || (fam && fam !== 'android')) return;
    var day = Math.floor(Date.now() / 86400000);
    var level = (35 + K.hash(K.host(win) + '|' + day) % 56) / 100;
    var B = win.BatteryManager && win.BatteryManager.prototype;
    if (B) {
      k.value(B, 'charging', false);
      k.value(B, 'chargingTime', Infinity);
      k.value(B, 'dischargingTime', Infinity);
      k.value(B, 'level', level);
    }
    var N = win.NetworkInformation && win.NetworkInformation.prototype;
    if (N) {
      k.value(N, 'effectiveType', '4g');
      k.value(N, 'rtt', 100);
      k.value(N, 'downlink', 10);
      k.value(N, 'saveData', false);
      k.value(N, 'type', 'wifi');
      k.value(N, 'downlinkMax', Infinity);
    }
  });

  K.parts.push(function desktopPart(win, k, G) {
    var fam = k.family(G.platform);
    if (!fam || fam === 'android') return;
    var N = win.NetworkInformation && win.NetworkInformation.prototype;
    if (N) {
      k.value(N, 'effectiveType', '4g');
      k.value(N, 'rtt', 50);
      k.value(N, 'downlink', 10);
      k.value(N, 'saveData', false);
      ['type', 'downlinkMax', 'ontypechange'].forEach(function (key) {
        try { delete N[key]; } catch (e) {}
      });
    }
    var B = win.BatteryManager && win.BatteryManager.prototype;
    if (B) {
      k.value(B, 'charging', true);
      k.value(B, 'chargingTime', 0);
      k.value(B, 'dischargingTime', Infinity);
      k.value(B, 'level', 1);
    }
    if (win.Navigator && win.document) plugins(win, k);
    if (G.hideTouch && win.document) touch(win, k);
    if (win.document) chromeObject(win, k);
  });

  function chromeObject(win, k) {
    if (win.chrome) return;
    var perf = win.performance;
    function secs(ms) { return ms ? ms / 1000 : 0; }
    function stamp() { return perf && perf.timing ? perf.timing : {}; }
    var API = {
      csi() {
        var t = stamp();
        return { onloadT: t.domContentLoadedEventEnd || 0, pageT: perf ? perf.now() : 0, startE: t.navigationStart || 0, tran: 15 };
      },
      loadTimes() {
        var t = stamp();
        return {
          requestTime: secs(t.navigationStart), startLoadTime: secs(t.navigationStart), commitLoadTime: secs(t.responseStart),
          finishDocumentLoadTime: secs(t.domContentLoadedEventEnd), finishLoadTime: secs(t.loadEventEnd), firstPaintTime: secs(t.domContentLoadedEventEnd),
          firstPaintAfterLoadTime: 0, navigationType: 'Other', wasFetchedViaSpdy: true, wasNpnNegotiated: true,
          npnNegotiatedProtocol: 'h2', wasAlternateProtocolAvailable: false, connectionInfo: 'h2'
        };
      }
    };
    var made = new win.Object();
    ['csi', 'loadTimes'].forEach(function (key) {
      var fn = k.note(API[key], key);
      Object.defineProperty(made, key, { value: fn, writable: true, enumerable: true, configurable: true });
    });
    Object.defineProperty(made, 'app', {
      value: { isInstalled: false, InstallState: { DISABLED: 'disabled', INSTALLED: 'installed', NOT_INSTALLED: 'not_installed' }, RunningState: { CANNOT_RUN: 'cannot_run', READY_TO_RUN: 'ready_to_run', RUNNING: 'running' } },
      writable: true, enumerable: true, configurable: true
    });
    try { Object.defineProperty(win, 'chrome', { value: made, writable: true, enumerable: true, configurable: true }); } catch (e) {}
  }

  function plugins(win, k) {
    var names = ['PDF Viewer', 'Chrome PDF Viewer', 'Chromium PDF Viewer', 'Microsoft Edge PDF Viewer', 'WebKit built-in PDF'];
    var types = ['application/pdf', 'text/pdf'];
    function hide(obj, props) {
      Object.keys(props).forEach(function (key) {
        Object.defineProperty(obj, key, { value: props[key], enumerable: false, configurable: true, writable: true });
      });
    }
    function protoOf(name) { return win[name] ? win[name].prototype : win.Object.prototype; }
    function list(items, proto, named) {
      var out = Object.create(proto);
      items.forEach(function (item, i) { Object.defineProperty(out, i, { value: item, enumerable: true }); });
      hide(out, {
        length: items.length,
        item: function (i) { return items[i] || null; },
        namedItem: function (n) { return named(n) || null; }
      });
      return out;
    }
    var made = names.map(function (n) {
      var p = Object.create(protoOf('Plugin'));
      hide(p, { name: n, filename: 'internal-pdf-viewer', description: 'Portable Document Format', length: types.length });
      types.forEach(function (t, i) {
        var m = Object.create(protoOf('MimeType'));
        hide(m, { type: t, suffixes: 'pdf', description: 'Portable Document Format', enabledPlugin: p });
        Object.defineProperty(p, i, { value: m, enumerable: true });
      });
      hide(p, {
        item: function (i) { return p[i] || null; },
        namedItem: function (t) { return types.indexOf(t) < 0 ? null : p[types.indexOf(t)]; }
      });
      return p;
    });
    var pluginList = list(made, protoOf('PluginArray'), function (n) { return made.filter(function (p) { return p.name === n; })[0]; });
    hide(pluginList, { refresh: function () {} });
    var mimeItems = [made[0][0], made[0][1]];
    var mimeList = list(mimeItems, protoOf('MimeTypeArray'), function (t) { return mimeItems.filter(function (m) { return m.type === t; })[0]; });
    var N = win.Navigator.prototype;
    k.value(N, 'plugins', pluginList);
    k.value(N, 'mimeTypes', mimeList);
    k.value(N, 'pdfViewerEnabled', true);
  }

  function touch(win, k) {
    var never = '(max-width: 0px) and (min-width: 1px)';
    var always = '(min-width: 0px)';
    function rewrite(q) {
      return String(q)
        .replace(/\(\s*(?:any-)?pointer\s*:\s*(?:coarse|none)\s*\)/g, never)
        .replace(/\(\s*(?:any-)?pointer\s*:\s*fine\s*\)/g, always)
        .replace(/\(\s*(?:any-)?hover\s*:\s*none\s*\)/g, never)
        .replace(/\(\s*(?:any-)?hover\s*:\s*hover\s*\)/g, always);
    }
    k.method(win, 'matchMedia', function (orig) {
      return function (q) {
        var args = Array.prototype.slice.call(arguments);
        if (args.length) args[0] = rewrite(q);
        return orig.apply(this, args);
      };
    });
    hideTouchApi(win, k);
  }

  var TOUCH_HANDLERS = ['ontouchstart', 'ontouchend', 'ontouchmove', 'ontouchcancel'];

  function hideTouchApi(win, k) {
    var holders = [win, win.Window, win.Document, win.HTMLElement, win.SVGElement, win.MathMLElement, win.Element].map(function (C) {
      return C === win ? win : C && C.prototype;
    });
    holders.forEach(function (holder) {
      if (!holder) return;
      TOUCH_HANDLERS.forEach(function (key) {
        try { delete holder[key]; } catch (e) {}
      });
    });
    var D = win.Document && win.Document.prototype;
    if (!D) return;
    ['createTouch', 'createTouchList'].forEach(function (key) {
      try { delete D[key]; } catch (e) {}
    });
    k.method(D, 'createEvent', function (orig) {
      return function (type) {
        if (arguments.length && String(type).toLowerCase() === 'touchevent') {
          throw new win.DOMException("Failed to execute 'createEvent' on 'Document': The provided event type ('" + String(type) + "') is invalid.", 'NotSupportedError');
        }
        return orig.apply(this, arguments);
      };
    });
  }

  function fixedSpot(win, k, P, spot) {
    var timers = new Map();
    var counter = 0;
    function make(name, values) {
      var C = win[name];
      var out = Object.create(C ? C.prototype : win.Object.prototype);
      Object.keys(values).forEach(function (key) {
        Object.defineProperty(out, key, { value: values[key], enumerable: true });
      });
      Object.defineProperty(out, 'toJSON', { value: function () { return Object.assign(new win.Object(), values); } });
      return out;
    }
    function answer(ok) {
      var coords = make('GeolocationCoordinates', { latitude: spot[0], longitude: spot[1], accuracy: 20,
        altitude: null, altitudeAccuracy: null, heading: null, speed: null });
      return win.setTimeout(function () { ok(make('GeolocationPosition', { coords: coords, timestamp: Date.now() })); }, 120);
    }
    k.method(P, 'getCurrentPosition', function () {
      return function (ok) { answer(ok); };
    });
    k.method(P, 'watchPosition', function () {
      return function (ok) { timers.set(++counter, answer(ok)); return counter; };
    });
    k.method(P, 'clearWatch', function () {
      return function (id) { win.clearTimeout(timers.get(id)); };
    });
  }

  K.parts.push(function geoPart(win, k, G) {
    if (!G.geo && !G.spot) return;
    var S = win.PermissionStatus && win.PermissionStatus.prototype;
    k.getter(S, 'state', function (orig) {
      return function () {
        var state = orig.call(this);
        return this.name === 'geolocation' ? (G.geo ? 'denied' : 'granted') : state;
      };
    });
    var P = win.Geolocation && win.Geolocation.prototype;
    if (!P) return;
    if (!G.geo) return fixedSpot(win, k, P, G.spot);
    var E = win.GeolocationPositionError;
    function refuse(fail) {
      if (typeof fail !== 'function') return;
      var err = Object.create(E ? E.prototype : win.Object.prototype);
      Object.defineProperty(err, 'code', { value: 1 });
      Object.defineProperty(err, 'message', { value: 'User denied Geolocation' });
      win.setTimeout(function () { fail(err); }, 0);
    }
    var counter = 0;
    k.method(P, 'getCurrentPosition', function () {
      return function (ok, fail) { refuse(fail); };
    });
    k.method(P, 'watchPosition', function () {
      return function (ok, fail) { refuse(fail); return ++counter; };
    });
    k.method(P, 'clearWatch', function () { return function () {}; });
  });
})();
