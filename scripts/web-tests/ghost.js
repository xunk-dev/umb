const fs = require('fs');
const path = require('path');
const { launch } = require('./harness');

const assets = path.join(__dirname, '../../app/src/main/assets/');
const ORDER = ['ghost_kit', 'ghost_nav', 'ghost_env', 'ghost_media', 'ghost_device', 'ghost_input', 'ghost_apis', 'ghost_voices', 'ghost_fonts', 'ghost_gl', 'ghost_noise', 'ghost_rects', 'ghost_audio', 'ghost_perm', 'ghost_zone', 'ghost_intl', 'ghost_worker', 'ghost'];
const FILES = ORDER.map((n) => fs.readFileSync(assets + 'zerox/' + n + '.js', 'utf8'));
const SELF = fs.readFileSync(assets + 'test/self.html', 'utf8');
const TYPES = { html: 'text/html', js: 'text/javascript', css: 'text/css', ttf: 'font/ttf' };
function selfFile(name) {
  const file = path.join(assets, 'test', name);
  if (!/^[a-z_0-9/]+\.(js|css|ttf)$/.test(name) || !fs.existsSync(file)) return null;
  return { contentType: TYPES[name.split('.').pop()], body: fs.readFileSync(file) };
}
const UA = 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36';
const G = {
  name: 'Test PC', platform: 'Win32', cores: 8, memory: 8, width: 1920, height: 1080, lang: 'en-GB', zone: 'America/New_York',
  ratio: 1, depth: 24, noise: true, seed: 20240611,
  hints: { platformVersion: '15.0.0', architecture: 'x86', bitness: '64', model: '' }, mark: true,
};
const HOST = 'https://ghost.test';
const WORKER_JS = `postMessage({ platform: navigator.platform, cores: navigator.hardwareConcurrency, language: navigator.language,
  zone: Intl.DateTimeFormat().resolvedOptions().timeZone, href: self.location.href, search: self.location.search,
  leak: [typeof self.__mxGhost, typeof self.__mxGhostKit] });`;

let failed = 0;
let REAL_CORES = 0;
const check = (name, ok, extra) => {
  console.log((ok ? 'PASS ' : 'FAIL ') + name + (ok ? '' : ' ' + JSON.stringify(extra)));
  if (!ok) failed++;
};

const source = (cfg) => 'self.__mxGhost=' + JSON.stringify(cfg || G) + ';\n' + FILES.join('\n') + '\n';
const wait = (ms) => new Promise((r) => setTimeout(r, ms));

function pageHtml(mode, body) {
  const tag = mode === 'tag' ? '<script>' + source() + '</script>' : '';
  return '<!doctype html><html><head><meta charset="utf-8">' + tag + '</head><body>' + (body || '') + '</body></html>';
}

async function context(browser, mode, seen) {
  const ctx = await browser.newContext({ userAgent: UA, locale: 'en-GB', timezoneId: 'UTC', viewport: { width: 1280, height: 800 } });
  if (mode === 'init') await ctx.addInitScript(source());
  await ctx.route(HOST + '/**', async (route) => {
    const url = new URL(route.request().url());
    seen.push(url.pathname + url.search);
    const asset = url.pathname === '/self.css' || /^\/(self_|fonts\/)/.test(url.pathname) ? selfFile(url.pathname.slice(1)) : null;
    if (asset) return route.fulfill(asset);
    if (url.pathname === '/self.html') return route.fulfill({ contentType: 'text/html', body: mode === 'tag' ? SELF.replace('<head>', '<head><script>' + source() + '</script>') : SELF });
    if (url.pathname === '/w.js') {
      const marked = /__mxw=1/.test(url.search);
      return route.fulfill({ contentType: 'text/javascript', body: (marked ? source() : '') + WORKER_JS });
    }
    return route.fulfill({ contentType: 'text/html', body: pageHtml(mode, '<p>x</p>') });
  });
  await ctx.route('https://httpbin.org/headers', (route) => route.fulfill({
    contentType: 'application/json',
    body: JSON.stringify({ headers: { 'Accept-Language': 'en-GB,en;q=0.9', 'User-Agent': UA, 'Sec-Ch-Ua-Platform': '"Windows"' } }),
  }));
  await ctx.route('https://httpbin.org/ip', (route) => route.fulfill({ contentType: 'application/json', body: JSON.stringify({ origin: '203.0.113.9' }) }));
  await ctx.route('https://ipwho.is/', (route) => route.fulfill({ contentType: 'application/json', body: JSON.stringify({ success: true, ip: '203.0.113.9', timezone: { id: 'America/New_York' }, connection: { isp: 'Test ISP' } }) }));
  await ctx.route('https://tls.peet.ws/api/all', (route) => route.fulfill({ contentType: 'application/json', body: JSON.stringify({ http_version: 'h2', tls: { ja4: 't13', ja3_hash: 'abc' } }) }));
  return ctx;
}

