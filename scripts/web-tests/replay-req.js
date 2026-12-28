const { ORIGIN, launch, open, record, play, newState, sent, send, msgs, until, check, sleep, done } = require('./replay-reqkit');

(async () => {
  const browser = await launch();

  let state = newState('meta-token-AAAA1111', (c, s) => {
    if (c.h['x-csrf-token'] !== s.meta) return { s: 419, j: { error: 'csrf' } };
    return { j: { success: true, saved: 1 } };
  });
  let page = await open(browser, state);
  let reqs = await record(page, async () => {
    const token = document.querySelector('meta[name=csrf-token]').content;
    await fetch('/api/save?lang=en', { method: 'POST', headers: { 'content-type': 'application/json', 'x-csrf-token': token, authorization: 'Bearer secret-bearer-123456' }, body: JSON.stringify({ title: 'hello world', nonce: crypto.randomUUID(), ts: Date.now(), password: 'hunter2hunter2' }) });
  });
  const r0 = reqs[0];
  check('a fetch is captured with method, path, body shape and status', r0 && r0.m === 'POST' && r0.u === ORIGIN + '/api/save?lang=en' && r0.bk === 'json' && r0.s === 200, r0);
  const stored = JSON.stringify(reqs);
  check('no token, bearer value or password is stored', !stored.includes('meta-token-AAAA1111') && !stored.includes('secret-bearer') && !stored.includes('hunter2'), stored);
  check('the csrf header became a meta binding', r0.b.some((b) => b.w === 'h' && b.n === 'x-csrf-token' && b.s.k === 'meta'), r0.b);
  check('the password field is a manual binding', r0.b.some((b) => b.n === 'password' && b.s.man === 1), r0.b);
  check('an unfound bearer value marks the request as unbound', r0.cant === 'unbound:authorization', r0);
  reqs[0].cant = undefined;
  reqs[0].b = reqs[0].b.filter((b) => b.n !== 'authorization');

  state.meta = 'meta-token-BBBB2222';
  page = await open(browser, state);
  state.log.length = 0;
  await play(page, reqs);
  const ask = await until(page, 'reqManual', 4000);
  check('replay pauses and names the secret field before sending', ask && ask.field === 'password' && sent(state, '/api/save').length === 0, ask);
  await page.fill('#pw', 'typed-by-user-1');
  await send(page, { cmd: 'resume' });
  await until(page, 'reqDone', 4000);
  const calls = sent(state, '/api/save');
  const body = calls.length ? JSON.parse(calls[calls.length - 1].b) : {};
  check('the current page token is sent, not the recorded one', calls.length === 1 && calls[0].h['x-csrf-token'] === 'meta-token-BBBB2222', calls.map((c) => c.h['x-csrf-token']));
  check('the typed password reaches the body and the nonce is regenerated', body.password === 'typed-by-user-1' && body.nonce && body.title === 'hello world', body);

  state = newState('meta-token-CCCC3333', (c, s) => {
    if (c.h['x-xsrf'] !== s.cookie) return { s: 403, j: { error: 'xsrf' } };
    return { j: { success: true } };
  });
  state.cookie = 'ck-token-1111AAAA';
  page = await open(browser, state, () => { document.cookie = 'XSRF-TOKEN=ck-token-1111AAAA; path=/'; });
  reqs = await record(page, async () => {
    const c = document.cookie.split('; ').find((p) => p.startsWith('XSRF-TOKEN=')).split('=')[1];
    await fetch('/api/x', { method: 'POST', headers: { 'x-xsrf': c, 'content-type': 'application/json' }, body: '{"a":1}' });
  });
  check('a double submit cookie becomes a cookie binding', reqs[0].b.some((b) => b.s.k === 'cookie' && b.s.n === 'XSRF-TOKEN'), reqs[0].b);
  state.cookie = 'ck-token-2222BBBB';
  page = await open(browser, state, () => { document.cookie = 'XSRF-TOKEN=ck-token-2222BBBB; path=/'; });
  await play(page, reqs);
  let end = await until(page, 'reqDone', 4000);
  check('replay reads the live cookie token', end && sent(state, '/api/x').pop().h['x-xsrf'] === 'ck-token-2222BBBB', end);

  state = newState('m1', (c, s) => {
    if (c.p === '/api/start') { s.n = (s.n || 0) + 1; return { h: { 'x-next-token': 'rot-' + s.n + '-abcdefgh' }, j: { cursor: 'cur-' + s.n + '-zzzzzzzz' } }; }
    if (c.h['x-next-token'] !== 'rot-' + s.n + '-abcdefgh') return { s: 403, j: { error: 'rot' } };
    if (JSON.parse(c.b).cursor !== 'cur-' + s.n + '-zzzzzzzz') return { s: 400, j: { error: 'cursor' } };
    return { j: { success: true } };
  });
  page = await open(browser, state);
  reqs = await record(page, async () => {
    const r = await fetch('/api/start'); const j = await r.json();
    await fetch('/api/next', { method: 'POST', headers: { 'content-type': 'application/json', 'x-next-token': r.headers.get('x-next-token') }, body: JSON.stringify({ cursor: j.cursor }) });
  });
  check('values from an earlier response become response bindings', reqs[1].b.length === 2 && reqs[1].b.every((b) => b.s.k === 'resp' && b.s.i === 0), reqs[1] && reqs[1].b);
  state.n = 10;
  page = await open(browser, state);
  state.log.length = 0;
  await play(page, reqs);
  end = await until(page, 'reqDone', 4000);
  check('a rotating token and a cursor follow the latest response', end && sent(state, '/api/next').length === 1 && (await msgs(page, 'reqFail')).length === 0, await msgs(page, 'reqFail'));

  state = newState('m2', (c, s) => (c.h.authorization === 'Bearer ' + s.bearer ? { j: { success: true } } : { s: 401, j: {} }));
  state.bearer = 'jwt-aaaaaaaaaaaa';
  page = await open(browser, state, () => localStorage.setItem('auth', JSON.stringify({ access: 'jwt-aaaaaaaaaaaa' })));
  reqs = await record(page, async () => {
    await fetch('/api/me', { headers: { authorization: 'Bearer ' + JSON.parse(localStorage.auth).access } });
  });
  check('a bearer token kept in localStorage is bound with its scheme', reqs[0].b.some((b) => b.s.k === 'ls' && b.s.p === 'access' && b.s.pre === 'Bearer '), reqs[0].b);
  state.bearer = 'jwt-bbbbbbbbbbbb';
  page = await open(browser, state, () => localStorage.setItem('auth', JSON.stringify({ access: 'jwt-bbbbbbbbbbbb' })));
  state.log.length = 0;
  await play(page, reqs);
  end = await until(page, 'reqDone', 4000);
  check('the live bearer token is used at replay', end && sent(state, '/api/me').pop().h.authorization === 'Bearer jwt-bbbbbbbbbbbb', end);

  state = newState('stale-token-0001', (c, s) => (c.h['x-csrf-token'] === s.valid ? { j: { success: true } } : { s: 419, j: {} }));
  state.valid = 'stale-token-0001';
  page = await open(browser, state);
  reqs = await record(page, async () => {
    await fetch('/api/w', { method: 'POST', headers: { 'x-csrf-token': document.querySelector('meta[name=csrf-token]').content } });
  });
  state.valid = 'fresh-token-0002';
  page = await open(browser, state);
  state.meta = 'fresh-token-0002';
  state.log.length = 0;
  await play(page, reqs);
  end = await until(page, 'reqDone', 5000);
  check('a 419 refetches the page for a fresh token and retries once', end && sent(state, '/api/w').length === 2 && sent(state, '/api/w')[1].h['x-csrf-token'] === 'fresh-token-0002', sent(state, '/api/w').map((c) => c.h['x-csrf-token']));

  state = newState('m3', () => ({ s: 200, j: { id: 1 } }));
  page = await open(browser, state);
  reqs = await record(page, async () => { await fetch('/api/p', { method: 'POST', headers: { 'content-type': 'application/json' }, body: JSON.stringify({ rid: crypto.randomUUID(), t: Date.now(), name: 'x' }) }); });
  check('uuid and timestamp fields become generated bindings', reqs[0].b.filter((b) => b.s.k === 'gen').map((b) => b.s.f).sort().join() === 'ms,uuid', reqs[0].b);
  page = await open(browser, state);
  state.log.length = 0;
  await play(page, reqs.concat(reqs));
  end = await until(page, 'reqDone', 4000);
  const posts = sent(state, '/api/p').slice(-2).map((c) => JSON.parse(c.b));
  check('generated values are fresh on every send', end && posts.length === 2 && posts[0].rid !== posts[1].rid && posts[0].t > 0, posts);

  state = newState('m4', () => ({ j: { success: true } }));
  page = await open(browser, state);
  reqs = await record(page, async () => { await fetch('/api/q'); });
  state.api = () => ({ s: 500, j: { error: 'boom' } });
  reqs[0].s = 200;
  page = await open(browser, state);
  await play(page, reqs);
  const bad = await until(page, 'reqFail', 9000);
  check('a changed status class fails with the status code', bad && bad.why === 'status' && bad.s === 500, bad);

  state = newState('m5', () => ({ j: { success: true } }));
  page = await open(browser, state);
  reqs = await record(page, async () => { await fetch('/api/a'); await fetch('/api/b'); });
  reqs[0].on = false;
  page = await open(browser, state);
  state.log.length = 0;
  await play(page, reqs);
  await until(page, 'reqDone', 4000);
  check('a disabled request is never sent', sent(state, '/api/a').length === 0 && sent(state, '/api/b').length === 1, state.log.map((e) => e.p));

  state = newState('m6', (c) => (c.p === '/api/c' ? { s: 403, ct: 'text/html', j: '<div class="g-recaptcha">captcha</div>' } : { j: { success: true } }));
  state.api = () => ({ j: { success: true } });
  page = await open(browser, state);
  reqs = await record(page, async () => { await fetch('/api/c'); });
  state.api = () => ({ s: 403, ct: 'text/html', j: '<div>please solve the captcha</div>' });
  state.log.length = 0;
  page = await open(browser, state);
  await play(page, reqs);
  const chal = await until(page, 'reqManual', 4000);
  await send(page, { cmd: 'stop' });
  await sleep(300);
  check('a challenge page pauses for the person and sends nothing more', chal && chal.field === 'challenge' && sent(state, '/api/c').length === 1, chal);

  state = newState('m7', () => ({ j: { success: true } }));
  page = await open(browser, state);
  const mixed = await record(page, async () => {
    await fetch('https://other.test/x').catch(() => 0);
    await fetch('/api/blob', { method: 'POST', body: new Blob(['abc']) });
    await fetch('/api/ok');
  });
  check('cross origin traffic is skipped and binary bodies are not replayable', mixed.some((r) => r.skip === 'foreign') && mixed.some((r) => r.ok === false && r.why === 'binary'), mixed.map((r) => [r.u, r.skip, r.why]));

  state = newState('m8', () => ({ j: { success: true } }));
  page = await open(browser, state);
  reqs = await record(page, async () => { for (const n of ['a', 'b', 'c']) await fetch('/api/' + n); });
  page = await open(browser, state);
  state.log.length = 0;
  await play(page, reqs, { minGap: 300, speed: 1 });
  await sleep(450);
  await send(page, { cmd: 'pause' });
  const before = sent(state, '/api/a').length + sent(state, '/api/b').length + sent(state, '/api/c').length;
  await sleep(700);
  const during = sent(state, '/api/a').length + sent(state, '/api/b').length + sent(state, '/api/c').length;
  await send(page, { cmd: 'resume' });
  end = await until(page, 'reqDone', 4000);
  check('pause holds the next request and resume finishes the run', before === during && end && before < 3, [before, during]);

  state = newState('m1', (c) => {
    if (c.p === '/api/list') return { j: { id: state.item } };
    return { j: { success: true } };
  });
  state.item = 'item-111111';
  page = await open(browser, state);
  const byPath = [
    { id: 0, m: 'GET', u: ORIGIN + '/api/list', page: ORIGIN + '/', h: {}, bk: 'none', b: [], s: 200 },
    { id: 1, m: 'GET', u: ORIGIN + '/api/items/item-000000/open', page: ORIGIN + '/', h: {}, bk: 'none', b: [{ w: 'p', n: '3', s: { k: 'resp', i: 0, p: 'id', pk: 'first' } }], s: 200 },
  ];
  state.item = 'item-222222';
  state.log.length = 0;
  await play(page, byPath);
  end = await until(page, 'reqDone', 4000);
  check('an id in the address path is replaced with the live one', end && sent(state, '/api/items/item-222222/open').length === 1, state.log.map((e) => e.p));

  state.item = '../admin';
  page = await open(browser, state);
  state.log.length = 0;
  await play(page, byPath);
  const refused = await until(page, 'reqFail', 4000);
  check('a path value that could change the route is refused', refused && refused.why === 'foreign' && state.log.every((e) => !e.p.includes('admin')), refused);

  await browser.close();
  done();
})();
