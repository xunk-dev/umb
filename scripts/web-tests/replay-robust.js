const kit = require('./replay-reqkit');
const fx = require('./replay-fixture');
const { check, sleep, done, send, msgs, until } = fx;

const req = (m, path, extra) => Object.assign({ id: 0, m, u: kit.ORIGIN + path, page: kit.ORIGIN + '/app', h: {}, bk: 'none', b: [], s: 200, ok: true, c: -1 }, extra || {});

async function server(browser, reqs, api, opts) {
  const state = kit.newState('t', api);
  const page = await kit.open(browser, state);
  await kit.play(page, reqs, opts);
  return { state, page };
}

async function network(browser) {
  const slow = async (method) => {
    const state = kit.newState('t', () => ({}));
    const page = await kit.open(browser, state);
    let hits = 0;
    await page.route(kit.ORIGIN + '/api/slow', async (route) => { hits++; await sleep(900); await route.abort().catch(() => {}); });
    await kit.play(page, [req(method, '/api/slow')], { timeout: 300 });
    await until(page, 'reqFail', 9000);
    return hits;
  };
  const post = await slow('POST');
  check('a POST that timed out is not sent a second time', post === 1, post);
  const get = await slow('GET');
  check('a GET that timed out is retried', get === 3, get);
}

async function busy(browser) {
  const flaky = (code, fails) => { let n = 0; return () => (n++ < fails ? { s: code, h: { 'retry-after': '0' } } : {}); };
  for (const [name, method, code, ok, count] of [
    ['a GET survives two 503 answers', 'GET', 503, true, 3],
    ['a POST is not repeated after a 503', 'POST', 503, false, 1],
    ['a request survives two 429 answers', 'POST', 429, true, 3]]) {
    const { state, page } = await server(browser, [req(method, '/api/x')], flaky(code, 2));
    const end = await until(page, ok ? 'reqDone' : 'reqFail', 15000);
    check(name, !!end && kit.sent(state, '/api/x').length === count, [end, kit.sent(state, '/api/x').length]);
  }
}

async function pause(browser) {
  const page = await fx.open(browser);
  await fx.play(page, [{ t: 'click', d: 0, sel: { tag: 'button', id: 'soon', css: '#soon' } }], { timeout: 600, retries: 0 });
  await sleep(150);
  await send(page, { cmd: 'pause' });
  await sleep(1200);
  await send(page, { cmd: 'resume' });
  await sleep(100);
  await page.evaluate(() => { const b = document.createElement('button'); b.id = 'soon'; b.textContent = 'x'; document.body.prepend(b); });
  await sleep(1200);
  const all = await msgs(page);
  check('time spent paused does not count against the element timeout', all.some((m) => m.t === 'done') && !all.some((m) => m.t === 'fail'), all.map((m) => m.t + ':' + m.why));
}

async function buffer(browser) {
  const page = await fx.open(browser);
  await page.evaluate(async () => { for (let i = 0; i < 300; i++) await (await fetch('/api/n' + i)).text(); });
  await fx.play(page, [
    { t: 'click', d: 0, sel: { tag: 'button', id: 'add', css: '#add' } },
    { t: 'click', d: 0, sel: { tag: 'button', id: 'add', css: '#add' }, wu: { k: 'req', pt: '/api/late', to: 2000 } }]);
  await page.evaluate(() => setTimeout(() => fetch('/api/late'), 100));
  const end = await until(page, 'done', 5000);
  check('waiting for a request still works after hundreds of earlier requests', !!end, await msgs(page, 'waitFail'));
}

async function gap(browser) {
  const step = { t: 'click', d: 0, sel: { tag: 'button', id: 'add', css: '#add' } };
  const page = await fx.open(browser);
  const loops = { from: 0, to: 0, max: 3, gap: 8000 };
  await send(page, { cmd: 'play', steps: [step], from: 0, opts: { jitter: 0 }, loops, iter: 1 });
  check('a resumed loop reports before its long gap (screen)', !!(await until(page, 'loopWait', 1500)), await msgs(page));
  const state = kit.newState('t', () => ({}));
  const other = await kit.open(browser, state);
  await kit.play(other, [req('GET', '/api/x')], {}, [], 0, { loops, iter: 1 });
  check('a resumed loop reports before its long gap (requests)', !!(await until(other, 'loopWait', 1500)), await msgs(other));
}

async function reuse(browser) {
  const page = await kit.open(browser, kit.newState('t', () => ({})));
  const got = await kit.record(page, async () => {
    const x = new XMLHttpRequest();
    for (const p of ['/api/a', '/api/b']) {
      await new Promise((r) => { x.onload = r; x.open('GET', p); x.send(); });
    }
  });
  check('a reused XHR is recorded once per send', got.length === 2, got.map((r) => r.u));
}

(async () => {
  const browser = await fx.launch();
  for (const run of [network, busy, pause, buffer, gap, reuse]) await run(browser);
  await browser.close();
  done();
})();
