(function () {
  var R = window.__mxr;
  var T = R && R.tok;
  if (!T) return;

  var MASK = '•••';
  var LONG = /[^\s<>"'{}\[\]:,]{16,}/g;
  var MAIL = /[^\s<>"']+@[^\s<>"']+/g;
  var C = {};

  C.passes = function (rule, text, json) {
    if (!rule) return true;
    if (rule.k === 'has') return String(text || '').indexOf(rule.v) >= 0;
    if (!json) return false;
    var got = T.pick(json, rule.p);
    return rule.k === 'ne' ? got !== rule.v : got === rule.v;
  };

  function hidden(name) { return T.secretName(name) || T.tokenName(name); }

  function scrub(text) { return String(text).replace(MAIL, MASK).replace(LONG, MASK); }

  function clean(node, name) {
    if (node !== null && typeof node === 'object') {
      var out = Array.isArray(node) ? [] : {};
      Object.keys(node).forEach(function (k) { out[k] = clean(node[k], k); });
      return out;
    }
    if (hidden(name)) return MASK;
    return typeof node === 'string' ? scrub(node) : node;
  }

  function body(got) {
    var json = got.json;
    if (!json) { try { json = JSON.parse(got.text); } catch (e) { json = null; } }
    var text = json && typeof json === 'object' ? JSON.stringify(clean(json, '')) : scrub(got.text || '');
    return text.replace(/\s+/g, ' ').slice(0, 300);
  }

  function names(r, prep) {
    var out = [];
    if (!prep || !prep.url) return out;
    var query = Array.from(new URL(prep.url).searchParams.keys());
    if (query.length) out.push('query: ' + query.join(', '));
    var sent = prep.init.body;
    var keys = [];
    try {
      if (r.bk === 'json') keys = T.leaves(JSON.parse(sent)).map(function (p) { return p[0]; });
      else if (r.bk === 'form') keys = Array.from(new URLSearchParams(sent).keys());
      else if (r.bk === 'multi') keys = Array.from(sent.keys());
    } catch (e) {}
    if (keys.length) out.push('body: ' + keys.join(', '));
    var headers = Object.keys(prep.init.headers || {});
    if (headers.length) out.push('headers: ' + headers.join(', '));
    return out;
  }

  function ruleLine(rule, got) {
    if (rule.k === 'has') return 'rule: response contains "' + scrub(rule.v) + '"';
    var now = got && got.json ? T.pick(got.json, rule.p) : null;
    var shown = now === null ? 'nothing' : hidden(rule.p) ? MASK : scrub(now);
    return 'rule: ' + rule.p + (rule.k === 'ne' ? ' != ' : ' = ') + scrub(rule.v) + ', got ' + shown;
  }

  C.report = function (r, prep, got) {
    var path = '';
    try { path = new URL(r.u, location.href).pathname; } catch (e) {}
    var out = [r.m + ' ' + path];
    if (got) out.push('status: ' + got.s + ' (recorded ' + (r.s || '-') + ')');
    if (got && r.ex) out.push(ruleLine(r.ex, got));
    out = out.concat(names(r, prep));
    if (got) out.push('response: ' + body(got));
    return out.join('\n').slice(0, 1200);
  };

  R.check = C;
})();
