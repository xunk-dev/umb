const fs = require('fs');
const path = require('path');
const { launch } = require('./harness');

const assets = path.join(__dirname, '../../app/src/main/assets/umbra/');
const ORDER = ['ghost_kit', 'ghost_nav', 'ghost_env', 'ghost_media', 'ghost_device', 'ghost_input', 'ghost_apis', 'ghost_voices', 'ghost_fonts', 'ghost_gl', 'ghost_noise', 'ghost_rects', 'ghost_audio', 'ghost_perm', 'ghost_zone', 'ghost_intl', 'ghost_worker', 'ghost'];
const FILES = ORDER.map((n) => fs.readFileSync(assets + n + '.js', 'utf8'));
const HOST = 'https://frame.test';
const UA = 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36';
const WIN = { platform: 'Win32', width: 1920, height: 1080, ratio: 1.25, depth: 24, lang: 'en-GB', mark: true };

let failed = 0;
const check = (name, ok, extra) => {
  console.log((ok ? 'PASS ' : 'FAIL ') + name + (ok ? '' : ' ' + JSON.stringify(extra)));
  if (!ok) failed++;
};

const source = (cfg) => 'self.__mxGhost=' + JSON.stringify(cfg) + ';\n' + FILES.join('\n') + '\n';

async function open(browser, cfg) {
  const ctx = await browser.newContext({ userAgent: UA, locale: 'en-GB', viewport: { width: 1280, height: 800 }, deviceScaleFactor: 2 });
  if (cfg) await ctx.addInitScript(source(cfg));
  await ctx.route(HOST + '/**', (route) => route.fulfill({ contentType: 'text/html', body: '<!doctype html><p>x</p>' }));
  const page = await ctx.newPage();
  await page.goto(HOST + '/page');
  return { ctx, page };
}

const read = (page) => page.evaluate(() => {
  const asked = '(min-resolution: 2dppx)';
  const frame = document.createElement('iframe');
  document.body.appendChild(frame);
  return {
    outer: [outerWidth, outerHeight], inner: [innerWidth, innerHeight], dpr: devicePixelRatio,
    chrome: typeof window.chrome, keys: window.chrome ? Object.keys(window.chrome).sort().join() : '',
    csi: window.chrome ? String(window.chrome.csi) : '', csiType: window.chrome ? typeof window.chrome.csi() : '',
    res125: matchMedia('(min-resolution: 1.25dppx)').matches, res2: matchMedia('(min-resolution: 2dppx)').matches,
    max2: matchMedia('(max-resolution: 1.5dppx)').matches, webkit: matchMedia('(-webkit-min-device-pixel-ratio: 2)').matches,
    dpi: matchMedia('(min-resolution: 192dpi)').matches, dw: matchMedia('(device-width: 1920px)').matches,
    dwReal: matchMedia('(device-width: 1280px)').matches, dwScreen: matchMedia('(device-width: ' + screen.width + 'px)').matches, minW: matchMedia('(min-device-width: 1500px)').matches,
    media: matchMedia(asked).media, plain: matchMedia('(min-width:100px)').media,
    vv: [visualViewport.width === innerWidth, visualViewport.height === innerHeight],
    voices: (() => { const v = speechSynthesis.getVoices(); return { n: v.length, first: v[0] && v[0].name, local: v[0] && v[0].localService, def: v[0] && v[0].default, google: v.some((x) => /^Google /.test(x.name) && !x.localService), keys: v[0] ? Object.keys(v[0]).length : -1, inst: v[0] instanceof SpeechSynthesisVoice, tag: v[0] ? Object.prototype.toString.call(v[0]) : '' }; })(),
    utter: (() => { const v = speechSynthesis.getVoices()[0]; const u = new SpeechSynthesisUtterance('x'); u.voice = v; let err = ''; try { u.voice = null; } catch (e) { err = String(e); } u.voice = v; return { same: u.voice === v, err }; })(),
    getterText: Function.prototype.toString.call(Object.getOwnPropertyDescriptor(SpeechSynthesisVoice.prototype, 'name').get),
    frameChrome: typeof frame.contentWindow.chrome, frameRes: frame.contentWindow.matchMedia('(min-resolution: 2dppx)').matches,
  };
});

(async () => {
  const browser = await launch();
  const off = await open(browser, null);
  const base = await read(off.page);
  check('without the Ghost the real 2x ratio matches (test premise)', base.res2 === true && base.dpr === 2, base);
  await off.ctx.close();

  const on = await open(browser, WIN);
  const r = await read(on.page);
  check('outerWidth follows innerWidth on a desktop system', r.outer[0] === r.inner[0], r);
  check('outerHeight is innerHeight plus the browser bar', r.outer[1] - r.inner[1] === 85 && r.outer[1] - r.inner[1] <= 160, r);
  check('window.chrome exists with csi and loadTimes', r.chrome === 'object' && /app,csi,loadTimes/.test(r.keys), r);
  check('chrome.csi looks native and returns an object', r.csi === 'function csi() { [native code] }' && r.csiType === 'object', r);
  check('resolution queries follow the Ghost ratio', r.res125 === true && r.res2 === false && r.max2 === true, r);
  check('webkit ratio and dpi queries follow the Ghost ratio', r.webkit === false && r.dpi === false, r);
  check('device-width queries follow the Ghost screen', r.dw === true && r.dwScreen === true && r.dwReal === false && r.minW === true, r);
  check('MediaQueryList.media shows the query that was asked', r.media === '(min-resolution: 2dppx)', r.media);
  check('a query that was not rewritten keeps the browser text', r.plain === '(min-width: 100px)', r.plain);
  check('a new iframe gets window.chrome and the same ratio', r.frameChrome === 'object' && r.frameRes === false, r);
  check('visualViewport agrees with the real inner size', r.vv.join() === 'true,true', r.vv);
  check('a desktop system lists desktop voices, local first and Google ones online', r.voices.n > 5 && /^Microsoft David/.test(r.voices.first) && r.voices.local === true && r.voices.def === true && r.voices.google, r.voices);
  check('a fake voice is an instance with no own keys and a native tag', r.voices.inst && r.voices.keys === 0 && r.voices.tag === '[object SpeechSynthesisVoice]', r.voices);
  check('an utterance accepts a listed voice and reads it back', r.utter.same && r.utter.err === '', r.utter);
  check('the voice getters look native', r.getterText === 'function get name() { [native code] }', r.getterText);
  await on.ctx.close();

  const phone = await open(browser, { platform: 'Linux armv81', width: 412, height: 915, ratio: 2.625, lang: 'en-GB', mark: true });
  const p = await read(phone.page);
  check('a phone system keeps the real window sizes and gets no window.chrome', p.outer[0] === (await phone.page.evaluate(() => outerWidth)) && p.chrome === 'undefined', p);
  await phone.ctx.close();

  await browser.close();
  if (failed) {
    console.log(failed + ' check(s) failed');
    process.exit(1);
  }
  console.log('OK: ghost frame checks passed');
})();
