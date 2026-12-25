(function () {
  'use strict';
  var nav = navigator, K = window.ZeroKit, soon = K.soon, attempt = K.attempt, hash = K.hash;

  function hints() {
    var u = nav.userAgentData;
    if (!u || !u.getHighEntropyValues) return Promise.resolve(null);
    return soon(u.getHighEntropyValues(['platformVersion', 'architecture', 'bitness', 'model', 'fullVersionList', 'formFactors']));
  }

  function shortGpu(name) {
    var m = /^ANGLE \([^,]+, (.*), [^,]*\)$/.exec(String(name));
    return (m ? m[1] : String(name)).replace(/ \(0x[0-9A-Fa-f]+\)/g, '').replace(/ Direct3D.*$/, ' · Direct3D');
  }

  function gl() {
    return attempt(function () {
      var c = document.createElement('canvas');
      var g = c.getContext('webgl');
      if (!g) return null;
      var x = g.getExtension('WEBGL_debug_renderer_info');
      var out = {
        renderer: x ? shortGpu(g.getParameter(x.UNMASKED_RENDERER_WEBGL)) : null,
        texture: g.getParameter(g.MAX_TEXTURE_SIZE),
        extensions: (g.getSupportedExtensions() || []).length
      };
      out.id = hash([out.renderer, out.texture, (g.getSupportedExtensions() || []).join()].join('|'));
      return out;
    });
  }

  function canvasId() {
    return attempt(function () {
      var c = document.createElement('canvas');
      c.width = 220; c.height = 40;
      var x = c.getContext('2d');
      x.fillStyle = '#f60'; x.fillRect(90, 2, 60, 30);
      x.font = '18px serif'; x.fillStyle = '#069';
      x.fillText('0x00 ظل 0O1l <>', 3, 26);
      return hash(c.toDataURL());
    });
  }

  function audioId() {
    var C = window.OfflineAudioContext || window.webkitOfflineAudioContext;
    if (!C) return Promise.resolve(null);
    return soon(attempt(function () {
      var ctx = new C(1, 5000, 44100);
      var o = ctx.createOscillator();
      var k = ctx.createDynamicsCompressor();
      o.type = 'triangle'; o.frequency.value = 10000;
      o.connect(k); k.connect(ctx.destination); o.start(0);
      return ctx.startRendering().then(function (b) {
        var d = b.getChannelData(0), sum = 0;
        for (var i = 4500; i < 5000; i++) sum += Math.abs(d[i]);
        return hash(sum.toFixed(9));
      });
    }));
  }

  function fonts() {
    return attempt(function () {
      var x = document.createElement('canvas').getContext('2d');
      var text = 'mmmmmmmmwwwwlli0123';
      var bases = ['monospace', 'serif', 'sans-serif'];
      var width = function (f) { x.font = '72px ' + f; return x.measureText(text).width; };
      var plain = bases.map(width);
      return ['Arial', 'Helvetica', 'Times New Roman', 'Courier New', 'Verdana', 'Georgia', 'Tahoma', 'Segoe UI', 'Calibri', 'Consolas',
        'Roboto', 'Noto Sans', 'Droid Sans', 'Samsung Sans', 'SamsungOne', 'One UI Sans', 'MiSans', 'Mi Lanting', 'OPPO Sans', 'vivo Sans',
        'HarmonyOS Sans', 'Ubuntu', 'DejaVu Sans', 'Menlo', 'SF Pro Text', 'Geeza Pro', 'Noto Naskh Arabic', 'Amiri']
        .filter(function (name) { return bases.some(function (b, i) { return width('"' + name + '",' + b) !== plain[i]; }); });
    });
  }

  function refresh() {
    return soon(new Promise(function (resolve) {
      var times = [];
      function tick(t) {
        times.push(t);
        if (times.length < 30) return requestAnimationFrame(tick);
        var gaps = times.slice(1).map(function (v, i) { return v - times[i]; }).sort(function (a, b) { return a - b; });
        var hz = 1000 / gaps[gaps.length >> 1];
        var near = [60, 75, 90, 120, 144, 165].filter(function (v) { return Math.abs(v - hz) < 5; })[0];
        resolve(near || Math.round(hz));
      }
      requestAnimationFrame(tick);
    }), 2000);
  }

  function voices() {
    var s = window.speechSynthesis;
    if (!s) return Promise.resolve(null);
    if (s.getVoices().length) return Promise.resolve(s.getVoices());
    return soon(new Promise(function (r) { s.onvoiceschanged = function () { r(s.getVoices()); }; }), 900).then(function (v) { return v || s.getVoices(); });
  }

  function sensor() {
    return new Promise(function (resolve) {
      var got = null;
      function on(e) {
        var a = e.accelerationIncludingGravity;
        if (a && a.x !== null) got = a;
      }
      window.addEventListener('devicemotion', on);
      setTimeout(function () { window.removeEventListener('devicemotion', on); resolve(got); }, 700);
    });
  }

  function permission(name) {
    if (!nav.permissions) return Promise.resolve(null);
    return soon(attempt(function () { return nav.permissions.query({ name: name }).then(function (s) { return s.state; }); }), 800);
  }

  function rtc() {
    return new Promise(function (resolve) {
      var found = [], done = false, pc;
      function finish(v) { if (!done) { done = true; attempt(function () { pc.close(); }); resolve(v); } }
      try {
        pc = new RTCPeerConnection({ iceServers: [] });
        pc.createDataChannel('x');
        pc.onicecandidate = function (e) { if (e.candidate) found.push(e.candidate.candidate); else finish(found); };
        pc.createOffer().then(function (o) { return pc.setLocalDescription(o); }).catch(function () { finish(null); });
        setTimeout(function () { finish(found); }, 1800);
      } catch (e) { finish(null); }
    });
  }

  function worker() {
    return new Promise(function (resolve) {
      var code = 'var n=navigator,u=n.userAgentData,o=Intl.DateTimeFormat().resolvedOptions();postMessage({platform:n.platform,agent:n.userAgent,cores:n.hardwareConcurrency,memory:n.deviceMemory,' +
        'language:n.language,languages:(n.languages||[]).join(),zone:o.timeZone,locale:o.locale,offset:new Date().getTimezoneOffset(),uaPlatform:u?u.platform:null,online:n.onLine,webdriver:n.webdriver,' +
        'connection:n.connection?n.connection.effectiveType:null,offscreen:typeof OffscreenCanvas,gpu:(function(){try{var g=new OffscreenCanvas(1,1).getContext("webgl"),x=g.getExtension("WEBGL_debug_renderer_info");return g.getParameter(x.UNMASKED_RENDERER_WEBGL)}catch(e){return null}})()})';
      var timer = setTimeout(function () { resolve(null); }, 2500);
      try {
        var w = new Worker(URL.createObjectURL(new Blob([code], { type: 'text/javascript' })));
        w.onmessage = function (e) { clearTimeout(timer); w.terminate(); resolve(e.data); };
        w.onerror = function () { clearTimeout(timer); resolve(null); };
      } catch (e) { clearTimeout(timer); resolve(null); }
    });
  }

  function read() {
    return Promise.all([hints(), audioId(), refresh(), voices(), sensor(), rtc(), worker(),
      soon(nav.getBattery && nav.getBattery()), soon(nav.storage && nav.storage.estimate && nav.storage.estimate()),
      soon(nav.mediaDevices && nav.mediaDevices.enumerateDevices && nav.mediaDevices.enumerateDevices()),
      permission('camera'), permission('microphone'), permission('geolocation'), permission('notifications')
    ]).then(function (r) {
      return { hints: r[0], audio: r[1], hz: r[2], voices: r[3], motion: r[4], rtc: r[5], worker: r[6], battery: r[7], storage: r[8], devices: r[9],
        perm: { camera: r[10], mic: r[11], geo: r[12], note: r[13] }, gl: gl(), canvas: canvasId(), fonts: fonts() };
    });
  }
  window.ZeroProbe = { read: read };
})();
