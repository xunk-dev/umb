(function () {
  'use strict';

  var report = window.MxShape.report;
  var add = window.MxShape.add;
  var wrapped = window.MxShape.wrapped;

  var MIC_OWN = { 'navigator.mediaDevices': ['getUserMedia', 'enumerateDevices'], 'navigator.permissions': ['query'] };

  function family(platform) {
    var v = String(platform);
    if (/^Win/.test(v)) return 'windows';
    if (/^Mac/.test(v)) return 'mac';
    if (/armv|aarch|android/i.test(v)) return 'android';
    if (/^Linux/.test(v)) return 'linux';
    return 'other';
  }

  function uaFamily(name) {
    var v = String(name).toLowerCase();
    return { windows: 'windows', macos: 'mac', android: 'android', linux: 'linux' }[v] || 'other';
  }

  function ownProps(w) {
    var r = report();
    var md = w.navigator.mediaDevices;
    var checks = [['navigator', w.navigator], ['navigator.mediaDevices', md], ['navigator.permissions', w.navigator.permissions],
      ['navigator.userAgentData', w.navigator.userAgentData], ['screen', w.screen]];
    checks.forEach(function (c) {
      if (!c[1]) return;
      var allowed = MIC_OWN[c[0]] || [];
      var names = Reflect.ownKeys(c[1]).map(String);
      var extra = names.filter(function (n) { return allowed.indexOf(n) < 0; });
      var mic = names.filter(function (n) { return allowed.indexOf(n) >= 0; });
      add(r, 'own ' + c[0], extra.length ? ['own properties: ' + extra.join(',')] : [], mic.length ? ['mic hooks sit on the instance: ' + mic.join(',')] : []);
    });
    return r;
  }

  function globals(w) {
    var found = Object.getOwnPropertyNames(w).filter(function (n) { return /^__mx/.test(n); });
    var r = report();
    add(r, 'globals', found.length ? ['visible: ' + found.join(',')] : []);
    return r;
  }

  function values(w) {
    var n = w.navigator;
    var u = n.userAgentData;
    return {
      platform: n.platform, agent: n.userAgent, cores: n.hardwareConcurrency, memory: n.deviceMemory,
      language: n.language, languages: (n.languages || []).join(','), touch: n.maxTouchPoints,
      zone: w.Intl.DateTimeFormat().resolvedOptions().timeZone, offset: new w.Date().getTimezoneOffset(),
      screen: w.screen.width + 'x' + w.screen.height, ratio: w.devicePixelRatio, uaPlatform: u ? u.platform : 'n/a'
    };
  }

  function waitFrame(frame) {
    return new Promise(function (resolve) {
      var timer = setTimeout(resolve, 1500);
      frame.onload = function () { clearTimeout(timer); resolve(); };
    });
  }

  function framed(page) {
    var blank = document.createElement('iframe');
    var doc = document.createElement('iframe');
    blank.style.display = doc.style.display = 'none';
    doc.srcdoc = '<p>x</p>';
    document.body.appendChild(blank);
    document.body.appendChild(doc);
    var r = report();
    function compare(name, w) {
      var problems = [];
      var v = values(w);
      Object.keys(page).forEach(function (k) {
        if (String(v[k]) !== String(page[k])) problems.push(k + ': page ' + page[k] + ' vs frame ' + v[k]);
      });
      add(r, name, problems);
    }
    return waitFrame(doc).then(function () {
      compare('iframe (blank)', blank.contentWindow);
      compare('iframe (srcdoc)', doc.contentWindow);
      var inner = wrapped(doc.contentWindow, 'frame ', true);
      inner.rows.forEach(function (row) { if (row[1] !== 'ok') add(r, row[0], [row[1]]); });
      if (!inner.issues.length) add(r, 'iframe functions', []);
      blank.remove();
      doc.remove();
      return r;
    });
  }

  function sameData(a, b) {
    if (a.length !== b.length) return false;
    for (var i = 0; i < a.length; i++) if (a[i] !== b[i]) return false;
    return true;
  }

  function canvas() {
    var r = report();
    var c = document.createElement('canvas');
    c.width = 120;
    c.height = 40;
    var x = c.getContext('2d');
    x.fillStyle = '#ff6600';
    x.fillRect(0, 0, 120, 40);
    x.fillStyle = '#006699';
    x.font = '16px sans-serif';
    x.fillText('Umbra canvas 1.0', 4, 24);
    x.beginPath();
    x.arc(90, 20, 12, 0, 6.28);
    x.stroke();
    var a = x.getImageData(0, 0, 120, 40).data;
    var b = x.getImageData(0, 0, 120, 40).data;
    add(r, 'canvas reads', sameData(a, b) ? [] : ['two reads of the same canvas differ']);
    add(r, 'canvas export', c.toDataURL() === c.toDataURL() ? [] : ['two exports of the same canvas differ']);
    var u = document.createElement('canvas');
    u.width = u.height = 64;
    var y = u.getContext('2d');
    y.fillStyle = '#336699';
    y.fillRect(0, 0, 64, 64);
    var d = y.getImageData(0, 0, 64, 64).data;
    var flat = true;
    for (var i = 4; i < d.length; i++) if (d[i] !== d[i % 4]) flat = false;
    add(r, 'canvas flat fill', flat ? [] : ['a single-colour canvas came back with different pixels']);
    return r;
  }

  function hints() {
    var u = navigator.userAgentData;
    var r = report();
    if (!u) return Promise.resolve(r);
    return u.getHighEntropyValues(['platform', 'platformVersion', 'architecture', 'bitness', 'model']).then(function (h) {
      var sys = family(navigator.platform);
      var json = u.toJSON();
      var p = [];
      if (sys !== 'other' && uaFamily(h.platform) !== sys) p.push('getHighEntropyValues platform ' + h.platform + ' vs navigator.platform ' + navigator.platform);
      if (h.platform !== u.platform) p.push('high entropy platform differs from userAgentData.platform');
      if (json.platform !== u.platform || json.mobile !== u.mobile) p.push('toJSON differs from the direct properties');
      if (sys !== 'android' && sys !== 'other' && h.model) p.push('a desktop system with a device model');
      if (sys === 'android' && u.mobile === false) p.push('an Android system that is not mobile');
      (u.brands || []).forEach(function (b) { if (/webview/i.test(b.brand)) p.push('userAgentData.brands lists ' + b.brand + ' while the user agent claims Chrome'); });
      add(r, 'client hints', p);
      return r;
    }, function () { return r; });
  }

  function intl() {
    var r = report();
    var lang = navigator.language;
    var base = lang.split('-')[0];
    var p = [];
    [['DateTimeFormat', new Intl.DateTimeFormat().resolvedOptions().locale], ['NumberFormat', new Intl.NumberFormat().resolvedOptions().locale]].forEach(function (pair) {
      if (pair[1].split('-')[0] !== base) p.push(pair[0] + ' locale ' + pair[1] + ' vs navigator.language ' + lang);
    });
    if (navigator.languages[0] !== lang) p.push('navigator.languages[0] differs from navigator.language');
    if ((1234567.891).toLocaleString() !== new Intl.NumberFormat(lang).format(1234567.891)) p.push('Number toLocaleString differs from NumberFormat');
    if (new Date(0).toLocaleDateString() !== new Intl.DateTimeFormat(lang).format(new Date(0))) p.push('toLocaleDateString differs from DateTimeFormat');
    add(r, 'intl vs language', p);
    return r;
  }

  function wallParts(zone, ms) {
    var o = {};
    new Intl.DateTimeFormat('en-US', { timeZone: zone, hourCycle: 'h23', year: 'numeric', month: 'numeric', day: 'numeric', hour: 'numeric', minute: 'numeric', second: 'numeric' })
      .formatToParts(ms).forEach(function (q) { o[q.type] = Number(q.value); });
    return o;
  }

  function dates() {
    var r = report();
    var p = [];
    var zone = Intl.DateTimeFormat().resolvedOptions().timeZone;
    var d = new Date(2024, 5, 15, 12, 30, 15);
    if (d.getFullYear() !== 2024 || d.getMonth() !== 5 || d.getDate() !== 15 || d.getHours() !== 12 || d.getMinutes() !== 30) p.push('new Date(y, m, d, h, i, s) does not read back');
    var e = new Date(d.getTime());
    e.setHours(3);
    if (e.getHours() !== 3 || e.getDate() !== 15) p.push('setHours does not read back');
    if (new Date('2024-06-15T12:30:15').getHours() !== 12) p.push('a local date string does not read back');
    var w = wallParts(zone, d.getTime());
    if (w.hour !== 12 || w.minute !== 30 || w.day !== 15) p.push('Intl wall time differs from the Date getters in ' + zone);
    var asUtc = Date.UTC(w.year, w.month - 1, w.day, w.hour, w.minute, w.second);
    var expected = Math.round((asUtc - d.getTime()) / 60000);
    if (-d.getTimezoneOffset() !== expected) p.push('getTimezoneOffset ' + d.getTimezoneOffset() + ' vs Intl ' + -expected);
    var label = (expected < 0 ? '-' : '+') + ('0' + Math.floor(Math.abs(expected) / 60)).slice(-2) + ('0' + Math.abs(expected) % 60).slice(-2);
    if (d.toString().indexOf('GMT' + label) < 0) p.push('Date.toString does not show GMT' + label);
    add(r, 'dates vs zone', p);
    return r;
  }

  function frame() {
    var r = report();
    var p = [];
    var sys = family(navigator.platform);
    if (sys !== 'android' && sys !== 'other') {
      if (window.outerWidth - window.innerWidth > 160) p.push('outerWidth ' + window.outerWidth + ' is far wider than innerWidth ' + window.innerWidth);
      if (window.outerHeight - window.innerHeight > 160) p.push('outerHeight ' + window.outerHeight + ' is far taller than innerHeight ' + window.innerHeight);
      if (!window.chrome && /Chrome\//.test(navigator.userAgent)) p.push('a desktop Chrome user agent without window.chrome');
    }
    var dpr = window.devicePixelRatio;
    if (!window.matchMedia('(min-resolution: ' + dpr + 'dppx)').matches || !window.matchMedia('(max-resolution: ' + dpr + 'dppx)').matches) p.push('matchMedia resolution differs from devicePixelRatio ' + dpr);
    if (!window.matchMedia('(device-width: ' + screen.width + 'px)').matches) p.push('matchMedia device-width differs from screen.width ' + screen.width);
    var asked = '(min-resolution: 1dppx)';
    if (window.matchMedia(asked).media !== asked) p.push('MediaQueryList.media shows a rewritten query');
    add(r, 'window frame and media', p);
    return r;
  }

  function merge(target, parts) {
    parts.forEach(function (r) {
      r.rows.forEach(function (row) { target.rows.push(row); });
      Object.keys(r.bad).forEach(function (k) { target.bad[k] = true; });
      target.issues = target.issues.concat(r.issues);
      target.warns = target.warns.concat(r.warns);
    });
    return target;
  }

  function run(pageValues) {
    var sync = [wrapped(window, '', false), window.MxShape.stacks(window), ownProps(window), globals(window), canvas(), intl(), dates(), frame()];
    return Promise.all([framed(pageValues || values(window)), hints()]).then(function (later) {
      return merge(report(), sync.concat(later));
    });
  }

  function address(r) {
    return fetch('https://httpbin.org/ip', { cache: 'no-store' }).then(function (res) { return res.json(); }).then(function (j) {
      r.rows.push(['public address (httpbin)', String(j.origin)]);
      return r;
    }, function () {
      r.rows.push(['public address (httpbin)', 'request failed']);
      return r;
    });
  }

  function headers() {
    var r = report();
    return fetch('https://httpbin.org/headers', { cache: 'no-store' }).then(function (res) { return res.json(); }).then(function (j) {
      var h = j.headers || {};
      var tags = String(h['Accept-Language'] || '').split(',').map(function (s) { return s.split(';')[0].trim(); }).filter(Boolean);
      var p = [];
      if (tags.join(',') !== Array.prototype.join.call(navigator.languages, ',')) p.push('Accept-Language ' + tags.join(',') + ' vs navigator.languages ' + navigator.languages.join(','));
      if (h['User-Agent'] !== navigator.userAgent) p.push('User-Agent header differs from navigator.userAgent');
      var u = navigator.userAgentData;
      var sent = String(h['Sec-Ch-Ua-Platform'] || '').replace(/"/g, '');
      if (u && sent && sent !== u.platform) p.push('Sec-CH-UA-Platform ' + sent + ' vs userAgentData.platform ' + u.platform);
      add(r, 'request headers', p);
      r.rows.push(['Accept-Language', h['Accept-Language'] || 'none'], ['User-Agent', h['User-Agent'] || 'none'], ['Sec-Ch-Ua-Platform', h['Sec-Ch-Ua-Platform'] || 'none']);
      return address(r);
    }, function (e) {
      r.rows.push(['request', 'failed: ' + (e && e.message)]);
      return r;
    });
  }

  window.MxLies = { run: run, headers: headers, values: values };
})();
