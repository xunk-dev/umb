const WEBDRIVER = () => ({
  value: navigator.webdriver, has: 'webdriver' in navigator, own: Object.getOwnPropertyDescriptor(navigator, 'webdriver') === undefined,
  keys: Object.keys(navigator).length, text: Function.prototype.toString.call(Object.getOwnPropertyDescriptor(Navigator.prototype, 'webdriver').get),
  flags: (({ enumerable, configurable, set }) => [enumerable, configurable, set === undefined])(Object.getOwnPropertyDescriptor(Navigator.prototype, 'webdriver')),
});

const FRAMES = () => new Promise((resolve) => {
  const read = (w) => {
    const gl = w.document.createElement('canvas').getContext('webgl');
    gl.getExtension('WEBGL_debug_renderer_info');
    const c = w.document.createElement('canvas').getContext('2d');
    c.font = '16px monospace';
    return {
      webdriver: w.navigator.webdriver, mx: w.Object.getOwnPropertyNames(w).filter((n) => /^__mx/.test(n)), renderer: gl.getParameter(0x9246),
      width: c.measureText('Hello fingerprint 123').width, platform: w.navigator.platform,
      text: w.Function.prototype.toString.call(w.WebGLRenderingContext.prototype.getParameter),
    };
  };
  const plain = document.createElement('iframe');
  document.body.appendChild(plain);
  const doc = document.createElement('iframe');
  doc.srcdoc = '<p>x</p>';
  doc.onload = () => resolve({ top: read(window), plain: read(plain.contentWindow), srcdoc: read(doc.contentWindow) });
  document.body.appendChild(doc);
});

const WORKER = () => {
  const gl = new OffscreenCanvas(8, 8).getContext('webgl');
  const c = new OffscreenCanvas(8, 8).getContext('2d');
  c.font = '16px monospace';
  if (gl) gl.getExtension('WEBGL_debug_renderer_info');
  return Promise.resolve(navigator.permissions.query({ name: 'notifications' })).then((s) => ({
    webdriver: navigator.webdriver, mx: Object.getOwnPropertyNames(self).filter((n) => /^__mx/.test(n)), renderer: gl ? gl.getParameter(0x9246) : null,
    width: c.measureText('Hello fingerprint 123').width, notifications: s.state, platform: navigator.platform,
  }));
};

const FONTS = (names) => {
  const c = document.createElement('canvas').getContext('2d');
  const w = (f) => { c.font = '72px ' + f; return c.measureText('mmmmmmmmmmlli').width; };
  const bases = ['monospace', 'sans-serif', 'serif'];
  const base = bases.map(w);
  const has = (n) => bases.some((b, i) => w('"' + n + '", ' + b) !== base[i]);
  return { has: Object.fromEntries(names.map((n) => [n, has(n)])), size: document.fonts.size, iter: Array.from(document.fonts).length, sample: names.map((n) => w('"' + n + '", sans-serif')) };
};

const GL = () => {
  const out = {};
  for (const v of ['webgl', 'webgl2']) {
    const gl = new OffscreenCanvas(8, 8).getContext(v);
    if (!gl) { out[v] = null; continue; }
    const before = gl.getParameter(0x9246);
    gl.getExtension('WEBGL_debug_renderer_info');
    const fmt = (types) => types.map((t) => { const f = gl.getShaderPrecisionFormat(35632, t); return [f.rangeMin, f.rangeMax, f.precision]; });
    out[v] = {
      before, vendor: gl.getParameter(0x9245), renderer: gl.getParameter(0x9246), maxTex: gl.getParameter(3379), dims: Array.from(gl.getParameter(3386)),
      dimsType: gl.getParameter(3386).constructor.name, vert: gl.getParameter(36347), point: Array.from(gl.getParameter(33901)), line: Array.from(gl.getParameter(33902)),
      ext: gl.getSupportedExtensions(), listed: gl.getSupportedExtensions().every((n) => !!gl.getExtension(n)), astc: gl.getExtension('WEBGL_compressed_texture_astc'),
      pvrtc: gl.getExtension('WEBKIT_WEBGL_compressed_texture_pvrtc'), floats: fmt([36338, 36337, 36336]), ints: fmt([36341, 36340, 36339]),
      d3: v === 'webgl2' ? gl.getParameter(32883) : 0, layers: v === 'webgl2' ? gl.getParameter(35071) : 0,
    };
  }
  return out;
};

const GPU_STUB = () => {
  const i = new GPUAdapterInfo();
  return { vendor: i.vendor, arch: i.architecture, device: i.device, description: i.description, fallback: new GPUAdapter().isFallbackAdapter };
};

const RECTS = () => {
  const host = document.createElement('div');
  host.style.cssText = 'position:absolute;left:10.3px;top:20.7px;font:15px monospace';
  document.body.appendChild(host);
  const texts = Array.from({ length: 24 }, (_, i) => 'Sample text number ' + i + ' ' + 'x'.repeat(i) + 'i'.repeat(i % 5));
  const spans = texts.map((t) => { const s = document.createElement('span'); s.textContent = t; host.appendChild(s); host.appendChild(document.createElement('br')); return s; });
  const box = document.createElement('div');
  box.style.cssText = 'position:absolute;width:100px;height:50px;left:5px;top:5px';
  document.body.appendChild(box);
  const range = document.createRange();
  range.selectNodeContents(spans[3]);
  const c = document.createElement('canvas').getContext('2d');
  c.font = '15px monospace';
  const tm = texts.map((t) => { const m = c.measureText(t); return [m.width, m.actualBoundingBoxRight, m.actualBoundingBoxAscent]; });
  const b = box.getBoundingClientRect();
  return {
    rb: spans.map((s) => { const r = s.getBoundingClientRect(); return [r.x, r.y, r.width, r.height, r.right - (r.x + r.width)]; }),
    rl: spans.map((s) => s.getClientRects()[0].width), range: range.getBoundingClientRect().width, tm,
    again: texts.map((t) => c.measureText(t).width), box: [b.x, b.y, b.width, b.height],
  };
};

