const fs = require('fs');
const path = require('path');
const { chromium } = require('playwright');

const root = path.join(__dirname, '../../app/src/main');
const fit = fs.readFileSync(path.join(root, 'assets/zerox/fit.js'), 'utf8').replace('__CFG__', '{base:1024,fit:true,screen:true,cap:0}');
const kotlin = fs.readFileSync(path.join(root, 'java/com/zerox00/browser/web/PageViewport.kt'), 'utf8');
const block = kotlin.slice(kotlin.indexOf('DESKTOP_PLATFORM ='), kotlin.indexOf('fun platformScript'));
const platform = block.match(/"(?:[^"\\]|\\.)*"/g).map((part) => JSON.parse(part)).join('');

function probe() {
  const getter = (target, key) => Object.getOwnPropertyDescriptor(target, key).get;
  const looksNative = (fn) => Function.prototype.toString.call(fn).includes('[native code]');
  const rejects = (fn) => { try { fn.call({}); return false; } catch (e) { return e instanceof TypeError; } };
  const width = getter(Screen.prototype, 'width');
  const name = getter(Navigator.prototype, 'platform');
  return {
    'screen getter looks native': looksNative(width) && width.name === 'get width',
    'screen getter rejects a wrong receiver': rejects(width),
    'platform getter looks native': looksNative(name) && name.name === 'get platform',
    'platform getter rejects a wrong receiver': rejects(name),
    'matchMedia looks native': looksNative(window.matchMedia) && window.matchMedia.name === 'matchMedia',
    'platform matches a desktop': navigator.platform === 'Linux x86_64',
    'window and screen agree': screen.width === 1024 && window.innerWidth === 1024 && window.outerWidth === 1024,
  };
}

(async () => {
  const browser = await chromium.launch();
  const context = await browser.newContext({ viewport: { width: 400, height: 800 }, screen: { width: 400, height: 800 }, isMobile: true });
  await context.route('https://same.test/**', (route) => route.fulfill({
    contentType: 'text/html', body: '<meta name="viewport" content="width=device-width"><body></body>',
  }));
  const page = await context.newPage();
  await page.addInitScript(fit + platform);
  await page.goto('https://same.test/');
  await page.waitForTimeout(600);
  const got = await page.evaluate(probe);
  await browser.close();
  for (const [name, ok] of Object.entries(got)) console.log((ok ? 'PASS ' : 'FAIL ') + name);
  process.exit(Object.values(got).every(Boolean) ? 0 : 1);
})();
