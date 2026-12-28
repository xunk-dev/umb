(function () {
  'use strict';
  var nav = navigator, K = window.ZeroKit, attempt = K.attempt, brandOf = K.brandOf, osFamily = K.osFamily, agentSystem = K.agentSystem;
  var languageName = K.languageName, zoneName = K.zoneName, media = K.media, gb = K.gb, STATES = K.STATES;

  function context(d) {
    var h = d.hints || {}, ua = nav.userAgent, uad = nav.userAgentData;
    var found = /Android [\d.]+; ([^;)]+?)(?: Build\/[^;)]*)?[;)]/.exec(ua);
    var uaModel = found && found[1] !== 'K' && found[1] !== 'wv' ? found[1].trim() : null;
    var model = h.model || uaModel;
    var sys = agentSystem(ua) || osFamily(nav.platform);
    var version = null;
    if (h.platformVersion) version = sys === 'Windows' ? (parseInt(h.platformVersion, 10) >= 13 ? '11' : '10') : h.platformVersion.replace(/(\.0)+$/, '');
    else if (sys === 'Android' && uaModel) version = (/Android ([\d.]+)/.exec(ua) || [])[1];
    else if (sys === 'iOS') version = ((/OS ([\d_]+)/.exec(ua) || [])[1] || '').replace(/_/g, '.');
    var shortSide = Math.min(screen.width, screen.height);
    var kind = (sys === 'Android' || sys === 'iOS') ? (shortSide >= 600 ? 'جهاز لوحي' : 'هاتف') : 'كمبيوتر';
    var brands = (h.fullVersionList || []).filter(function (b) { return !/not.?a.?brand/i.test(b.brand); });
    var main = brands.filter(function (b) { return b.brand !== 'Chromium'; })[0] || brands[0];
    var browser = main ? main.brand + ' ' + main.version : (/(Firefox|Edg|Chrome|Version)\/([\d.]+)/.exec(ua) || []).slice(1).join(' ').replace('Version', 'Safari') || null;
    return { h: h, ua: ua, uad: uad, uaModel: uaModel, model: model, sys: sys, version: version, kind: kind, browser: browser };
  }

  function device(add, c) {
    var h = c.h, ua = c.ua, uad = c.uad, model = c.model, sys = c.sys, version = c.version, kind = c.kind, browser = c.browser;
    add('device', 'model', 'طراز الجهاز', model, 'رمز الطراز يحدد هاتفك بالضبط، ومنه يُعرف سعره وعمره. يقرؤه الموقع من تعريف المتصفح.');
    add('device', 'brand', 'الشركة المصنّعة', sys === 'iOS' ? 'Apple' : model ? brandOf(model) : null, 'نستنتجها من رمز الطراز، وهذا ما تفعله المواقع أيضاً.');
    add('device', 'kind', 'نوع الجهاز', kind, 'يُعرف من نظام التشغيل وحجم الشاشة.');
    add('device', 'os', 'نظام التشغيل', sys ? sys + (version ? ' ' + version : '') : null, 'الإصدار القديم يكشف ثغرات يمكن استهدافها.');
    add('device', 'browser', 'المتصفح', browser, 'اسم المتصفح ورقم إصداره الكامل.');
    add('device', 'webview', 'داخل تطبيق (WebView)', /; wv\)|WebView/.test(ua + JSON.stringify(uad ? uad.brands : '')) ? 'نعم' : 'لا يظهر', 'يعرف الموقع إن كنت تفتحه من تطبيق لا من متصفح عادي.');
    add('device', 'arch', 'معمارية المعالج', h.architecture ? h.architecture + (h.bitness ? ' ' + h.bitness + '-bit' : '') : nav.platform, 'نوع المعالج: ARM في الهواتف، x86 في أغلب الحواسيب.');
    add('device', 'agent', 'سطر التعريف الكامل', ua, 'يُرسل مع كل طلب، قبل أن تعمل أي برمجة في الصفحة.');
  }
  function screenRows(add, d) {
    var ratio = window.devicePixelRatio;
    add('screen', 'css', 'مقاس الشاشة المنطقي', screen.width + ' × ' + screen.height, 'المقاس الذي تُرسم عليه الصفحات.');
    add('screen', 'px', 'الدقة الفعلية التقريبية', Math.round(screen.width * ratio) + ' × ' + Math.round(screen.height * ratio), 'المقاس المنطقي مضروباً بكثافة البكسل. يضيّق قائمة الأجهزة المحتملة كثيراً.');
    add('screen', 'ratio', 'كثافة البكسل', ratio ? '×' + (+ratio.toFixed(3)) : null, 'رقم يختلف من طراز لآخر.');
    add('screen', 'hz', 'معدل التحديث', d.hz ? d.hz + ' Hz' : null, 'يُقاس بتوقيت رسم الإطارات. 90 و120 تميّز الأجهزة الأحدث.');
    add('screen', 'view', 'مساحة العرض الآن', window.innerWidth + ' × ' + window.innerHeight, 'يكشف حجم أشرطة النظام وهل الشاشة مقسومة.');
    add('screen', 'color', 'الألوان', screen.colorDepth + '-bit' + (media('(color-gamut: p3)') ? ' · P3 واسعة' : ' · sRGB') + (media('(dynamic-range: high)') ? ' · HDR' : ''), 'قدرات اللوحة تفرّق بين الشاشات.');
    add('screen', 'touch', 'نقاط اللمس', nav.maxTouchPoints, 'كم إصبعاً تلتقط الشاشة معاً.');
    add('screen', 'theme', 'المظهر', media('(prefers-color-scheme: dark)') ? 'داكن' : 'فاتح', 'تفضيل شخصي يُقرأ بلا إذن.');
    add('screen', 'motion', 'تقليل الحركة', media('(prefers-reduced-motion: reduce)') ? 'مفعّل' : 'غير مفعّل', 'إعداد من إعدادات سهولة الوصول.');
  }
  function power(add, d) {
    add('power', 'cores', 'أنوية المعالج', nav.hardwareConcurrency, 'عدد الأنوية التي يعلنها المتصفح.');
    add('power', 'memory', 'الذاكرة', nav.deviceMemory ? (nav.deviceMemory >= 8 ? '8 GB أو أكثر' : nav.deviceMemory + ' GB') : null, 'المتصفح يقرّب الرقم ويضع له حداً أعلى.');
    add('power', 'gpu', 'معالج الرسوميات', d.gl && d.gl.renderer, 'اسم الشريحة يكاد يكشف المعالج وفئة الهاتف.');
    add('power', 'texture', 'حدود الرسوميات', d.gl ? 'خامة ' + d.gl.texture + ' · ' + d.gl.extensions + ' إضافة' : null, 'تفاصيل دقيقة تختلف بين الشرائح وإصدارات التعريف.');
    var b = d.battery;
    add('power', 'battery', 'البطارية', b ? Math.round(b.level * 100) + '%' + (b.charging ? ' · تُشحن الآن' : ' · على البطارية') : null, 'المستوى وحالة الشحن يساعدان على ربط زياراتك القريبة ببعضها.');
    add('power', 'storage', 'المساحة المتاحة للموقع', d.storage && d.storage.quota ? gb(d.storage.quota) : null, 'ترتبط بحجم تخزين جهازك.');
    var mem = window.performance && performance.memory;
    add('power', 'heap', 'حد ذاكرة الصفحة', mem ? gb(mem.jsHeapSizeLimit) : null, 'سقف يحدده المتصفح حسب فئة الجهاز.');
  }
  function place(add, d) {
    var langs = (nav.languages || []).slice();
    var zone = Intl.DateTimeFormat().resolvedOptions().timeZone;
    add('place', 'language', 'لغتك الأولى', nav.language ? languageName(nav.language) + ' (' + nav.language + ')' : null, 'تحدد لغة الإعلانات وتلمّح إلى بلدك.');
    add('place', 'languages', 'كل لغاتك', langs.join('، '), 'ترتيب اللغات وحده يميّزك عن غيرك.');
    add('place', 'zone', 'المنطقة الزمنية', zone, 'تكشف بلدك أو مدينتك التقريبية حتى مع البروكسي.');
    add('place', 'zonename', 'اسم التوقيت', zoneName(zone), 'الاسم الذي يعرضه نظامك لهذا التوقيت.');
    add('place', 'clock', 'الساعة عندك', new Date().toLocaleTimeString('ar', { hour: '2-digit', minute: '2-digit' }), 'تكشف متى تكون مستيقظاً ومتصلاً.');
    add('place', 'numbers', 'تنسيق الأرقام والتاريخ', (1234.5).toLocaleString() + ' · ' + new Date(2026, 0, 31).toLocaleDateString(), 'عادات منطقتك في الكتابة.');
    add('place', 'geo', 'إذن الموقع الجغرافي', STATES[d.perm.geo], 'الموقع الدقيق لا يُقرأ إلا بإذنك، لكن حالة الإذن تُقرأ.');
  }
  function net(add, d) {
    var c = nav.connection;
    add('net', 'type', 'نوع الاتصال', c && c.type ? ({ wifi: 'Wi‑Fi', cellular: 'بيانات الهاتف', ethernet: 'سلكي', none: 'بلا اتصال' }[c.type] || c.type) : null, 'يفرّق بين البيت والشارع.');
    add('net', 'speed', 'سرعة الاتصال التقديرية', c && c.downlink ? c.downlink + ' Mbps · تأخير ' + c.rtt + ' ms' : null, 'تقدير يعطيه المتصفح لأي صفحة.');
    add('net', 'save', 'توفير البيانات', c ? (c.saveData ? 'مفعّل' : 'غير مفعّل') : null, 'إعداد من إعداداتك.');
    var local = (d.rtc || []).filter(function (x) { var p = x.split(' '); return p[7] === 'host' && !/\.local$/i.test(p[4] || ''); }).map(function (x) { return x.split(' ')[4]; });
    add('net', 'rtc', 'عنوانك المحلي عبر WebRTC', local.length ? local.join('، ') : null, 'ثغرة معروفة تكشف عنوانك داخل الشبكة. المحجوب هنا هو الوضع السليم.');
  }
  function sense(add, d) {
    var count = function (kindName) { return d.devices ? d.devices.filter(function (x) { return x.kind === kindName; }).length : null; };
    add('sense', 'cams', 'عدد الكاميرات', count('videoinput'), 'العدد يُقرأ دون فتح الكاميرا.');
    add('sense', 'mics', 'عدد المايكروفونات', count('audioinput'), 'العدد يُقرأ دون تسجيل أي صوت.');
    add('sense', 'camperm', 'إذن الكاميرا', STATES[d.perm.camera], 'هل سمحت لهذا الموقع سابقاً.');
    add('sense', 'micperm', 'إذن الميكروفون', STATES[d.perm.mic], 'هل سمحت لهذا الموقع سابقاً.');
    add('sense', 'noteperm', 'إذن الإشعارات', STATES[d.perm.note], 'هل يستطيع الموقع إزعاجك.');
    var m = d.motion;
    add('sense', 'tilt', 'حساس الحركة', m ? 'يقرأ الآن: ' + [m.x, m.y, m.z].map(function (v) { return (+v).toFixed(1); }).join(' / ') : null, 'يكشف هل الهاتف بيدك أم على الطاولة، بلا أي إذن.');
    var v = d.voices || [];
    add('sense', 'voices', 'أصوات النطق', v.length ? v.length + ' صوتاً' : null, 'قائمة الأصوات المثبّتة تختلف من جهاز لآخر.');
    var vid = document.createElement('video');
    var codecs = [['H.265', 'video/mp4; codecs="hvc1.1.6.L93.B0"'], ['AV1', 'video/mp4; codecs="av01.0.05M.08"'], ['VP9', 'video/webm; codecs="vp9"']]
      .filter(function (x) { return vid.canPlayType(x[1]); }).map(function (x) { return x[0]; });
    add('sense', 'codecs', 'صيغ الفيديو المدعومة', codecs.join('، '), 'تلمّح إلى جيل المعالج.');
    var apis = [['NFC', 'NDEFReader' in window], ['بلوتوث', !!nav.bluetooth], ['USB', !!nav.usb], ['اهتزاز', !!nav.vibrate], ['مشاركة', !!nav.share]]
      .filter(function (x) { return x[1]; }).map(function (x) { return x[0]; });
    add('sense', 'apis', 'منافذ متاحة للمواقع', apis.join('، '), 'وجود الواجهة أو غيابها يصنّف جهازك.');
  }
  function trace(add, d) {
    add('trace', 'canvas', 'بصمة الرسم', d.canvas, 'طريقة رسم جهازك للنص والألوان تترك توقيعاً يبقى بعد مسح الكوكيز.');
    add('trace', 'webgl', 'بصمة الرسوميات', d.gl && d.gl.id, 'توقيع من قدرات شريحة الرسوميات.');
    add('trace', 'audio', 'بصمة الصوت', d.audio, 'حساب صوتي صامت تختلف نتيجته قليلاً بين الأجهزة.');
    add('trace', 'fonts', 'الخطوط المكتشفة', d.fonts && d.fonts.length ? d.fonts.join('، ') : null, 'خطوط الشركة المصنّعة تكشف هويتها حتى لو أُخفي الطراز.');
    add('trace', 'cookies', 'الكوكيز', nav.cookieEnabled ? 'تعمل' : 'متوقفة', 'الوسيلة التقليدية لتذكّرك.');
    add('trace', 'gpc', 'طلب عدم التتبع', nav.globalPrivacyControl || nav.doNotTrack === '1' ? 'مُرسل' : 'غير مُرسل', 'طلب مهذّب، وأغلب المواقع تتجاهله.');
    add('trace', 'bot', 'علامة المتصفح الآلي', nav.webdriver ? 'ظاهرة' : 'غير ظاهرة', 'إن ظهرت عاملك الموقع كأنك برنامج.');
  }

  function adder(items) {
    return function (g, id, label, value, why) {
      var has = !(value === null || value === undefined || value === '');
      items.push({ g: g, id: id, label: label, value: has ? String(value) : null, why: why, st: has ? 'seen' : 'hidden' });
    };
  }

  function build(d) {
    var items = [];
    var add = adder(items);
    var c = context(d);
    device(add, c);
    screenRows(add, d);
    power(add, d);
    place(add, d);
    net(add, d);
    sense(add, d);
    trace(add, d);
    return { items: items, sys: c.sys, model: c.model, uaModel: c.uaModel, chModel: c.h.model || null, zone: Intl.DateTimeFormat().resolvedOptions().timeZone, kind: c.kind, hints: d.hints };
  }

  function clashes(x, d) {
    var out = [];
    function flag(ids, title, detail) { out.push({ ids: ids, title: title, detail: detail }); }
    var n = nav, ua = n.userAgent;
    var fromAgent = agentSystem(ua), fromPlatform = osFamily(n.platform);
    if (fromAgent && fromPlatform && fromAgent !== fromPlatform && !(fromAgent === 'iOS' && fromPlatform === 'macOS'))
      flag(['os'], 'نظامان مختلفان', 'سطر التعريف يقول ' + fromAgent + ' بينما المنصة تقول ' + fromPlatform + '.');
    var ch = n.userAgentData && n.userAgentData.platform ? osFamily(n.userAgentData.platform) : null;
    if (ch && fromAgent && ch !== fromAgent) flag(['os'], 'تلميحات المتصفح تخالف التعريف', 'التلميحات تقول ' + ch + ' والتعريف يقول ' + fromAgent + '.');
    if (fromAgent === 'Android' && n.maxTouchPoints === 0) flag(['touch'], 'هاتف بلا لمس', 'يقول إنه أندرويد ولا يملك أي نقطة لمس.');
    var g = (d.gl && d.gl.renderer) || '';
    if ((/Direct3D|D3D11/.test(g) && x.sys !== 'Windows') || (/Adreno|Mali|PowerVR/.test(g) && /Windows|macOS/.test(x.sys)) || (/Apple/.test(g) && /Windows|Android/.test(x.sys)))
      flag(['gpu'], 'معالج رسوميات لا يناسب النظام', g + ' لا يوجد عادة مع ' + x.sys + '.');
    if (x.uaModel && x.chModel && x.uaModel !== x.chModel) flag(['model'], 'طرازان مختلفان', 'التعريف يقول ' + x.uaModel + ' والتلميحات تقول ' + x.chModel + '.');
    if (x.chModel && /Windows|Linux|macOS/.test(x.sys)) flag(['model'], 'كمبيوتر له طراز هاتف', 'الحواسيب لا ترسل طرازاً.');
    var w = d.worker;
    if (w) {
      [['platform', n.platform, 'المنصة', 'arch'], ['agent', ua, 'سطر التعريف', 'agent'], ['cores', n.hardwareConcurrency, 'عدد الأنوية', 'cores'],
        ['memory', n.deviceMemory, 'الذاكرة', 'memory'], ['language', n.language, 'اللغة', 'language'], ['zone', x.zone, 'المنطقة الزمنية', 'zone']].forEach(function (p) {
        if (String(w[p[0]]) !== String(p[1])) flag([p[3]], p[2] + ': جوابان مختلفان', 'الصفحة تقرأ «' + p[1] + '» والعامل الخلفي (Worker) يقرأ «' + w[p[0]] + '».');
      });
    }
    if (n.languages && n.languages.length && n.languages[0] !== n.language) flag(['language', 'languages'], 'اللغة الأولى غير متطابقة', 'القائمة تبدأ بـ ' + n.languages[0] + ' واللغة المعلنة ' + n.language + '.');
    return out;
  }


  window.ZeroBuild = { build: build, clashes: clashes };
})();
