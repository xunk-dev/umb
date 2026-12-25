(function () {
  var R = window.__mxr;
  var S = R && R.sel;
  if (!S) return;

  var CODES = { Enter: 13, Tab: 9, Escape: 27, ArrowLeft: 37, ArrowUp: 38, ArrowRight: 39, ArrowDown: 40, PageUp: 33, PageDown: 34, End: 35, Home: 36 };
  var TABBABLE = 'a[href],button,input,select,textarea,[tabindex]:not([tabindex="-1"]),[contenteditable="true"]';

  function fire(el, type, Ctor, init) {
    try { el.dispatchEvent(new Ctor(type, init)); } catch (e) {}
  }

  function reveal(el) {
    var r = el.getBoundingClientRect();
    var inside = r.top >= 0 && r.left >= 0 && r.bottom <= window.innerHeight && r.right <= window.innerWidth;
    if (!inside && el.scrollIntoView) el.scrollIntoView({ block: 'center', inline: 'center' });
  }

  function point(el, sel) {
    var r = el.getBoundingClientRect();
    var ox = sel && sel.ox != null ? sel.ox : 0.5;
    var oy = sel && sel.oy != null ? sel.oy : 0.5;
    return { x: Math.round(r.left + r.width * ox), y: Math.round(r.top + r.height * oy) };
  }

  function mouseInit(c, buttons) {
    return { bubbles: true, cancelable: true, composed: true, view: window, clientX: c.x, clientY: c.y, screenX: c.x, screenY: c.y, button: 0, buttons: buttons, detail: 1 };
  }

  function pointerInit(c, buttons, type) {
    var o = mouseInit(c, buttons);
    o.pointerId = 1;
    o.pointerType = type;
    o.isPrimary = true;
    o.width = type === 'touch' ? 23 : 1;
    o.height = type === 'touch' ? 23 : 1;
    o.pressure = buttons ? 0.5 : 0;
    return o;
  }

  function touchFire(el, type, c, ending) {
    if (!window.TouchEvent || !window.Touch) return;
    try {
      var t = new Touch({ identifier: 1, target: el, clientX: c.x, clientY: c.y, screenX: c.x, screenY: c.y, radiusX: 11, radiusY: 11 });
      var list = ending ? [] : [t];
      el.dispatchEvent(new TouchEvent(type, { bubbles: true, cancelable: true, composed: true, touches: list, targetTouches: list, changedTouches: [t] }));
    } catch (e) {}
  }

  function focusIt(el) {
    if (el.focus) { try { el.focus({ preventScroll: true }); } catch (e) {} }
  }

  function click(el, sel, tap) {
    reveal(el);
    var c = point(el, sel);
    var hit = document.elementFromPoint(c.x, c.y);
    var target = hit && el.contains(hit) ? hit : el;
    var kind = tap ? 'touch' : 'mouse';
    var P = window.PointerEvent || window.MouseEvent;
    fire(target, 'pointerover', P, pointerInit(c, 0, kind));
    fire(target, 'pointerenter', P, pointerInit(c, 0, kind));
    if (!tap) {
      fire(target, 'mouseover', MouseEvent, mouseInit(c, 0));
      fire(target, 'mousemove', MouseEvent, mouseInit(c, 0));
    }
    fire(target, 'pointerdown', P, pointerInit(c, 1, kind));
    if (tap) touchFire(target, 'touchstart', c, false);
    fire(target, 'mousedown', MouseEvent, mouseInit(c, 1));
    focusIt(el);
    fire(target, 'pointerup', P, pointerInit(c, 0, kind));
    if (tap) touchFire(target, 'touchend', c, true);
    fire(target, 'mouseup', MouseEvent, mouseInit(c, 0));
    fire(target, 'click', MouseEvent, mouseInit(c, 0));
  }

  function setValue(el, value) {
    if (el.isContentEditable && !('value' in el)) { el.textContent = value; return; }
    var proto = el.tagName === 'TEXTAREA' ? HTMLTextAreaElement.prototype : el.tagName === 'SELECT' ? HTMLSelectElement.prototype : HTMLInputElement.prototype;
    var desc = Object.getOwnPropertyDescriptor(proto, 'value');
    if (desc && desc.set) desc.set.call(el, value); else el.value = value;
  }

  function announce(el, value, withChange) {
    fire(el, 'input', window.InputEvent || Event, { bubbles: true, composed: true, inputType: 'insertText', data: value });
    if (withChange) fire(el, 'change', Event, { bubbles: true });
  }

  function type(el, value) {
    reveal(el);
    focusIt(el);
    setValue(el, value);
    announce(el, value, true);
  }

  function pick(el, step) {
    var opts = Array.prototype.slice.call(el.options || []);
    var byValue = opts.filter(function (o) { return o.value === step.v; })[0];
    var byText = opts.filter(function (o) { return step.vt && o.text === step.vt; })[0];
    var chosen = byValue || byText || opts[step.vi];
    if (chosen) el.selectedIndex = chosen.index;
    announce(el, step.v, true);
  }

  function change(el, step) {
    setValue(el, step.v);
    announce(el, step.v, true);
  }

  function nextFocus(el, back) {
    var all = Array.prototype.slice.call(document.querySelectorAll(TABBABLE)).filter(function (n) { return S.ready(n); });
    var at = all.indexOf(el);
    var next = all[(at + (back ? -1 : 1) + all.length) % all.length];
    if (next && next !== el) focusIt(next);
  }

  function key(el, step) {
    var target = el || document.activeElement || document.body;
    focusIt(target);
    var init = { key: step.k, code: step.k, keyCode: CODES[step.k] || 0, which: CODES[step.k] || 0, bubbles: true, cancelable: true, composed: true, shiftKey: !!(step.m & 1), ctrlKey: !!(step.m & 2), altKey: !!(step.m & 4) };
    var go = target.dispatchEvent(new KeyboardEvent('keydown', init));
    if (step.k === 'Enter') target.dispatchEvent(new KeyboardEvent('keypress', init));
    target.dispatchEvent(new KeyboardEvent('keyup', init));
    if (!go) return;
    if (step.k === 'Tab') nextFocus(target, !!(step.m & 1));
    if (step.k === 'Enter' && target.form && /^input$/i.test(target.tagName) && target.form.requestSubmit) target.form.requestSubmit();
  }

  function scroll(el, step) {
    var opts = { left: step.x || 0, top: step.y || 0, behavior: 'instant' };
    if (!el) return window.scrollTo(opts);
    if (el.scrollTo) el.scrollTo(opts); else { el.scrollLeft = opts.left; el.scrollTop = opts.top; }
  }

  R.act = { click: click, type: type, pick: pick, change: change, key: key, scroll: scroll, point: point, reveal: reveal };
})();
