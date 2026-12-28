(function () {
  var R = window.__mxr;
  if (!R) return;

  var MAX_HITS = 500;
  var E = {};

  function walk(node, parts, out) {
    if (node == null || out.length >= MAX_HITS) return out;
    if (!parts.length) {
      if (typeof node !== 'object') out.push(String(node));
      return out;
    }
    if (typeof node !== 'object') return out;
    if (parts[0] !== '*') return walk(node[parts[0]], parts.slice(1), out);
    Object.keys(node).forEach(function (k) { walk(node[k], parts.slice(1), out); });
    return out;
  }

  function between(text, before, after, out) {
    var at = text.indexOf(before);
    while (at >= 0 && out.length < MAX_HITS) {
      var start = at + before.length;
      var end = after ? text.indexOf(after, start) : text.length;
      if (end < 0) break;
      if (end > start) out.push(text.slice(start, end));
      at = text.indexOf(before, start);
    }
    return out;
  }

  E.all = function (src, got) {
    var found = src.p ? walk(got.json, String(src.p).split('.'), []) : [String(got.text || '')];
    if (!src.bf) return src.p ? found : [];
    return found.reduce(function (out, text) { return between(text, src.bf, src.af || '', out); }, []);
  };

  E.value = function (src, got) {
    var list = E.all(src, got);
    if (!list.length) return null;
    if (src.pk === 'last') return list[list.length - 1];
    return src.pk === 'random' ? list[Math.floor(Math.random() * list.length)] : list[0];
  };

  E.numeric = function (body, path, val) {
    var cur = String(path).split('.').reduce(function (n, k) { return n == null ? n : n[k]; }, body);
    return typeof cur === 'number' && String(Number(val)) === String(val);
  };

  R.extract = E;
})();
