(function () {
  var port = window.MxNotify;
  if (!port || window.top !== window) return;
  function post(title, options) {
    port.postMessage(JSON.stringify({
      title: String(title || '').slice(0, 100),
      body: String((options && options.body) || '').slice(0, 200)
    }));
  }
  function Shim(title, options) {
    post(title, options);
    this.close = function () {};
    this.addEventListener = function () {};
    this.removeEventListener = function () {};
    this.dispatchEvent = function () { return false; };
  }
  Shim.permission = 'granted';
  Shim.maxActions = 0;
  Shim.requestPermission = function (done) {
    if (done) done('granted');
    return Promise.resolve('granted');
  };
  window.Notification = Shim;
  var perms = navigator.permissions;
  if (perms && perms.query) {
    var query = perms.query.bind(perms);
    perms.query = function (descriptor) {
      var asked = query(descriptor);
      if (!descriptor || descriptor.name !== 'notifications') return asked;
      return asked.then(function (status) {
        Object.defineProperty(status, 'state', { configurable: true, get: function () { return 'granted'; } });
        return status;
      });
    };
  }
  if (window.ServiceWorkerRegistration) {
    window.ServiceWorkerRegistration.prototype.showNotification = function (title, options) {
      post(title, options);
      return Promise.resolve();
    };
  }
})();
