const { ORIGIN, launch, open, record, play, newState, sent, send, msgs, until, check, done } = require('./replay-reqkit');

const jb = (c) => { try { return JSON.parse(c.b); } catch (e) { return {}; } };
const html = (s) => '<html><body><div id="stage"><div id="card" data-char-id="' + s.cid + '"><span class="nm">' + s.nm + '</span></div><div id="score">5</div><div data-item="' + s.item + '"></div><input type="password" id="pw" value="pw-secret-9999"></div></body></html>';

(async () => {
  const browser = await launch();

  const state = newState('m', (c, s) => {
    const b = jb(c);
    return b.charId === s.cid && b.name === s.nm && b.itemId === s.item && b.rating === 5 ? { j: { success: true } } : { s: 422, j: { error: 'wrong character', got: b } };
  });
  Object.assign(state, { cid: 'char-1001', nm: 'Hatsune Miku', item: '42', html });
  let page = await open(browser, state);
  const reqs = await record(page, async () => {
    const card = document.getElementById('card');
    await fetch('/api/rate', { method: 'POST', headers: { 'content-type': 'application/json' }, body: JSON.stringify({ charId: card.dataset.charId, name: card.textContent, itemId: document.querySelector('[data-item]').dataset.item, rating: 5 }) });
  });
  const r0 = reqs[0];
  const dom = (r0.b || []).filter((b) => b.s.k === 'dom');
  check('a long id and a name become page element bindings', dom.some((b) => b.n === 'charId' && b.s.a === 'data-char-id') && dom.some((b) => b.n === 'name' && b.s.a === 'text'), r0.b);
  check('a short id named like an id binds, a rating does not', dom.some((b) => b.n === 'itemId' && b.s.a === 'data-item') && !(r0.b || []).some((b) => b.n === 'rating'), r0.b);
  const stored = JSON.stringify(reqs);
  check('no character value is stored in the macro', !stored.includes('char-1001') && !stored.includes('Hatsune Miku'), stored);

  state.cid = 'char-2002';
  state.nm = 'Rin Kagamine';
  state.item = '77';
  page = await open(browser, state);
  state.log.length = 0;
  await play(page, reqs);
  let end = await until(page, 'reqDone', 5000);
  check('a different character on the page gives a valid request', end && sent(state, '/api/rate').length === 1 && (await msgs(page, 'reqFail')).length === 0, [await msgs(page, 'reqFail'), sent(state, '/api/rate').map(jb)]);

  state.cid = 'char-3003';
  state.nm = 'Kaito';
  page = await open(browser, state);
  await page.evaluate(() => document.getElementById('card').setAttribute('data-char-id', 'char-9999'));
  state.log.length = 0;
  await play(page, reqs);
  const fail = await until(page, 'reqFail', 6000);
  check('a changed element value is read live and a wrong server answer fails with the code', fail && fail.why === 'status' && fail.s === 422, fail);

  page = await open(browser, state);
  await page.evaluate(() => document.getElementById('stage').remove());
  state.log.length = 0;
  await play(page, reqs);
  const ask = await until(page, 'reqManual', 6000);
  check('a missing element pauses and names the field and sends nothing', ask && ask.field && sent(state, '/api/rate').length === 0, ask);

  const guarded = await page.evaluate(() => {
    document.body.insertAdjacentHTML('beforeend', '<input type="password" id="p2" value="x">');
    return window.__mxr.tok.dom.read({ k: 'dom', n: '#p2', a: 'value' });
  });
  check('a password field is never read', guarded === null, guarded);

  await browser.close();
  done();
})();
