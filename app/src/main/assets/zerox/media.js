(function () {
  var port = window.MxMedia;
  if (!port || window.top !== window || window.__mxPick) return;
  var kept = new Map(), held = 0, x = 0, y = 0, chosen = '', busy = false, cancelled = false;
  function send(m) { port.postMessage(JSON.stringify(m)); }
  var create = URL.createObjectURL;
  URL.createObjectURL = new Proxy(create, {
    apply: function (target, self, args) {
      var url = Reflect.apply(target, self, args);
      var blob = args[0];
      if (blob instanceof Blob) {
        kept.set(url, blob);
        held += blob.size;
        kept.forEach(function (old, key) {
          if ((kept.size > 300 || held > 314572800) && key !== url) { held -= old.size; kept.delete(key); }
        });
      } else kit.mse.link(url, blob);
      return url;
    }
  });
  addEventListener('touchstart', function (e) {
    var t = e.touches[0];
    x = t.clientX;
    y = t.clientY;
  }, { capture: true, passive: true });
  function background(el, pseudo) {
    var back = /url\(["']?((?:blob|https|data):.*?)["']?\)/.exec(getComputedStyle(el, pseudo).backgroundImage);
    return back ? back[1] : '';
  }
  function source(el) {
    var tag = el.tagName.toLowerCase();
    if (tag === 'canvas') {
      try { return { url: el.toDataURL('image/png') }; } catch (e) { return { url: '' }; }
    }
    if (tag === 'video') return { url: el.currentSrc || el.src || (el.querySelector('source') || {}).src || el.poster || '' };
    if (tag === 'audio') return { url: el.currentSrc || el.src || (el.querySelector('source') || {}).src || '' };
    if (tag === 'img') return { url: kit.spacer(el) ? '' : el.currentSrc || el.src || el.getAttribute('data-src') || '' };
    if (tag === 'image') return { url: (el.href && el.href.baseVal) || '' };
    if (el.matches('a[download],a[href^="blob:"]')) return { url: el.href };
    return { url: background(el) || background(el, '::before') || background(el, '::after') };
  }
  function every(root, out) {
    var list = root.querySelectorAll('*');
    for (var i = 0; i < list.length && out.length < 6000; i++) {
      out.push(list[i]);
      if (list[i].shadowRoot) every(list[i].shadowRoot, out);
    }
    return out;
  }
  function inside(frame, px, py) {
    var doc = null;
    try { doc = frame.contentDocument; } catch (e) {}
    if (!doc) return null;
    var r = frame.getBoundingClientRect();
    return at(doc, px - r.left - frame.clientLeft, py - r.top - frame.clientTop);
  }
  function at(doc, px, py) {
    var best = null, rank = Infinity;
    every(doc, []).forEach(function (el) {
      var r = el.getBoundingClientRect();
      if (px < r.left || px > r.right || py < r.top || py > r.bottom || r.width * r.height < 1600) return;
      if (el.ownerDocument.defaultView.getComputedStyle(el).visibility === 'hidden') return;
      var found = el.tagName === 'IFRAME' ? inside(el, px, py) : source(el);
      if (!found || !found.url) return;
      var player = /^(video|audio)$/i.test(el.tagName);
      var score = r.width * r.height * (player ? 0.01 : 1);
      if (score < rank) { rank = score; best = { el: found.el || el, url: found.url }; }
    });
    return best;
  }
  function refuse(why) {
    chosen = '';
    send({ t: 'refused', why: why });
  }
  window.__mxPick = function () {
    chosen = '';
    var hit = at(document, x, y);
    if (!hit) return false;
    var why = kit.refusal(hit.el);
    if (!why && kit.mse.has(hit.url) && kit.mse.locked(hit.el)) why = 'locked';
    if (why) { refuse(why); return true; }
    kit.lift(hit.el, x, y);
    kit.sharpen(hit.el, hit.url).then(function (got) {
      chosen = got.url;
      send({ t: 'found', url: chosen });
    });
    return true;
  };
  var timer = 0;
  function cancel() { clearTimeout(timer); }
  addEventListener('touchstart', function (e) {
    cancel();
    if (e.touches.length !== 1 || e.target.closest('input,textarea,[contenteditable="true"]')) return;
    timer = setTimeout(window.__mxPick, 700);
  }, { capture: true, passive: true });
  addEventListener('touchmove', function (e) {
    var t = e.touches[0];
    if (Math.abs(t.clientX - x) > 10 || Math.abs(t.clientY - y) > 10) cancel();
  }, { capture: true, passive: true });
  ['touchend', 'touchcancel', 'scroll'].forEach(function (n) { addEventListener(n, cancel, { capture: true, passive: true }); });
  function read(blob) {
    return new Promise(function (done, fail) {
      var reader = new FileReader();
      reader.onload = function () { done(String(reader.result).split('base64,')[1] || ''); };
      reader.onerror = fail;
      reader.readAsDataURL(blob);
    });
  }
  function upload(blob, of, name) {
    send({ t: 'open', mime: blob.type, size: blob.size, of: of || 1, name: name || '' });
    function part(from) {
      if (cancelled) return;
      if (from >= blob.size) return send({ t: 'end' });
      return read(blob.slice(from, from + 786432)).then(function (d) {
        if (cancelled) return;
        send({ t: 'data', d: d });
        return new Promise(function (next) { setTimeout(next, 10); }).then(function () { return part(from + 786432); });
      });
    }
    return part(0);
  }
  window.__mxSave = function (url) {
    if (busy || !(kept.has(url) || /^blob:/.test(url))) return false;
    chosen = url;
    send({ t: 'save' });
    return true;
  };
  function assemble(url) {
    var list = kit.mse.tracks(url);
    if (!list.length) return Promise.reject(new Error('empty'));
    return list.reduce(function (last, blob) {
      return last.then(function () { return upload(blob, list.length); });
    }, Promise.resolve());
  }
  function whole(url) {
    var ready = kept.get(url);
    return (ready ? Promise.resolve(ready) : fetch(url).then(function (r) {
      if (!r.ok) throw new Error('http');
      return r.blob();
    })).then(function (b) { if (!b.size) throw new Error('empty'); return upload(b); });
  }
  var FILES = /\.(zip|rar|7z|tar|t?gz|bz2|xz|zst|apk|apks|xapk|iso|exe|msi|dmg|torrent|od[tsp]|rtf|docx?|xlsx?|pptx?|pdf|csv|epub)$/i;
  function attachment(e) {
    if (e.defaultPrevented || e.button !== 0 || e.ctrlKey || e.metaKey || !e.target.closest) return null;
    var a = e.target.closest('a[href]');
    if (!a || a.protocol !== 'https:' || a.origin !== location.origin) return null;
    return a.hasAttribute('download') || FILES.test(a.pathname) ? a : null;
  }
  function title(response, a) {
    var header = response.headers.get('content-disposition') || '';
    var wide = /filename\*=UTF-8''([^;]+)/i.exec(header);
    var plain = /filename="?([^";]+)/i.exec(header);
    try { if (wide) return decodeURIComponent(wide[1]); } catch (e) {}
    if (plain) return plain[1];
    var last = a.pathname.split('/').pop();
    try { last = decodeURIComponent(last); } catch (e) {}
    return a.getAttribute('download') || last || 'file';
  }
  function once(a) {
    busy = true;
    cancelled = false;
    send({ t: 'started' });
    fetch(a.href, { credentials: 'same-origin', cache: 'no-store' }).then(function (r) {
      if (!r.ok) throw new Error('http');
      var h = r.headers;
      var viewer = !a.hasAttribute('download') && !h.get('content-disposition') && /text\/html/i.test(h.get('content-type') || '');
      if (viewer) return location.assign(a.href);
      return r.blob().then(function (b) {
        if (!b.size) throw new Error('empty');
        return upload(b, 1, title(r, a));
      });
    }).catch(function () { send({ t: 'fail' }); }).then(function () { busy = false; });
  }
  addEventListener('click', function (e) {
    var a = attachment(e);
    if (!a) return;
    e.preventDefault();
    if (!busy) once(a);
  });
  port.onmessage = function (e) {
    if (e.data === 'stop') cancelled = true;
    if (e.data !== 'get' || !chosen || busy) return;
    busy = true;
    cancelled = false;
    (kit.mse.has(chosen) ? assemble(chosen) : whole(chosen))
      .catch(function () { send({ t: 'fail' }); })
      .then(function () { busy = false; });
  };
})();
