(function () {
  'use strict';
  var U = window.Zero, esc = U.esc;
  var live = { start: Date.now(), taps: 0, last: '—', scroll: 0, hidden: 0, keys: [], text: '', pasted: 0, tilt: '—' };
  var server = { state: 'idle', rows: [], alerts: [] };
  var scanned = null;

  function dl(rows) { return '<dl>' + rows.map(function (r) { return '<div><dt>' + esc(r[0]) + '</dt><dd>' + esc(r[1]) + '</dd></div>'; }).join('') + '</dl>'; }

  function behaviour() {
    var gaps = live.keys.slice(1).map(function (k, i) { return k.t - live.keys[i].t; }).filter(function (g) { return g < 3000; });
    var avg = gaps.length ? Math.round(gaps.reduce(function (a, b) { return a + b; }, 0) / gaps.length) + ' ms' : '—';
    return dl([['وقتك على الصفحة', Math.round((Date.now() - live.start) / 1000) + ' ثانية'], ['عدد لمساتك', live.taps], ['آخر لمسة (المكان · حجم الإصبع · الضغط)', live.last],
      ['أبعد ما وصلت بالتمرير', live.scroll + '%'], ['كم مرة غادرت الصفحة', live.hidden], ['ميلان هاتفك الآن', live.tilt], ['إيقاع كتابتك', avg], ['مرات اللصق', live.pasted]]);
  }

  function typed() {
    if (!live.keys.length) return '';
    return '<p>وصل إلى الصفحة قبل أي إرسال، وفيه ما مسحته:</p><p class="alert">' + esc(live.keys.map(function (k) { return k.k; }).join(' ')) + '</p>';
  }

  function serverBox() {
    var head = '<h2>ما يعرفه الخادم عنك</h2>';
    if (server.state === 'idle') return head + '<p>عنوانك ومدينتك وشركة اتصالك وترويسات طلبك لا يقرؤها إلا خادم. الزر يتصل بـ ipwho.is وhttpbin.org وtls.peet.ws وخادم STUN من Google، وتصلهم هذه البيانات.</p><button data-x="server">اسأل الخوادم عنّي</button>';
    if (server.state === 'busy') return head + '<p>ننتظر الردود…</p>';
    return head + server.alerts.map(function (a) { return '<p class="alert">' + esc(a) + '</p>'; }).join('') + dl(server.rows) + '<button data-x="server">أعد السؤال</button>';
  }

  function html(s) {
    scanned = s;
    return '<section class="x" id="x-server">' + serverBox() + '</section>' +
      '<section class="x"><h2>سلوكك كما يراقَب الآن</h2><div id="x-live">' + behaviour() + '</div><p>اكتب أي شيء هنا، ولا يوجد زر إرسال:</p><textarea id="x-type" rows="2">' + esc(live.text) + '</textarea><div id="x-typed">' + typed() + '</div></section>' +
      '<section class="x"><h2>ابحث في كل ما جمعناه</h2><input id="x-find" placeholder="مثلاً: بطارية، gpu، إذن"><div id="x-found"></div><button data-x="copy">انسخ التقرير كاملاً</button></section>' +
      '<section class="x"><h2>ما لا تستطيع صفحة ويب قراءته</h2><p>اسمك ورقم هاتفك وبريدك، جهات الاتصال والصور والملفات، رقم IMEI والرقم التسلسلي وعنوان MAC، قائمة تطبيقاتك، ورسائلك. هذه لا تصل لموقع إلا إن كتبتها أو اخترتها أو سجّلت دخولك بحسابك.</p></section>';
  }

  function paint(id, content) { var el = document.getElementById(id); if (el) el.innerHTML = content; }

  function stun() {
    return new Promise(function (resolve) {
      var found = [], pc;
      function end() { try { pc.close(); } catch (e) {} resolve(found); }
      try {
        pc = new RTCPeerConnection({ iceServers: [{ urls: 'stun:stun.l.google.com:19302' }] });
        pc.createDataChannel('x');
        pc.onicecandidate = function (e) {
          if (!e.candidate) return end();
          var p = e.candidate.candidate.split(' ');
          if (p[7] === 'srflx' && found.indexOf(p[4]) < 0) found.push(p[4]);
        };
        pc.createOffer().then(function (o) { return pc.setLocalDescription(o); }).catch(end);
        setTimeout(end, 3000);
      } catch (e) { resolve([]); }
    });
  }

  function json(url) {
    var c = new AbortController();
    setTimeout(function () { c.abort(); }, 7000);
    return fetch(url, { cache: 'no-store', signal: c.signal }).then(function (r) { return r.json(); }).catch(function () { return null; });
  }

  function answer(r) {
    var ip = r[0] && r[0].success !== false ? r[0] : null, head = r[1] && r[1].headers, tls = r[2], real = r[3];
    var rows = [], alerts = [];
    function row(k, v) { if (v !== undefined && v !== null && v !== '') rows.push([k, String(v)]); }
    if (ip) {
      var c = ip.connection || {}, z = ip.timezone || {};
      [['عنوانك العام', ip.ip], ['نوع العنوان', ip.type], ['القارة', ip.continent], ['البلد', ip.country], ['المنطقة', ip.region], ['المدينة', ip.city], ['الرمز البريدي', ip.postal],
        ['الإحداثيات التقريبية', ip.latitude === undefined ? null : ip.latitude + ' , ' + ip.longitude], ['شركة الاتصال', c.isp], ['المؤسسة', c.org], ['رقم الشبكة ASN', c.asn], ['نطاق الشركة', c.domain], ['توقيت العنوان', z.id]]
        .forEach(function (x) { row(x[0], x[1]); });
      if (z.id && z.id !== Intl.DateTimeFormat().resolvedOptions().timeZone) alerts.push('توقيت جهازك لا يطابق مكان عنوانك (' + z.id + '). هذه أشهر علامة على البروكسي.');
    } else row('عنوانك ومكانك', 'تعذّر الوصول إلى ipwho.is');
    (real || []).forEach(function (a) {
      row('عنوانك عبر WebRTC', a);
      if (ip && a !== ip.ip && a.indexOf(':') === String(ip.ip).indexOf(':')) alerts.push('WebRTC يكشف عنواناً آخر غير الذي يراه الموقع: ' + a);
    });
    if (head) {
      Object.keys(head).forEach(function (k) { row(k, head[k]); });
      window.MxLies.compare(head).issues.forEach(function (t) { alerts.push('ترويسات الطلب تخالف الصفحة: ' + t); });
    } else row('ترويسات الطلب', 'تعذّر الوصول إلى httpbin.org');
    if (tls && tls.tls) {
      row('إصدار HTTP', tls.http_version);
      row('بصمة التشفير JA4', tls.tls.ja4);
      row('بصمة التشفير JA3', tls.tls.ja3_hash);
      row('بصمة HTTP/2', tls.http2 && tls.http2.akamai_fingerprint_hash);
    } else row('بصمة التشفير TLS', 'تعذّر الوصول إلى tls.peet.ws');
    server = { state: 'done', rows: rows, alerts: alerts };
    paint('x-server', serverBox());
  }

  function report() {
    var lines = scanned.items.map(function (i) { return i.label + ': ' + (i.value === null ? 'محجوب' : i.value); });
    return lines.concat(server.rows.map(function (r) { return r[0] + ': ' + r[1]; })).join('\n');
  }

  document.addEventListener('click', function (e) {
    var b = e.target.closest('[data-x]');
    if (!b) return;
    if (b.dataset.x === 'server') {
      server = { state: 'busy', rows: [], alerts: [] };
      paint('x-server', serverBox());
      Promise.all([json('https://ipwho.is/'), json('https://httpbin.org/headers'), json('https://tls.peet.ws/api/all'), stun()]).then(answer);
    }
    if (b.dataset.x === 'copy') {
      Promise.resolve().then(function () { return navigator.clipboard.writeText(report()); }).then(function () { b.textContent = 'نُسخ التقرير'; }, function () { b.textContent = 'المتصفح منع النسخ'; });
    }
  });

  document.addEventListener('input', function (e) {
    if (e.target.id === 'x-type') {
      var v = e.target.value;
      var key = v.length < live.text.length ? '⌫' : v.slice(-1) === ' ' ? '␣' : (e.data || v.slice(-1));
      live.keys.push({ k: key, t: e.timeStamp });
      live.text = v;
      paint('x-typed', typed());
    }
    if (e.target.id === 'x-find') {
      var q = e.target.value.trim().toLowerCase();
      var hit = q ? scanned.items.filter(function (i) { return (i.label + ' ' + i.value).toLowerCase().indexOf(q) >= 0; }) : [];
      paint('x-found', q ? '<p>النتائج: ' + hit.length + '</p>' + dl(hit.slice(0, 40).map(function (i) { return [i.label, i.value === null ? 'محجوب' : i.value]; })) : '');
    }
  });
  document.addEventListener('paste', function () { live.pasted++; });
  document.addEventListener('pointerdown', function (e) {
    live.taps++;
    live.last = Math.round(e.clientX) + ',' + Math.round(e.clientY) + ' · ' + Math.round(e.width) + '×' + Math.round(e.height) + ' · ' + (+e.pressure).toFixed(2) + ' · ' + e.pointerType;
  });
  window.addEventListener('scroll', function () {
    var room = document.documentElement.scrollHeight - innerHeight;
    if (room > 0) live.scroll = Math.max(live.scroll, Math.min(100, Math.round(scrollY / room * 100)));
  }, { passive: true });
  document.addEventListener('visibilitychange', function () { if (document.hidden) live.hidden++; });
  window.addEventListener('deviceorientation', function (e) { if (e.beta !== null) live.tilt = [e.alpha, e.beta, e.gamma].map(function (v) { return Math.round(v); }).join(' / ') + '°'; });
  setInterval(function () { paint('x-live', behaviour()); }, 1000);

  U.extras = html;
})();
