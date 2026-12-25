const nodeCrypto = require('crypto');
const { ORIGIN, launch, open, record, play, newState, sent, send, msgs, until, check, sleep, done } = require('./replay-reqkit');

const hmac = (key, text) => nodeCrypto.createHmac('sha256', key).update(text).digest('hex');
const sha = (text) => nodeCrypto.createHash('sha256').update(text).digest('hex');
const jb = (c) => { try { return JSON.parse(c.b); } catch (e) { return {}; } };

async function recordClick(page, sel) {
  await page.evaluate(() => { window.__rp.length = 0; });
  await send(page, { cmd: 'rec' });
  await send(page, { cmd: 'recReq' });
  await page.click(sel);
  await sleep(400);
  await send(page, { cmd: 'stopRec' });
  await send(page, { cmd: 'stopReq' });
  const end = Date.now() + 5000;
  while (Date.now() < end && (await msgs(page, 'recStopped')).length < 2) await sleep(40);
  const reqs = (await msgs(page, 'req')).map((m) => m.r);
  reqs.steps = (await msgs(page, 'step')).map((m) => m.s);
  return reqs;
}

(async () => {
  const browser = await launch();
  let state;
  let page;
  let reqs;
  let end;

  const KEY1 = 'hmac-key-ABCDEF1234';
  const KEY2 = 'hmac-key-ZYXWVU9876';
  state = newState('m', (c, s) => {
    const body = jb(c);
    const text = Object.keys(body).sort().map((k) => k + '=' + body[k]).join('&');
    if (c.h['x-signature'] !== hmac(s.key, text)) return { s: 403, j: { error: 'bad sig' } };
    if (Math.abs(body.ts - Date.now()) > 60000) return { s: 403, j: { error: 'stale' } };
    return { j: { success: true } };
  });
  state.key = KEY1;
  page = await open(browser, state, (k) => localStorage.setItem('sigkey', k), KEY1);
  await page.evaluate((k) => localStorage.setItem('sigkey', k), KEY1);
  reqs = await record(page, async () => {
    const key = localStorage.getItem('sigkey');
    const ts = Date.now();
    const text = 'a=1&b=two&ts=' + ts;
    const k = await crypto.subtle.importKey('raw', new TextEncoder().encode(key), { name: 'HMAC', hash: 'SHA-256' }, false, ['sign']);
    const buf = new Uint8Array(await crypto.subtle.sign('HMAC', k, new TextEncoder().encode(text)));
    const sig = Array.from(buf).map((b) => ('0' + b.toString(16)).slice(-2)).join('');
    await fetch('/api/s', { method: 'POST', headers: { 'content-type': 'application/json', 'x-signature': sig }, body: JSON.stringify({ a: '1', b: 'two', ts }) });
  });
  check('a signature formula is detected and kept without the key', reqs[0] && reqs[0].sig && reqs[0].sig.f && reqs[0].sig.f.a === 'sha256' && reqs[0].sig.f.k && !JSON.stringify(reqs).includes(KEY1), reqs[0]);
  state.key = KEY2;
  page = await open(browser, state);
  await page.evaluate((k) => localStorage.setItem('sigkey', k), KEY2);
  state.log.length = 0;
  await play(page, reqs);
  end = await until(page, 'reqDone', 5000);
  check('replay recomputes the signature with the live key and a fresh timestamp', end && sent(state, '/api/s').length === 1 && (await msgs(page, 'reqFail')).length === 0, await msgs(page, 'reqFail'));

  const hidden = (st) => '<html><body><button id="go">go</button><script>(function(){var secret="closure-secret-77";document.getElementById("go").onclick=async function(){var body=JSON.stringify({msg:"hi"});var buf=await crypto.subtle.digest("SHA-256",new TextEncoder().encode(secret+body));var sig=Array.from(new Uint8Array(buf)).map(function(b){return ("0"+b.toString(16)).slice(-2)}).join("");await fetch("/api/hid",{method:"POST",headers:{"content-type":"application/json","x-sig":sig},body:body});};})();</script></body></html>';
  state = newState('m', (c) => (c.h['x-sig'] === sha('closure-secret-77' + c.b) ? { j: { success: true } } : { s: 403, j: {} }));
  state.html = hidden;
  page = await open(browser, state);
  reqs = await recordClick(page, '#go');
  check('a request signed by a hidden closure is page-native and linked to its click', reqs[0] && reqs[0].nat && reqs[0].c >= 0 && !reqs[0].sig && !JSON.stringify(reqs).includes('closure-secret'), reqs[0]);
  page = await open(browser, state);
  state.log.length = 0;
  await play(page, reqs, {}, reqs.steps);
  end = await until(page, 'reqDone', 8000);
  const did = (await msgs(page, 'reqDid'))[0];
  check('page-native replay succeeds by re-running the linked step', end && did && did.s === 200 && sent(state, '/api/hid').length === 1, [end, did, await msgs(page, 'reqFail')]);

  state = newState('m', () => ({ j: { success: true } }));
  let first;
  page = await open(browser, state);
  reqs = await record(page, async () => {
    const rid = crypto.randomUUID();
    const t = Date.now();
    window.__first = { rid, t };
    await fetch('/api/p', { method: 'POST', headers: { 'content-type': 'application/json' }, body: JSON.stringify({ rid, t, name: 'x' }) });
  });
  first = await page.evaluate(() => window.__first);
  page = await open(browser, state);
  state.log.length = 0;
  await sleep(30);
  await play(page, reqs);
  await until(page, 'reqDone', 4000);
  const sentBody = jb(sent(state, '/api/p')[0] || {});
  check('uuid and timestamp differ from the recorded ones', sentBody.rid && sentBody.rid !== first.rid && sentBody.t !== first.t, [sentBody, first]);

  state = newState('m', (c) => (Math.abs(jb(c).ts - (Date.now() + 120000)) > 30000 ? { s: 403, j: { error: 'skew' } } : { j: { success: true } }));
  state.clock = 120000;
  page = await open(browser, state);
  reqs = await record(page, async () => {
    await fetch('/api/t', { method: 'POST', headers: { 'content-type': 'application/json' }, body: JSON.stringify({ ts: Date.now() + 120000 }) });
  });
  page = await open(browser, state);
  state.log.length = 0;
  await play(page, reqs);
  end = await until(page, 'reqDone', 5000);
  check('the server clock offset from the Date header is applied', end && sent(state, '/api/t').length === 1, await msgs(page, 'reqFail'));

  state = newState('m', (c, s) => {
    if (c.p === '/api/init') { s.n = (s.n || 0) + 1; return { j: { sid: 'sid-' + s.n + '-abcdefgh' } }; }
    return c.h['x-sid'] === 'sid-' + s.n + '-abcdefgh' ? { j: { success: true } } : { s: 403, j: {} };
  });
  page = await open(browser, state);
  reqs = await record(page, async () => {
    const j = await (await fetch('/api/init')).json();
    await fetch('/api/main', { method: 'POST', headers: { 'x-sid': j.sid } });
  });
  check('the handshake is kept in order and marked as required', reqs.length === 2 && reqs[1].dep && reqs[1].dep.indexOf(0) >= 0, reqs.map((r) => r.dep));
  state.n = 40;
  page = await open(browser, state);
  state.log.length = 0;
  await play(page, reqs);
  end = await until(page, 'reqDone', 4000);
  check('the handshake runs first and its fresh value is used', end && state.log.filter((e) => e.p.indexOf('/api/') === 0).map((e) => e.p).join() === '/api/init,/api/main', state.log.map((e) => e.p));

  state = newState('m', (c, s) => {
    if (c.m === 'GET') return { h: { etag: 'W/"ver-000' + s.v + '"' }, j: { v: s.v } };
    if (s.bump) { s.v++; s.bump = 0; }
    return c.h['if-match'] === 'W/"ver-000' + s.v + '"' ? { j: { success: true } } : { s: 412, j: { error: 'stale' } };
  });
  state.v = 1;
  page = await open(browser, state);
  reqs = await record(page, async () => {
    const r = await fetch('/api/doc');
    await fetch('/api/doc', { method: 'PUT', headers: { 'content-type': 'application/json', 'if-match': r.headers.get('etag') }, body: '{"t":"x"}' });
  });
  state.v = 5;
  state.bump = 1;
  page = await open(browser, state);
  state.log.length = 0;
  await play(page, reqs);
  end = await until(page, 'reqDone', 5000);
  check('an If-Match 412 refreshes the etag and retries once', end && sent(state, '/api/doc').filter((e) => e.m === 'PUT').length === 2, state.log.map((e) => [e.m, e.h['if-match']]));

  state = newState('m', () => ({ j: { success: true } }));
  page = await open(browser, state);
  reqs = await record(page, async () => {
    const fd = new FormData();
    fd.append('title', 'hello world');
    fd.append('note', 'plain text note');
    await fetch('/api/up', { method: 'POST', body: fd });
  });
  const recBoundary = (state.log.filter((e) => e.p === '/api/up')[0].h['content-type'] || '').split('boundary=')[1];
  const hdrs = JSON.stringify(reqs[0].h || {}).toLowerCase();
  check('multipart keeps text fields and stores no boundary or content-length', reqs[0].bk === 'multi' && !hdrs.includes('boundary') && !hdrs.includes('content-length'), reqs[0]);
  page = await open(browser, state);
  state.log.length = 0;
  await play(page, reqs);
  await until(page, 'reqDone', 4000);
  const upl = sent(state, '/api/up')[0];
  const newBoundary = upl && (upl.h['content-type'] || '').split('boundary=')[1];
  check('the multipart boundary is regenerated at replay', newBoundary && newBoundary !== recBoundary && upl.b.includes('hello world'), [recBoundary, newBoundary]);

  const hash = 'abc123def4567890abc123def4567890abc123def4567890abc123def4567890';
  state = newState('m', (c, s) => {
    const b = jb(c);
    if (b.query) { s.known = 1; return { j: { data: { ok: 1 }, success: true } }; }
    return s.known ? { j: { data: { ok: 1 }, success: true } } : { j: { errors: [{ message: 'PersistedQueryNotFound' }] } };
  });
  state.known = 1;
  page = await open(browser, state);
  reqs = await record(page, async (h) => {
    const ext = { persistedQuery: { version: 1, sha256Hash: h } };
    await fetch('/api/gql', { method: 'POST', headers: { 'content-type': 'application/json' }, body: JSON.stringify({ operationName: 'Q', query: 'query Q { ok }', extensions: ext }) });
    await fetch('/api/gql', { method: 'POST', headers: { 'content-type': 'application/json' }, body: JSON.stringify({ operationName: 'Q', extensions: ext }) });
  }, hash);
  check('a persisted query keeps the full text captured earlier', reqs[1] && reqs[1].gq && Object.keys(reqs[1].gq.full).length === 1, reqs[1]);
  reqs[0].on = false;
  state.known = 0;
  page = await open(browser, state);
  state.log.length = 0;
  await play(page, reqs);
  end = await until(page, 'reqDone', 4000);
  const posts = sent(state, '/api/gql').map(jb);
  check('PersistedQueryNotFound is answered once with the full query', end && posts.length === 2 && !posts[0].query && posts[1].query === 'query Q { ok }', posts);

  state = newState('m', (c, s) => {
    if (c.p === '/api/pg' && !c.q.get('cursor')) { s.n = (s.n || 0) + 1; return { j: { items: [1], next: 'cur-' + s.n + '-qqqqqqqq' } }; }
    return c.q.get('cursor') === 'cur-' + s.n + '-qqqqqqqq' ? { j: { items: [2], success: true } } : { s: 400, j: { error: 'cursor' } };
  });
  page = await open(browser, state);
  reqs = await record(page, async () => {
    const j = await (await fetch('/api/pg')).json();
    await fetch('/api/pg?cursor=' + j.next);
  });
  check('a pagination cursor in the query is bound to the earlier response', reqs[1].b.some((b) => b.w === 'q' && b.s.k === 'resp' && b.s.i === 0), reqs[1].b);
  state.n = 20;
  page = await open(browser, state);
  await play(page, reqs);
  end = await until(page, 'reqDone', 4000);
  check('replay follows the fresh cursor', end && (await msgs(page, 'reqFail')).length === 0, await msgs(page, 'reqFail'));

  state = newState('m', (c, s) => {
    if (c.p === '/login') return { ct: 'text/html', j: '<form><input type="password" name="p"></form>' };
    return s.signed ? { j: { success: true } } : { ct: 'text/html', j: '<form action="/login"><input type="password" name="p"></form>' };
  });
  state.signed = true;
  page = await open(browser, state);
  reqs = await record(page, async () => { await fetch('/api/me'); });
  state.signed = false;
  page = await open(browser, state);
  state.log.length = 0;
  await play(page, reqs);
  const gone = await until(page, 'reqFail', 5000);
  check('a login form instead of data stops with session expired', gone && gone.why === 'session', gone);
  state.signed = true;
  await page.evaluate(() => { window.__rp.length = 0; });
  await play(page, reqs, {}, [], 0);
  end = await until(page, 'reqDone', 5000);
  check('after sign in the run continues from that request', end && (await msgs(page, 'reqFail')).length === 0, await msgs(page, 'reqFail'));

  state = newState('m', (c, s) => {
    s.n = (s.n || 0) + 1;
    return s.n === 1 && s.limit ? { s: 429, h: { 'retry-after': '1' }, j: {} } : { j: { success: true } };
  });
  page = await open(browser, state);
  reqs = await record(page, async () => { await fetch('/api/r'); });
  state = Object.assign(state, { n: 0, limit: 1 });
  page = await open(browser, state);
  state.log.length = 0;
  const t0 = Date.now();
  await play(page, reqs);
  end = await until(page, 'reqDone', 6000);
  check('429 with Retry-After is honoured', end && sent(state, '/api/r').length === 2 && Date.now() - t0 >= 900, sent(state, '/api/r').length);

  await browser.close();
  done();
})();
