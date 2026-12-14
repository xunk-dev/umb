const fs = require('fs');
const path = require('path');
const { launch } = require('./harness');

const dir = path.join(__dirname, '../../app/src/main/assets/umbra/');
const ORDER = ['ghost_kit', 'ghost_nav', 'ghost_env', 'ghost_media', 'ghost_device', 'ghost_input', 'ghost_apis', 'ghost_voices', 'ghost_fonts', 'ghost_gl', 'ghost_noise', 'ghost_rects', 'ghost_audio', 'ghost_perm', 'ghost_zone', 'ghost_intl', 'ghost_worker', 'ghost'];
const FILES = ORDER.map((n) => fs.readFileSync(dir + n + '.js', 'utf8'));
const HOST = 'https://ghost.test';
const WIN = { name: 'Reg PC', platform: 'Win32', cores: 8, memory: 8, width: 1920, height: 1080, lang: 'en-US', zone: 'America/New_York', ratio: 1, depth: 24, noise: true, seed: 1234, mark: true };
const MAC = Object.assign({}, WIN, { platform: 'MacIntel' });
const LINUX = Object.assign({}, WIN, { platform: 'Linux x86_64' });
const ANDROID = Object.assign({}, WIN, { platform: 'Linux armv81', width: 412, height: 915 });
const STUB_GPU = 'class A { get vendor() { return "r"; } get architecture() { return "r"; } get device() { return "r"; } get description() { return "r"; } }\n' +
  'class B { get isFallbackAdapter() { return true; } }\nwindow.GPUAdapterInfo = A; window.GPUAdapter = B;\n';

let failed = 0;
const check = (name, ok, extra) => {
  console.log((ok ? 'PASS ' : 'FAIL ') + name + (ok ? '' : ' ' + JSON.stringify(extra)));
  if (!ok) failed++;
};
const same = (a, b) => JSON.stringify(a) === JSON.stringify(b);
const wait = (ms) => new Promise((r) => setTimeout(r, ms));

async function open(browser, cfg, opts = {}) {
  const ctx = await browser.newContext();
  const init = (opts.before || '') + (cfg ? 'self.__mxGhost=' + JSON.stringify(cfg) + ';\n' + FILES.join('\n') + '\n' : '');
  if (init) await ctx.addInitScript(init);
  await ctx.route((u) => u.hostname.endsWith('.test'), (route) => route.fulfill({ contentType: 'text/html', body: '<p>x</p>' }));
  const page = await ctx.newPage();
  await page.goto((opts.host || HOST) + '/page');
  return { ctx, page };
}

async function run(browser, cfg, fn, opts) {
  const { ctx, page } = await open(browser, cfg, opts);
  if (opts && opts.settle) await wait(opts.settle);
  const out = await page.evaluate(fn);
  await ctx.close();
  return out;
}

const inWorker = (page, fn) => page.evaluate((src) => new Promise((resolve) => {
  const code = 'Promise.resolve((' + src + ')()).then(function (r) { postMessage(r); }, function (e) { postMessage({ error: String(e) }); });';
  const w = new Worker(URL.createObjectURL(new Blob([code], { type: 'text/javascript' })));
  w.onmessage = (e) => resolve(e.data);
  setTimeout(() => resolve(null), 8000);
}), fn.toString());

const { WEBDRIVER, FRAMES, WORKER, FONTS, GL, GPU_STUB, RECTS, AUDIO, PERMS, MIDI, NATIVE } = require('./ghost-probes');

async function testWebdriver(browser) {
  const plain = await run(browser, null, WEBDRIVER);
  const r = await run(browser, WIN, WEBDRIVER);
  check('webdriver: the page reads false even though the browser is automated', plain.value === true && r.value === false, [plain.value, r.value]);
  check('webdriver: it stays a prototype getter that looks native', r.has && r.own && r.keys === 0 && r.text === 'function get webdriver() { [native code] }' && same(r.flags, plain.flags), r);
  const forced = await run(browser, WIN, WEBDRIVER, { before: 'Object.defineProperty(navigator, "webdriver", { get() { return true; }, configurable: true });\n' });
  check('webdriver: an own instance override added before the Ghost is removed', forced.value === false && forced.own, forced);
  const { ctx, page } = await open(browser, WIN);
  const f = await page.evaluate(FRAMES);
  const w = await inWorker(page, WORKER);
  check('webdriver: false in a new iframe and a srcdoc iframe', f.plain.webdriver === false && f.srcdoc.webdriver === false, [f.plain.webdriver, f.srcdoc.webdriver]);
  check('webdriver: undefined in a blob Worker, like a real browser', !!w && w.webdriver === undefined, w);
  await ctx.close();
}

