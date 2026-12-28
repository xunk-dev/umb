const { launch, open, record, play, newState, sent, msgs, until, check, sleep, done } = require('./replay-reqkit');

const jb = (c) => { try { return JSON.parse(c.b); } catch (e) { return {}; } };
const CHARS = [['char-1001', 'Miku Hatsune'], ['char-2002', 'Rin Kagamine'], ['char-3003', 'Kaito Shion']];

const html = () => '<html><body><div id="stage"><div id="card"><span id="cid" data-char-id="">-</span><span class="nm">-</span></div></div><div id="msg"></div><div id="who">Hatsune Miku</div>' +
  '<script>window.__poll=false;function tick(){if(!window.__poll)return;fetch("/api/cur").then(function(r){return r.json()}).then(function(j){' +
  'var c=document.getElementById("card");if(j.none){if(c)c.remove();document.getElementById("msg").textContent="No more characters";return}' +
  'if(!c)return;var id=document.getElementById("cid");id.setAttribute("data-char-id",j.id);c.querySelector(".nm").textContent=j.name})}' +
  'setInterval(tick,60);</script></body></html>';

function server() {
  const state = newState('m', (c, s) => {
    if (c.p === '/api/cur') {
      const cur = CHARS[s.cur];
      return { j: cur ? { id: cur[0], name: cur[1] } : { none: true } };
    }
    if (c.p === '/api/rate') {
      const b = jb(c);
      const cur = CHARS[s.cur];
      if (!cur || b.charId !== cur[0] || b.name !== cur[1]) return { s: 422, j: { error: 'wrong character', got: b } };
      s.cur++;
      return { j: { success: true } };
    }
    return { j: { success: true, body: jb(c) } };
  });
  Object.assign(state, { cur: 0, html });
  return state;
}

const loops = (extra) => ({ loops: Object.assign({ from: 0, to: 0, max: 10, gap: 300, left: 60000 }, extra) });

