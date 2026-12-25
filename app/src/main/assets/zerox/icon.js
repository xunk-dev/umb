(function () {
  var port = window.MxIcon;
  if (!port || window.top !== window) return;
  var SIZE = 256;

  function score(link) {
    var href = link.href.split('?')[0].toLowerCase();
    if (link.type === 'image/svg+xml' || /\.svg$/.test(href) || /^data:image\/svg/.test(href)) return 10000;
    var size = parseInt(link.getAttribute('sizes'), 10);
    if (size) return size;
    return /apple-touch/i.test(link.rel) ? 180 : 16;
  }

  function candidates() {
    var links = Array.prototype.slice.call(document.querySelectorAll('link[rel~="icon"],link[rel^="apple-touch-icon"]'));
    links.sort(function (a, b) { return score(b) - score(a); });
    var own = ['/favicon.svg', '/apple-touch-icon.png', '/favicon.ico'];
    return links.map(function (l) { return l.href; }).concat(own.map(function (p) { return location.origin + p; }));
  }

  function attempt(list, index) {
    if (index >= list.length) return;
    var image = new Image();
    image.crossOrigin = 'anonymous';
    image.onerror = function () { attempt(list, index + 1); };
    image.onload = function () {
      try {
        var canvas = document.createElement('canvas');
        var side = Math.max(1, Math.min(SIZE, image.naturalWidth || SIZE));
        canvas.width = canvas.height = side;
        canvas.getContext('2d').drawImage(image, 0, 0, side, side);
        port.postMessage(canvas.toDataURL('image/png'));
      } catch (e) {
        attempt(list, index + 1);
      }
    };
    image.src = list[index];
  }

  function vector(list) {
    var svg = list.filter(function (u) { return /\.svg(\?|$)|^data:image\/svg/i.test(u); })[0];
    if (!svg) return;
    fetch(svg).then(function (r) { return r.ok ? r.text() : ''; }).then(function (text) {
      if (text.indexOf('<svg') >= 0 && text.length <= 65536) port.postMessage(text);
    }).catch(function () {});
  }

  setTimeout(function () {
    var list = candidates();
    attempt(list, 0);
    vector(list);
  }, 2000);
})();
