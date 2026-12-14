const fs = require('fs');
const path = require('path');
const vm = require('vm');
const assert = require('assert');
const dir = path.join(__dirname, '../../app/src/main/assets/umbra/');

function track(kind) {
  return { kind, ended: false, stop() { this.ended = true; }, clone() { return track(kind); } };
}

class Stream {
  constructor(tracks) { this.tracks = tracks; }
  getTracks() { return this.tracks; }
  getAudioTracks() { return this.tracks.filter((t) => t.kind === 'audio'); }
  getVideoTracks() { return this.tracks.filter((t) => t.kind === 'video'); }
  clone() { return new Stream(this.tracks.map((t) => t.clone())); }
}

function page(cam, context) {
  const seen = { events: [], canvas: null, timers: new Set(), wired: 0, made: 0, tick() { if (this.fn) this.fn(); } };
  const node = () => ({ gain: {}, connect() {}, disconnect() {}, start() {} });
  class Audio {
    constructor() { this.state = 'running'; }
    createMediaStreamDestination() { return { stream: new Stream([track('audio')]) }; }
    createGain() { return node(); }
    createOscillator() { return node(); }
    createMediaElementSource() { seen.wired++; return node(); }
  }
  const later = (fn) => setTimeout(fn, 0);
  const element = (tag) => {
    if (tag === 'canvas') {
      seen.canvas = { getContext: context || (() => ({ drawImage() {}, fillRect() {} })), captureStream: () => new Stream([track('video')]) };
      return seen.canvas;
    }
    const el = { paused: false, readyState: 4, plays: 0, play() { el.plays++; el.paused = false; return Promise.resolve(); }, pause() {}, load() { el.loads = (el.loads || 0) + 1; }, setAttribute() {}, set src(v) { seen.video = el; later(() => el.onloadeddata()); } };
    return el;
  };
  const denied = () => Promise.reject(Object.assign(new Error('denied'), { name: 'NotAllowedError' }));
  const md = { getUserMedia: denied, enumerateDevices: () => Promise.resolve([]) };
  const world = {
    AudioContext: Audio, __mxCam: cam, navigator: { mediaDevices: md, userAgent: 'x' }, location: { origin: 'o' },
    MxBridge: { postMessage: (m) => seen.events.push(m) }, innerWidth: 400, innerHeight: 800,
    atob, Blob, MediaStream: Stream, Uint8Array, DOMException, setTimeout, clearTimeout,
    setInterval: (fn) => { seen.fn = fn; seen.timers.add(++seen.made); return seen.made; }, clearInterval: (id) => { seen.timers.delete(id); },
    URL: { createObjectURL: () => 'blob:x', revokeObjectURL() {} }, document: { createElement: element, addEventListener() {} },
    Image: class { set src(v) { later(() => this.onload()); } }, addEventListener() {},
  };
  world.window = world;
  world.top = world;
  vm.createContext(world);
  ['inject.js', 'engine.js', 'transfer.js', 'camera_data.js', 'camera.js', 'hooks.js']
    .forEach((n) => vm.runInContext(fs.readFileSync(dir + n, 'utf8'), world));
  if (cam) world.__mx.camLoad(cam.id, 0, 1, Buffer.from('abc').toString('base64'));
  return { md, seen };
}

