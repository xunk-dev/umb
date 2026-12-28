const { BUNDLE, launch, send, msgs, until, check, done } = require('./replay-fixture');

const ORIGIN = 'https://site.test';
const PAGE = '<html><body><div id="ui">chat</div><script>window.__got=[];window.__open=function(url){var s=new WebSocket(url);s.binaryType="arraybuffer";s.onmessage=function(e){window.__got.push(typeof e.data==="string"?e.data:"bin")};window.__s=s;return s};if(location.search.indexOf("nows")<0)window.__open("wss://site.test/ws");</script></body></html>';

function serverFor(context, log, counter) {
  return context.routeWebSocket('wss://site.test/ws', (ws) => {
    counter.n++;
    const sid = 'sess-' + (counter.n === 1 ? 'ABCD1234' : 'ZZZZ9999');
    ws.onMessage((msg) => {
      log.push(typeof msg === 'string' ? msg : 'bin');
      if (typeof msg !== 'string') return ws.send(Buffer.from([9, 9]));
      if (msg === 'ping') return ws.send('pong');
      const j = JSON.parse(msg);
      if (j.type === 'join') ws.send(JSON.stringify({ type: 'joined', session: sid }));
      if (j.type === 'say') ws.send(JSON.stringify({ type: j.session === sid ? 'ok' : 'denied', n: 1 }));
    });
  });
}

async function open(browser, counter, log, query) {
  const context = await browser.newContext({ viewport: { width: 400, height: 700 } });
  await context.route(ORIGIN + '/**', (route) => route.fulfill({ contentType: 'text/html', body: PAGE }));
  await context.routeWebSocket('wss://other.test/ws', (ws) => ws.onMessage(() => ws.send('x')));
  await serverFor(context, log, counter);
  const page = await context.newPage();
  await page.addInitScript(BUNDLE);
  await page.goto(ORIGIN + '/app' + (query || ''));
  return page;
}

(async () => {
  const browser = await launch();
  const counter = { n: 0 };
  const log = [];
  let page = await open(browser, counter, log);
  await page.waitForFunction(() => window.__s && window.__s.readyState === 1);
  await page.evaluate(() => { window.__rp.length = 0; });
  await send(page, { cmd: 'recReq', ws: true });
  await page.evaluate(async () => {
    const wait = (ms) => new Promise((r) => setTimeout(r, ms));
    const s = window.__s;
    s.send(JSON.stringify({ type: 'join', room: 'r1' }));
    await wait(200);
    s.send('ping');
    await wait(100);
    s.send(JSON.stringify({ type: 'say', session: 'sess-ABCD1234', text: 'hello there' }));
    await wait(200);
    s.send(new Uint8Array([1, 2, 3]));
    await wait(200);
    const o = new WebSocket('wss://other.test/ws');
    await wait(200);
    o.send('hi');
    await wait(200);
  });
  await send(page, { cmd: 'stopReq' });
  await until(page, 'recStopped', 4000);
  const all = await msgs(page);
  const frames = all.filter((m) => m.t === 'wsFrame').map((m) => m.f);
  const dirs = frames.map((f) => f.dir + (f.ok === false ? '!' : ''));
  check('frames are recorded in order with direction', dirs.slice(0, 4).join() === 'out,in,out,in', dirs);
  const say = frames[2];
  check('the session id of the say frame is bound to the previous frame response', say && say.b.some((b) => b.s.k === 'resp' && b.s.i === frames[1].id && b.s.p === 'session') && !JSON.stringify(frames.filter((f) => f.dir === 'out')).includes('sess-ABCD1234'), say);
  check('ping and pong are skipped', !frames.some((f) => /ping|pong/.test(f.bd || '')) && frames.length === dirs.length, frames.map((f) => f.bd));
  check('a binary frame is marked not replayable', frames.some((f) => f.ok === false && f.why === 'binary'), dirs);
  check('a socket to another origin is skipped and never stored', !frames.some((f) => /other\.test/.test(f.u)) && all.some((m) => m.t === 'req' && m.r.skip === 'foreign'), all.filter((m) => m.t === 'req'));

  const replayable = frames.slice(0, 4);

  const log2 = [];
  const counter2 = { n: 1 };
  page = await open(browser, counter2, log2);
  await page.waitForFunction(() => window.__s && window.__s.readyState === 1);
  await send(page, { cmd: 'playReq', reqs: replayable, steps: [], from: 0, opts: { minGap: 0, jitter: 0, speed: 100 } });
  const end = await until(page, 'reqDone', 8000);
  const said = log2.map((m) => { try { return JSON.parse(m); } catch (e) { return {}; } }).find((j) => j.type === 'say');
  const got = await page.evaluate(() => window.__got.map((g) => { try { return JSON.parse(g); } catch (e) { return {}; } }));
  check('replay goes through the page own socket with the live session', end && said && said.session === 'sess-ZZZZ9999' && (await msgs(page, 'reqFail')).length === 0, [log2, await msgs(page, 'reqFail')]);
  check('the server accepted the replayed frame', got.some((j) => j.type === 'ok'), got);
  check('no new socket was opened by the replay', counter2.n === 2, counter2);

  page = await open(browser, { n: 0 }, [], '?nows=1');
  await send(page, { cmd: 'playReq', reqs: replayable, steps: [], from: 0, opts: { minGap: 0, jitter: 0, speed: 100 } });
  const ask = await until(page, 'reqManual', 5000);
  check('without a live socket the run pauses and asks the person', ask && ask.field === 'nosocket', ask);
  await browser.close();
  done();
})();
