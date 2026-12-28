  (function () {
    var LIMIT = 314572800;
    var sources = new Map(), urls = new Map(), total = 0;
    function starts(bytes) {
      var mp4 = bytes[4] === 102 && bytes[5] === 116 && bytes[6] === 121 && bytes[7] === 112;
      var webm = bytes[0] === 26 && bytes[1] === 69 && bytes[2] === 223 && bytes[3] === 163;
      return mp4 || webm;
    }
    function forget(source) {
      sources.get(source).forEach(function (t) { t.runs.forEach(function (r) { total -= r.size; }); });
      sources.delete(source);
      urls.forEach(function (value, key) { if (value === source) urls.delete(key); });
    }
    function record(source, track, data) {
      var view = ArrayBuffer.isView(data) ? new Uint8Array(data.buffer, data.byteOffset, data.byteLength) : new Uint8Array(data);
      if (!sources.has(source) || track.over) return;
      var bytes = view.slice();
      if (starts(bytes) || !track.runs.length) track.runs.push({ parts: [], size: 0 });
      var run = track.runs[track.runs.length - 1];
      run.parts.push(bytes);
      run.size += bytes.length;
      total += bytes.length;
      sources.forEach(function (_, other) { if (total > LIMIT && other !== source) forget(other); });
      if (total > LIMIT) track.over = true;
    }
    function hook(proto, name, after) {
      var real = proto[name];
      proto[name] = new Proxy(real, {
        apply: function (target, self, args) {
          var result = Reflect.apply(target, self, args);
          try { after(self, args, result); } catch (e) {}
          return result;
        }
      });
    }
    var owners = new WeakMap();
    if (window.MediaSource && window.SourceBuffer) {
      hook(MediaSource.prototype, 'addSourceBuffer', function (source, args, buffer) {
        var track = { mime: String(args[0]).split(';')[0].trim(), runs: [], over: false };
        if (!sources.has(source)) sources.set(source, []);
        sources.get(source).push(track);
        owners.set(buffer, { source: source, track: track });
      });
      hook(SourceBuffer.prototype, 'appendBuffer', function (buffer, args) {
        var owner = owners.get(buffer);
        if (owner) record(owner.source, owner.track, args[0]);
      });
    }
    var locked = new WeakSet();
    addEventListener('encrypted', function (e) { locked.add(e.target); }, true);
    kit.mse = {
      link: function (url, source) { if (window.MediaSource && source instanceof MediaSource) urls.set(url, source); },
      has: function (url) { return urls.has(url); },
      locked: function (el) { return !!el.mediaKeys || locked.has(el); },
      tracks: function (url) {
        var list = sources.get(urls.get(url)) || [];
        if (list.some(function (t) { return t.over; })) return [];
        return list.filter(function (t) { return t.runs.length; }).map(function (t) {
          var best = t.runs.reduce(function (a, b) { return b.size > a.size ? b : a; });
          return new Blob(best.parts, { type: t.mime });
        }).sort(function (a, b) { return Number(b.type.indexOf('video/') === 0) - Number(a.type.indexOf('video/') === 0); }).slice(0, 2);
      }
    };
  })();
