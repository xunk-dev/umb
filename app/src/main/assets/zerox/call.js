(function () {
  var port = window.MxCall, Native = window.RTCPeerConnection;
  if (!port || !Native || window.top !== window || window.__call) return;
  window.__call = true;
  var peers = [], mix = null, recorder = null, queue = Promise.resolve(), live = false, quiet = 0;
  function send(m) { port.postMessage(JSON.stringify(m)); }
  function open(p) { return p.connectionState !== 'closed' && p.signalingState !== 'closed' && p.connectionState !== 'failed'; }
  function tracks(method) {
    var out = [];
    peers.filter(open).forEach(function (p) {
      p[method]().forEach(function (x) { if (x.track && x.track.readyState === 'live') out.push(x.track); });
    });
    return out;
  }
  function wire(track) {
    if (!mix || track.kind !== 'audio' || mix.used.has(track)) return;
    mix.used.add(track);
    mix.context.createMediaStreamSource(new MediaStream([track])).connect(mix.out);
  }
  function check() {
    var now = tracks('getReceivers').some(function (t) { return !t.muted; });
    if (mix) tracks('getReceivers').concat(tracks('getSenders')).forEach(wire);
    if (!now && live && ++quiet < 8) return;
    quiet = 0;
    if (now === live) return;
    live = now;
    send({ t: 'live', on: now });
    if (!now) stop();
  }
  function start() {
    if (recorder || !live) return send({ t: 'fail' });
    try {
      var context = new AudioContext();
      context.resume();
      mix = { context: context, out: context.createMediaStreamDestination(), used: new Set() };
      tracks('getReceivers').concat(tracks('getSenders')).forEach(wire);
      var video = tracks('getReceivers').filter(function (t) { return t.kind === 'video' && !t.muted; })[0];
      var list = mix.out.stream.getAudioTracks().concat(video ? [video] : []);
      var type = video ? 'video/webm' : 'audio/webm';
      recorder = new MediaRecorder(new MediaStream(list), { mimeType: type });
      recorder.ondataavailable = function (e) { if (e.data.size) push(e.data); };
      recorder.onstop = function () {
        queue = queue.then(function () { send({ t: 'end', mime: type }); });
        mix.context.close();
        mix = recorder = null;
      };
      recorder.start(1000);
      send({ t: 'started' });
    } catch (e) {
      if (mix) mix.context.close();
      mix = recorder = null;
      send({ t: 'fail' });
    }
  }
  function push(blob) {
    queue = queue.then(function () {
      return new Promise(function (done) {
        var reader = new FileReader();
        reader.onloadend = function () {
          send({ t: 'data', d: String(reader.result).split('base64,')[1] || '' });
          done();
        };
        reader.readAsDataURL(blob);
      });
    });
  }
  function stop() { if (recorder && recorder.state !== 'inactive') recorder.stop(); }
  window.RTCPeerConnection = new Proxy(Native, {
    construct: function (target, args, self) {
      var peer = Reflect.construct(target, args, self);
      peers.push(peer);
      return peer;
    }
  });
  if (window.webkitRTCPeerConnection) window.webkitRTCPeerConnection = window.RTCPeerConnection;
  port.onmessage = function (e) { if (e.data === 'start') start(); else stop(); };
  setInterval(function () { if (peers.length) check(); }, 1000);
  send({ t: 'ready' });
})();
