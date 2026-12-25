  kit.viewOnce = (function () {
    var LABEL = /view[-_ ]?once|مشاهدة (واحدة|لمرة واحدة)|عرض لمرة واحدة/i;
    var NAMES = ['aria-label', 'data-testid', 'data-icon', 'data-type', 'title', 'alt', 'class'];
    var MARKED = '[data-view-once],[data-icon*="view-once" i],[data-testid*="view-once" i],[aria-label*="view once" i]';
    function labelled(el) {
      if (el.hasAttribute('data-view-once')) return true;
      return NAMES.some(function (n) { return LABEL.test(el.getAttribute(n) || ''); });
    }
    function small(el) {
      var r = el.getBoundingClientRect();
      return r.width * r.height < innerWidth * innerHeight * 0.6;
    }
    return function (el) {
      for (var n = el, depth = 0; n && depth < 8; depth++) {
        if (n.nodeType === 1) {
          if (n !== document.body && n !== document.documentElement && labelled(n)) return true;
          if (depth < 4 && small(n) && (n.matches(MARKED) || n.querySelector(MARKED))) return true;
        }
        n = n.parentNode || n.host;
      }
      return false;
    };
  })();
  kit.refusal = function (el) {
    return kit.viewOnce(el) ? 'once' : '';
  };
