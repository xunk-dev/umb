const fs = require('fs');
const path = require('path');
const { launch } = require('./harness');

const dir = path.join(__dirname, '../../app/src/main/assets/zerox/');
const files = ['ghost_kit', 'ghost_env', 'ghost'].map((n) => fs.readFileSync(dir + n + '.js', 'utf8')).join('\n');

(async () => {
  const browser = await launch();
  let failed = 0;
  for (const platform of ['', 'Linux armv8l', 'Win32']) {
    const context = await browser.newContext();
    await context.addInitScript('self.__mxGhost=' + JSON.stringify({ platform, mark: true }) + ';\n' + files);
    await context.route('https://power.test/**', (r) => r.fulfill({ contentType: 'text/html', body: '<p>x' }));
    const page = await context.newPage();
    await page.goto('https://power.test/');
    const got = await page.evaluate(async () => {
      const b = await navigator.getBattery();
      return { level: b.level, charging: b.charging, time: String(b.dischargingTime), again: (await navigator.getBattery()).level };
    });
    const phone = platform !== 'Win32';
    const ok = got.level === got.again && got.time === 'Infinity' &&
      (phone ? got.charging === false && got.level >= 0.35 && got.level <= 0.9 : got.charging === true && got.level === 1);
    console.log((ok ? 'PASS ' : 'FAIL ') + 'the battery is not the real one for ' + (platform || 'the default system') + (ok ? '' : ' ' + JSON.stringify(got)));
    if (!ok) failed++;
    await context.close();
  }
  await browser.close();
  process.exit(failed ? 1 : 0);
})();
