const fs = require('fs');
const path = require('path');
const { launch } = require('./harness');

const dir = path.join(__dirname, '../../app/src/main/assets/zerox/');
const FILES = ['ghost_kit', 'ghost_env', 'ghost'].map((n) => fs.readFileSync(dir + n + '.js', 'utf8')).join('\n');

(async () => {
  const browser = await launch();
  const page = await browser.newPage();
  await page.addInitScript('self.__mxGhost={spot:[31.9038,35.2034]};\n' + FILES);
  await page.route('https://spot.test/**', (route) => route.fulfill({ contentType: 'text/html', body: '<body></body>' }));
  await page.goto('https://spot.test/');
  const out = await page.evaluate(async () => {
    const p = await new Promise((ok, fail) => navigator.geolocation.getCurrentPosition(ok, fail));
    const s = await navigator.permissions.query({ name: 'geolocation' });
    return [p.coords.latitude, p.coords.longitude, p instanceof GeolocationPosition, s.state];
  });
  await browser.close();
  const ok = out.join() === '31.9038,35.2034,true,granted';
  console.log((ok ? 'PASS ' : 'FAIL ') + 'fixed location ' + JSON.stringify(out));
  process.exit(ok ? 0 : 1);
})();
