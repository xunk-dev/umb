(function () {
  var port = window.MxRecall;
  if (!port || window.top !== window || window.__recall) return;
  var shape = null, list = null, taps = null, seen = new WeakMap(), scrolled = 0, deleted = 0;
  var DELETE = /^\s*(delete|unsend|حذف|إلغاء الإرسال)/i;
  var OWN = /(you deleted this message|حذفت هذه الرسالة)/i;
  function send(m) { port.postMessage(JSON.stringify(m)); }
  function sig(el) {
    var c = Array.prototype.slice.call(el.classList, 0, 3).map(function (n) { return '.' + CSS.escape(n); });
    return el.tagName.toLowerCase() + c.join('');
  }
  function text(el) { return (el.innerText || el.textContent || '').trim().slice(0, 2000); }
  var MEDIA = 'img,video,audio,source', LIMIT = 4294967296, BUDGET = 2147483648, CHUNK = 1048576, cache = new Map(), held = 0;
  function sources(el) {
    var found = [];
    [el].concat(Array.prototype.slice.call(el.querySelectorAll('*'), 0, 150)).forEach(function (n) {
      if (n.matches(MEDIA)) found.push(n.currentSrc || n.src || n.getAttribute('data-src'));
      if (n.poster) found.push(n.poster);
      if (n.matches('a[download],a[href^="blob:"]')) found.push(n.href);
      var back = /url\(["']?(.*?)["']?\)/.exec(getComputedStyle(n).backgroundImage);
      if (back) found.push(back[1]);
    });
    return found.filter(function (u, i) { return u && found.indexOf(u) === i; }).slice(0, 8);
  }
  function grab(url) {
    if (cache.has(url)) return;
    cache.set(url, null);
    fetch(url).then(function (r) { return r.ok ? r.blob() : null; }).then(function (b) {
      if (!b || b.size > LIMIT) return;
      cache.set(url, b);
      held += b.size;
      cache.forEach(function (old, key) {
        if (held > BUDGET && old && key !== url) { held -= old.size; cache.delete(key); }
      });
    }).catch(function () { cache.delete(url); });
  }
  var queue = Promise.resolve();
  function base64(blob) {
    return new Promise(function (done, fail) {
      var reader = new FileReader();
      reader.onload = function () { done(reader.result.slice(reader.result.indexOf(',') + 1)); };
      reader.onerror = fail;
      reader.readAsDataURL(blob);
    });
  }
  function upload(blob) {
    var id = crypto.randomUUID();
    send({ t: 'open', id: id, mime: blob.type });
    function part(at) {
      if (at >= blob.size) { send({ t: 'close', id: id }); return id; }
      return base64(blob.slice(at, at + CHUNK)).then(function (data) {
        send({ t: 'part', id: id, data: data });
        return new Promise(function (next) { setTimeout(next, 15); }).then(function () { return part(at + CHUNK); });
      });
    }
    return part(0);
  }
  function onScreen(el) {
    var r = el.getBoundingClientRect();
    return r.height > 0 && r.bottom > 0 && r.top < innerHeight;
  }
  function remember(el) {
    if (el.nodeType !== 1 || el.hasAttribute('data-mx-gone')) return;
    if ([el].concat(Array.prototype.slice.call(el.querySelectorAll('img,video,audio'))).some(kit.viewOnce)) return;
    var media = sources(el);
    if (!text(el) && !media.length) return;
    media.forEach(grab);
    seen.set(el, { copy: el.cloneNode(true), text: text(el), media: media, visible: onScreen(el) });
  }
  function stripe(el, own) {
    var all = [el].concat(Array.prototype.slice.call(el.querySelectorAll('*')));
    var bubble = all.filter(function (n) { return getComputedStyle(n).backgroundColor !== 'rgba(0, 0, 0, 0)'; })[0] || el;
    bubble.style.backgroundImage = 'repeating-linear-gradient(135deg,rgba(230,24,58,.22) 0 6px,transparent 6px 14px)';
    var tag = document.createElement('span');
    tag.textContent = own ? 'حذفتها أنت' : 'محذوفة';
    tag.style.cssText = 'margin-inline-start:8px;padding:0 6px;border-radius:6px;background:#7a0a1d;color:#fff;font-size:11px';
    bubble.appendChild(tag);
  }
  function keep(info, before, own) {
    own = own || Date.now() - deleted < 10000;
    deleted = 0;
    var copy = info.copy.cloneNode(true);
    copy.setAttribute('data-mx-gone', '');
    var files = info.media.map(function (u) { return cache.get(u); }).filter(Boolean);
    copy.querySelectorAll(MEDIA).forEach(function (m) {
      var blob = cache.get(m.getAttribute('src'));
      if (blob) { m.removeAttribute('srcset'); m.src = URL.createObjectURL(blob); }
    });
    list.insertBefore(copy, before && before.parentNode === list ? before : null);
    stripe(copy, own);
    var chat = location.pathname + location.hash, title = document.title;
    function report(ids) { send({ t: 'gone', chat: chat, title: title, text: info.text, before: info.before, after: info.after, media: ids }); }
    queue = queue.then(function () {
      return files.reduce(function (done, blob) {
        return done.then(function (ids) { return Promise.resolve(upload(blob)).then(function (id) { return ids.concat(id); }); });
      }, Promise.resolve([]));
    }).then(function (ids) { report(ids); }).catch(function () {
      report([]);
    });
  }
  function same(el, info) { return text(el) === info.text && sources(el).join() === info.media.join(); }
  function removed(node, prev, next, chat) {
    var info = seen.get(node), anchor = next || prev;
    if (!info || !info.visible || !anchor || Date.now() - scrolled < 600) return;
    setTimeout(function () {
      if (chat !== location.href || !list.isConnected || !anchor.isConnected) return;
      var back = Array.prototype.some.call(list.children, function (c) { return same(c, info); });
      info.before = prev && prev.isConnected ? text(prev) : '';
      info.after = next && next.isConnected ? text(next) : '';
      if (!back) keep(info, next && next.isConnected ? next : null);
    }, 350);
  }
  var observer = new MutationObserver(function (changes) {
    changes.forEach(function (c) {
      if (c.target === list) {
        if (c.removedNodes.length <= 5 && c.addedNodes.length === 0) {
          c.removedNodes.forEach(function (n) { removed(n, c.previousSibling, c.nextSibling, location.href); });
        }
        c.addedNodes.forEach(remember);
        return;
      }
      var item = c.target.nodeType === 1 ? c.target : c.target.parentNode;
      while (item && item.parentNode !== list) item = item.parentNode;
      if (!item || item.hasAttribute('data-mx-gone')) return;
      var old = seen.get(item), now = text(item);
      var marked = OWN.test(now) || /(message (was )?deleted|تم حذف هذه الرسالة|حُذفت هذه الرسالة)/i.test(now);
      if (old && (now !== old.text || sources(item).length < old.media.length) && marked) {
        old.before = item.previousElementSibling ? text(item.previousElementSibling) : '';
        old.after = item.nextElementSibling ? text(item.nextElementSibling) : '';
        keep(old, item, OWN.test(now));
      }
      remember(item);
    });
  });
  function attach() {
    if (!shape || (list && list.isConnected)) return;
    var found = document.querySelector(shape);
    if (!found) return;
    observer.disconnect();
    list = found;
    Array.prototype.forEach.call(list.children, remember);
    observer.observe(list, { childList: true, subtree: true, characterData: true, attributes: true, attributeFilter: ['src', 'style', 'poster', 'href', 'data-src'] });
  }
  function learn(a, b) {
    var node = a;
    while (node && !node.contains(b)) node = node.parentElement;
    if (!node || node === a || node === b || node === document.body) return;
    var path = [];
    for (var n = node; n && n !== document.body && path.length < 4; n = n.parentElement) path.unshift(sig(n));
    shape = path.join(' > ');
    list = null;
    send({ t: 'shape', shape: shape });
    attach();
  }
  var KEY = '__mxjump';
  function here() { return location.pathname + location.hash; }
  function find(g) {
    var items = Array.prototype.slice.call(list.children);
    var wanted = [g.text, g.before, g.after].filter(Boolean);
    for (var i = 0; i < wanted.length; i++) {
      var hit = items.filter(function (n) { return text(n).indexOf(wanted[i]) === 0; }).pop();
      if (hit) return hit;
    }
  }
  function scroller(el) {
    while (el && el.scrollHeight <= el.clientHeight + 1) el = el.parentElement;
    return el || document.scrollingElement;
  }
  function seek(g, tries) {
    attach();
    var ready = here() === g.chat && list && list.isConnected;
    var hit = ready && find(g);
    if (hit) {
      sessionStorage.removeItem(KEY);
      scrolled = Date.now();
      hit.scrollIntoView({ block: 'center' });
      hit.style.outline = '3px solid #e6183a';
      return setTimeout(function () { hit.style.outline = ''; }, 4000);
    }
    if (tries > 60) {
      sessionStorage.removeItem(KEY);
      return alert('تعذر العثور على موضع الرسالة. افتح المحادثة ومرر للأعلى ثم حاول مجددا.');
    }
    if (ready && tries > 6) scroller(list).scrollTop -= innerHeight * 0.7;
    setTimeout(function () { seek(g, tries + 1); }, 400);
  }
  function jump(g) {
    if (!/^\/(?!\/)/.test(g.chat)) return;
    sessionStorage.setItem(KEY, JSON.stringify(g));
    if (here() !== g.chat) location.assign(g.chat);
    seek(g, 0);
  }
  addEventListener('click', function (e) {
    var control = e.isTrusted && e.target.closest('button,[role="button"],[role="menuitem"],li');
    if (control && DELETE.test(control.getAttribute('aria-label') || control.textContent || '')) deleted = Date.now();
  }, true);
  addEventListener('click', function (e) {
    if (!taps || !e.isTrusted) return;
    e.preventDefault();
    e.stopImmediatePropagation();
    taps.push(e.target);
    if (taps.length < 2) return;
    learn(taps[0], taps[1]);
    taps = null;
  }, true);
  addEventListener('scroll', function () {
    scrolled = Date.now();
    if (list) Array.prototype.forEach.call(list.children, remember);
  }, true);
  port.onmessage = function (e) { shape = e.data || null; attach(); };
  setInterval(attach, 1000);
  window.__recall = { teach: function () { taps = []; }, jump: jump };
  var pending = sessionStorage.getItem(KEY);
  if (pending) seek(JSON.parse(pending), 0);
  send({ t: 'ready' });
})();