async function selfRun(page) {
  await page.goto(HOST + '/self.html');
  await page.waitForSelector('body[data-done="1"]', { timeout: 15000 });
  return page.evaluate(() => ({
    ok: /الحساب مطابق/.test((document.querySelector('.refund') || {}).textContent || ''),
    warn: /الحساب مطابق/.test((document.querySelector('.refund') || {}).textContent || '') ? [] : [(document.querySelector('.refund') || {}).textContent],
    lies: Array.from(document.querySelectorAll('details.sec')).map((d) => d.textContent).join('\n'),
  }));
}

async function testSelf(browser, mode) {
  const seen = [];
  const ctx = await context(browser, mode, seen);
  const page = await ctx.newPage();
  const errors = [];
  page.on('pageerror', (e) => errors.push(String(e)));
  const r = await selfRun(page);
  check(mode + ': self check finds no contradictions', r.ok && r.warn.length === 0, { warn: r.warn, errors });
  check(mode + ': lies table lists the canvas and iframe checks', /canvas reads/.test(r.lies) && /iframe \(srcdoc\)/.test(r.lies), r.lies);
  await page.evaluate(() => { RTCPeerConnection.prototype.createOffer = () => Promise.reject(new Error('offline')); });
  await page.click('[data-x="server"]');
  await page.waitForFunction(() => /203\.0\.113\.9/.test(document.getElementById('x-server').innerText));
  const bad = await page.evaluate(() => document.querySelectorAll('#x-server .alert').length);
  check(mode + ': matching request headers raise nothing', bad === 0, bad);
  await ctx.close();
}

async function testWorker(browser, mode) {
  const seen = [];
  const ctx = await context(browser, mode, seen);
  const page = await ctx.newPage();
  await page.goto(HOST + '/page');
  const data = await page.evaluate(() => new Promise((resolve) => {
    const w = new Worker('/w.js');
    w.onmessage = (e) => resolve(e.data);
    setTimeout(() => resolve(null), 4000);
  }));
  check(mode + ': a same-origin Worker URL carries the mark', seen.some((u) => /w\.js\?__mxw=1/.test(u)), seen);
  check(mode + ': the Worker sees the Ghost values', !!data && data.platform === 'Win32' && data.cores === Math.min(8, REAL_CORES) && data.language === 'en-GB' && data.zone === 'America/New_York', data);
  check(mode + ': the Worker hides its mark and globals', !!data && !/__mxw/.test(data.href + data.search) && data.leak.join() === 'undefined,undefined', data);
  const blob = await page.evaluate(() => new Promise((resolve) => {
    const code = 'postMessage([navigator.platform, Intl.DateTimeFormat().resolvedOptions().timeZone])';
    const w = new Worker(URL.createObjectURL(new Blob([code], { type: 'text/javascript' })));
    w.onmessage = (e) => resolve(e.data);
    setTimeout(() => resolve(null), 4000);
  }));
  check(mode + ': a blob Worker gets the Ghost', !!blob && blob[0] === 'Win32' && blob[1] === 'America/New_York', blob);
  await ctx.close();
}

async function testGlobals(browser, mode) {
  const ctx = await context(browser, mode, []);
  const page = await ctx.newPage();
  await page.goto(HOST + '/page');
  const r = await page.evaluate(() => ({
    mx: Object.getOwnPropertyNames(window).filter((n) => /^__mx/.test(n)),
    own: Reflect.ownKeys(navigator).map(String),
    text: Function.prototype.toString.call(Object.getOwnPropertyDescriptor(Navigator.prototype, 'platform').get),
    tz: new Date(2024, 5, 15, 12).getTimezoneOffset(),
    frame: (() => {
      const f = document.createElement('iframe');
      document.body.appendChild(f);
      return [f.contentWindow.navigator.platform, f.contentWindow.Intl.DateTimeFormat().resolvedOptions().timeZone];
    })(),
  }));
  check(mode + ': no __mx globals and no own navigator keys', r.mx.length === 0 && r.own.length === 0, r);
  check(mode + ': a wrapped getter looks native', r.text === 'function get platform() { [native code] }', r.text);
  check(mode + ': the local time zone follows the Ghost', r.tz === 240, r.tz);
  check(mode + ': a new iframe is adopted', r.frame[0] === 'Win32' && r.frame[1] === 'America/New_York', r.frame);
  await ctx.close();
}

