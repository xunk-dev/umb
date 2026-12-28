const fs = require('fs');
const path = require('path');
const { chromium } = require('playwright');
const dir = path.join(__dirname, '../../app/src/main/assets/zerox/');
const code = ['media_guard.js', 'media_overlay.js', 'media_sharp.js', 'media_mse.js', 'media.js']
  .map((n) => fs.readFileSync(dir + n, 'utf8'));
let failed = false;
function check(name, ok, seen) {
  console.log((ok ? 'PASS ' : 'FAIL ') + name + (ok ? '' : ' ' + JSON.stringify(seen)));
  if (!ok) failed = true;
}

function bundle() {
  return 'window.__sent=[];window.MxMedia={postMessage:function(m){window.__sent.push(JSON.parse(m))}};\n' +
    '(function(){var kit={};\n' + code.join('\n') + '\n})();';
}

(async () => {
  const browser = await chromium.launch();
  const context = await browser.newContext();
  const hits = {};
  await context.route('https://a.test/**', (route) => {
    const where = new URL(route.request().url()).pathname;
    hits[where] = (hits[where] || 0) + 1;
    if (where === '/') {
      return route.fulfill({ contentType: 'text/html', body: '<a id="one" download href="/once?t=1">x</a>' });
    }
    if (hits[where] > 1) return route.fulfill({ status: 410, body: 'gone' });
    return route.fulfill({
      contentType: 'application/zip',
      headers: { 'content-disposition': "attachment; filename*=UTF-8''%D9%85%D9%84%D9%81.zip" },
      body: 'payload',
    });
  });
  const page = await context.newPage();
  await page.addInitScript(bundle());
  await page.goto('https://a.test/');
  await page.click('#one');
  await page.waitForFunction(() => window.__sent.some((m) => m.t === 'end' || m.t === 'fail'));
  const sent = await page.evaluate(() => window.__sent);
  const open = sent.find((m) => m.t === 'open') || {};
  const data = sent.filter((m) => m.t === 'data').map((m) => Buffer.from(m.d, 'base64').toString()).join('');
  check('the link is requested exactly once', hits['/once'] === 1, hits);
  check('the whole file reaches the app', data === 'payload', sent);
  check('the server file name is kept', open.name === 'ملف.zip', open);
  await browser.close();
  process.exit(failed ? 1 : 0);
})();
