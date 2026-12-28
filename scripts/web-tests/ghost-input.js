const fs = require('fs');
const path = require('path');
const { launch } = require('./harness');

const dir = path.join(__dirname, '../../app/src/main/assets/zerox/');
const ORDER = ['ghost_kit', 'ghost_nav', 'ghost_env', 'ghost_media', 'ghost_device', 'ghost_input', 'ghost_apis', 'ghost_voices', 'ghost_fonts', 'ghost_gl', 'ghost_noise', 'ghost_rects', 'ghost_audio', 'ghost_perm', 'ghost_zone', 'ghost_intl', 'ghost_worker', 'ghost'];
const FILES = ORDER.map((n) => fs.readFileSync(dir + n + '.js', 'utf8'));
const UA = 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36';
const HOST = 'https://ghost.test';
const BASE = { name: 'Test PC', platform: 'Win32', cores: 4, memory: 8, width: 1920, height: 1080, ratio: 1, depth: 24, mark: true,
  hints: { platformVersion: '15.0.0', architecture: 'x86', bitness: '64', model: '' } };
const REMOVE = 'for (const k of ["HID","HIDDevice","HIDConnectionEvent","HIDInputReportEvent","PressureObserver","PressureRecord"]) { try { delete window[k]; } catch (e) {} }' +
  'try { delete Navigator.prototype.hid; } catch (e) {}\n';

let failed = 0;
const check = (name, ok, extra) => {
  console.log((ok ? 'PASS ' : 'FAIL ') + name + (ok ? '' : ' ' + JSON.stringify(extra)));
  if (!ok) failed++;
};

async function open(browser, cfg, options) {
  const ctx = await browser.newContext(Object.assign({ userAgent: UA }, options || {}));
  if (cfg) await ctx.addInitScript(REMOVE + 'self.__mxGhost=' + JSON.stringify(cfg) + ';\n' + FILES.join('\n') + '\n');
  else await ctx.addInitScript(REMOVE);
  await ctx.route(HOST + '/**', (route) => route.fulfill({ contentType: 'text/html', body: '<body ontouchstart="window.__inline=1" style="margin:0"><button id="b" style="width:200px;height:100px">x</button></body>' }));
  const page = await ctx.newPage();
  await page.goto(HOST + '/page');
  return { ctx, page };
}

async function tap(browser, cfg) {
  const { ctx, page } = await open(browser, cfg, { hasTouch: true, viewport: { width: 400, height: 300 } });
  await page.evaluate(() => {
    window.__seen = [];
    window.__touch = 0;
    ['pointerdown', 'pointerup', 'click'].forEach((type) => document.addEventListener(type, (e) => {
      window.__seen.push({ type, pointerType: e.pointerType, id: e.pointerId, w: e.width, h: e.height, p: e.pressure, fires: e.sourceCapabilities && e.sourceCapabilities.firesTouchEvents });
    }, true));
    ['touchstart', 'touchend'].forEach((type) => {
      document.addEventListener(type, () => { window.__touch++; });
      window.addEventListener(type, () => { window.__touch++; });
    });
  });
  await page.touchscreen.tap(50, 50);
  await page.waitForTimeout(200);
  const out = await page.evaluate(() => ({ seen: window.__seen, touch: window.__touch, inline: window.__inline || 0 }));
  await ctx.close();
  return out;
}

async function testInput(browser) {
  const plain = await tap(browser, null);
  check('input: without the Ghost a tap is a touch pointer with touch events', plain.seen.some((e) => e.pointerType === 'touch') && plain.touch > 0, plain);
  const on = await tap(browser, Object.assign({}, BASE, { hideTouch: true }));
  const down = on.seen.find((e) => e.type === 'pointerdown') || {};
  const up = on.seen.find((e) => e.type === 'pointerup') || {};
  check('input: pointer events say mouse', on.seen.length >= 3 && on.seen.every((e) => e.pointerType === 'mouse' && e.id === 1), on);
  check('input: contact size and pressure look like a mouse', down.w === 1 && down.h === 1 && down.p === 0.5 && up.p === 0, on);
  check('input: sourceCapabilities does not fire touch events', on.seen.every((e) => !e.fires) && on.seen.some((e) => e.fires === false), on);
  check('input: raw touch events never reach the page, inline handlers included', on.touch === 0 && on.inline === 0, on);
  const off = await tap(browser, BASE);
  check('input: without the touch option nothing changes', off.seen.some((e) => e.pointerType === 'touch') && off.touch > 0, off);
}

