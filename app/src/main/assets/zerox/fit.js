(function (cfg) {
  'use strict';
  if (window !== window.top) return;
  var MAX = 1600, SLACK = 8, TRIES = 3, PHONE_STRETCH = 2;
  var width = cfg.base, path = '', tries = 0, timer = 0, own = new WeakMap();

  function metas() { return document.querySelectorAll('meta[name=viewport]'); }

  function put() {
    var all = metas();
    if (!width) return all.forEach(restore);
    var content = 'width=' + width;
    all.forEach(function (m) {
      var now = m.getAttribute('content');
      if (now === content) return;
      own.set(m, now);
      m.setAttribute('content', content);
    });
    if (!all.length && document.head) add(content);
  }

  function add(content) {
    var m = document.createElement('meta');
    m.name = 'viewport';
    m.content = content;
    own.set(m, null);
    document.head.appendChild(m);
  }

  function restore(m) {
    if (!own.has(m)) return;
    var old = own.get(m);
    own.delete(m);
    if (old === null) m.remove(); else m.setAttribute('content', old);
  }

  function clipped(el) {
    return !!el && /hidden|clip/.test(getComputedStyle(el).overflowX);
  }

  function typing() {
    var a = document.activeElement;
    return !!a && (a.isContentEditable || /^(INPUT|TEXTAREA)$/.test(a.tagName));
  }

  function settle(w) {
    width = w;
    put();
    later(600);
  }

  function measure() {
    var root = document.documentElement;
    if (!cfg.fit || !root || tries >= TRIES || typing()) return;
    if (clipped(root) || clipped(document.body)) return;
    var limit = cfg.cap || MAX;
    var need = Math.min(root.scrollWidth, limit);
    if (need <= root.clientWidth + SLACK || need <= width) return;
    if (!cfg.base && !tries && need > root.clientWidth * PHONE_STRETCH) return;
    if (tries && width < limit) {
      tries = TRIES;
      return settle(cfg.base);
    }
    tries++;
    settle(need);
  }

  function later(ms) {
    clearTimeout(timer);
    timer = setTimeout(check, ms);
  }

  function route() {
    return location.pathname + (/^#[!\/]/.test(location.hash) ? location.hash : '');
  }

  function check() {
    if (route() !== path) {
      path = route();
      tries = 0;
      if (width !== cfg.base) {
        width = cfg.base;
        put();
        return later(600);
      }
    }
    measure();
  }

  function touches(records) {
    return records.some(function (r) {
      if (r.type === 'attributes') return r.target.nodeName === 'META';
      return Array.prototype.some.call(r.addedNodes, function (n) { return n.nodeName === 'META' || n.nodeName === 'HEAD'; });
    });
  }

  var DEVICE = /\b((?:min-|max-)?)device-width\b/g;

  function asLayout(text) { return String(text).replace(DEVICE, '$1width'); }

  function fixMedia(media) {
    if (media && DEVICE.test(media.mediaText)) media.mediaText = asLayout(media.mediaText);
    DEVICE.lastIndex = 0;
  }

  function fixRules(rules) {
    Array.prototype.forEach.call(rules, function (rule) {
      fixMedia(rule.media);
      if (rule.styleSheet) fixSheet(rule.styleSheet);
      if (rule.cssRules) fixRules(rule.cssRules);
    });
  }

  function fixSheet(sheet) {
    try {
      fixMedia(sheet.media);
      fixRules(sheet.cssRules);
    } catch (e) {}
  }

  function sheets() { Array.prototype.forEach.call(document.styleSheets, fixSheet); }

  function stylesFollow() {
    window.matchMedia = new Proxy(window.matchMedia, {
      apply: function (real, self, args) {
        if (args.length) args[0] = asLayout(args[0]);
        return Reflect.apply(real, self, args);
      }
    });
    document.addEventListener('DOMContentLoaded', sheets);
    window.addEventListener('load', sheets);
    document.addEventListener('load', function (e) {
      if (e.target && /^(LINK|STYLE)$/.test(e.target.nodeName)) sheets();
    }, true);
  }

  function answer(target, key, value) {
    var own = target && Object.getOwnPropertyDescriptor(target, key);
    if (!own || !own.get) return;
    var real = own.get;
    own.get = new Proxy(real, {
      apply: function (fn, self, args) {
        var actual = Reflect.apply(fn, self, args);
        return value(actual, self);
      }
    });
    try { Object.defineProperty(target, key, own); } catch (e) {}
  }

  function screenFollows() {
    var P = window.Screen && window.Screen.prototype;
    if (!P) return;
    var realWidth = Object.getOwnPropertyDescriptor(P, 'width').get;
    var realHeight = Object.getOwnPropertyDescriptor(P, 'height').get;
    function wide() { return width; }
    function tall() { return Math.round(width * realHeight.call(screen) / realWidth.call(screen)); }
    answer(P, 'width', wide);
    answer(P, 'availWidth', wide);
    answer(P, 'height', tall);
    answer(P, 'availHeight', tall);
    answer(window, 'outerWidth', function () { return window.innerWidth; });
    answer(window, 'outerHeight', function () { return window.innerHeight; });
  }

  if (cfg.screen) {
    screenFollows();
    stylesFollow();
  }
  new MutationObserver(function (records) {
    if (width && touches(records)) put();
    if (route() !== path) later(800);
  }).observe(document, { childList: true, subtree: true, attributes: true, attributeFilter: ['content'] });
  put();
  document.addEventListener('DOMContentLoaded', function () { put(); later(300); });
  window.addEventListener('load', function () { later(500); setTimeout(measure, 2500); });
  window.addEventListener('hashchange', function () { later(800); });
  window.addEventListener('orientationchange', function () { tries = 0; width = cfg.base; put(); later(800); });
})(__CFG__);
