(function () {
  var R = window.__mxr;
  if (!R) return;

  var TEXT_TAGS = /^(a|button|li|label|span|div|option|summary|td|th|p|h[1-6])$/;
  var NAMED = ['aria-label', 'name', 'title', 'alt', 'placeholder', 'role', 'type'];
  var SECRET = /pass|pwd|secret|card|cc-|cvv|cvc|csc|iban|expir|otp|2fa|ssn|routing|security.?code|payment|billing|(^|[^a-z])pin([^a-z]|$)/i;
  var PAYMENT_BOX = '[data-payment],[data-stripe],.StripeElement,[class*="card-number"],[class*="cardnumber"]';
  var PAY_PAGE = /checkout|payment|billing|\/pay(\/|$)/i;

  function esc(value) { return String(value).replace(/\\/g, '\\\\').replace(/"/g, '\\"'); }

  function qsa(selector) {
    try { return Array.prototype.slice.call(document.querySelectorAll(selector)); } catch (e) { return []; }
  }

  function volatile(value) { return /\d{4,}|^[:_]|[0-9a-f]{8,}/i.test(value); }

  function norm(text) { return String(text || '').replace(/\s+/g, ' ').trim().slice(0, 40); }

  function shown(el) { return !!(el.getClientRects && el.getClientRects().length); }

  function ready(el) {
    return shown(el) && !el.disabled && el.getAttribute('aria-disabled') !== 'true';
  }

  function stableId(el) { return el.id && !volatile(el.id) && qsa('[id="' + esc(el.id) + '"]').length === 1; }

  function attrsOf(el) {
    var out = [];
    var list = el.attributes || [];
    for (var i = 0; i < list.length; i++) {
      var a = list[i];
      if (a.name.indexOf('data-') === 0 && a.value && a.value.length < 60 && !volatile(a.value)) out.push([a.name, a.value]);
    }
    NAMED.forEach(function (name) {
      var value = el.getAttribute(name);
      if (value && value.length < 60 && !volatile(value)) out.push([name, value]);
    });
    return out;
  }

  function attrQuery(tag, pairs) {
    return tag + pairs.map(function (p) { return '[' + p[0] + '="' + esc(p[1]) + '"]'; }).join('');
  }

  function byAttrs(el) {
    var tag = el.tagName.toLowerCase();
    var all = attrsOf(el);
    if (!all.length) return null;
    var tries = all.map(function (p) { return [p]; });
    tries.push(all);
    for (var i = 0; i < tries.length; i++) {
      var hits = qsa(attrQuery(tag, tries[i]));
      if (hits.length === 1) return { a: pairsToObj(tries[i]), ai: 0 };
    }
    var hits2 = qsa(attrQuery(tag, all));
    var at = hits2.indexOf(el);
    return at < 0 ? null : { a: pairsToObj(all), ai: at };
  }

  function pairsToObj(pairs) {
    var out = {};
    pairs.forEach(function (p) { out[p[0]] = p[1]; });
    return out;
  }

  function sameText(tag, text) {
    return qsa(tag).filter(function (n) { return norm(n.textContent) === text; });
  }

  function cssId(id) {
    return window.CSS && CSS.escape ? CSS.escape(id) : String(id).replace(/[^\w-]/g, '\\$&');
  }

  function cssPath(el) {
    var parts = [];
    var node = el;
    while (node && node.nodeType === 1 && node !== document.body && parts.length < 12) {
      if (stableId(node)) { parts.unshift('#' + cssId(node.id)); return parts.join(' > '); }
      var index = 1;
      var sib = node;
      while ((sib = sib.previousElementSibling)) { if (sib.tagName === node.tagName) index++; }
      parts.unshift(node.tagName.toLowerCase() + ':nth-of-type(' + index + ')');
      node = node.parentElement;
    }
    return 'body > ' + parts.join(' > ');
  }

  function build(el) {
    var rect = el.getBoundingClientRect();
    var sel = { tag: el.tagName.toLowerCase() };
    if (stableId(el)) sel.id = el.id;
    var named = byAttrs(el);
    if (named) { sel.a = named.a; sel.ai = named.ai; }
    var text = norm(el.textContent);
    if (text && TEXT_TAGS.test(sel.tag) && el.children.length < 4) {
      sel.tx = text;
      sel.ti = Math.max(0, sameText(sel.tag, text).indexOf(el));
    }
    sel.css = cssPath(el);
    sel.px = Math.round(rect.left + rect.width / 2);
    sel.py = Math.round(rect.top + rect.height / 2);
    sel.pw = window.innerWidth;
    sel.ph = window.innerHeight;
    return sel;
  }

  function fromPoint(sel) {
    if (sel.px == null || !sel.pw || !sel.ph) return null;
    var x = sel.px * window.innerWidth / sel.pw;
    var y = sel.py * window.innerHeight / sel.ph;
    var hit = document.elementFromPoint(x, y);
    if (!hit) return null;
    var near = hit.closest ? hit.closest(sel.tag) : null;
    return hit.tagName.toLowerCase() === sel.tag ? hit : near;
  }

  function candidates(sel) {
    var out = [];
    if (sel.id) {
      var byId = document.getElementById(sel.id);
      if (byId && byId.tagName.toLowerCase() === sel.tag) out.push([byId, 'id']);
    }
    if (sel.a) {
      var pairs = Object.keys(sel.a).map(function (k) { return [k, sel.a[k]]; });
      var hits = qsa(attrQuery(sel.tag, pairs));
      if (hits[sel.ai || 0]) out.push([hits[sel.ai || 0], 'attr']);
    }
    if (sel.tx) {
      var texts = sameText(sel.tag, sel.tx);
      if (texts[sel.ti || 0]) out.push([texts[sel.ti || 0], 'text']);
    }
    if (sel.css) {
      var byCss = qsa(sel.css);
      if (byCss.length === 1) out.push([byCss[0], 'css']);
    }
    return out;
  }

  function present(sel) { return candidates(sel).length > 0; }

  function wordScore(el, sel) {
    var want = String(sel.tx || '').toLowerCase();
    var have = norm(el.textContent).toLowerCase();
    if (!want || !have) return 0;
    if (want === have) return 3;
    var short = Math.min(want.length, have.length) < 3;
    return !short && (have.indexOf(want) >= 0 || want.indexOf(have) >= 0) ? 2 : 0;
  }

  function clueScore(el, sel) {
    var keys = Object.keys(sel.a || {});
    var same = keys.filter(function (k) { return el.getAttribute(k) === sel.a[k]; }).length;
    var score = (keys.length ? 3 * same / keys.length : 0) + wordScore(el, sel);
    if (sel.id && el.id === sel.id) score += 3;
    if (sel.css && qsa(sel.css).indexOf(el) >= 0) score += 1;
    return score;
  }

  function nearness(el, sel) {
    if (sel.px == null || !sel.pw || !sel.ph) return 0;
    var r = el.getBoundingClientRect();
    var dx = (r.left + r.width / 2) / window.innerWidth - sel.px / sel.pw;
    var dy = (r.top + r.height / 2) / window.innerHeight - sel.py / sel.ph;
    return Math.max(0, 0.6 - Math.sqrt(dx * dx + dy * dy));
  }

  function similar(sel) {
    var ranked = qsa(sel.tag).filter(ready).map(function (el) {
      var clues = clueScore(el, sel);
      return { el: el, clues: clues, score: clues + nearness(el, sel) };
    }).filter(function (c) { return c.clues >= 1.5; }).sort(function (a, b) { return b.score - a.score; });
    if (!ranked.length || (ranked[1] && ranked[0].score - ranked[1].score < 0.2)) return null;
    return ranked[0].el;
  }

  function anonymous(sel) { return !sel.id && !sel.a && !sel.tx; }

  function find(sel, loose) {
    var list = candidates(sel);
    for (var i = 0; i < list.length; i++) {
      if (ready(list[i][0])) return { el: list[i][0], how: list[i][1] };
    }
    if (!loose) return null;
    var soft = similar(sel);
    if (soft) return { el: soft, how: 'fuzzy' };
    var near = anonymous(sel) ? fromPoint(sel) : null;
    return near && ready(near) ? { el: near, how: 'pos' } : null;
  }

  function describe(sel) {
    if (!sel) return 'window';
    return sel.id ? sel.tag + '#' + sel.id : sel.tx ? sel.tag + ' "' + sel.tx + '"' : sel.css || sel.tag;
  }

  function sensitive(el) {
    if (!el || el.nodeType !== 1) return false;
    if ((el.getAttribute('type') || '').toLowerCase() === 'password') return true;
    if (/cc-|password|one-time-code|transaction/i.test(el.getAttribute('autocomplete') || '')) return true;
    var field = /^(input|textarea|select)$/i.test(el.tagName);
    var bits = [el.name, el.id, el.getAttribute('placeholder'), el.getAttribute('aria-label')].join(' ');
    if (field && SECRET.test(bits)) return true;
    return !!(el.closest && el.closest(PAYMENT_BOX));
  }

  function payPage() { return PAY_PAGE.test(location.pathname); }

  R.sel = { build: build, find: find, present: present, describe: describe, sensitive: sensitive, payPage: payPage, ready: ready, shown: shown };
})();
