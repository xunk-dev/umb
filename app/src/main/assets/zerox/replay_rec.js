(function () {
  var R = window.__mxr;
  var S = R && R.sel;
  if (!S) return;

  var MAX_STEPS = 1000;
  var MAX_NET = 200;
  var TYPED = /^(input|textarea)$/i;
  var SKIP_TYPES = /^(checkbox|radio|file|button|submit|reset|image|hidden)$/i;
  var CHANGE_TYPES = /^(range|date|time|datetime-local|month|week|color)$/i;
  var KEYS = { Enter: 1, Tab: 1, Escape: 1, ArrowUp: 1, ArrowDown: 1, ArrowLeft: 1, ArrowRight: 1, PageUp: 1, PageDown: 1, Home: 1, End: 1 };
  var CLICK_UP = 'a,button,[role="button"],[role="link"],[role="tab"],[role="menuitem"],[onclick],label,summary,select,input,[tabindex]';
  var rec = { on: false, last: 0, count: 0, pend: null, scroll: null, ptr: null, gesture: 0, prev: null, secret: null, timer: 0, wrapped: null };

  function emit(step, at) {
    var time = at == null ? R.now() : at;
    step.d = Math.min(60000, Math.max(0, Math.round(time - rec.last)));
    rec.last = time;
    rec.count++;
    R.send({ t: 'step', s: step });
    if (rec.count >= MAX_STEPS) stop();
  }

  function flush() {
    var p = rec.pend;
    if (p) {
      rec.pend = null;
      emit({ t: p.kind, sel: p.sel, v: p.value }, p.at);
    }
    var sc = rec.scroll;
    if (sc) {
      rec.scroll = null;
      clearTimeout(rec.timer);
      emit({ t: 'scroll', sel: sc.sel, x: sc.x, y: sc.y }, sc.at);
    }
  }

  function manual(el) {
    if (rec.secret === el) return;
    flush();
    rec.secret = el;
    emit({ t: 'manual', sel: S.build(el) });
  }

  function interactive(el) {
    var up = el.closest ? el.closest(CLICK_UP) : null;
    return up || el;
  }

  function onPointer(event) {
    rec.ptr = { type: event.pointerType || 'mouse', at: R.now() };
    rec.gesture = R.now();
  }

  function onClick(event) {
    if (!rec.on || !event.isTrusted || !(event.target instanceof Element)) return;
    flush();
    var el = interactive(event.target);
    if (S.sensitive(el)) return manual(el);
    rec.secret = null;
    var now = R.now();
    var prev = rec.prev;
    if (prev && prev.label && prev.label.control === el && now - prev.at < 150) return;
    var rect = el.getBoundingClientRect();
    var touch = rec.ptr && rec.ptr.type === 'touch' && now - rec.ptr.at < 800;
    var sel = S.build(el);
    sel.ox = rect.width ? Math.min(1, Math.max(0, (event.clientX - rect.left) / rect.width)) : 0.5;
    sel.oy = rect.height ? Math.min(1, Math.max(0, (event.clientY - rect.top) / rect.height)) : 0.5;
    rec.prev = { label: el.tagName === 'LABEL' ? el : null, at: now };
    var step = { t: touch ? 'tap' : 'click', sel: sel };
    var shot = el.tagName === 'CANVAS' && R.wait ? R.wait.region(el, sel) : null;
    if (shot) step.wu = shot;
    emit(step);
  }

  function textOf(el) {
    return el.isContentEditable ? el.textContent : el.value;
  }

  function onInput(event) {
    var el = event.target;
    if (!rec.on || !event.isTrusted || !(el instanceof Element)) return;
    var typed = TYPED.test(el.tagName) && !SKIP_TYPES.test(el.type || '');
    if (!typed && !el.isContentEditable) return;
    if (S.sensitive(el)) return manual(el);
    if (S.payPage()) return;
    rec.secret = null;
    var p = rec.pend;
    if (p && p.el === el) {
      p.value = String(textOf(el)).slice(0, 2000);
      return;
    }
    flush();
    rec.pend = { el: el, kind: 'input', sel: S.build(el), value: String(textOf(el)).slice(0, 2000), at: R.now() };
  }

  function onChange(event) {
    var el = event.target;
    if (!rec.on || !event.isTrusted || !(el instanceof Element)) return;
    var isSelect = el.tagName === 'SELECT';
    var isOther = TYPED.test(el.tagName) && CHANGE_TYPES.test(el.type || '');
    if (!isSelect && !isOther) return;
    if (S.sensitive(el) || S.payPage()) return;
    flush();
    var step = { t: isSelect ? 'select' : 'change', sel: S.build(el), v: String(el.value).slice(0, 500) };
    if (isSelect) {
      step.vi = el.selectedIndex;
      step.vt = el.selectedOptions && el.selectedOptions[0] ? String(el.selectedOptions[0].text).slice(0, 80) : '';
    }
    emit(step);
  }

  function onKey(event) {
    if (!rec.on) return;
    rec.gesture = R.now();
    var el = event.target;
    if (!event.isTrusted || !KEYS[event.key] || !(el instanceof Element) || S.sensitive(el)) return;
    flush();
    var sel = el === document.body || el === document.documentElement ? null : S.build(el);
    emit({ t: 'key', sel: sel, k: event.key, m: (event.shiftKey ? 1 : 0) | (event.ctrlKey ? 2 : 0) | (event.altKey ? 4 : 0) });
  }

  function onScroll(event) {
    if (!rec.on || R.now() - rec.gesture > 1200) return;
    var node = event.target;
    var page = node === document || node === document.documentElement || node === document.body;
    if (!page && !(node instanceof Element)) return;
    var sc = rec.scroll;
    if (sc && sc.node !== node) flush();
    var at = rec.scroll ? rec.scroll.at : R.now();
    rec.scroll = {
      node: node, at: at, sel: page ? null : S.build(node),
      x: Math.round(page ? window.scrollX : node.scrollLeft), y: Math.round(page ? window.scrollY : node.scrollTop)
    };
    clearTimeout(rec.timer);
    rec.timer = setTimeout(flush, 250);
  }

  function touch() { rec.gesture = R.now(); }

  var LISTEN = [
    ['pointerdown', onPointer], ['click', onClick], ['input', onInput], ['change', onChange],
    ['keydown', onKey], ['scroll', onScroll], ['wheel', touch], ['touchmove', touch], ['pagehide', flush]
  ];

  function net(method, url, status, ms) {
    if (!rec.on || rec.netCount >= MAX_NET) return;
    rec.netCount++;
    var full = String(url);
    try { full = new URL(full, location.href).href; } catch (e) {}
    R.send({ t: 'net', n: { m: String(method || 'GET').toUpperCase(), u: full.split('#')[0].split('?')[0].slice(0, 200), s: status | 0, ms: Math.round(ms) } });
  }

  function wrapNet() {
    if (rec.wrapped) return;
    var of = window.fetch;
    var open = XMLHttpRequest.prototype.open;
    var send = XMLHttpRequest.prototype.send;
    rec.wrapped = { f: of, o: open, s: send };
    if (of) window.fetch = function (input, init) {
      var t0 = R.now();
      var method = (init && init.method) || (input && input.method) || 'GET';
      var url = input && input.url ? input.url : input;
      return of.apply(this, arguments).then(function (res) { net(method, url, res.status, R.now() - t0); return res; },
        function (err) { net(method, url, 0, R.now() - t0); throw err; });
    };
    XMLHttpRequest.prototype.open = function (method, url) { this.__mxm = [method, url]; return open.apply(this, arguments); };
    XMLHttpRequest.prototype.send = function () {
      var xhr = this;
      var t0 = R.now();
      xhr.addEventListener('loadend', function () { if (xhr.__mxm) net(xhr.__mxm[0], xhr.__mxm[1], xhr.status, R.now() - t0); }, { once: true });
      return send.apply(this, arguments);
    };
    rec.wrapped.m = { f: window.fetch, o: XMLHttpRequest.prototype.open, s: XMLHttpRequest.prototype.send };
  }

  function unwrapNet() {
    var w = rec.wrapped;
    if (!w) return;
    if (w.f && window.fetch === w.m.f) window.fetch = w.f;
    if (XMLHttpRequest.prototype.open === w.m.o) XMLHttpRequest.prototype.open = w.o;
    if (XMLHttpRequest.prototype.send === w.m.s) XMLHttpRequest.prototype.send = w.s;
    rec.wrapped = null;
  }

  function start(msg) {
    if (rec.on) return;
    rec.on = true;
    rec.count = msg.count | 0;
    rec.netCount = 0;
    rec.last = msg.cont ? 0 : R.now();
    rec.pend = rec.scroll = rec.prev = rec.secret = null;
    LISTEN.forEach(function (p) { window.addEventListener(p[0], p[1], { capture: true, passive: true }); });
    wrapNet();
  }

  function stop() {
    if (!rec.on) return;
    flush();
    rec.on = false;
    LISTEN.forEach(function (p) { window.removeEventListener(p[0], p[1], { capture: true }); });
    unwrapNet();
    R.send({ t: 'recStopped' });
  }

  R.on('rec', start);
  R.on('stopRec', stop);
  R.rec = rec;
})();
