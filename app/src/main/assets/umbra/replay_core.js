(function () {
  var port = window.MxReplay;
  if (!port || window.top !== window || window.__mxr) return;
  var R = { port: port, handlers: {}, state: 'idle' };
  window.__mxr = R;

  R.send = function (msg) {
    try { port.postMessage(JSON.stringify(msg)); } catch (e) {}
  };

  R.on = function (cmd, fn) { R.handlers[cmd] = fn; };

  R.now = function () {
    return window.performance && performance.now ? performance.now() : Date.now();
  };

  port.onmessage = function (event) {
    var msg;
    try { msg = JSON.parse(event.data); } catch (e) { return; }
    var fn = msg && R.handlers[msg.cmd];
    if (fn) fn(msg);
  };

  setTimeout(function () { R.send({ t: 'hello', url: location.href }); }, 0);
})();
