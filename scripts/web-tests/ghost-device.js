const fs = require('fs');
const path = require('path');
const { launch } = require('./harness');
const { GL, GPU_STUB } = require('./ghost-probes');

const dir = path.join(__dirname, '../../app/src/main/assets/umbra/');
const ORDER = ['ghost_kit', 'ghost_nav', 'ghost_env', 'ghost_media', 'ghost_device', 'ghost_input', 'ghost_apis', 'ghost_voices', 'ghost_fonts', 'ghost_gl', 'ghost_noise', 'ghost_rects', 'ghost_audio', 'ghost_perm', 'ghost_zone', 'ghost_intl', 'ghost_worker', 'ghost'];
const FILES = ORDER.map((n) => fs.readFileSync(dir + n + '.js', 'utf8'));
const STUB_GPU = 'class A { get vendor() { return "r"; } get architecture() { return "r"; } get device() { return "r"; } get description() { return "r"; } }\n' +
  'class B { get isFallbackAdapter() { return true; } }\nwindow.GPUAdapterInfo = A; window.GPUAdapter = B;\n';
const devices = fs.readdirSync(dir + 'devices').filter((f) => f.endsWith('.json'))
  .flatMap((f) => JSON.parse(fs.readFileSync(dir + 'devices/' + f, 'utf8')).devices);
const MAKER = { nvidia: /NVIDIA/, intel: /Intel/, amd: /AMD/, apple: /Apple/ };

let failed = 0;
const check = (name, ok, extra) => {
  console.log((ok ? 'PASS ' : 'FAIL ') + name + (ok ? '' : ' ' + JSON.stringify(extra)));
  if (!ok) failed++;
};

async function probe(browser, cfg) {
  const ctx = await browser.newContext();
  await ctx.addInitScript(STUB_GPU + 'self.__mxGhost=' + JSON.stringify(cfg) + ';\n' + FILES.join('\n') + '\n');
  await ctx.route((u) => u.hostname.endsWith('.test'), (route) => route.fulfill({ contentType: 'text/html', body: '<p>x</p>' }));
  const page = await ctx.newPage();
  await page.goto('https://ghost.test/page');
  const out = { gl: await page.evaluate(GL), gpu: await page.evaluate(GPU_STUB) };
  await ctx.close();
  return out;
}

const cfgOf = (d, extra) => Object.assign({ platform: d.platform, cores: d.cores[0], memory: d.memory[0], width: 1536, height: 960, ratio: 1.25, depth: 24, seed: 77, mark: true, gpu: d.gpu }, extra);
const limits = (platform, gpu) => platform === 'MacIntel' || /Mesa/.test(gpu) ? [16384, 16384] : [32767, 32767];

async function testEveryCard(browser) {
  const seen = new Set();
  const bad = [];
  for (const d of devices) {
    if (seen.has(d.gpu)) continue;
    seen.add(d.gpu);
    const r = await probe(browser, cfgOf(d));
    const maker = Object.keys(MAKER).find((k) => MAKER[k].test(d.gpu));
    for (const v of ['webgl', 'webgl2']) {
      const g = r.gl[v];
      if (!g) continue;
      const ok = g.renderer === d.gpu && g.vendor === 'Google Inc. (' + d.gpu.slice(7, d.gpu.indexOf(',')) + ')'
        && JSON.stringify(g.dims) === JSON.stringify(limits(d.platform, d.gpu));
      if (!ok) bad.push([d.id, v, g.vendor, g.renderer, g.dims]);
    }
    if (r.gpu.vendor !== maker || !r.gpu.arch || r.gpu.arch === 'r' || r.gpu.fallback !== false) bad.push([d.id, 'webgpu', r.gpu]);
  }
  check('device cards: ' + seen.size + ' different cards report exactly their name, maker, limits and WebGPU adapter', bad.length === 0, bad.slice(0, 3));
}

async function testFallbacks(browser) {
  const win = devices.find((d) => d.platform === 'Win32');
  const forced = (await probe(browser, cfgOf(win))).gl.webgl.renderer;
  const auto = (await probe(browser, cfgOf(win, { gpu: undefined }))).gl.webgl.renderer;
  const junk = (await probe(browser, cfgOf(win, { gpu: 'RTX 4060' }))).gl.webgl.renderer;
  check('device cards: a card set by hand wins over the seed pick', forced === win.gpu && /^ANGLE \(/.test(auto) && auto !== forced, [forced, auto]);
  check('device cards: a text of the wrong shape is ignored', junk === auto, [junk, auto]);
  const mac = devices.find((d) => d.platform === 'MacIntel');
  const wrong = (await probe(browser, cfgOf(win, { platform: 'MacIntel', gpu: win.gpu }))).gl.webgl;
  check('device cards: a Windows card on a Mac claim keeps the Metal limits', wrong.renderer === win.gpu && JSON.stringify(wrong.dims) === '[16384,16384]', wrong);
  const phone = await probe(browser, cfgOf(mac, { platform: 'Linux armv81', width: 412, height: 915 }));
  const real = await probe(browser, null);
  check('device cards: a phone claim leaves the real card alone', phone.gl.webgl.renderer === real.gl.webgl.renderer, [phone.gl.webgl.renderer, real.gl.webgl.renderer]);
}

(async () => {
  const browser = await launch();
  try {
    await testEveryCard(browser);
    await testFallbacks(browser);
  } finally {
    await browser.close();
  }
  if (failed) {
    console.log('FAILED: ' + failed + ' device check(s)');
    process.exit(1);
  }
  console.log('OK: device card checks passed');
})();
