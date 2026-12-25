(function () {
  if (window.__mxStealth) return;
  var meta = {
    url: /\/stories\/reel\/seen|\/direct_v2\/threads\/[^?]*\/seen\/|\/direct_v2\/[^?]*indicate_activity/,
    body: /PolarisStoriesV3SeenMutation|PolarisStoriesSeenMutation|useIGDMarkThreadAsReadMutation|useIGDMarkThreadAsReadValidationMutation|storiesUpdateSeenStateMutation/,
    frame: /\\*"label\\*"\s*:\s*\\*"21\\*"|typing_activity|indicate_activity|\\*"is_typing\\*"/
  };
  var RULES = {
    'instagram.com': meta,
    'facebook.com': meta,
    'messenger.com': meta,
    'whatsapp.com': {
      modules: [
        ['WAWebUpdateUnreadChatAction', null, ['sendSeen', 'sendSeenDebounced']],
        ['WAWebChatStateBridge', null, ['sendChatStateComposing', 'sendChatStateRecording']],
        ['WAWebStreamModel', 'Stream', ['markAvailable']]
      ]
    },
    'discord.com': { url: /\/channels\/\d+(\/messages\/\d+\/ack|\/typing)(\?|$)/ },
    'x.com': { url: /\/dm\/conversation\/[^/?]+\/(mark_read|typing)/ },
    'slack.com': { url: /\/api\/conversations\.mark(\?|$)/, frame: /"type"\s*:\s*"(user_)?typing"/ }
  };
  var host = location.hostname;
  var key = Object.keys(RULES).filter(function (d) { return host === d || host.slice(-d.length - 1) === '.' + d; })[0];
  if (!key) return;
  var rule = RULES[key], count = 0;
  window.__mxStealth = { blocked: function () { return count; } };
  var SEND_MESSAGE = /\\*"label\\*"\s*:\s*\\*"46\\*"/;
  function text(body) {
    if (typeof body === 'string') return body;
    if (body instanceof URLSearchParams) return body.toString();
    if (body instanceof FormData) return Array.from(body.entries()).map(function (p) { return p[0] + '=' + String(p[1]); }).join('&');
    if (body instanceof ArrayBuffer || ArrayBuffer.isView(body)) return new TextDecoder().decode(body);
    return '';
  }
  function hidden(url, body) {
    var hit = (rule.url && rule.url.test(String(url))) || (rule.body && /graphql/.test(String(url)) && rule.body.test(text(body)));
    if (hit) count++;
    return !!hit;
  }
  var REPLY = '{"data":{},"status":"ok","ok":true}';
  window.fetch = new Proxy(window.fetch, {
    apply: function (target, self, args) {
      var input = args[0], init = args[1] || {};
      var url = input instanceof Request ? input.url : input;
      if (!hidden(url, init.body)) return Reflect.apply(target, self, args);
      return Promise.resolve(new Response(REPLY, { status: 200, headers: { 'content-type': 'application/json' } }));
    }
  });
  var urls = new WeakMap();
  var proto = XMLHttpRequest.prototype;
  proto.open = new Proxy(proto.open, {
    apply: function (target, self, args) {
      urls.set(self, args[1]);
      return Reflect.apply(target, self, args);
    }
  });
  function answer(xhr) {
    var values = { readyState: 4, status: 200, responseText: REPLY, response: xhr.responseType === 'json' ? JSON.parse(REPLY) : REPLY };
    Object.keys(values).forEach(function (n) { Object.defineProperty(xhr, n, { configurable: true, value: values[n] }); });
    setTimeout(function () {
      ['readystatechange', 'load', 'loadend'].forEach(function (n) { xhr.dispatchEvent(new Event(n)); });
    }, 0);
  }
  proto.send = new Proxy(proto.send, {
    apply: function (target, self, args) {
      if (!hidden(urls.get(self), args[0])) return Reflect.apply(target, self, args);
      answer(self);
    }
  });
  if (navigator.sendBeacon) {
    navigator.sendBeacon = new Proxy(navigator.sendBeacon, {
      apply: function (target, self, args) {
        return hidden(args[0], args[1]) ? true : Reflect.apply(target, self, args);
      }
    });
  }
  var silenced = new WeakSet();
  function silence(entry) {
    var holder;
    try {
      holder = window.require(entry[0]);
      if (entry[1]) holder = holder[entry[1]];
    } catch (e) { return; }
    entry[2].forEach(function (name) {
      if (!holder || typeof holder[name] !== 'function' || silenced.has(holder[name])) return;
      var quiet = function () { count++; return Promise.resolve(); };
      silenced.add(quiet);
      try { Object.defineProperty(holder, name, { configurable: true, writable: true, value: quiet }); } catch (e) {}
    });
  }
  if (rule.modules) {
    setInterval(function () {
      if (typeof window.require === 'function' && document.querySelector('#pane-side')) rule.modules.forEach(silence);
    }, 500);
  }
  if (rule.frame) {
    WebSocket.prototype.send = new Proxy(WebSocket.prototype.send, {
      apply: function (target, self, args) {
        var data = text(args[0]);
        if (rule.frame.test(data) && !SEND_MESSAGE.test(data)) { count++; return; }
        return Reflect.apply(target, self, args);
      }
    });
  }
})();
