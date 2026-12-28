  (function () {
    var FULL = ['data-full', 'data-full-src', 'data-zoom-src', 'data-original', 'data-large', 'data-hires', 'data-src'];
    function largest(set) {
      var best = '', size = 0;
      (set || '').split(/,\s+/).forEach(function (part) {
        var bits = part.trim().split(/\s+/);
        var value = parseFloat(bits[1]) || 1;
        if (bits[0] && value > size) { size = value; best = bits[0]; }
      });
      return best;
    }
    function candidates(el) {
      var found = FULL.map(function (n) { return el.getAttribute(n); });
      found.push(largest(el.getAttribute('srcset') || el.getAttribute('data-srcset')));
      var link = el.closest('a[href]');
      if (link && /\.(jpe?g|png|webp|gif|avif)(\?|$)/i.test(link.href)) found.push(link.href);
      return found.filter(Boolean).map(function (u) {
        try { return new URL(u, el.baseURI).href; } catch (e) { return ''; }
      }).filter(function (u, i, all) { return /^(https|blob|data):/.test(u) && all.indexOf(u) === i; });
    }
    function load(url) {
      return new Promise(function (done) {
        var image = new Image(), timer = setTimeout(function () { done(null); }, 8000);
        image.onload = function () { clearTimeout(timer); done({ url: url, width: image.naturalWidth }); };
        image.onerror = function () { clearTimeout(timer); done(null); };
        image.src = url;
      });
    }
    kit.sharpen = function (el, shown) {
      if (el.tagName !== 'IMG') return Promise.resolve({ url: shown });
      var have = el.naturalWidth || 0;
      var list = candidates(el).filter(function (u) { return u !== shown; });
      return Promise.all(list.map(load)).then(function (loaded) {
        var best = null;
        loaded.forEach(function (c) { if (c && c.width > (best ? best.width : have)) best = c; });
        return { url: best ? best.url : shown };
      });
    };
  })();
