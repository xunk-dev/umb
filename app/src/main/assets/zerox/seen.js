(function () {
  var done = {};
  function note(kind) {
    if (done[kind]) return;
    try {
      if (!window.MxBridge) return;
      done[kind] = true;
      window.MxBridge.postMessage('read|' + kind);
    } catch (e) {}
  }
  // A Proxy keeps name, length and native-looking source text.
  function wrap(fn, kind) {
    return new Proxy(fn, {
      apply: function (target, self, args) {
        note(kind);
        return Reflect.apply(target, self, args);
      }
    });
  }
  function on(holder, key, kind) {
    try {
      var found = holder && Object.getOwnPropertyDescriptor(holder, key);
      if (!found || !found.configurable) return;
      if (typeof found.value === 'function') found.value = wrap(found.value, kind);
      else if (found.get) found.get = wrap(found.get, kind);
      else return;
      Object.defineProperty(holder, key, found);
    } catch (e) {}
  }
  function watch(owner, keys, kind) {
    keys.split(' ').forEach(function (key) {
      on(window[owner] && window[owner].prototype, key, kind);
    });
  }
  watch('HTMLCanvasElement', 'toDataURL toBlob', 'canvas');
  watch('CanvasRenderingContext2D', 'getImageData', 'canvas');
  watch('CanvasRenderingContext2D', 'measureText', 'text');
  watch('WebGLRenderingContext', 'getParameter', 'webgl');
  watch('WebGL2RenderingContext', 'getParameter', 'webgl');
  watch('Date', 'getTimezoneOffset', 'zone');
  watch('Navigator', 'userAgent platform', 'agent');
  watch('Navigator', 'language languages', 'language');
  watch('Navigator', 'hardwareConcurrency deviceMemory', 'hardware');
  watch('Navigator', 'getBattery', 'battery');
  watch('Screen', 'width height availWidth availHeight colorDepth', 'screen');
  watch('Geolocation', 'getCurrentPosition watchPosition', 'location');
  watch('OfflineAudioContext', 'startRendering', 'audio');
  watch('MediaDevices', 'enumerateDevices', 'devices');
  on(window.navigator && window.navigator.mediaDevices, 'enumerateDevices', 'devices');
})();
