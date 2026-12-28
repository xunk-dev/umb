(function () {
  var mx = window.__mx;
  var cfg = mx && mx.cfg;
  var dom = mx && mx.dom;
  if (!cfg || !dom) return;

  var conf = cfg.adapters.discovery || {};
  var words = conf.words || {};
  var FIELD = 'textarea,[contenteditable="true"],[contenteditable=""],[role="textbox"],input[type="text"],input:not([type])';
  var CLICKABLE = 'button,[role="button"],a[role="button"],[data-icon],svg';
  var ATTRS = ['aria-label', 'title', 'data-icon', 'data-testid', 'alt', 'id'];
  var MAX_NODES = 300;
  var MIN_SCORE = 0.2;
  var micWords = pattern(words.mic);
  var notWords = pattern(words.not);
  var sendWords = pattern(words.send);
  var micPaths = (conf.micPaths || []).map(shape);
  var typed = { mic: [], send: [] };
  var lastTap = null;
  var shot = null;

  function pattern(list) {
    if (!list || !list.length) return null;
    var alts = list.map(function (word) { return word.replace(/[.*+?^${}()|[\]\\]/g, '\\$&'); });
    return new RegExp('(?:^|[^a-zA-Z])(?:' + alts.join('|') + ')', 'i');
  }

  function shape(d) {
    return String(d || '').replace(/\s+/g, ' ').trim().slice(0, 40);
  }

  function textOf(el) {
    var bits = ATTRS.map(function (name) { return el.getAttribute(name); });
    bits.push(typeof el.className === 'string' ? el.className : '');
    var inner = el.querySelectorAll('[aria-label],[data-icon],title');
    for (var i = 0; i < inner.length && i < 5; i++) {
      bits.push(inner[i].getAttribute('aria-label'), inner[i].getAttribute('data-icon'));
      if (inner[i].tagName.toLowerCase() === 'title') bits.push(inner[i].textContent);
    }
    var own = (el.textContent || '').trim();
    if (own.length < 24) bits.push(own);
    return bits.filter(Boolean).join(' ');
  }

  function looksLikeMic(el) {
    if (!micPaths.length) return false;
    var paths = el.querySelectorAll('path');
    for (var i = 0; i < paths.length && i < 6; i++) {
      var d = shape(paths[i].getAttribute('d'));
      if (d && micPaths.indexOf(d) >= 0) return true;
    }
    return false;
  }

  function judge(el) {
    var text = textOf(el);
    if (notWords && notWords.test(text)) return -1;
    var score = 0;
    if (micWords && micWords.test(text)) score += 0.6;
    if (looksLikeMic(el)) score += 0.6;
    return score;
  }

  function visible(root) {
    var out = [];
    var nodes = (root || document).querySelectorAll(CLICKABLE);
    for (var i = 0; i < nodes.length && out.length < MAX_NODES; i++) {
      var node = dom.target(nodes[i]);
      if (out.indexOf(node) < 0 && dom.usable(node)) out.push(node);
    }
    return out;
  }

  function field() {
    var nodes = document.querySelectorAll(FIELD);
    var best = null;
    var bottom = -1;
    for (var i = 0; i < nodes.length; i++) {
      if (!dom.visible(nodes[i])) continue;
      var box = nodes[i].getBoundingClientRect();
      if (box.width >= 40 && box.bottom > bottom) {
        best = nodes[i];
        bottom = box.bottom;
      }
    }
    return best;
  }

  function outside(f, list) {
    return list.filter(function (el) { return !f.contains(el) && !el.contains(f); });
  }

  function container(f) {
    var node = f.parentElement;
    var last = node;
    for (var i = 0; i < 6 && node && node !== document.body; i++) {
      if (outside(f, visible(node)).length >= 2) return node;
      last = node;
      node = node.parentElement;
    }
    return last || document;
  }

  function middle(box) {
    return box.top + box.height / 2;
  }

  function rowOf(f, list) {
    var box = f.getBoundingClientRect();
    var row = outside(f, list).filter(function (el) {
      var b = el.getBoundingClientRect();
      return Math.abs(middle(b) - middle(box)) <= box.height && (b.left >= box.right || b.right <= box.left);
    });
    row.sort(function (a, b) { return a.getBoundingClientRect().left - b.getBoundingClientRect().left; });
    return row;
  }

  function beside(f, list) {
    var rtl = getComputedStyle(f).direction === 'rtl';
    var row = rowOf(f, list);
    if (!row.length) return [];
    var first = row[0];
    var last = row[row.length - 1];
    return first === last ? [first] : rtl ? [first, last] : [last, first];
  }

  function typedBonus(el) {
    return typed.mic.indexOf(el) >= 0 && el.isConnected ? 0.3 : 0;
  }

  function scored(list, inComposer) {
    var out = [];
    list.forEach(function (el) {
      var score = judge(el);
      if (score < 0) return;
      out.push({ el: el, score: score + typedBonus(el) + (inComposer ? 0.1 : 0) });
    });
    return out;
  }

  function addLayout(picked, f, list) {
    var order = beside(f, list).filter(function (el) {
      return !(notWords && notWords.test(textOf(el)));
    });
    order.forEach(function (el, index) {
      var score = MIN_SCORE + (order.length - index - 1) * 0.01;
      var known = picked.filter(function (item) { return item.el === el; })[0];
      if (known) known.score = Math.max(known.score, score);
      else picked.push({ el: el, score: score });
    });
  }

  function rank() {
    var f = field();
    var root = f ? container(f) : document;
    var list = visible(root);
    var picked = scored(list, !!f);
    var strong = picked.some(function (item) { return item.score >= 0.5; });
    if (f && !strong) addLayout(picked, f, visible(document));
    return picked
      .filter(function (item) { return item.score >= MIN_SCORE; })
      .sort(function (a, b) { return b.score - a.score; });
  }

  function labelOf(el) {
    var bits = [el.getAttribute('aria-label'), el.getAttribute('title'), el.getAttribute('alt')];
    var inner = el.querySelectorAll('[aria-label],title');
    for (var i = 0; i < inner.length && i < 5; i++) {
      bits.push(inner[i].getAttribute('aria-label'), inner[i].textContent);
    }
    return bits.filter(function (bit) { return bit && bit.trim(); }).join(' ');
  }

  function plainIcon(el) {
    if (el.tagName === 'A' && el.getAttribute('href')) return false;
    if ((el.textContent || '').trim()) return false;
    return !labelOf(el);
  }

  function unnamedSend(before, excluded) {
    var f = field();
    if (!f) return [];
    var row = rowOf(f, visible(document)).filter(function (el) {
      return before.indexOf(el) < 0 && excluded.indexOf(el) < 0 && plainIcon(el) && usableTap(el);
    });
    return row.length === 1 ? row : [];
  }

  function sendCandidates(before) {
    var out = [];
    var seen = [];
    visible(document).forEach(function (el) {
      var text = textOf(el);
      if (notWords && notWords.test(text)) return seen.push(el);
      var fresh = before.indexOf(el) < 0;
      var named = sendWords && sendWords.test(text);
      var hinted = typed.send.indexOf(el) >= 0 && el.isConnected;
      if (named) out.push({ el: el, score: fresh ? 1 : 0.6 });
      else if (hinted) out.push({ el: el, score: 0.5 });
    });
    if (out.length) return out.sort(function (a, b) { return b.score - a.score; });
    return unnamedSend(before, seen).map(function (el) { return { el: el, score: 0.3 }; });
  }

  function remember(event) {
    var node = event.target;
    if (!event.isTrusted || !node || !node.closest) return;
    lastTap = { el: dom.target(node), at: Date.now() };
  }

  function recentTap() {
    return lastTap && Date.now() - lastTap.at < 2000 ? lastTap.el : null;
  }

  function usableTap(el) {
    var text = textOf(el);
    return !(notWords && notWords.test(text));
  }

  function learn(kind) {
    var el = recentTap();
    if (!el || !mx.mem || !usableTap(el)) return;
    var micSaved = mx.mem.get('mic');
    if (kind === 'send' && micSaved && dom.matches(el, micSaved.sel)) return;
    var selector = mx.mem.selectorOf(el);
    if (!selector) return;
    mx.mem.put(kind, selector);
    lastTap = null;
  }

  function isEmpty(el) {
    var text = typeof el.value === 'string' ? el.value : el.textContent;
    return !text || !text.trim();
  }

  function onFocus(event) {
    var f = event.target;
    if (!event.isTrusted || !f.matches || !f.matches(FIELD) || !isEmpty(f)) return;
    shot = { field: f, empty: visible(container(f)) };
  }

  function onInput(event) {
    var f = event.target;
    if (!event.isTrusted || !shot || shot.field !== f || isEmpty(f)) return;
    var before = shot.empty;
    shot = null;
    setTimeout(function () {
      var after = visible(container(f));
      typed.mic = before.filter(function (el) { return after.indexOf(el) < 0; });
      typed.send = after.filter(function (el) { return before.indexOf(el) < 0; });
    }, 250);
  }

  document.addEventListener('pointerdown', remember, true);
  document.addEventListener('click', remember, true);
  document.addEventListener('focusin', onFocus, true);
  document.addEventListener('input', onInput, true);
  mx.listen(function (message) {
    var name = String(message).split('|')[0];
    if (name === 'open') learn('mic');
    if (name === 'close') learn('send');
  });

  mx.disc = {
    rank: rank,
    sendCandidates: sendCandidates,
    visible: function () { return visible(document); },
    draft: function () {
      var f = field();
      return !!f && !isEmpty(f);
    }
  };
})();
