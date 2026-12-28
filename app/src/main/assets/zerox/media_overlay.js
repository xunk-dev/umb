  (function () {
    function alpha(color) {
      if (color === 'transparent') return 0;
      var m = /^rgba\([^)]*,\s*([\d.]+)\)$/.exec(color);
      return m ? Number(m[1]) : 1;
    }
    function painted(el) {
      return ['', '::before', '::after'].some(function (p) { return getComputedStyle(el, p || null).backgroundImage !== 'none'; });
    }
    kit.spacer = function (el) {
      return el.tagName === 'IMG' && el.complete && el.naturalWidth > 0 && el.naturalWidth <= 2 && el.naturalHeight <= 2;
    };
    function covers(el, target) {
      if (el.contains(target) || el.matches('a,button,input,textarea,select,[role="button"]')) return false;
      var a = el.getBoundingClientRect(), b = target.getBoundingClientRect();
      var w = Math.min(a.right, b.right) - Math.max(a.left, b.left);
      var h = Math.min(a.bottom, b.bottom) - Math.max(a.top, b.top);
      if (w <= 0 || h <= 0 || w * h < b.width * b.height * 0.5) return false;
      if (kit.spacer(el)) return true;
      if (/^(img|video|canvas|svg|iframe)$/i.test(el.tagName)) return false;
      if ((el.textContent || '').trim() || el.querySelector('img,video,canvas,svg,iframe,input,button,a')) return false;
      var style = getComputedStyle(el);
      if (Number(style.opacity) < 0.05) return true;
      return alpha(style.backgroundColor) < 0.05 && !painted(el);
    }
    kit.lift = function (target, x, y) {
      if (!/^(img|canvas|video)$/i.test(target.tagName) || target.ownerDocument !== document) return 0;
      var stack = target.getRootNode().elementsFromPoint(x, y), removed = 0;
      for (var i = 0; i < stack.length && stack[i] !== target; i++) {
        if (!covers(stack[i], target)) continue;
        stack[i].style.setProperty('display', 'none', 'important');
        removed++;
      }
      return removed;
    };
  })();
