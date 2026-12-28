(function ghostRun() {
  'use strict';
  var K = self.__mxGhostKit;
  try { delete self.__mxGhostKit; } catch (e) {}
  if (!K) return;
  K.files.push(ghostRun);

  K.parts.push(function framePart(win, k) {
    if (!win.document || !win.Node || !win.Element) return;

    function adopt(child) {
      try {
        if (!child || child === win || !child.Function) return;
        K.run(child);
      } catch (e) {}
    }

    function sweep() {
      try {
        for (var i = 0; i < win.length; i++) adopt(win[i]);
      } catch (e) {}
    }

    function after(orig) {
      return function () {
        var out = orig.apply(this, arguments);
        if (win.length) sweep();
        return out;
      };
    }

    [win.HTMLIFrameElement, win.HTMLFrameElement, win.HTMLObjectElement, win.HTMLEmbedElement].forEach(function (C) {
      var P = C && C.prototype;
      k.getter(P, 'contentWindow', function (orig) {
        return function () { var w = orig.call(this); adopt(w); return w; };
      });
      k.getter(P, 'contentDocument', function (orig) {
        return function () { var d = orig.call(this); if (d) adopt(d.defaultView); return d; };
      });
    });
    var N = win.Node.prototype;
    ['appendChild', 'insertBefore', 'replaceChild'].forEach(function (key) { k.method(N, key, after); });
    var E = win.Element.prototype;
    ['append', 'prepend', 'after', 'before', 'replaceWith', 'insertAdjacentElement', 'insertAdjacentHTML', 'setHTMLUnsafe'].forEach(function (key) {
      k.method(E, key, after);
    });
    ['innerHTML', 'outerHTML'].forEach(function (key) {
      k.setter(E, key, function (orig) {
        return function (v) { orig.call(this, v); if (win.length) sweep(); };
      });
    });
    var SR = win.ShadowRoot && win.ShadowRoot.prototype;
    k.setter(SR, 'innerHTML', function (orig) {
      return function (v) { orig.call(this, v); if (win.length) sweep(); };
    });
    var D = win.Document && win.Document.prototype;
    ['write', 'writeln', 'append', 'prepend'].forEach(function (key) { k.method(D, key, after); });
  });

  K.run(self);
})();
