const { launch, open, send, msgs, record, check, sleep, done } = require('./replay-fixture');

(async () => {
  const browser = await launch();
  let page = await open(browser);
  const hello = await msgs(page, 'hello');
  check('page announces itself with its url', hello.length === 1 && hello[0].url === 'https://replay.test/', hello);

  let r = await record(page, async () => { await page.click('#add'); await sleep(300); await page.click('#add'); });
  const [a, b] = r.steps;
  check('two clicks are recorded as click steps', r.steps.length === 2 && a.t === 'click' && b.t === 'click', r.steps);
  check('selector carries id, data attribute, text and css path', a.sel.id === 'add' && a.sel.a['data-testid'] === 'add-hat' && a.sel.tx === 'Add hat' && a.sel.css === '#add', a.sel);
  check('relative delay between steps is kept', b.d >= 250 && b.d < 1500, b.d);

  r = await record(page, async () => { await page.fill('#name', 'Anna'); await page.focus('#color'); await page.keyboard.press('ArrowDown'); });
  const input = r.steps.find((s) => s.t === 'input');
  const select = r.steps.find((s) => s.t === 'select');
  check('typing is merged into one input step with the final value', r.steps.filter((s) => s.t === 'input').length === 1 && input.v === 'Anna', r.steps);
  check('select records value, index and label', select && select.v === 'b' && select.vi === 1 && select.vt === 'Blue', select);
  check('input comes before select', r.steps.indexOf(input) < r.steps.indexOf(select), r.steps);

  r = await record(page, async () => {
    await page.fill('#pw', 'hunter2-secret');
    await page.fill('#cc', '4111111111111111');
    await page.click('#pw');
  });
  const blob = JSON.stringify(r.all);
  check('password and card values never leave the page', !blob.includes('hunter2') && !blob.includes('4111'), r.steps);
  check('a manual step marks where the user must type', r.steps.some((s) => s.t === 'manual'), r.steps);
  check('no input step exists for secret fields', !r.steps.some((s) => s.t === 'input'), r.steps);

  r = await record(page, async () => { await page.focus('#name'); await page.keyboard.type('ab'); await page.keyboard.press('Enter'); await page.keyboard.press('Tab'); });
  const keys = r.steps.filter((s) => s.t === 'key').map((s) => s.k);
  check('only special keys become key steps, letters do not', keys.join() === 'Enter,Tab', keys);

  r = await record(page, async () => { await page.mouse.move(200, 300); await page.mouse.wheel(0, 900); await sleep(500); });
  const sc = r.steps.find((s) => s.t === 'scroll');
  check('a user scroll is recorded once with its position', r.steps.filter((s) => s.t === 'scroll').length === 1 && sc.y > 100 && sc.sel === null, r.steps);

  r = await record(page, async () => {
    await page.evaluate(() => fetch('/api/save?token=abc#x', { method: 'POST', body: 'x' }).then((x) => x.status));
    await page.evaluate(() => new Promise((ok) => { const x = new XMLHttpRequest(); x.open('GET', '/api/list?k=1'); x.onloadend = ok; x.send(); }));
    await sleep(100);
  });
  const post = r.net.find((n) => n.m === 'POST');
  const get = r.net.find((n) => n.m === 'GET');
  check('fetch is logged with method, status and timing, query stripped', post && post.s === 200 && post.u === 'https://replay.test/api/save' && post.ms >= 0, r.net);
  check('xhr is logged too', get && get.u === 'https://replay.test/api/list' && get.s === 200, r.net);
  const patched = await page.evaluate(() => /native code/.test(Function.prototype.toString.call(window.fetch)));
  check('fetch is restored after recording stops', patched, null);

  const before = (await msgs(page, 'step')).length;
  await page.click('#add');
  await sleep(150);
  check('nothing is recorded while not recording', (await msgs(page, 'step')).length === before, null);

  await send(page, { cmd: 'rec' });
  await page.evaluate(() => document.getElementById('add').click());
  await sleep(100);
  await send(page, { cmd: 'stopRec' });
  const synthetic = (await msgs(page, 'step')).length;
  check('script-made clicks (not trusted) are ignored', synthetic === before, { synthetic, before });

  await browser.close();
  done();
})();
