(function ghostPerm() {
  'use strict';
  var K = self.__mxGhostKit;
  if (!K) return;
  K.files.push(ghostPerm);

  var PROMPT = ['notifications', 'camera', 'microphone', 'geolocation', 'push', 'persistent-storage', 'storage-access'];
  var DESKTOP_PROMPT = ['midi', 'clipboard-read', 'local-fonts', 'window-management', 'idle-detection', 'display-capture'];
  var DESKTOP_GRANTED = ['clipboard-write', 'accelerometer', 'gyroscope', 'magnetometer', 'background-sync', 'screen-wake-lock', 'payment-handler'];

  function set(list) {
    var out = Object.create(null);
    list.forEach(function (name) { out[name] = 1; });
    return out;
  }

  K.parts.push(function permPart(win, k, G) {
    var fam = k.family(G.platform);
    var S = win.PermissionStatus && win.PermissionStatus.prototype;
    var P = win.Permissions && win.Permissions.prototype;
    if (!fam || !S || !P) return;
    var desktop = fam !== 'android';
    var prompt = set(PROMPT);
    var extra = set(desktop ? DESKTOP_PROMPT : []);
    var granted = set(desktop ? DESKTOP_GRANTED : []);
    var fallback = set(['push'].concat(DESKTOP_PROMPT, DESKTOP_GRANTED));
    var alias = new WeakMap();
    var asked = new WeakMap();

    function stateOf(name, real) {
      if (name === 'geolocation' && (G.geo || G.spot)) return real;
      if (prompt[name] || extra[name]) return real === 'granted' ? 'granted' : 'prompt';
      return granted[name] ? 'granted' : real;
    }

    k.getter(S, 'state', function (orig) {
      return function () {
        var real = orig.call(this);
        var fake = alias.get(this);
        return stateOf(fake || asked.get(this) || this.name, fake ? 'prompt' : real);
      };
    });
    k.getter(S, 'name', function (orig) {
      return function () { var real = orig.call(this); return alias.get(this) || real; };
    });

    k.method(P, 'query', function (orig) {
      return function (descriptor) {
        var name = descriptor && typeof descriptor === 'object' ? String(descriptor.name) : '';
        var pending = orig.apply(this, arguments);
        if (!name || !pending || typeof pending.then !== 'function') return pending;
        var self = this;
        var rescue = fallback[name] && (desktop || prompt[name]);
        return pending.then(function (status) {
          if (status && typeof status === 'object') asked.set(status, name);
          return status;
        }, function (error) {
          if (!rescue || !error || (error.name !== 'TypeError' && error.name !== 'NotSupportedError')) throw error;
          return orig.call(self, { name: 'notifications' }).then(function (status) {
            alias.set(status, name);
            return status;
          });
        });
      };
    });
    notification(win, k, G);
  });

  function notification(win, k) {
    var N = win.Notification;
    if (typeof N !== 'function' || !win.document) return;
    function map(value) { return value === 'denied' ? 'default' : value; }
    k.getter(N, 'permission', function (orig) {
      return function () { return map(orig.call(this)); };
    });
    k.method(N, 'requestPermission', function (orig) {
      return function (done) {
        var args = Array.prototype.slice.call(arguments);
        if (typeof done === 'function') args[0] = function (value) { return done.call(this, map(value)); };
        var asked = orig.apply(this, args);
        return asked && typeof asked.then === 'function' ? asked.then(map) : asked;
      };
    });
  }
})();
