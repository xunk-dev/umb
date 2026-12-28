const { launch, send, msgs, until, check, sleep, done, BUNDLE } = require('./replay-fixture');

const ORIGIN = 'https://site.test';

function pageHtml(state) {
  if (state.html) return state.html(state);
  return '<html><head><meta name="csrf-token" content="' + state.meta + '"></head><body>' +
    '<input type="password" name="password" id="pw">' +
    (state.hidden != null ? '<input type="hidden" name="form_key" value="' + state.hidden + '">' : '') +
    '<div>app</div></body></html>';
}

async function open(browser, state, setup, arg) {
  const context = await browser.newContext({ viewport: { width: 400, height: 700 } });
  const page = await context.newPage();
  await context.route(ORIGIN + '/**', async (route) => {
    const req = route.request();
    const url = new URL(req.url());
    const headers = await req.allHeaders();
    state.log.push({ m: req.method(), p: url.pathname, q: url.search, h: headers, b: req.postData() });
    const date = state.clock != null ? { date: new Date(Date.now() + state.clock).toUTCString() } : {};
    if (url.pathname === '/app') return route.fulfill({ contentType: 'text/html', headers: date, body: pageHtml(state) });
    const out = state.api({ m: req.method(), p: url.pathname, q: url.searchParams, h: headers, b: req.postData() }, state);
    const body = typeof out.j === 'string' ? out.j : JSON.stringify(out.j || { ok: true });
    return route.fulfill({ status: out.s || 200, contentType: out.ct || 'application/json', headers: Object.assign({}, date, out.h || {}), body });
  });
  await context.route('https://other.test/**', (route) => route.fulfill({ contentType: 'application/json', headers: { 'access-control-allow-origin': '*' }, body: '{}' }));
  await page.addInitScript(BUNDLE);
  await page.goto(ORIGIN + '/app');
  if (setup) await page.evaluate(setup, arg);
  return page;
}

async function record(page, fn, arg, ui) {
  const want = ui ? 2 : 1;
  await page.evaluate(() => { window.__rp.length = 0; });
  if (ui) await send(page, { cmd: 'rec' });
  await send(page, { cmd: 'recReq' });
  await page.evaluate(fn, arg);
  await sleep(150);
  if (ui) await send(page, { cmd: 'stopRec' });
  await send(page, { cmd: 'stopReq' });
  const end = Date.now() + 5000;
  while (Date.now() < end && (await msgs(page, 'recStopped')).length < want) await sleep(40);
  const reqs = (await msgs(page, 'req')).map((m) => m.r);
  if (!ui) return reqs;
  reqs.steps = (await msgs(page, 'step')).map((m) => m.s);
  return reqs;
}

const play = (page, reqs, opts, steps, from, extra) => send(page, Object.assign({ cmd: 'playReq', reqs, steps: steps || [], from: from || 0, opts: Object.assign({ minGap: 0, jitter: 0, speed: 100 }, opts || {}) }, extra || {}));
const newState = (meta, api) => ({ meta, log: [], api });
const sent = (state, path) => state.log.filter((e) => e.p === path);

module.exports = { ORIGIN, launch, open, record, play, newState, sent, send, msgs, until, check, sleep, done };
