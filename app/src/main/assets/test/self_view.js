(function () {
  var U = window.Zero, esc = U.esc, app = document.getElementById('app'), S;
  function line(i) {
    var mark = i.st === 'clash' ? '✕ ' : '';
    return '<button class="line ' + i.st + '" aria-expanded="false"><span class="top"><span>' + mark + esc(i.label) + '</span><span class="dots"></span><span class="v">' +
      (i.value === null ? 'محجوب' : '<bdi>' + esc(i.value) + '</bdi>') + '</span></span><span class="why">' + i.why + '</span></button>';
  }
  function section(g) {
    var list = S.items.filter(function (i) { return i.g === g[0]; });
    var open = g[0] === 'device' || list.some(function (i) { return i.st === 'clash'; });
    return '<details class="sec"' + (open ? ' open' : '') + '><summary><h2><span>' + g[1] + '</span><span>' + list.filter(function (i) { return i.st !== 'hidden'; }).length + '</span></h2></summary>' + list.map(line).join('') + '<hr class="cut"></details>';
  }
  function refund() {
    if (!S.clashes.length) return '<div class="refund"><h2>الحساب مطابق</h2><p>لا توجد قيمة تناقض أخرى' + (S.tamperRan ? '، ولا آثار تعديل.' : '. فحص آثار التعديل لم يكتمل.') + '</p></div>';
    return '<div class="refund"><h2>خطأ في الحساب: ' + S.clashes.length + '</h2>' + S.clashes.map(function (c) {
      return '<p><b>' + esc(c.title) + '.</b> ' + esc(c.detail) + '</p>' + (c.raw ? '<details><summary>تفاصيل للمطوّر</summary>' + c.raw.map(esc).join('<br>') + '</details>' : '');
    }).join('') + '</div>';
  }
  function bars() {
    return '<div class="bars" aria-hidden="true">' + (S.fp.id + S.fp.id.split('').reverse().join('')).split('').map(function (ch) {
      var n = parseInt(ch, 16);
      return '<i style="width:' + (1 + (n & 3)) + 'px;margin-inline-end:' + (1 + (n >> 2)) + 'px"></i><i style="width:2px;margin-inline-end:2px"></i>';
    }).join('') + '</div>';
  }
  function draw() {
    app.innerHTML = '<div class="slot"></div><div class="roll"><div class="paper"><h1>0x00</h1><div class="meta">إيصال بما قرأه الموقع من جهازك<br><bdi>' + new Date().toLocaleString('en-GB') + '</bdi></div><hr class="cut">' +
      '<div class="meta">اضغط أي سطر لتعرف لماذا يهم</div>' + S.groups.map(section).join('') +
      '<div class="total"><span>المجموع المكشوف</span><b>' + S.seen + '</b></div><div class="meta">ومحجوب عن الموقع: ' + S.hidden + '</div>' + refund() + '<p class="meta">' + esc(U.memoryLine(S)) + '</p>' + bars() + '<div class="meta"><bdi>' + S.fp.id + '</bdi> · بصمة متصفحك</div></div></div>' +
      '<div class="act"><button data-act="again">اطبع من جديد</button></div>' + U.extras(S);
  }
  function run() { return U.scan().then(function (s) { S = s; draw(); document.body.setAttribute('data-done', '1'); }); }
  app.addEventListener('click', function (e) {
    var b = e.target.closest('button');
    if (!b) return;
    if (b.classList.contains('line')) b.setAttribute('aria-expanded', b.getAttribute('aria-expanded') !== 'true');
    if (b.dataset.act === 'again') { b.textContent = 'يطبع…'; scrollTo(0, 0); run(); }
  });
  run();
})();
