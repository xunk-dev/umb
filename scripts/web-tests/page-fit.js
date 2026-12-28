const fs = require('fs');
const path = require('path');
const { chromium } = require('playwright');

const source = fs.readFileSync(path.join(__dirname, '../../app/src/main/assets/zerox/fit.js'), 'utf8');
const script = (cfg) => source.replace('__CFG__', JSON.stringify(cfg));
const META = '<meta name="viewport" content="width=device-width, initial-scale=1">';
const wide = (px, extra) => META + (extra || '') + '<body style="margin:0"><div style="width:' + px + 'px;height:50px"></div></body>';

const results = [];
function check(name, ok, got) {
  results.push(ok);
  console.log((ok ? 'PASS ' : 'FAIL ') + name + (ok ? '' : ' ' + JSON.stringify(got)));
}

async function open(browser, cfg, html) {
  const context = await browser.newContext({ viewport: { width: 400, height: 800 }, screen: { width: 400, height: 800 }, isMobile: true, hasTouch: true });
  const page = await context.newPage();
  await context.route('https://fit.test/**', (route) => route.fulfill({ contentType: 'text/html', body: html }));
  await page.addInitScript(script(cfg));
  await page.goto('https://fit.test/');
  await page.waitForTimeout(3200);
  return { page, context };
}

const state = (page) => page.evaluate(() => ({
  inner: window.innerWidth, client: document.documentElement.clientWidth, screen: screen.width, tall: screen.height,
  outer: window.outerWidth, meta: document.querySelector('meta[name=viewport]').getAttribute('content'),
}));

async function run(browser, name, cfg, html, ok) {
  const { page, context } = await open(browser, cfg, html);
  const got = await state(page);
  check(name, ok(got), got);
  await context.close();
}

(async () => {
  const browser = await chromium.launch();
  const desk = { base: 1024, fit: true, screen: true, cap: 0 };
  const phone = { base: 0, fit: true, screen: false, cap: 0 };
  await run(browser, 'desktop layout and screen agree', desk, wide(300),
    (s) => s.client === 1024 && s.screen === 1024 && s.tall === 2048 && s.outer === s.inner);
  await run(browser, 'desktop page wider than 1024 is fitted', desk, wide(1300), (s) => s.client === 1300 && s.screen === 1300);
  await run(browser, 'fitting stops at the limit', desk, wide(4000), (s) => s.client === 1600);
  await run(browser, 'responsive phone page is left alone', phone, wide(300),
    (s) => s.client === 400 && s.meta === 'width=device-width, initial-scale=1');
  await run(browser, 'fixed width phone page is fitted', phone, wide(700), (s) => s.client === 700);
  await run(browser, 'hidden overflow is respected', phone, wide(700, '<style>body{overflow-x:hidden}</style>'), (s) => s.client === 400);
  await run(browser, 'ghost phone is never widened', { base: 412, fit: false, screen: false, cap: 412 }, wide(700), (s) => s.client === 412);

  const rules = '<style>#m{display:none}@media only screen and (min-device-width:900px){#m{display:block}}</style>';
  const styled = await open(browser, desk, META + rules + '<body><div id="m">x</div></body>');
  const css = await styled.page.evaluate(() => [getComputedStyle(document.getElementById('m')).display, matchMedia('(min-device-width: 900px)').matches]);
  check('device-width rules see the desktop screen', css[0] === 'block' && css[1] === true, css);
  await styled.context.close();

  const drawer = META + '<body style="margin:0"><div style="position:absolute;top:0;right:-300px;width:300px;height:50px">menu</div></body>';
  await run(browser, 'an off screen drawer does not shrink the page', phone, drawer, (s) => s.client === 400);
  const rtl = META + '<html dir="rtl"><body style="margin:0"><div style="position:absolute;left:-9999px">x</div></body>';
  await run(browser, 'a hidden rtl helper does not shrink the page', phone, rtl, (s) => s.client === 400);
  await run(browser, 'a very wide element does not shrink a phone page', phone, wide(1500), (s) => s.client === 400);

  const moving = META + '<body style="margin:0"><div style="width:calc(100% + 100px);height:50px"></div></body>';
  await run(browser, 'overflow that grows with the page is undone', desk, moving, (s) => s.client === 1024);

  const { page, context } = await open(browser, phone, wide(700));
  await page.evaluate(() => { document.querySelector('div').style.width = '300px'; history.pushState({}, '', '/next'); document.body.append(document.createElement('p')); });
  await page.waitForTimeout(2500);
  const back = await state(page);
  check('next screen of a single page app gets its own width back', back.client === 400 && back.meta === 'width=device-width, initial-scale=1', back);
  await context.close();

  await browser.close();
  process.exit(results.every(Boolean) ? 0 : 1);
})();
