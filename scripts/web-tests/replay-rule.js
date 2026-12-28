const kit = require('./replay-reqkit');
const fx = require('./replay-fixture');
const { check, done, until } = fx;

const TOKEN = 'abcdef0123456789abcdef0123456789';
const req = (extra) => Object.assign({ id: 0, m: 'POST', u: kit.ORIGIN + '/api/do', page: kit.ORIGIN + '/app', h: {}, bk: 'form', bd: 'type=save&login_pass=hunter2', b: [], s: 200, ok: true, c: -1 }, extra || {});

(async () => {
  const browser = await fx.launch();
  const run = async (extra, answer) => {
    const state = kit.newState('t', () => ({ j: answer }));
    const page = await kit.open(browser, state);
    await kit.play(page, [req(extra)]);
    const end = await Promise.race([until(page, 'reqDone', 8000), until(page, 'reqFail', 8000)]);
    return { end, calls: kit.sent(state, '/api/do').length };
  };
  const eq = { k: 'eq', p: 'status', v: '1' };
  let r = await run({ ex: eq }, { status: 1 });
  check('a met equals rule passes', r.end.t === 'reqDone', r.end);
  r = await run({ ex: eq }, { status: 0, message: 'no energy', token: TOKEN, mail: 'a@b.com', ref: TOKEN });
  check('an unmet rule fails once with its reason', r.end.why === 'rule' && r.calls === 1, r);
  check('the report shows the rule, the field names and the message', /status = 1, got 0/.test(r.end.d) && /body: type, login_pass/.test(r.end.d) && /no energy/.test(r.end.d), r.end.d);
  check('the report hides secrets, tokens and emails', !r.end.d.includes(TOKEN) && !r.end.d.includes('hunter2') && !r.end.d.includes('a@b.com'), r.end.d);
  r = await run({ ex: { k: 'ne', p: 'error', v: 'true' } }, { error: true });
  check('a not equals rule fails on the refused value', r.end.why === 'rule', r.end);
  r = await run({ ex: { k: 'has', v: 'success' } }, { message: 'success' });
  check('a contains rule passes on the text', r.end.t === 'reqDone', r.end);
  r = await run({ ex: eq, sk: { p: 'ok', v: true } }, { status: 1, ok: false });
  check('a custom rule replaces the recorded flag', r.end.t === 'reqDone', r.end);
  const rec = await kit.record(await kit.open(browser, kit.newState('t', () => ({ j: { error: false } }))), async () => { await (await fetch('/api/do')).text(); });
  check('error false is recorded as the success flag', rec[0].sk && rec[0].sk.p === 'error' && rec[0].sk.v === false, rec[0].sk);
  await browser.close();
  done();
})();
