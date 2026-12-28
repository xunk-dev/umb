const fs = require('fs');
const path = require('path');
const { chromium } = require('playwright');

const source = fs.readFileSync(path.join(__dirname, '../../app/src/main/assets/zerox/code_wait.js'), 'utf8');
const cases = [
  ['a one time code field', '<input autocomplete="one-time-code">', true],
  ['a named verification field', '<input name="verificationCode">', true],
  ['a hidden code field', '<input autocomplete="one-time-code" style="display:none">', false],
  ['a plain sign in form', '<input type="email"><input type="password">', false],
  ['a promo code field', '<input name="promoCode">', false],
];

(async () => {
  const browser = await chromium.launch();
  const page = await browser.newPage();
  let failed = 0;
  for (const [name, html, want] of cases) {
    await page.setContent(html);
    const got = await page.evaluate(source);
    if (got !== want) failed++;
    console.log((got === want ? 'PASS ' : 'FAIL ') + name);
  }
  await browser.close();
  process.exit(failed ? 1 : 0);
})();
