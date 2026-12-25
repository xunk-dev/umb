(function ghostWorker() {
  'use strict';
  var K = self.__mxGhostKit;
  if (!K) return;
  K.files.push(ghostWorker);
  var MARK = /[?&]__mxw=[a-z0-9](?=#|$)/;

  function strip(value) {
    return typeof value === 'string' ? value.replace(MARK, '') : value;
  }

  function marked(url, kind) {
    var hash = url.indexOf('#');
    var head = hash < 0 ? url : url.slice(0, hash);
    var tail = hash < 0 ? '' : url.slice(hash);
    return head + (head.indexOf('?') < 0 ? '?' : '&') + '__mxw=' + kind + tail;
  }

  var SCRIPT_MIME = /^(?:(?:application|text)\/(?:x-)?(?:java|ecma)script|text\/jscript|text\/javascript1\.[0-5])$/;
  var URL_PARTS = ['href', 'protocol', 'host', 'hostname', 'port', 'pathname', 'search', 'hash'];

  function entryParts(win, G) {
    if (!G.entry || !win.WorkerLocation || win.document) return null;
    try { return new win.URL(G.entry); } catch (e) { return null; }
  }

  K.parts.push(function hidePart(win, k, G) {
    if (G.only === 'rtc') return;
    var L = win.WorkerLocation && win.WorkerLocation.prototype;
    var real = entryParts(win, G);
    URL_PARTS.forEach(function (key) {
      k.getter(L, key, function (orig) {
        return function () { var v = orig.call(this); return real ? real[key] : strip(v); };
      });
    });
    k.method(L, 'toString', function (orig) {
      return function () { var v = orig.call(this); return real ? real.href : strip(v); };
    });
    if (real) hideEntry(win, k, real.href);
    var SW = win.ServiceWorker && win.ServiceWorker.prototype;
    k.getter(SW, 'scriptURL', function (orig) { return function () { return strip(orig.call(this)); }; });
    var PE = win.PerformanceEntry && win.PerformanceEntry.prototype;
    k.getter(PE, 'name', function (orig) { return function () { return strip(orig.call(this)); }; });
    var PR = win.PerformanceResourceTiming && win.PerformanceResourceTiming.prototype;
    k.method(PR, 'toJSON', function (orig) {
      return function () {
        var r = orig.apply(this, arguments);
        if (r && r.name) r.name = strip(r.name);
        return r;
      };
    });
  });

  function hideEntry(win, k, href) {
    var P = win.Performance && win.Performance.prototype;
    function keep(list) {
      return list && typeof list.filter === 'function' ? list.filter(function (e) { return !e || e.name !== href; }) : list;
    }
    ['getEntries', 'getEntriesByType', 'getEntriesByName'].forEach(function (key) {
      k.method(P, key, function (orig) { return function () { return keep(orig.apply(this, arguments)); }; });
    });
  }

  K.parts.push(function workerPart(win, k, G) {
    var URLs = win.URL;
    var NativeBlob = win.Blob;
    if (!URLs || !NativeBlob || !URLs.createObjectURL) return;
    var make = URLs.createObjectURL;
    var made = {};

    function blobOf(source) {
      if (!made[source]) made[source] = make.call(URLs, new NativeBlob([source], { type: 'text/javascript' }));
      return made[source];
    }

    function scripty(href) {
      var comma = href.indexOf(',');
      var mime = comma < 0 ? '' : href.slice(5, comma).split(';')[0].trim().toLowerCase();
      return SCRIPT_MIME.test(mime);
    }

    function dataOf(source) {
      return 'data:text/javascript;charset=utf-8,' + encodeURIComponent(source);
    }

    function base() {
      return win.document ? win.document.baseURI : win.location.href;
    }

    function wrapped(href, module, pack) {
      var head = K.text({ entry: href });
      if (module) return pack('import ' + JSON.stringify(pack(head)) + ';\nimport ' + JSON.stringify(href) + ';\n');
      return pack(head + 'importScripts(' + JSON.stringify(href) + ');\n');
    }

    function entry(target, module) {
      var url = new URLs(String(target), base());
      if (url.protocol === 'blob:') return wrapped(url.href, module, blobOf);
      if (url.protocol === 'data:') return scripty(url.href) ? wrapped(url.href, module, dataOf) : target;
      var same = url.origin === win.location.origin;
      if (G.mark && same && /^https?:$/.test(url.protocol)) return marked(url.href, module ? 'm' : '1');
      return target;
    }

    ['Worker', 'SharedWorker'].forEach(function (name) {
      var Native = win[name];
      if (typeof Native !== 'function') return;
      var Fake = k.ctor(Native, function (args, target) {
        var list = Array.prototype.slice.call(args);
        if (!target) return Reflect.apply(Native, this, list);
        try {
          var options = list[1] && typeof list[1] === 'object' ? list[1] : null;
          if (list.length) list[0] = entry(list[0], !!(options && options.type === 'module'));
        } catch (e) {}
        return Reflect.construct(Native, list, target);
      });
      k.global(win, name, Fake);
    });

    var C = win.ServiceWorkerContainer && win.ServiceWorkerContainer.prototype;
    if (!G.mark) return;
    k.method(C, 'register', function (orig) {
      return function (url, options) {
        var list = Array.prototype.slice.call(arguments);
        try {
          var u = new URLs(String(url), base());
          var module = options && typeof options === 'object' && options.type === 'module';
          if (/^https?:$/.test(u.protocol) && u.origin === win.location.origin) list[0] = marked(u.href, module ? 'm' : 'w');
        } catch (e) {}
        return orig.apply(this, list);
      };
    });
  });
})();
