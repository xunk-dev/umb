(function () {
  var port = window.MxForm;
  if (!port) return;
  try { delete window.MxForm; } catch (e) {}
  var STEP = 786432, KEPT = 4, held = new Map();
  function send(m) { port.postMessage(JSON.stringify(m)); }
  function lines(v) { return String(v).replace(/\r\n|\r|\n/g, '\r\n'); }
  function quote(v) { return lines(v).replace(/\r/g, '%0D').replace(/\n/g, '%0A').replace(/"/g, '%22'); }
  function plain(v) { return typeof v === 'string' ? v : v.name; }
  function multipart(list) {
    var edge = '----mx' + Math.random().toString(36).slice(2);
    var out = [];
    list.forEach(function (p) {
      var head = '--' + edge + '\r\nContent-Disposition: form-data; name="' + quote(p[0]) + '"';
      if (typeof p[1] === 'string') out.push(head + '\r\n\r\n' + lines(p[1]) + '\r\n');
      else out.push(head + '; filename="' + quote(p[1].name) + '"\r\nContent-Type: ' +
        (p[1].type || 'application/octet-stream') + '\r\n\r\n', p[1], '\r\n');
    });
    out.push('--' + edge + '--\r\n');
    return { type: 'multipart/form-data; boundary=' + edge, body: new Blob(out) };
  }
  function encode(list, kind) {
    if (/^multipart\//i.test(kind)) return multipart(list);
    var pairs = list.map(function (p) { return [lines(p[0]), lines(plain(p[1]))]; });
    if (/^text\/plain/i.test(kind)) {
      var text = pairs.map(function (p) { return p[0] + '=' + p[1] + '\r\n'; }).join('');
      return { type: 'text/plain', body: new Blob([text]) };
    }
    return { type: 'application/x-www-form-urlencoded', body: new Blob([new URLSearchParams(pairs).toString()]) };
  }
  function remember(form, button) {
    function read(own, name) { return (button && button.getAttribute(own)) || form.getAttribute(name) || ''; }
    if (read('formmethod', 'method').toLowerCase() !== 'post') return;
    var url = new URL(read('formaction', 'action') || location.href, document.baseURI);
    if (url.protocol !== 'https:') return;
    url.hash = '';
    var data = button ? new FormData(form, button) : new FormData(form);
    var id = Math.random().toString(36).slice(2) + Date.now().toString(36);
    held.set(id, { list: Array.from(data), kind: read('formenctype', 'enctype') });
    if (held.size > KEPT) held.delete(held.keys().next().value);
    send({ t: 'form', id: id, url: url.href });
  }
  function safely(form, button) {
    try { remember(form, button); } catch (e) {}
  }
  function upload(id, body, from) {
    if (from >= body.size) return send({ t: 'done', id: id });
    var reader = new FileReader();
    reader.onload = function () {
      send({ t: 'part', id: id, d: String(reader.result).split('base64,')[1] || '' });
      setTimeout(function () { upload(id, body, from + STEP); }, 10);
    };
    reader.onerror = function () { send({ t: 'fail', id: id }); };
    reader.readAsDataURL(body.slice(from, from + STEP));
  }
  port.onmessage = function (e) {
    var got = held.get(e.data);
    if (!got) return send({ t: 'fail', id: e.data });
    held.delete(e.data);
    var out = encode(got.list, got.kind);
    send({ t: 'head', id: e.data, type: out.type, size: out.body.size });
    upload(e.data, out.body, 0);
  };
  addEventListener('submit', function (e) {
    if (!e.defaultPrevented) safely(e.target, e.submitter);
  });
  HTMLFormElement.prototype.submit = new Proxy(HTMLFormElement.prototype.submit, {
    apply: function (target, self, args) {
      safely(self);
      return Reflect.apply(target, self, args);
    }
  });
})();
