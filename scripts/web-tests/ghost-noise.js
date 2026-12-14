const fs = require('fs');
const path = require('path');
const { launch } = require('./harness');

const dir = path.join(__dirname, '../../app/src/main/assets/umbra/');
const ORDER = ['ghost_kit', 'ghost_nav', 'ghost_env', 'ghost_media', 'ghost_device', 'ghost_input', 'ghost_apis', 'ghost_voices', 'ghost_fonts', 'ghost_gl', 'ghost_noise', 'ghost_rects', 'ghost_audio', 'ghost_perm', 'ghost_zone', 'ghost_intl', 'ghost_worker', 'ghost'];
const FILES = ORDER.map((n) => fs.readFileSync(dir + n + '.js', 'utf8'));
const HOST = 'https://ghost.test';
const BASE = { platform: 'Linux armv81', noise: true, seed: 1234, mark: true };

let failed = 0;
const check = (name, ok, extra) => {
  console.log((ok ? 'PASS ' : 'FAIL ') + name + (ok ? '' : ' ' + JSON.stringify(extra)));
  if (!ok) failed++;
};

async function open(browser, cfg) {
  const ctx = await browser.newContext();
  if (cfg) await ctx.addInitScript('self.__mxGhost=' + JSON.stringify(cfg) + ';\n' + FILES.join('\n') + '\n');
  await ctx.route(HOST + '/**', (route) => route.fulfill({ contentType: 'text/html', body: '<p>x</p>' }));
  const page = await ctx.newPage();
  await page.goto(HOST + '/page');
  return { ctx, page };
}

const PROBE = async () => {
  const W = 300, H = 100;
  const draw = (c) => {
    const x = c.getContext('2d');
    x.fillStyle = '#fff'; x.fillRect(0, 0, W, H);
    x.font = '18px Arial'; x.fillStyle = '#f60'; x.fillRect(10, 10, 100, 40);
    x.fillStyle = '#069'; x.fillText('Cwm fjordbank glyphs vext quiz', 2, 60);
    x.strokeStyle = 'rgba(102,204,0,.7)'; x.beginPath(); x.arc(200, 50, 30, 0, 6.28); x.stroke();
    return x;
  };
  const same = (a, b) => a.length === b.length && a.every((v, i) => v === b[i]);
  const arr = (img) => Array.from(img.data);
  const canvas = document.createElement('canvas'); canvas.width = W; canvas.height = H;
  const x = draw(canvas);
  const whole = arr(x.getImageData(0, 0, W, H));
  const again = arr(x.getImageData(0, 0, W, H));
  const url = canvas.toDataURL();
  const img = new Image(); img.src = url; await img.decode();
  const c2 = document.createElement('canvas'); c2.width = W; c2.height = H;
  const x2 = c2.getContext('2d'); x2.drawImage(img, 0, 0);
  const viaUrl = arr(x2.getImageData(0, 0, W, H));
  const off = new OffscreenCanvas(W, H); draw(off);
  const blob = await off.convertToBlob();
  const c3 = document.createElement('canvas'); c3.width = W; c3.height = H;
  const x3 = c3.getContext('2d'); x3.drawImage(await createImageBitmap(blob), 0, 0);
  const viaOffscreen = arr(x3.getImageData(0, 0, W, H));
  const offDirect = arr(off.getContext('2d').getImageData(0, 0, W, H));
  const sub = arr(x.getImageData(40, 20, 120, 60));
  let interior = true;
  for (let r = 1; r < 59; r++) for (let q = 1; q < 119; q++) for (let ch = 0; ch < 4; ch++) {
    if (sub[(r * 120 + q) * 4 + ch] !== whole[((r + 20) * W + (q + 40)) * 4 + ch]) interior = false;
  }
  const flat = (() => { for (let r = 12; r < 40; r++) for (let q = 12; q < 108; q++) { const i = (r * W + q) * 4; if (whole[i] !== 255 || whole[i + 1] !== 0x66 || whole[i + 2] !== 0) return false; } return true; })();
  return { whole, twice: same(whole, again), url: same(whole, viaUrl), offscreen: same(whole, viaOffscreen), offDirect: same(whole, offDirect), interior, flat };
};

async function testNoise(browser) {
  const plain = await open(browser, null);
  const raw = await plain.page.evaluate(PROBE);
  await plain.ctx.close();
  const a = await open(browser, BASE);
  const r = await a.page.evaluate(PROBE);
  await a.ctx.close();
  const b = await open(browser, Object.assign({}, BASE, { seed: 99 }));
  const other = await b.page.evaluate(PROBE);
  await b.ctx.close();
  check('noise: repeated reads of the same area agree', r.twice, r.twice);
  check('noise: a read after toDataURL and decode agrees with the first read', r.url, r.url);
  check('noise: OffscreenCanvas export and direct read agree with the main canvas', r.offscreen && r.offDirect, [r.offscreen, r.offDirect]);
  check('noise: a sub-rectangle agrees with the same part of a full read (away from its border)', r.interior, r.interior);
  check('noise: solid fills stay pure', r.flat, r.flat);
  let diff = 0;
  let big = 0;
  r.whole.forEach((v, i) => { if (v !== raw.whole[i]) { diff++; if (Math.abs(v - raw.whole[i]) > 1) big++; } });
  check('noise: the output differs from the real one by one step in a few places', diff > 0 && diff < 600 && big === 0, [diff, big]);
  check('noise: another seed gives other noise', r.whole.some((v, i) => v !== other.whole[i]), 'same');
  check('noise: with the option off nothing changes between reads', raw.twice && raw.url && raw.offscreen, raw);
}

async function testGl(browser) {
  const { ctx, page } = await open(browser, BASE);
  const r = await page.evaluate(() => {
    const c = document.createElement('canvas'); c.width = 64; c.height = 64;
    const gl = c.getContext('webgl');
    if (!gl) return null;
    gl.clearColor(1, 0, 0, 1); gl.clear(gl.COLOR_BUFFER_BIT);
    gl.enable(gl.SCISSOR_TEST); gl.scissor(0, 0, 32, 64); gl.clearColor(0, 0, 1, 1); gl.clear(gl.COLOR_BUFFER_BIT);
    const read = () => { const b = new Uint8Array(64 * 64 * 4); gl.readPixels(0, 0, 64, 64, gl.RGBA, gl.UNSIGNED_BYTE, b); return Array.from(b); };
    const a = read(); const b = read();
    return { twice: a.length === b.length && a.every((v, i) => v === b[i]) };
  });
  check('noise: WebGL readPixels is repeatable (or WebGL is not available here)', r === null || r.twice, r);
  await ctx.close();
}

(async () => {
  const browser = await launch();
  await testNoise(browser);
  await testGl(browser);
  await browser.close();
  if (failed) {
    console.log(failed + ' check(s) failed');
    process.exit(1);
  }
  console.log('OK: ghost noise checks passed');
})();
