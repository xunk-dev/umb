(function () {
  var mx = window.__mx;
  var cfg = mx && mx.cfg;
  if (!cfg) return;

  var STORE = '__mxm';
  var MAX_STREAK = 2;
  var ATTRS = ['data-testid', 'data-icon', 'aria-label', 'title', 'name'];

  function slot() {
    var root = document.documentElement;
    var lang = root ? root.getAttribute('lang') || '' : '';
    return cfg.key + '|' + lang.toLowerCase().slice(0, 2) + '|' + (cfg.adapters.version || 0);
  }

  function load() {
    try {
      return JSON.parse(localStorage.getItem(STORE) || '{}') || {};
    } catch (e) {
      return {};
    }
  }

  function save(data) {
    try {
      localStorage.setItem(STORE, JSON.stringify(data));
    } catch (e) {}
  }

  function get(kind) {
    var rec = load()[slot()];
    return rec && rec[kind] ? rec[kind] : null;
  }

  function put(kind, selector) {
    var data = load();
    var rec = data[slot()] || {};
    var old = rec[kind];
    if (old && old.sel === selector) {
      old.ok++;
      old.streak = 0;
    } else {
      rec[kind] = { sel: selector, ok: 1, fail: 0, streak: 0 };
    }
    data[slot()] = rec;
    save(data);
  }

  function change(kind, update) {
    var data = load();
    var rec = data[slot()];
    if (!rec || !rec[kind]) return;
    if (!update(rec[kind])) delete rec[kind];
    save(data);
  }

  function good(kind) {
    change(kind, function (item) {
      item.ok++;
      item.streak = 0;
      return true;
    });
  }

  function bad(kind) {
    change(kind, function (item) {
      item.fail++;
      item.streak++;
      return item.streak < MAX_STREAK;
    });
  }

  function esc(value) {
    if (window.CSS && CSS.escape) return CSS.escape(value);
    return String(value).replace(/[^\w-]/g, '\\$&');
  }

  function unique(selector, el) {
    try {
      var nodes = document.querySelectorAll(selector);
      return nodes.length === 1 && nodes[0] === el;
    } catch (e) {
      return false;
    }
  }

  function byAttribute(el) {
    var out = [];
    var tag = el.tagName.toLowerCase();
    ATTRS.forEach(function (name) {
      var value = el.getAttribute(name);
      if (value && value.length < 60) out.push(tag + '[' + name + '="' + value.replace(/"/g, '\\"') + '"]');
    });
    if (el.id && !/\d{4,}|^[:_]/.test(el.id)) out.push('#' + esc(el.id));
    return out;
  }

  function byPath(el) {
    var parts = [];
    var node = el;
    while (node && node.nodeType === 1 && node !== document.body && parts.length < 6) {
      var index = 1;
      var sibling = node;
      while ((sibling = sibling.previousElementSibling)) {
        if (sibling.tagName === node.tagName) index++;
      }
      parts.unshift(node.tagName.toLowerCase() + ':nth-of-type(' + index + ')');
      node = node.parentElement;
    }
    return 'body > ' + parts.join(' > ');
  }

  function selectorOf(el) {
    var options = byAttribute(el).concat([byPath(el)]);
    for (var i = 0; i < options.length; i++) {
      if (unique(options[i], el)) return options[i];
    }
    return '';
  }

  mx.mem = { get: get, put: put, good: good, bad: bad, selectorOf: selectorOf };
})();