const PROBE = async () => {
  const text = (f) => Function.prototype.toString.call(f);
  const reason = (p) => p.then(() => 'resolved', (e) => e.name);
  const out = {};
  out.types = [typeof PressureObserver, typeof PressureRecord, typeof HID, typeof HIDDevice, typeof navigator.hid];
  out.text = [text(PressureObserver), text(HID), text(HID.prototype.getDevices), text(PressureObserver.prototype.observe)];
  out.tag = [Object.prototype.toString.call(new PressureObserver(() => {})), Object.prototype.toString.call(navigator.hid)];
  out.sources = Array.from(PressureObserver.knownSources);
  out.observe = await reason(new PressureObserver(() => {}).observe('cpu'));
  out.bad = await reason(new PressureObserver(() => {}).observe('gpu'));
  out.devices = await navigator.hid.getDevices();
  out.noGesture = await reason(navigator.hid.requestDevice({ filters: [] }));
  out.ctor = (() => { try { new HID(); } catch (e) { return e.name + ':' + e.message; } return 'ok'; })();
  out.call = (() => { try { PressureObserver(() => {}); } catch (e) { return e.name; } return 'ok'; })();
  out.foreign = (() => { try { HID.prototype.getDevices.call({}); } catch (e) { return e.message; } return 'ok'; })();
  out.listener = (() => { try { navigator.hid.addEventListener('connect', () => {}); navigator.hid.onconnect = () => {}; return typeof navigator.hid.onconnect; } catch (e) { return e.message; } })();
  out.stack = await navigator.hid.requestDevice({ filters: [] }).then(() => '', (e) => String(e.stack));
  return out;
};

async function testApis(browser) {
  const { ctx, page } = await open(browser, BASE);
  const r = await page.evaluate(PROBE);
  check('apis: PressureObserver, PressureRecord, HID and navigator.hid exist on a computer system', r.types.join() === 'function,function,function,function,object', r.types);
  check('apis: the fakes read as native code', r.text.every((t) => /\[native code\]/.test(t)), r.text);
  check('apis: class strings and knownSources', r.tag.join() === '[object PressureObserver],[object HID]' && r.sources.join() === 'cpu', [r.tag, r.sources]);
  check('apis: observe refuses like a machine without the sensor', r.observe === 'NotSupportedError' && r.bad === 'TypeError', [r.observe, r.bad]);
  check('apis: no HID devices, and a chooser with a gesture finds nothing', r.devices.length === 0 && r.noGesture === 'NotFoundError', [r.devices, r.noGesture]);
  check('apis: constructors behave', /^TypeError:.*Illegal constructor/.test(r.ctor) && r.call === 'TypeError' && r.foreign === 'Illegal invocation', [r.ctor, r.call, r.foreign]);
  check('apis: HID is an event target', r.listener === 'function', r.listener);
  check('apis: a rejection shows no Ghost frame', !/:\d+:\d+/.test(r.stack), r.stack);
  await ctx.close();
}

async function testPhone(browser) {
  const { ctx, page } = await open(browser, Object.assign({}, BASE, { platform: 'Linux armv81' }));
  const r = await page.evaluate(() => [typeof PressureObserver, typeof HID, typeof navigator.hid]);
  check('apis: a phone system does not get the computer-only interfaces', r.join() === 'undefined,undefined,undefined', r);
  await ctx.close();
}

async function testWorker(browser) {
  const { ctx, page } = await open(browser, BASE);
  const r = await page.evaluate(() => new Promise((resolve) => {
    const code = 'postMessage([typeof PressureObserver, typeof self.navigator.hid])';
    const w = new Worker(URL.createObjectURL(new Blob([code], { type: 'text/javascript' })));
    w.onmessage = (e) => resolve(e.data);
    setTimeout(() => resolve(null), 4000);
  }));
  check('apis: a blob Worker still has the interfaces (the browser own here)', !!r && r.join() === 'function,object', r);
  await ctx.close();
}

(async () => {
  const browser = await launch();
  await testInput(browser);
  await testApis(browser);
  await testPhone(browser);
  await testWorker(browser);
  await browser.close();
  if (failed) {
    console.log(failed + ' check(s) failed');
    process.exit(1);
  }
  console.log('OK: ghost input and api checks passed');
})();