async function testDetection(browser) {
  const ctx = await browser.newContext({ userAgent: UA, locale: 'en-GB', viewport: { width: 1280, height: 800 } });
  await ctx.addInitScript(() => {
    Object.defineProperty(navigator, 'platform', { value: 'MacIntel' });
    Date.prototype.getTimezoneOffset = function () { return 0; };
    window.__mxLeak = 1;
    const real = Object.getOwnPropertyDescriptor(Navigator.prototype, 'language');
    Object.defineProperty(Navigator.prototype, 'platform', { get() { return real.get.call(this); }, configurable: true, enumerable: true });
  });
  await ctx.route(HOST + '/**', (route) => {
    const name = new URL(route.request().url()).pathname;
    const asset = name === '/self.css' || /^\/(self_|fonts\/)/.test(name) ? selfFile(name.slice(1)) : null;
    if (asset) return route.fulfill(asset);
    return route.fulfill({ contentType: 'text/html', body: SELF });
  });
  const page = await ctx.newPage();
  const r = await selfRun(page);
  const text = r.warn.join(' | ');
  check('detection: an own navigator property is reported', /own navigator/.test(text), text);
  check('detection: a plain function replacing a native one is reported', /getTimezoneOffset/.test(text), text);
  check('detection: an extra stack frame is reported', /stack traces/.test(text), text);
  check('detection: an __mx global is reported', /globals/.test(text), text);
  await ctx.close();
}

async function testRtcBlock(browser) {
  const ctx = await browser.newContext({ userAgent: UA, locale: 'en-GB' });
  await ctx.addInitScript(source(Object.assign({}, G, { rtcBlock: true })));
  await ctx.route(HOST + '/**', (route) => route.fulfill({ contentType: 'text/html', body: '<p>x</p>' }));
  const page = await ctx.newPage();
  await page.goto(HOST + '/page');
  const r = await page.evaluate(() => {
    const f = document.createElement('iframe');
    document.body.appendChild(f);
    const w = f.contentWindow;
    return [typeof RTCPeerConnection, typeof webkitRTCPeerConnection, typeof w.RTCPeerConnection, 'RTCPeerConnection' in window];
  });
  check('rtcBlock removes RTCPeerConnection from the page and a frame', r.join() === 'undefined,undefined,undefined,false', r);
  const open = await browser.newContext({ userAgent: UA });
  await open.addInitScript(source());
  await open.route(HOST + '/**', (route) => route.fulfill({ contentType: 'text/html', body: '<p>x</p>' }));
  const other = await open.newPage();
  await other.goto(HOST + '/page');
  check('RTCPeerConnection stays without rtcBlock', await other.evaluate(() => typeof RTCPeerConnection) === 'function');
  await ctx.close();
  await open.close();
}

async function testCores(browser) {
  const plain = await browser.newContext({ userAgent: UA });
  const bare = await plain.newPage();
  REAL_CORES = await bare.evaluate(() => navigator.hardwareConcurrency);
  await plain.close();
  const read = async (cores) => {
    const ctx = await browser.newContext({ userAgent: UA });
    await ctx.addInitScript(source(Object.assign({}, G, { cores })));
    await ctx.route(HOST + '/**', (route) => route.fulfill({ contentType: 'text/html', body: '<p>x</p>' }));
    const page = await ctx.newPage();
    await page.goto(HOST + '/page');
    const seen = await page.evaluate(() => new Promise((resolve) => {
      const code = 'postMessage(navigator.hardwareConcurrency)';
      const w = new Worker(URL.createObjectURL(new Blob([code], { type: 'text/javascript' })));
      w.onmessage = (e) => resolve([navigator.hardwareConcurrency, e.data]);
      setTimeout(() => resolve(null), 4000);
    }));
    await ctx.close();
    return seen;
  };
  const over = await read(REAL_CORES + 8);
  check('cores: a fake count above the real one is capped (page and blob Worker)', !!over && over[0] === REAL_CORES && over[1] === REAL_CORES, [over, REAL_CORES]);
  const under = await read(1);
  check('cores: a fake count below the real one is kept (page and blob Worker)', !!under && under[0] === 1 && under[1] === 1, [under, REAL_CORES]);
}

function testAscii() {
  const bad = ORDER.filter((n, i) => /[^\x00-\x7f]/.test(FILES[i]));
  check('every ghost script is ASCII', bad.length === 0, bad);
}

(async () => {
  testAscii();
  const browser = await launch();
  await testCores(browser);
  for (const mode of ['init', 'tag']) {
    await testGlobals(browser, mode);
    await testWorker(browser, mode);
    await testSelf(browser, mode);
  }
  await testDetection(browser);
  await testRtcBlock(browser);
  await browser.close();
  await wait(10);
  if (failed) {
    console.log(failed + ' check(s) failed');
    process.exit(1);
  }
  console.log('OK: ghost checks passed');
})();