const AUDIO = async () => {
  const render = async (order) => {
    const ac = new OfflineAudioContext(1, 5000, 44100);
    const o = ac.createOscillator();
    o.type = 'triangle';
    o.frequency.value = 10000;
    const comp = ac.createDynamicsCompressor();
    o.connect(comp);
    comp.connect(ac.destination);
    o.start(0);
    const buf = await ac.startRendering();
    const copy = new Float32Array(100);
    if (order === 'part-first') buf.copyFromChannel(copy, 0, 4500);
    const whole = new Float32Array(5000);
    if (order === 'copy-first') buf.copyFromChannel(whole, 0, 0);
    const data = buf.getChannelData(0);
    if (order === 'get-first') buf.copyFromChannel(whole, 0, 0);
    if (order !== 'part-first') buf.copyFromChannel(copy, 0, 4500);
    return { data: Array.from(data), whole: Array.from(whole), part: Array.from(copy), reduction: typeof comp.reduction };
  };
  const ac = new AudioContext();
  const an = ac.createAnalyser();
  const bins = an.frequencyBinCount;
  const f = new Float32Array(bins + 8).fill(7);
  const u = new Uint8Array(bins + 8).fill(9);
  const t = new Float32Array(an.fftSize + 8).fill(7);
  an.getFloatFrequencyData(f);
  an.getByteFrequencyData(u);
  an.getFloatTimeDomainData(t);
  await ac.close();
  return { copyFirst: await render('copy-first'), getFirst: await render('get-first'), partFirst: await render('part-first'), tail: [f.slice(bins).every((v) => v === 7), u.slice(bins).every((v) => v === 9), t.slice(an.fftSize).every((v) => v === 7)] };
};

const PERMS = async () => {
  const q = async (n) => { try { return (await navigator.permissions.query({ name: n })).state; } catch (e) { return 'ERR ' + e.name; } };
  const st = await navigator.permissions.query({ name: 'camera' });
  const r = { notif: typeof Notification === 'undefined' ? 'n/a' : Notification.permission, name: st.name, inst: st instanceof PermissionStatus };
  for (const n of ['notifications', 'camera', 'microphone', 'geolocation', 'clipboard-write', 'accelerometer', 'push']) r[n] = await q(n);
  return r;
};

const MIDI = async () => {
  const s = await navigator.permissions.query({ name: 'midi' });
  return [s.state, s.name, s instanceof PermissionStatus];
};

const NATIVE = () => {
  const rows = [[WebGLRenderingContext.prototype, 'getParameter'], [WebGLRenderingContext.prototype, 'getSupportedExtensions'], [WebGLRenderingContext.prototype, 'getExtension'],
    [WebGLRenderingContext.prototype, 'getShaderPrecisionFormat'], [WebGL2RenderingContext.prototype, 'getParameter'], [Element.prototype, 'getBoundingClientRect'],
    [Element.prototype, 'getClientRects'], [Range.prototype, 'getBoundingClientRect'], [AudioBuffer.prototype, 'getChannelData'], [AudioBuffer.prototype, 'copyFromChannel'],
    [AnalyserNode.prototype, 'getFloatFrequencyData'], [AnalyserNode.prototype, 'getByteTimeDomainData'], [Permissions.prototype, 'query'], [Notification, 'requestPermission'],
    [PermissionStatus.prototype, 'state'], [PermissionStatus.prototype, 'name'], [TextMetrics.prototype, 'width'], [Navigator.prototype, 'webdriver'],
    [WebGLShaderPrecisionFormat.prototype, 'rangeMin'], [Notification, 'permission'], [DynamicsCompressorNode.prototype, 'reduction'], [FontFaceSet.prototype, 'forEach']];
  const text = Function.prototype.toString;
  const shape = rows.map(([obj, key]) => {
    const d = Object.getOwnPropertyDescriptor(obj, key);
    const fn = d.get || d.value;
    return [key, text.call(fn), fn.name, fn.length, d.enumerable, d.configurable, d.writable, Object.getPrototypeOf(fn) === Function.prototype];
  });
  const fail = (f) => { try { f(); } catch (e) { return [e.name, e.message, e.stack.split('\n').length]; } return null; };
  return { shape, errors: [fail(() => WebGLRenderingContext.prototype.getParameter.call({}, 1)), fail(() => Element.prototype.getBoundingClientRect.call({})),
    fail(() => AudioBuffer.prototype.getChannelData.call({}, 0)), fail(() => Object.getOwnPropertyDescriptor(Navigator.prototype, 'webdriver').get.call({}))] };
};

module.exports = { WEBDRIVER, FRAMES, WORKER, FONTS, GL, GPU_STUB, RECTS, AUDIO, PERMS, MIDI, NATIVE };
