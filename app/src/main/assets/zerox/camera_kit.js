(function () {
  var K = window.__mxk;
  if (!K) return;
  var C = K.c.cam;
  var NativeWorker = window.Worker;

  function bounded(value, fallback) {
    if (typeof value === 'number') return value;
    if (!value || typeof value !== 'object') return fallback;
    if (typeof value.exact === 'number') return value.exact;
    var out = typeof value.ideal === 'number' ? value.ideal : fallback;
    if (typeof value.min === 'number') out = Math.max(out, value.min);
    if (typeof value.max === 'number') out = Math.min(out, value.max);
    return out;
  }

  function fit(value) {
    return Math.round(Math.min(1920, Math.max(160, value)));
  }

  function exact(value) {
    return !!value && typeof value === 'object' && typeof value.exact === 'number';
  }

  function ceiling(value) {
    return value && typeof value === 'object' && typeof value.max === 'number' ? value.max : 1920;
  }

  function shaped(c, w, h) {
    var square = !!c.width && !!c.height && w === h;
    if (typeof C.tall !== 'boolean' || square || exact(c.width) || exact(c.height) || exact(c.aspectRatio)) return { w: w, h: h };
    var short = Math.min(w, h);
    var out = C.tall ? { w: short, h: short * 4 / 3 } : { w: short * 4 / 3, h: short };
    var shrink = Math.min(1, ceiling(c.width) / out.w, ceiling(c.height) / out.h);
    return { w: out.w * shrink, h: out.h * shrink };
  }

  function ticker(ms, fn) {
    var worker = null;
    var timer = 0;
    function fallback() {
      if (worker) worker.terminate();
      worker = null;
      if (!timer) timer = setInterval(fn, ms);
    }
    try {
      var url = URL.createObjectURL(new Blob(['setInterval(function(){postMessage(0)},' + ms + ')'], { type: 'text/javascript' }));
      worker = new NativeWorker(url);
      worker.onmessage = fn;
      worker.onerror = fallback;
    } catch (e) {
      fallback();
    }
    return function () {
      if (worker) worker.terminate();
      clearInterval(timer);
      worker = null;
    };
  }

  K.camTicker = ticker;

  K.camSize = function (spec) {
    var c = spec && typeof spec === 'object' ? spec : {};
    var tall = window.innerHeight > window.innerWidth;
    var ratio = bounded(c.aspectRatio, 0);
    var w = bounded(c.width, 0);
    var h = bounded(c.height, 0);
    if (!w && !h) {
      if (ratio > 0) w = ratio >= 1 ? 640 : 640 * ratio;
      else w = tall ? 480 : 640;
      h = ratio > 0 ? w / ratio : (tall ? 640 : 480);
    }
    if (!w) w = ratio > 0 ? h * ratio : h * (tall ? 3 / 4 : 4 / 3);
    if (!h) h = ratio > 0 ? w / ratio : w * (tall ? 4 / 3 : 3 / 4);
    var out = shaped(c, bounded(c.width, w), bounded(c.height, h));
    return {
      w: fit(out.w),
      h: fit(out.h),
      fps: Math.min(60, Math.max(5, bounded(c.frameRate, 30) || 30))
    };
  };
})();
