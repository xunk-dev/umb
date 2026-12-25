const fs = require('fs');
const path = require('path');
const { launch } = require('./harness');

const dir = path.join(__dirname, '../../app/src/main/assets/zerox/');
const names = ['ghost_kit', 'ghost_zone', 'ghost'];
const cfg = { zone: 'America/New_York' };
const source = 'self.__mxGhost=' + JSON.stringify(cfg) + ';\n' + names.map((n) => fs.readFileSync(dir + n + '.js', 'utf8')).join('\n');

(async () => {
  const browser = await launch();
  const context = await browser.newContext({ timezoneId: 'UTC' });
  await context.addInitScript(source);
  await context.route('https://clock.test/**', (r) => r.fulfill({ contentType: 'text/html', headers: { 'Last-Modified': 'Mon, 15 Jan 2024 12:00:00 GMT' }, body: '<p>x' }));
  const page = await context.newPage();
  await page.goto('https://clock.test/');
  const got = await page.evaluate(() => ({
    modified: document.lastModified,
    text: Function.prototype.toString.call(Object.getOwnPropertyDescriptor(Document.prototype, 'lastModified').get),
    temporal: typeof Temporal === 'undefined' ? null : [Temporal.Now.timeZoneId(), Temporal.Now.zonedDateTimeISO().timeZoneId],
  }));
  const checks = [
    ['lastModified follows the Ghost zone', got.modified === '01/15/2024 07:00:00'],
    ['the replaced getter looks native', got.text.includes('[native code]')],
    ['Temporal follows the Ghost zone', !got.temporal || got.temporal.every((z) => z === cfg.zone)],
  ];
  checks.forEach(([name, ok]) => console.log((ok ? 'PASS ' : 'FAIL ') + name + (ok ? '' : ' ' + JSON.stringify(got))));
  await browser.close();
  process.exit(checks.every(([, ok]) => ok) ? 0 : 1);
})();
