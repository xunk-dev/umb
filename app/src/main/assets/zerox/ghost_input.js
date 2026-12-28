(function ghostInput() {
  'use strict';
  var K = self.__mxGhostKit;
  if (!K) return;
  K.files.push(ghostInput);

  var TOUCH_EVENTS = ['touchstart', 'touchmove', 'touchend', 'touchcancel'];

  K.parts.push(function inputPart(win, k, G) {
    var fam = k.family(G.platform);
    if (!G.hideTouch || !fam || fam === 'android' || !win.document) return;
    pointer(win, k);
    capabilities(win, k);
    rawTouch(win);
  });

  function pointer(win, k) {
    var P = win.PointerEvent && win.PointerEvent.prototype;
    var d = P && Object.getOwnPropertyDescriptor(P, 'pointerType');
    if (!d || !d.get) return;
    var real = d.get;
    function touched(event) { return real.call(event) === 'touch'; }
    function swap(key, make) {
      k.getter(P, key, function (orig) {
        return function () {
          var value = orig.call(this);
          return touched(this) ? make(this, value) : value;
        };
      });
    }
    swap('pointerType', function () { return 'mouse'; });
    swap('pointerId', function () { return 1; });
    swap('width', function () { return 1; });
    swap('height', function () { return 1; });
    swap('pressure', function (event) { return event.buttons && event.type !== 'pointerup' ? 0.5 : 0; });
  }

  function capabilities(win, k) {
    var C = win.InputDeviceCapabilities && win.InputDeviceCapabilities.prototype;
    k.value(C, 'firesTouchEvents', false);
  }

  function rawTouch(win) {
    function stop(event) { event.stopImmediatePropagation(); }
    TOUCH_EVENTS.forEach(function (type) {
      try { win.addEventListener(type, stop, { capture: true, passive: true }); } catch (e) {}
    });
  }
})();
