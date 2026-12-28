(function () {
  'use strict';
  var nav = navigator, U = window.Zero, K = window.ZeroKit, soon = K.soon, attempt = K.attempt;

  function yes(v) { return v ? 'متاح' : 'غير متاح'; }
  function mq(q) { return window.matchMedia(q).matches; }
  function pick(feature, options) {
    for (var i = 0; i < options.length; i++) if (mq('(' + feature + ': ' + options[i] + ')')) return options[i];
    return null;
  }
  function show(v) {
    if (v === null || v === undefined) return null;
    if (typeof v === 'boolean') return v ? 'true' : 'false';
    if (typeof v === 'number' || typeof v === 'string') return String(v);
    if (ArrayBuffer.isView(v) || Array.isArray(v)) return Array.prototype.map.call(v, function (x) { return typeof x === 'object' && x ? show(x) : String(x); }).join('، ');
    var out = [];
    for (var k in v) {
      var x = attempt(function () { return v[k]; });
      if (typeof x !== 'function' && typeof x !== 'object') out.push(k + '=' + x);
    }
    if (!out.length && typeof v.length === 'number') out.push('العدد ' + v.length);
    return out.join(' · ') || Object.prototype.toString.call(v).slice(8, -1);
  }

  function dump(add, group, prefix, object) {
    var seen = {};
    for (var p = object; p && p !== Object.prototype && p !== EventTarget.prototype; p = Object.getPrototypeOf(p)) {
      Object.getOwnPropertyNames(p).forEach(function (k) {
        if (seen[k] || k === 'constructor') return;
        seen[k] = true;
        var v = attempt(function () { return object[k]; });
        if (typeof v === 'function' || /^on/.test(k)) return;
        add(group, prefix + k, prefix + k, show(v), '');
      });
    }
  }

  function css(add) {
    [['عمق اللون', 'color', ['8', '10', '12']], ['المؤشر الأساسي', 'pointer', ['coarse', 'fine', 'none']], ['كل المؤشرات', 'any-pointer', ['fine', 'coarse', 'none']],
      ['التمرير فوق العناصر', 'hover', ['hover', 'none']], ['الاتجاه', 'orientation', ['portrait', 'landscape']], ['طريقة العرض', 'display-mode', ['browser', 'standalone', 'fullscreen', 'minimal-ui']],
      ['المظهر المفضل', 'prefers-color-scheme', ['dark', 'light']], ['التباين المفضل', 'prefers-contrast', ['more', 'less', 'custom', 'no-preference']],
      ['تقليل الشفافية', 'prefers-reduced-transparency', ['reduce', 'no-preference']], ['تقليل البيانات', 'prefers-reduced-data', ['reduce', 'no-preference']],
      ['ألوان مفروضة', 'forced-colors', ['active', 'none']], ['ألوان معكوسة', 'inverted-colors', ['inverted', 'none']], ['نطاق الألوان', 'color-gamut', ['rec2020', 'p3', 'srgb']],
      ['المدى الديناميكي', 'dynamic-range', ['high', 'standard']], ['سرعة تحديث العرض', 'update', ['fast', 'slow', 'none']]].forEach(function (f) {
      add('css', 'css-' + f[1], f[0], pick(f[1], f[2]), 'تفضيل أو قدرة يقرؤها أي موقع من CSS، حتى دون برمجة.');
    });
    var probe = document.createElement('div');
    probe.style.cssText = 'position:fixed;visibility:hidden;padding:env(safe-area-inset-top) env(safe-area-inset-right) env(safe-area-inset-bottom) env(safe-area-inset-left);font-size:medium';
    document.body.appendChild(probe);
    var st = getComputedStyle(probe);
    add('css', 'safe', 'حواف النوتش', [st.paddingTop, st.paddingRight, st.paddingBottom, st.paddingLeft].join(' / '), 'تكشف شكل الشاشة وفتحة الكاميرا.');
    add('css', 'font-size', 'حجم الخط الافتراضي', st.fontSize, 'يكشف تكبير الخط في إعدادات هاتفك.');
    var sys = ['-apple-system', 'system-ui'].map(function (f) { probe.style.font = '16px ' + f; return getComputedStyle(probe).fontFamily; });
    add('css', 'sysfont', 'خط النظام', sys[1], 'خط واجهة جهازك.');
    probe.style.cssText = 'position:absolute;width:100px;height:100px;overflow:scroll;visibility:hidden';
    add('css', 'scrollbar', 'عرض شريط التمرير', (probe.offsetWidth - probe.clientWidth) + ' px', 'يميّز الحاسوب عن الهاتف.');
    probe.remove();
  }

  function graphics(add) {
    ['webgl', 'webgl2'].forEach(function (kind) {
      var g = attempt(function () { return document.createElement('canvas').getContext(kind); });
      add('gfx', kind, kind === 'webgl' ? 'WebGL 1' : 'WebGL 2', yes(g), 'واجهة الرسوميات ثلاثية الأبعاد.');
      if (!g) return;
      var names = ['VENDOR', 'RENDERER', 'VERSION', 'SHADING_LANGUAGE_VERSION', 'MAX_TEXTURE_SIZE', 'MAX_CUBE_MAP_TEXTURE_SIZE', 'MAX_RENDERBUFFER_SIZE', 'MAX_VIEWPORT_DIMS',
        'MAX_VERTEX_ATTRIBS', 'MAX_VERTEX_UNIFORM_VECTORS', 'MAX_FRAGMENT_UNIFORM_VECTORS', 'MAX_VARYING_VECTORS', 'MAX_TEXTURE_IMAGE_UNITS', 'MAX_VERTEX_TEXTURE_IMAGE_UNITS',
        'MAX_COMBINED_TEXTURE_IMAGE_UNITS', 'ALIASED_LINE_WIDTH_RANGE', 'ALIASED_POINT_SIZE_RANGE', 'RED_BITS', 'DEPTH_BITS', 'STENCIL_BITS', 'SAMPLES'];
      if (kind === 'webgl2') names = ['MAX_3D_TEXTURE_SIZE', 'MAX_ARRAY_TEXTURE_LAYERS', 'MAX_COLOR_ATTACHMENTS', 'MAX_DRAW_BUFFERS', 'MAX_SAMPLES', 'MAX_UNIFORM_BLOCK_SIZE', 'MAX_ELEMENTS_VERTICES', 'MAX_ELEMENTS_INDICES'];
      names.forEach(function (n) { add('gfx', kind + n, n, show(g.getParameter(g[n])), ''); });
      var x = g.getExtension('WEBGL_debug_renderer_info');
      if (x && kind === 'webgl') add('gfx', 'gpuVendor', 'مصنّع معالج الرسوميات', g.getParameter(x.UNMASKED_VENDOR_WEBGL), 'اسم الشركة المصنّعة للشريحة.');
      var an = g.getExtension('EXT_texture_filter_anisotropic');
      if (an) add('gfx', kind + 'aniso', 'Max anisotropy', g.getParameter(an.MAX_TEXTURE_MAX_ANISOTROPY_EXT), '');
      ['VERTEX_SHADER', 'FRAGMENT_SHADER'].forEach(function (s) {
        var f = g.getShaderPrecisionFormat(g[s], g.HIGH_FLOAT);
        add('gfx', kind + s, s + ' precision', f ? f.rangeMin + '/' + f.rangeMax + '/' + f.precision : null, '');
      });
      add('gfx', kind + 'ext', 'إضافات ' + (kind === 'webgl' ? 'WebGL 1' : 'WebGL 2'), show(g.getSupportedExtensions()), 'القائمة كاملة تختلف بين الشرائح.');
    });
  }

  function webgpu(add) {
    return soon(nav.gpu && nav.gpu.requestAdapter()).then(function (a) {
      add('gfx', 'webgpu', 'WebGPU', yes(a), 'واجهة رسوميات أحدث تعطي اسم معمارية الشريحة.');
      if (!a) return;
      var i = a.info || {};
      ['vendor', 'architecture', 'device', 'description'].forEach(function (k) { add('gfx', 'gpu-' + k, 'WebGPU ' + k, i[k], ''); });
      add('gfx', 'gpu-features', 'WebGPU features', Array.from(a.features).join('، '), '');
      dump(add, 'gfx', 'limit.', a.limits);
    });
  }

  function media(add) {
    var v = document.createElement('video'), au = document.createElement('audio');
    [['H.264', 'video/mp4; codecs="avc1.42E01E"'], ['H.265', 'video/mp4; codecs="hvc1.1.6.L93.B0"'], ['VP8', 'video/webm; codecs="vp8"'], ['VP9', 'video/webm; codecs="vp9"'],
      ['AV1', 'video/mp4; codecs="av01.0.05M.08"'], ['Dolby Vision', 'video/mp4; codecs="dvh1.05.06"'], ['HLS', 'application/vnd.apple.mpegurl'], ['MKV', 'video/x-matroska']].forEach(function (c) {
      add('media', 'v-' + c[0], 'فيديو ' + c[0], v.canPlayType(c[1]) || 'no', '');
    });
    [['AAC', 'audio/mp4; codecs="mp4a.40.2"'], ['MP3', 'audio/mpeg'], ['Opus', 'audio/ogg; codecs="opus"'], ['FLAC', 'audio/flac'], ['WAV', 'audio/wav'], ['AC-3 Dolby', 'audio/mp4; codecs="ac-3"'], ['E-AC-3', 'audio/mp4; codecs="ec-3"']].forEach(function (c) {
      add('media', 'a-' + c[0], 'صوت ' + c[0], au.canPlayType(c[1]) || 'no', '');
    });
    var MR = window.MediaRecorder;
    add('media', 'recorder', 'صيغ التسجيل', MR ? ['audio/webm', 'audio/mp4', 'audio/ogg', 'video/webm;codecs=vp9', 'video/webm;codecs=h264', 'video/mp4'].filter(function (t) { return MR.isTypeSupported(t); }).join('، ') : null, 'ما يستطيع جهازك تسجيله.');
    var AC = window.AudioContext || window.webkitAudioContext;
    var ac = AC && attempt(function () { return new AC(); });
    if (ac) {
      add('media', 'rate', 'معدل عينات الصوت', ac.sampleRate + ' Hz', 'صفة من عتاد الصوت.');
      add('media', 'latency', 'تأخير الصوت', [ac.baseLatency, ac.outputLatency].map(function (x) { return x === undefined ? '—' : (+x).toFixed(4); }).join(' / ') + ' s', 'يختلف مع السماعة والبلوتوث.');
      add('media', 'channels', 'قنوات الإخراج', ac.destination.maxChannelCount, '');
      attempt(function () { ac.close(); });
    }
    var md = nav.mediaDevices;
    add('media', 'constraints', 'خصائص الكاميرا والميكروفون المدعومة', md && md.getSupportedConstraints ? Object.keys(md.getSupportedConstraints()).join('، ') : null, '');
    ['audio', 'video'].forEach(function (k) {
      var caps = attempt(function () { return window.RTCRtpSender.getCapabilities(k); });
      add('media', 'rtc-' + k, 'ترميزات المكالمات (' + (k === 'audio' ? 'صوت' : 'فيديو') + ')', caps ? caps.codecs.map(function (c) { return c.mimeType.split('/')[1]; }).filter(function (x, i, a) { return a.indexOf(x) === i; }).join('، ') : null, '');
    });
    var drm = [['Widevine', 'com.widevine.alpha'], ['PlayReady', 'com.microsoft.playready'], ['ClearKey', 'org.w3.clearkey'], ['FairPlay', 'com.apple.fps']];
    var voices = window.speechSynthesis ? window.speechSynthesis.getVoices() : [];
    add('media', 'voicelist', 'أسماء أصوات النطق', voices.map(function (x) { return x.name + ' [' + x.lang + ']'; }).join('، '), 'القائمة تكشف لغات ثبّتّها على جهازك.');
    return Promise.all(drm.map(function (d) {
      var cfg = [{ initDataTypes: ['cenc'], videoCapabilities: [{ contentType: 'video/mp4; codecs="avc1.42E01E"' }] }];
      return soon(nav.requestMediaKeySystemAccess && nav.requestMediaKeySystemAccess(d[1], cfg), 900).then(function (a) { add('media', 'drm-' + d[0], 'حماية المحتوى ' + d[0], yes(a), 'أنظمة DRM تميّز نوع الجهاز.'); });
    }));
  }

  function permissions(add) {
    var names = [['geolocation', 'الموقع'], ['notifications', 'الإشعارات'], ['camera', 'الكاميرا'], ['microphone', 'المايكروفون'], ['clipboard-read', 'قراءة الحافظة'], ['clipboard-write', 'الكتابة في الحافظة'],
      ['accelerometer', 'مقياس التسارع'], ['gyroscope', 'الجيروسكوب'], ['magnetometer', 'البوصلة'], ['ambient-light-sensor', 'حساس الإضاءة'], ['midi', 'أجهزة MIDI'], ['background-sync', 'المزامنة في الخلفية'],
      ['persistent-storage', 'التخزين الدائم'], ['payment-handler', 'الدفع'], ['screen-wake-lock', 'إبقاء الشاشة'], ['idle-detection', 'كشف الخمول'], ['local-fonts', 'خطوط الجهاز'], ['window-management', 'إدارة النوافذ'],
      ['storage-access', 'الوصول للكوكيز'], ['nfc', 'NFC']];
    var labels = { granted: 'مسموح', denied: 'مرفوض', prompt: 'يسأل أولاً' };
    return Promise.all(names.map(function (n) {
      return soon(nav.permissions && attempt(function () { return nav.permissions.query({ name: n[0] }); }), 900).then(function (s) { add('perm', 'p-' + n[0], 'إذن ' + n[1], s ? labels[s.state] : null, ''); });
    }));
  }

  function adBlock() {
    var bait = document.createElement('div');
    bait.className = 'adsbox ad-banner ad-unit';
    bait.style.cssText = 'position:absolute;left:-999px;height:10px';
    bait.innerHTML = '&nbsp;';
    document.body.appendChild(bait);
    return new Promise(function (r) {
      setTimeout(function () { var hit = bait.offsetHeight === 0; bait.remove(); r(hit); }, 120);
    });
  }

  function visit(add) {
    var t = performance.getEntriesByType ? performance.getEntriesByType('navigation')[0] : null;
    add('store', 'url', 'عنوان هذه الصفحة', location.href, '');
    add('store', 'referrer', 'من أين جئت', document.referrer, 'الصفحة التي أرسلتك إلى هنا.');
    add('store', 'history', 'طول سجل التبويب', history.length, 'كم صفحة فتحت في هذا التبويب.');
    add('store', 'navtype', 'طريقة الفتح', t && t.type, 'رابط، تحديث، أو رجوع.');
    add('store', 'load', 'زمن تحميل الصفحة', t ? Math.round(t.duration) + ' ms' : null, '');
    add('store', 'proto', 'بروتوكول الاتصال', t && t.nextHopProtocol, '');
    add('store', 'secure', 'سياق آمن', yes(window.isSecureContext), '');
    add('store', 'framed', 'داخل إطار', window.top !== window ? 'نعم' : 'لا', '');
    add('store', 'cookie-value', 'الكوكيز المحفوظة لهذه الصفحة', attempt(function () { return document.cookie || 'لا شيء'; }), '');
    [['localStorage', 'التخزين المحلي'], ['sessionStorage', 'تخزين الجلسة'], ['indexedDB', 'قاعدة البيانات'], ['caches', 'ذاكرة الملفات']].forEach(function (s) {
      add('store', s[0], s[1], yes(attempt(function () { return window[s[0]]; })), 'أماكن يحفظ فيها الموقع ما يتعرّف به عليك لاحقاً.');
    });
    add('store', 'sw', 'العمل في الخلفية (Service Worker)', yes(nav.serviceWorker), '');
    return Promise.all([soon(nav.storage && nav.storage.estimate && nav.storage.estimate()), soon(nav.storage && nav.storage.persisted && nav.storage.persisted())]).then(function (r) {
      add('store', 'usage', 'المستخدم من التخزين', r[0] ? r[0].usage + ' bytes' : null, '');
      add('store', 'persisted', 'تخزين لا يُمسح تلقائياً', r[1] === null ? null : r[1] ? 'نعم' : 'لا', '');
    });
  }

  function abilities(add) {
    var w = window;
    [['بصمة أو قفل وجه (WebAuthn)', w.PublicKeyCredential], ['الدفع من المتصفح', w.PaymentRequest], ['اختيار جهات الاتصال', nav.contacts], ['بلوتوث', nav.bluetooth], ['USB', nav.usb], ['منفذ تسلسلي', nav.serial],
      ['أجهزة HID', nav.hid], ['NFC', w.NDEFReader], ['يد تحكم', nav.getGamepads], ['واقع افتراضي', nav.xr], ['اهتزاز', nav.vibrate], ['مشاركة', nav.share], ['حافظة', nav.clipboard], ['إشعارات', w.Notification],
      ['رسائل الدفع', w.PushManager], ['تعرّف على الكلام', w.SpeechRecognition || w.webkitSpeechRecognition], ['تصوير الشاشة', nav.mediaDevices && nav.mediaDevices.getDisplayMedia], ['اختيار ملفات', w.showOpenFilePicker],
      ['قفل اتجاه الشاشة', screen.orientation && screen.orientation.lock], ['إبقاء الشاشة مضاءة', nav.wakeLock], ['شارة التطبيق', nav.setAppBadge], ['صورة داخل صورة', document.pictureInPictureEnabled],
      ['قراءة رموز QR', w.BarcodeDetector], ['كشف الوجوه', w.FaceDetector], ['قطارة الألوان', w.EyeDropper], ['WebAssembly', w.WebAssembly], ['SharedArrayBuffer', w.SharedArrayBuffer], ['WebTransport', w.WebTransport],
      ['تطبيقات مثبتة ذات صلة', nav.getInstalledRelatedApps], ['لوحة المفاتيح الافتراضية', nav.virtualKeyboard], ['مقياس إضاءة', w.AmbientLightSensor], ['مقياس تسارع', w.Accelerometer]].forEach(function (a, i) {
      add('api', 'api-' + i, a[0], yes(a[1]), '');
    });
    var P = w.PublicKeyCredential;
    return Promise.all([soon(P && P.isUserVerifyingPlatformAuthenticatorAvailable && P.isUserVerifyingPlatformAuthenticatorAvailable()),
      soon(nav.getInstalledRelatedApps && nav.getInstalledRelatedApps()), soon(nav.keyboard && nav.keyboard.getLayoutMap && nav.keyboard.getLayoutMap(), 700), adBlock()]).then(function (r) {
      add('api', 'biometric', 'في جهازك قفل ببصمة أو وجه', r[0] === null ? null : r[0] ? 'نعم' : 'لا', 'يعرف الموقع أن جهازك محمي حيوياً.');
      add('api', 'related', 'تطبيقات الموقع المثبتة', r[1] ? r[1].map(function (x) { return x.id; }).join('، ') || 'لا شيء' : null, '');
      add('api', 'keys', 'تخطيط لوحة المفاتيح', r[2] ? Array.from(r[2].values()).join('') : null, '');
      add('api', 'adblock', 'مانع إعلانات', r[3] ? 'مكتشف' : 'غير مكتشف', 'المواقع تجرّب إخفاء إعلان وهمي.');
    });
  }

  function locale(add) {
    var d = new Intl.DateTimeFormat().resolvedOptions(), n = new Intl.NumberFormat().resolvedOptions();
    var now = new Date();
    var L = attempt(function () { return new Intl.Locale(nav.language); });
    var week = L && (L.weekInfo || (L.getWeekInfo && L.getWeekInfo()));
    var days = ['الاثنين', 'الثلاثاء', 'الأربعاء', 'الخميس', 'الجمعة', 'السبت', 'الأحد'];
    [['locale', 'لغة التنسيق', d.locale], ['calendar', 'التقويم', d.calendar], ['digits', 'نظام الأرقام', n.numberingSystem], ['offset', 'فرق التوقيت بالدقائق', now.getTimezoneOffset()],
      ['dst', 'توقيت صيفي', new Date(now.getFullYear(), 0, 1).getTimezoneOffset() === new Date(now.getFullYear(), 6, 1).getTimezoneOffset() ? 'لا يتغير' : 'يتغير صيفاً وشتاءً'],
      ['datestr', 'التاريخ كما يكتبه نظامك', now.toString()], ['firstday', 'أول أيام الأسبوع', week ? days[week.firstDay - 1] : null], ['weekend', 'العطلة', week ? week.weekend.map(function (x) { return days[x - 1]; }).join('، ') : null],
      ['hourcycle', 'نظام الساعة', attempt(function () { return new Intl.DateTimeFormat(undefined, { hour: 'numeric' }).resolvedOptions().hourCycle; })],
      ['region', 'رمز بلدك من اللغة', L && L.maximize().region]].forEach(function (x) { add('place', x[0], x[1], x[2], ''); });
  }

  function extra(add, d) {
    var u = nav.userAgentData, h = d.hints || {};
    add('device', 'uaPlatform', 'منصة التلميحات', u && u.platform, '');
    add('device', 'uaMobile', 'يعلن أنه محمول', u ? (u.mobile ? 'نعم' : 'لا') : null, '');
    add('device', 'platform', 'المنصة', nav.platform, '');
    add('device', 'vendor', 'صانع المتصفح', nav.vendor, '');
    add('device', 'platformVersion', 'إصدار المنصة الدقيق', h.platformVersion, '');
    add('device', 'brands', 'قائمة العلامات', (h.fullVersionList || (u && u.brands) || []).map(function (b) { return b.brand + ' ' + b.version; }).join('، '), '');
    add('device', 'formFactors', 'شكل الجهاز', show(h.formFactors), '');
    add('screen', 'avail', 'المساحة المتاحة', screen.availWidth + ' × ' + screen.availHeight, '');
    add('screen', 'outer', 'مقاس النافذة الخارجي', window.outerWidth + ' × ' + window.outerHeight, '');
    add('screen', 'pos', 'موضع النافذة', window.screenX + ' , ' + window.screenY, '');
    add('screen', 'orient', 'وضعية الشاشة', screen.orientation ? screen.orientation.type + ' · ' + screen.orientation.angle + '°' : null, '');
    add('screen', 'zoom', 'مقدار التكبير', window.visualViewport ? '×' + window.visualViewport.scale.toFixed(2) : null, '');
    add('screen', 'coarse', 'مؤشر خشن (إصبع)', mq('(pointer: coarse)') ? 'نعم' : 'لا', '');
    add('screen', 'touchEvents', 'أحداث اللمس', 'ontouchstart' in window ? 'مدعومة' : 'غير مدعومة', '');
    var b = d.battery;
    add('power', 'chargeTime', 'وقت اكتمال الشحن', b && isFinite(b.chargingTime) ? Math.round(b.chargingTime / 60) + ' دقيقة' : null, '');
    add('power', 'drainTime', 'الوقت حتى تفرغ', b && isFinite(b.dischargingTime) ? Math.round(b.dischargingTime / 60) + ' دقيقة' : null, '');
    var math = [Math.tan(-1e300), Math.acos(0.123), Math.cosh(10), Math.expm1(1), Math.sinh(1)].join(',');
    add('trace', 'math', 'بصمة الحساب', math, 'فروق صغيرة بين المعالجات والمحركات.');
    (d.rtc || []).forEach(function (c, i) { add('net', 'cand' + i, 'مرشّح WebRTC ' + (i + 1), c, ''); });
    add('net', 'online', 'متصل الآن', nav.onLine ? 'نعم' : 'لا', '');
    (d.devices || []).forEach(function (x, i) { add('sense', 'dev' + i, 'جهاز وسائط ' + (i + 1), x.kind + (x.label ? ' · ' + x.label : ' · الاسم مخفي حتى تأذن'), ''); });
    var w = d.worker;
    if (w) Object.keys(w).forEach(function (k) { add('worker', 'w-' + k, k, show(w[k]), ''); });
    else add('worker', 'w-none', 'العامل الخلفي', null, 'لم يعمل أو حُجب.');
  }

  function lies(add, t) {
    if (!t) return add('lies', 'lie-none', 'فحص آثار التعديل', null, 'لم يكتمل.');
    t.rows.forEach(function (r, i) { add('lies', 'lie' + i, r[0], r[1] === 'ok' ? 'سليم' : r[1], ''); });
  }

  function collect(add, d, t) {
    extra(add, d);
    css(add);
    graphics(add);
    locale(add);
    dump(add, 'nav', 'navigator.', nav);
    dump(add, 'win', 'screen.', screen);
    ['innerWidth', 'innerHeight', 'outerWidth', 'outerHeight', 'devicePixelRatio', 'scrollX', 'scrollY', 'name', 'origin', 'crossOriginIsolated'].forEach(function (k) { add('win', 'window.' + k, 'window.' + k, show(window[k]), ''); });
    add('win', 'window.keys', 'عدد خصائص window', Object.getOwnPropertyNames(window).length, 'يختلف بين المتصفحات والإصدارات.');
    add('win', 'css-count', 'عدد خصائص CSS المدعومة', Object.keys(document.documentElement.style).length || getComputedStyle(document.body).length, '');
    lies(add, t);
    return Promise.all([webgpu(add), media(add), permissions(add), visit(add), abilities(add)]);
  }

  U.deep = {
    collect: collect,
    groups: [['css', 'تفضيلات العرض'], ['gfx', 'الرسوميات بالتفصيل'], ['media', 'ترميزات الصوت والفيديو'], ['perm', 'الأذونات'], ['store', 'التخزين وهذه الزيارة'],
      ['api', 'قدرات جهازك'], ['nav', 'كل خصائص navigator'], ['win', 'الشاشة والنافذة (خام)'], ['worker', 'العامل الخلفي Worker'], ['lies', 'كشف الكذب']]
  };
})();