async function testFonts(browser) {
  const names = ['Segoe UI', 'Calibri', 'Consolas', 'Helvetica Neue', 'Menlo', 'Ubuntu', 'DejaVu Sans', 'Zzz Not A Font'];
  const evalNames = (cfg) => run(browser, cfg, `(${FONTS})(${JSON.stringify(names)})`, { settle: 400 });
  const plain = await evalNames(null);
  const win = await evalNames(WIN);
  const win2 = await evalNames(WIN);
  const other = await evalNames(Object.assign({}, WIN, { seed: 99 }));
  const mac = await evalNames(MAC);
  const linux = await evalNames(LINUX);
  check('fonts: the real machine has DejaVu Sans (premise of the hide check)', plain.has['DejaVu Sans'] === true, plain.has);
  check('fonts: a Windows claim shows Windows fonts and hides the Linux-only font', win.has['Segoe UI'] && win.has['Calibri'] && win.has['Consolas'] && !win.has['DejaVu Sans'] && !win.has['Helvetica Neue'], win.has);
  check('fonts: an unknown font is still reported as missing', !win.has['Zzz Not A Font'] && !mac.has['Zzz Not A Font'], [win.has, mac.has]);
  check('fonts: a Mac claim lists Mac fonts, not Windows ones', mac.has['Helvetica Neue'] && mac.has['Menlo'] && !mac.has['Segoe UI'] && !mac.has['Consolas'], mac.has);
  check('fonts: a Linux claim lists Ubuntu and DejaVu, not Windows fonts', linux.has['Ubuntu'] && linux.has['DejaVu Sans'] && !linux.has['Segoe UI'], linux.has);
  check('fonts: the helper faces are not visible in document.fonts', win.size === 0 && win.iter === 0, [win.size, win.iter]);
  check('fonts: widths are deterministic per seed and differ between seeds', same(win.sample, win2.sample) && !same(win.sample, other.sample), [win.sample, other.sample]);
}