(async () => {
  for (const kind of ['image', 'video']) {
    const { md, seen } = page({ on: true, kind, id: 'a', mime: '' });
    const stream = await md.getUserMedia({ video: true, audio: true });
    assert.strictEqual(stream.getAudioTracks().length, 1);
    assert.strictEqual(stream.getVideoTracks().length, 1);
    assert.deepStrictEqual([seen.canvas.width, seen.canvas.height], [480, 640]);
    assert.strictEqual(seen.wired, kind === 'video' ? 1 : 0);
    const settings = stream.getVideoTracks()[0].getSettings();
    assert.strictEqual(settings.deviceId, 'default');
    assert.strictEqual(settings.facingMode, 'user');
    assert.deepStrictEqual([settings.width, settings.height], [480, 640]);
    assert.strictEqual(stream.getVideoTracks()[0].label, 'Camera');
    const heard = stream.getAudioTracks()[0].getSettings();
    assert.strictEqual(heard.deviceId, 'default');
    assert.strictEqual(heard.echoCancellation, true);
    assert.strictEqual(stream.getAudioTracks()[0].label, 'Default');
    assert(stream.getVideoTracks()[0].getCapabilities().width.max >= 1280);
    if (kind === 'video') {
      const before = seen.video.plays;
      seen.video.paused = true;
      seen.tick();
      for (let i = 0; i < 40; i++) seen.tick();
      assert(seen.video.plays > before, 'paused video must be resumed');
      seen.video.onerror();
      assert.strictEqual(seen.video.loads, 1);
    }
    const copy = stream.clone();
    stream.getTracks().forEach((t) => t.stop());
    assert(!seen.events.includes('camclose') && !seen.events.includes('close'));
    await copy.getVideoTracks()[0].applyConstraints({ width: { ideal: 1280 }, aspectRatio: 16 / 9 });
    assert.deepStrictEqual([seen.canvas.width, seen.canvas.height], [1280, 720]);
    copy.getTracks().forEach((t) => t.stop());
    assert(seen.events.includes('camclose') && seen.events.includes('close'));
    assert.strictEqual(seen.timers.size, 0);
    const list = await md.enumerateDevices();
    assert.deepStrictEqual(Array.from(list, (d) => d.kind), ['audioinput', 'videoinput']);
  }
  const flips = [];
  const mirrored = page({ on: true, kind: 'video', id: 'm', mime: '', mirror: true }, () => ({ drawImage() {}, fillRect() {}, save() { flips.push('save'); }, restore() { flips.push('restore'); }, translate() {}, scale(x) { flips.push('scale' + x); } }));
  const shown = await mirrored.md.getUserMedia({ video: true, audio: false });
  mirrored.seen.video.videoWidth = 100;
  mirrored.seen.video.videoHeight = 100;
  mirrored.seen.tick();
  assert(flips.includes('scale-1'), 'mirror flips the picture');
  shown.getTracks().forEach((t) => t.stop());
  const calls = [];
  const spy = () => ({
    drawImage(...a) { calls.push(['draw', ...a]); },
    fillRect() {},
    save() { calls.push(['save']); },
    restore() { calls.push(['restore']); },
    translate(x, y) { calls.push(['translate', x, y]); },
    rotate(a) { calls.push(['rotate', a]); },
    scale(x, y) { calls.push(['scale', x, y]); },
  });
  const zoomed = page({ on: true, kind: 'video', id: 'z', mime: '', zoom: 2, turn: 90 }, spy);
  const zoomStream = await zoomed.md.getUserMedia({ video: true, audio: false });
  zoomed.seen.video.videoWidth = 100;
  zoomed.seen.video.videoHeight = 100;
  zoomed.seen.tick();
  const quarter = calls.find((c) => c[0] === 'rotate');
  assert(quarter && Math.abs(quarter[1] - Math.PI / 2) < 1e-9, 'turn rotates a quarter');
  const want = Math.max(480 / 100, 640 / 100) * 2;
  assert(calls.some((c) => c[0] === 'scale' && c[1] === want && c[2] === want), 'zoom scales the picture');
  assert(calls.some((c) => c[0] === 'draw' && c[2] === -50 && c[3] === -50 && c[4] === 100), 'picture is drawn around its centre');
  assert(calls.some((c) => c[0] === 'restore'), 'the canvas state is restored');
  zoomStream.getTracks().forEach((t) => t.stop());
  const still = page({ on: true, kind: 'video', id: 'l', mime: '', loop: false, speed: 1.5 });
  const held = await still.md.getUserMedia({ video: true, audio: false });
  assert.strictEqual(still.seen.video.loop, false);
  assert.strictEqual(still.seen.video.playbackRate, 1.5);
  const plays = still.seen.video.plays;
  still.seen.video.paused = true;
  still.seen.video.ended = true;
  for (let i = 0; i < 40; i++) still.seen.tick();
  assert.strictEqual(still.seen.video.plays, plays, 'an ended video is not restarted');
  held.getTracks().forEach((t) => t.stop());
  const plain = page({ on: true, kind: 'video', id: 'd', mime: '' });
  const normal = await plain.md.getUserMedia({ video: true, audio: false });
  assert.strictEqual(plain.seen.video.loop, true);
  assert.strictEqual(plain.seen.video.playbackRate, 1);
  normal.getTracks().forEach((t) => t.stop());
  const off = page(undefined);
  const stream = await off.md.getUserMedia({ video: true, audio: true });
  assert.strictEqual(stream.getTracks().length, 2);
  const mute = await off.md.getUserMedia({ video: true });
  assert.strictEqual(mute.getVideoTracks().length, 1);
  assert.strictEqual(mute.getAudioTracks().length, 0);
  console.log('OK: camera');
  process.exit(0);
})().catch((error) => { console.error(error); process.exit(1); });
