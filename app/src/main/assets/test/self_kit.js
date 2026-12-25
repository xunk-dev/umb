(function () {
  'use strict';

  function esc(v) { return String(v).replace(/[&<>"]/g, function (c) { return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]; }); }
  function soon(promise, ms) {
    return Promise.race([Promise.resolve(promise), new Promise(function (r) { setTimeout(function () { r(null); }, ms || 1800); })])
      .catch(function () { return null; });
  }
  function attempt(fn) { try { return fn(); } catch (e) { return null; } }
  function hash(text) {
    var h = 2166136261;
    for (var i = 0; i < text.length; i++) { h ^= text.charCodeAt(i); h = Math.imul(h, 16777619); }
    return ('0000000' + (h >>> 0).toString(16)).slice(-8).toUpperCase();
  }

  var GROUPS = [
    ['device', 'هوية الجهاز'], ['screen', 'الشاشة'], ['power', 'العتاد والطاقة'], ['place', 'اللغة والمكان'],
    ['net', 'الشبكة'], ['sense', 'الكاميرا والصوت والحساسات'], ['trace', 'البصمة والخصوصية']
  ];

  function brandOf(model) {
    var rules = [[/^SM-|^SAMSUNG|Galaxy/i, 'Samsung'], [/^Pixel/i, 'Google'], [/^(Redmi|POCO|Mi |M\d{4}|2\d{5,}[A-Z0-9]+)/i, 'Xiaomi'],
      [/^CPH\d/i, 'OPPO أو OnePlus'], [/^RMX\d/i, 'realme'], [/^V\d{4}/, 'vivo'], [/^(moto|XT\d{4})/i, 'Motorola'],
      [/^(ELS|ANA|VOG|LYA|NOH|JAD|MAR)-/i, 'Huawei'], [/^(TECNO)/i, 'Tecno'], [/^Infinix/i, 'Infinix']];
    for (var i = 0; i < rules.length; i++) if (rules[i][0].test(model)) return rules[i][1];
    return null;
  }

  function osFamily(text) {
    var t = String(text);
    if (/android|armv|aarch64/i.test(t)) return 'Android';
    if (/iphone|ipad|ipod/i.test(t)) return 'iOS';
    if (/^win|windows/i.test(t)) return 'Windows';
    if (/mac/i.test(t)) return 'macOS';
    if (/linux|x11/i.test(t)) return 'Linux';
    return null;
  }

  function agentSystem(ua) {
    if (/Android/.test(ua)) return 'Android';
    if (/iPhone|iPad/.test(ua)) return 'iOS';
    if (/Windows/.test(ua)) return 'Windows';
    if (/Mac OS X/.test(ua)) return 'macOS';
    if (/Linux|X11/.test(ua)) return 'Linux';
    return null;
  }

  function zoneName(zone) {
    return attempt(function () {
      var part = new Intl.DateTimeFormat('ar', { timeZone: zone, timeZoneName: 'long' }).formatToParts(new Date())
        .filter(function (p) { return p.type === 'timeZoneName'; })[0];
      return part ? part.value : null;
    });
  }

  function languageName(tag) {
    return attempt(function () { return new Intl.DisplayNames(['ar'], { type: 'language' }).of(tag); }) || tag;
  }

  function media(q) { return window.matchMedia(q).matches; }
  function gb(bytes) { return (bytes / 1073741824).toFixed(1) + ' GB'; }
  var STATES = { granted: 'مسموح', denied: 'مرفوض', prompt: 'يسأل أولاً' };

  window.ZeroKit = {
    esc: esc, soon: soon, attempt: attempt, hash: hash, GROUPS: GROUPS, brandOf: brandOf, osFamily: osFamily, agentSystem: agentSystem,
    zoneName: zoneName, languageName: languageName, media: media, gb: gb, STATES: STATES
  };
})();