async function testGl(browser) {
  const { ctx, page } = await open(browser, WIN, { before: STUB_GPU });
  const gl = await page.evaluate(GL);
  const worker = await inWorker(page, GL);
  const gpu = await page.evaluate(GPU_STUB);
  await ctx.close();
  const plain = await run(browser, null, GL);
  const android = await run(browser, ANDROID, GL);
  for (const v of ['webgl', 'webgl2']) {
    const r = gl[v];
    const maker = (r.vendor.match(/\((.*)\)/) || [])[1] || '';
    check(v + ': vendor and renderer name the same GPU maker', r.renderer.indexOf(maker) >= 0 && /^ANGLE \(/.test(r.renderer), [r.vendor, r.renderer]);
    check(v + ': limits match a Direct3D11 desktop card', r.maxTex === 16384 && same(r.dims, [32767, 32767]) && r.dimsType === 'Int32Array' && r.vert === 4095 && same(r.point, [1, 1024]) && same(r.line, [1, 1]), r);
    check(v + ': shader precision is the desktop one', same(r.floats, [[127, 127, 23], [127, 127, 23], [127, 127, 23]]) && same(r.ints, [[31, 30, 0], [31, 30, 0], [31, 30, 0]]), [r.floats, r.ints]);
    check(v + ': phone-only texture formats are hidden and every listed extension works', !r.ext.some((n) => /astc|etc|pvrtc/.test(n)) && r.astc === null && r.pvrtc === null && r.listed, r.ext);
    check(v + ': the unmasked strings stay hidden until the extension is enabled, like the browser', same(r.before, plain[v].before), [r.before, plain[v].before]);
  }
  check('webgl2: core limits are the desktop ones', gl.webgl2.d3 === 2048 && gl.webgl2.layers === 2048, gl.webgl2);
  check('webgl: a Worker gets the same GPU and limits as the page', !!worker && worker.webgl.renderer === gl.webgl.renderer && same(worker.webgl.dims, gl.webgl.dims) && same(worker.webgl.ext, gl.webgl.ext), worker && worker.webgl);
  check('webgpu: adapter info follows the same GPU and is not a fallback adapter', gpu.device === '' && gpu.description === '' && gpu.fallback === false && gl.webgl.renderer.toLowerCase().indexOf(gpu.vendor) >= 0, [gpu, gl.webgl.renderer]);
  check('webgl: a phone claim leaves the real GPU values alone', android.webgl.renderer === plain.webgl.renderer && android.webgl.maxTex === plain.webgl.maxTex && same(android.webgl.ext, plain.webgl.ext), android.webgl);
  const picks = new Set();
  for (const seed of [1, 2, 3, 4, 5, 6]) picks.add((await run(browser, Object.assign({}, WIN, { seed }), GL)).webgl.renderer);
  const again = await run(browser, WIN, GL);
  check('webgl: the GPU is stable for a seed and varies across seeds', again.webgl.renderer === gl.webgl.renderer && picks.size > 1, [...picks]);
  const mac = await run(browser, MAC, GL);
  check('webgl: a Mac claim reports an Apple GPU with Metal limits', /Apple/.test(mac.webgl.renderer) && same(mac.webgl.dims, [16384, 16384]) && same(mac.webgl.point, [1, 511]), mac.webgl);
}

async function testRects(browser) {
  const plain = await run(browser, null, RECTS);
  const a = await run(browser, WIN, RECTS);
  const b = await run(browser, WIN, RECTS);
  const seeded = await run(browser, Object.assign({}, WIN, { seed: 77 }), RECTS);
  const elsewhere = await run(browser, WIN, RECTS, { host: 'https://other.test' });
  const widths = a.rb.map((r, i) => Math.abs(r[2] - plain.rb[i][2]));
  const metrics = a.tm.map((m, i) => Math.abs(m[0] - plain.tm[i][0]));
  check('rects: text boxes move by at most two layout steps and some change', Math.max(...widths) <= 2 / 64 + 1e-9 && widths.some((d) => d > 0), widths);
  check('rects: whole-pixel boxes and the right edge stay consistent', same(a.box, plain.box) && a.rb.every((r) => r[4] === 0) && same(a.rl.length, plain.rl.length), [a.box, plain.box]);
  check('rects: measureText moves by under 0.02 and equal inputs stay equal', Math.max(...metrics) < 0.021 && metrics.some((d) => d > 0) && a.tm.every((m, i) => m[0] === a.again[i]), metrics);
  check('rects: same seed and host give the same numbers', same(a.rb, b.rb) && same(a.tm, b.tm) && same(a.rl, b.rl), 'differs');
  check('rects: another seed gives other numbers', !same(a.tm, seeded.tm) && !same(a.rb, seeded.rb), 'same');
  check('rects: another host gives other numbers', !same(a.tm, elsewhere.tm), 'same');
}

async function testAudio(browser) {
  const plain = await run(browser, null, AUDIO);
  const a = await run(browser, WIN, AUDIO);
  const b = await run(browser, WIN, AUDIO);
  const other = await run(browser, Object.assign({}, WIN, { seed: 5 }), AUDIO);
  const sum = (r) => r.copyFirst.data.reduce((s, v) => s + Math.abs(v), 0);
  const diff = a.getFirst.data.map((v, i) => Math.abs(v - plain.getFirst.data[i]));
  check('audio: the rendered buffer changes by a tiny amount', diff.some((d) => d > 0) && Math.max(...diff) < 1e-6, Math.max(...diff));
  check('audio: copyFromChannel and getChannelData agree in every order', same(a.copyFirst.whole, a.copyFirst.data) && same(a.getFirst.whole, a.getFirst.data)
    && same(a.partFirst.part, a.partFirst.data.slice(4500, 4600)) && same(a.copyFirst.data, a.getFirst.data) && same(a.copyFirst.data, a.partFirst.data), 'mismatch');
  check('audio: analyser methods leave the untouched tail alone', a.tail.every(Boolean), a.tail);
  check('audio: the compressor reduction is still a number', a.copyFirst.reduction === 'number', a.copyFirst.reduction);
  check('audio: same seed gives the same fingerprint, another seed another one', sum(a) === sum(b) && sum(a) !== sum(other) && sum(a) !== sum(plain), [sum(a), sum(b), sum(other), sum(plain)]);
}

async function testPerms(browser) {
  const plain = await run(browser, null, PERMS);
  const win = await run(browser, WIN, PERMS);
  const geo = await run(browser, Object.assign({}, WIN, { geo: true }), PERMS);
  const phone = await run(browser, ANDROID, PERMS);
  check('permissions: the automated "denied" notification tell is gone', plain.notif === 'denied' && win.notif === 'default' && win.notifications === 'prompt', [plain.notif, win.notif, win.notifications]);
  check('permissions: camera, microphone, location and push ask first on a computer', ['camera', 'microphone', 'geolocation', 'push'].every((n) => win[n] === 'prompt'), win);
  check('permissions: sensors and clipboard-write are granted on a computer', win['clipboard-write'] === 'granted' && win.accelerometer === 'granted', win);
  check('permissions: the status object keeps its name and type', win.name === plain.name && win.inst === true, win);
  check('permissions: geo:true still reports location as denied', geo.geolocation === 'denied', geo.geolocation);
  check('permissions: a phone claim keeps sensor states and only fixes notifications', phone['clipboard-write'] === plain['clipboard-write'] && phone.accelerometer === plain.accelerometer && phone.notif === 'default', phone);
  const stub = 'const q = Permissions.prototype.query; Permissions.prototype.query = function (d) { return d && d.name === "midi" ? Promise.reject(new TypeError("no")) : q.apply(this, arguments); };\n';
  const midi = await run(browser, WIN, MIDI, { before: stub });
  check('permissions: a name the browser rejects still answers like a computer', same(midi, ['prompt', 'midi', true]), midi);
  const { ctx, page } = await open(browser, WIN);
  const w = await inWorker(page, WORKER);
  check('permissions: a Worker reports the same notification state', !!w && w.notifications === 'prompt', w);
  await ctx.close();
}

async function testCoverage(browser) {
  const { ctx, page } = await open(browser, WIN);
  const f = await page.evaluate(FRAMES);
  const w = await inWorker(page, WORKER);
  await ctx.close();
  const all = [f.top, f.plain, f.srcdoc];
  check('coverage: no __mx global in the page, a new iframe, a srcdoc iframe or a Worker', all.every((r) => r.mx.length === 0) && !!w && w.mx.length === 0, [all.map((r) => r.mx), w && w.mx]);
  check('coverage: iframes and the Worker see the same GPU, platform and text widths as the page', all.every((r) => r.renderer === f.top.renderer && r.platform === 'Win32' && r.width === f.top.width)
    && !!w && w.renderer === f.top.renderer && w.width === f.top.width && w.platform === 'Win32', [f, w]);
  check('coverage: patched functions look native inside frames', all.every((r) => r.text === 'function getParameter() { [native code] }'), all.map((r) => r.text));
}

async function testNative(browser) {
  const plain = await run(browser, null, NATIVE);
  const r = await run(browser, WIN, NATIVE);
  const bad = r.shape.filter((row, i) => !same(row, plain.shape[i]));
  check('native: every new patch keeps the native text, name, length, flags and prototype', bad.length === 0, bad);
  check('native: errors thrown from the patches match the browser (name, message, stack depth)', same(r.errors, plain.errors), [r.errors, plain.errors]);
}

function testAscii() {
  const bad = ORDER.filter((n, i) => /[^\x00-\x7f]/.test(FILES[i]));
  check('every ghost script is ASCII', bad.length === 0, bad);
  const long = ORDER.filter((n, i) => FILES[i].split('\n').length > 300);
  check('every ghost script stays within 300 lines', long.length === 0, long);
}

(async () => {
  testAscii();
  const browser = await launch();
  await testWebdriver(browser);
  await testFonts(browser);
  await testGl(browser);
  await testRects(browser);
  await testAudio(browser);
  await testPerms(browser);
  await testCoverage(browser);
  await testNative(browser);
  await browser.close();
  if (failed) {
    console.log(failed + ' check(s) failed');
    process.exit(1);
  }
  console.log('OK: ghost regression checks passed');
})();