(async () => {
  const browser = await launch();
  const state = server();
  let page = await open(browser, state);
  await page.evaluate(() => { document.getElementById('cid').setAttribute('data-char-id', 'char-1001'); document.querySelector('.nm').textContent = 'Miku Hatsune'; });
  const reqs = await record(page, async () => {
    const id = document.getElementById('cid').dataset.charId;
    await fetch('/api/rate', { method: 'POST', headers: { 'content-type': 'application/json' }, body: JSON.stringify({ charId: id, name: document.querySelector('.nm').textContent, rating: 5 }) });
  });
  check('the recorded request carries page element bindings and no character value', reqs[0] && reqs[0].b.some((b) => b.s.k === 'dom') && !JSON.stringify(reqs).includes('char-1001'), reqs[0]);

  state.cur = 0;
  page = await open(browser, state);
  await page.evaluate(() => { document.getElementById('cid').setAttribute('data-char-id', 'char-1001'); document.querySelector('.nm').textContent = 'Miku Hatsune'; window.__poll = true; });
  state.log.length = 0;
  await play(page, reqs, {}, [], 0, loops({ stop: { k: 'miss', sel: '#card' } }));
  const end = await until(page, 'reqDone', 15000);
  const rates = sent(state, '/api/rate').map(jb);
  check('every round sent the character that was on the page', end && rates.length === 3 && rates.map((r) => r.charId).join() === 'char-1001,char-2002,char-3003', rates);
  check('every request was accepted by the server', (await msgs(page, 'reqFail')).length === 0 && (await msgs(page, 'reqDid')).every((m) => m.s === 200), await msgs(page, 'reqFail'));
  const prog = await msgs(page, 'loopProg');
  const fin = await until(page, 'loopDone', 1000);
  check('progress is reported per round and the loop stops when no characters are left', prog.length === 3 && prog[2].k === 2 && prog[2].n === 10 && fin && fin.k === 3 && fin.n === 10, [prog, fin]);

  const clean = await page.evaluate(() => window.__mxr.loop.clean({ from: 0, to: 0, max: 5000, left: 99999999 }, 1));
  check('the iteration count and the time are capped', clean.max === 200 && clean.left === 3600000, clean);
  check('a loop that is switched off or empty is dropped', await page.evaluate(() => window.__mxr.loop.clean({ from: 0, to: 0, on: false }, 1) === null && window.__mxr.loop.clean({ from: 3, to: 1 }, 5) === null));

  const vote = newState('m', (c) => ({ j: { success: true } }));
  vote.html = html;
  page = await open(browser, vote);
  const vreqs = await record(page, async () => {
    await fetch('/api/vote', { method: 'POST', headers: { 'content-type': 'application/json' }, body: JSON.stringify({ rating: 3, tag: 'z', grade: 'q' }) });
  });
  vreqs[0].b = [];
  const spec = [
    { w: 'j', n: 'rating', m: 'range', lo: 1, hi: 5, num: true },
    { w: 'j', n: 'tag', m: 'rule', sel: '#who', a: 'text', has: 'miku', yes: 'A', no: 'B' },
    { w: 'j', n: 'grade', m: 'list', vals: ['x', 'y'] },
  ];
  page = await open(browser, vote);
  vote.log.length = 0;
  await play(page, vreqs, {}, [], 0, Object.assign({ vary: { 0: spec } }, loops({ max: 12 })));
  const vend = await until(page, 'reqDone', 15000);
  const votes = sent(vote, '/api/vote').map(jb);
  const ratings = votes.map((v) => v.rating);
  check('vary picks numbers inside the range', vend && votes.length === 12 && ratings.every((r) => Number.isInteger(r) && r >= 1 && r <= 5) && new Set(ratings).size > 1, ratings);
  check('a rule by page text and a list pick allowed values', votes.every((v) => v.tag === 'A' && ['x', 'y'].includes(v.grade)), votes[0]);

  await page.evaluate(() => { document.getElementById('who').textContent = 'Rin'; });
  vote.log.length = 0;
  await page.evaluate(() => { window.__rp.length = 0; });
  await play(page, vreqs, {}, [], 0, Object.assign({ vary: { 0: spec } }, { loops: { from: 0, to: 0, max: 2, gap: 300, left: 60000 } }));
  await until(page, 'reqDone', 8000);
  check('the rule picks the other value when the page text differs', sent(vote, '/api/vote').map(jb).every((v) => v.tag === 'B'), sent(vote, '/api/vote').map(jb));

  await page.evaluate(() => { window.__rp.length = 0; });
  vote.log.length = 0;
  await play(page, vreqs, {}, [], 0, loops({ max: 100, left: 1500 }));
  const cap = await until(page, 'reqFail', 8000);
  check('the time cap ends a long loop with its reason', cap && cap.why === 'timecap' && sent(vote, '/api/vote').length < 15, [cap, sent(vote, '/api/vote').length]);

  const gated = JSON.parse(JSON.stringify(vreqs));
  gated[0].wu = { k: 'visible', sel: '#never', to: 600 };
  await page.evaluate(() => { window.__rp.length = 0; });
  vote.log.length = 0;
  await play(page, gated);
  const wf = await until(page, 'waitFail', 4000);
  check('a wait that times out fails with its reason and sends nothing', wf && wf.why === 'wait_visible' && sent(vote, '/api/vote').length === 0, wf);

  gated[0].wu = { k: 'visible', sel: '#late', to: 4000 };
  await page.evaluate(() => { window.__rp.length = 0; setTimeout(() => { document.body.insertAdjacentHTML('beforeend', '<div id="late">here</div>'); }, 500); });
  await play(page, gated);
  const ok = await until(page, 'reqDone', 6000);
  check('a wait that is met lets the request go', ok && sent(vote, '/api/vote').length === 1, await msgs(page, 'waitFail'));

  await browser.close();
  done();
})();
