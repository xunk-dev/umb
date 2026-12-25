(function () {
  var R = window.__mxr;
  var T = R && R.tok;
  if (!T) return;

  var SKIP = /^(script|style|noscript|template|head|meta|title|link)$/;
  var DROP_ATTR = /^(class|style|on.*|nonce|integrity|value)$/i;
  var ID_NAME = /(^|[^a-z])(id|ids|uid|pid|cid|slug|key|ref|target|item|card|char|character|user|post|entity|name|title|label)([^a-z]|$)|id$/i;
  var NOT_ID = /rating|score|stars|rate|vote|page|limit|offset|count|size|amount|qty|quantity|value|index/i;
  var LIMIT = 4000;
  var D = {};

  function ident(text) { return /^[A-Za-z][A-Za-z0-9_-]*$/.test(text || ''); }

  function unique(sel, el) {
    try {
      var hit = document.querySelectorAll(sel);
      return hit.length === 1 && hit[0] === el;
    } catch (e) { return false; }
  }

  function css(el) {
    if (ident(el.id) && unique('#' + el.id, el)) return '#' + el.id;
    var parts = [];
    var cur = el;
    for (var depth = 0; cur && cur.nodeType === 1 && cur !== document.documentElement && depth < 8; depth++) {
      if (ident(cur.id)) {
        parts.unshift('#' + cur.id);
        break;
      }
      var tag = cur.tagName.toLowerCase();
      var par = cur.parentElement;
      if (par) {
        var same = Array.prototype.filter.call(par.children, function (c) { return c.tagName === cur.tagName; });
        if (same.length > 1) tag += ':nth-of-type(' + (same.indexOf(cur) + 1) + ')';
      }
      parts.unshift(tag);
      cur = par;
    }
    var sel = parts.join(' > ');
    return sel.length <= 200 && unique(sel, el) ? sel : null;
  }

  function secretField(el) {
    if (!/^(INPUT|TEXTAREA|SELECT)$/.test(el.tagName)) return false;
    var type = String(el.type || '').toLowerCase();
    return type === 'password' || T.secretName(el.getAttribute('name') || el.id || '') || /cc-|password/i.test(el.getAttribute('autocomplete') || '');
  }

  function candidates(el, v) {
    var out = [];
    var attrs = el.attributes || [];
    for (var i = 0; i < attrs.length; i++) {
      var a = attrs[i];
      if (DROP_ATTR.test(a.name) || a.value !== v) continue;
      out.push({ a: a.name, rank: /^data-/.test(a.name) ? 0 : /^(id|href|src|name|alt|title|for)$/.test(a.name) ? 1 : 2 });
    }
    if (el.children.length === 0 && String(el.textContent || '').trim() === v) out.push({ a: 'text', rank: 3 });
    if ((el.tagName === 'INPUT' || el.tagName === 'TEXTAREA' || el.tagName === 'SELECT') && el.value === v && !secretField(el)) out.push({ a: 'value', rank: 4 });
    return out;
  }

  D.find = function (v, name) {
    var text = String(v);
    var short = text.length < 8;
    if (!text || text.length > 200 || (short && (text.length < 2 || !ID_NAME.test(name || '') || NOT_ID.test(name || '')))) return null;
    var best = null;
    var all = document.body ? document.body.querySelectorAll('*') : [];
    for (var i = 0; i < all.length && i < LIMIT; i++) {
      var el = all[i];
      if (SKIP.test(el.tagName.toLowerCase()) || secretField(el)) continue;
      var list = candidates(el, text);
      for (var k = 0; k < list.length; k++) {
        if (!best || list[k].rank < best.rank) best = { el: el, a: list[k].a, rank: list[k].rank };
      }
      if (best && best.rank === 0) break;
    }
    var sel = best && css(best.el);
    return sel ? { k: 'dom', n: sel, a: best.a } : null;
  };

  function safeRe(re) {
    return re.length <= 80 && !/\([^)]*[+*][^)]*\)[+*{]/.test(re) && !/\\[1-9]/.test(re);
  }

  function capture(text, re) {
    if (!re) return text;
    if (!safeRe(re)) return null;
    try {
      var m = new RegExp(re).exec(text.slice(0, LIMIT));
      return m ? (m[1] != null ? m[1] : m[0]) : null;
    } catch (e) { return null; }
  }

  D.read = function (src) {
    var el = null;
    try { el = document.querySelector(src.n); } catch (e) { return null; }
    if (!el || secretField(el)) return null;
    var got = src.a === 'text' ? String(el.textContent || '').trim() : src.a === 'value' ? el.value : el.getAttribute(src.a);
    if (got == null) return null;
    got = capture(String(got), src.c);
    return got == null || got === '' ? null : String(got);
  };

  T.dom = D;
})();
