const kit = require('./replay-reqkit');
const fx = require('./replay-fixture');
const { check, done, until, msgs } = fx;

const req = (id, path, extra) => Object.assign({ id, m: 'POST', u: kit.ORIGIN + path, page: kit.ORIGIN + '/app', h: {}, bk: 'none', b: [], s: 200, ok: true, c: -1 }, extra || {});
const br = (act, to) => ({ br: { k: 'eq', p: 'status', v: '2', do: act, to } });

(async () => {
  const browser = await fx.launch();
  const run = async (reqs, duel, extra) => {
    const state = kit.newState('t', (q) => ({ j: q.p === '/api/duel' ? { status: duel() } : {} }));
    const page = await kit.open(browser, state);
    await kit.play(page, reqs, {}, [], 0, extra);
    const end = await Promise.race([until(page, 'reqDone', 20000), until(page, 'reqFail', 20000)]);
    return { end, paths: state.log.map((e) => e.p).filter((p) => p.startsWith('/api/')).map((p) => p.slice(5)).join(), did: (await msgs(page, 'reqDid')).map((m) => m.i) };
  };
  const answers = (...list) => () => (list.length > 1 ? list.shift() : list[0]);
  const trio = (extra) => [req(0, '/api/duel', Object.assign({ ex: { k: 'eq', p: 'status', v: '1' } }, extra)), req(1, '/api/next'), req(2, '/api/refill')];

  let r = await run(trio(br('run', 2)), answers(2, 1));
  check('a matching answer runs the helper, then sends the request again', r.end.t === 'reqDone' && r.paths === 'duel,refill,duel,next', r);
  r = await run(trio(br('run', 2)), answers(1));
  check('without a match the helper is never sent', r.end.t === 'reqDone' && r.paths === 'duel,next', r);
  r = await run(trio(br('run', 2)), answers(2));
  check('a branch that keeps matching stops after three helps', r.end.why === 'branch' && r.paths === 'duel,refill,duel,refill,duel,refill,duel', r);
  const off = trio(br('run', 2));
  off[2].on = false;
  r = await run(off, answers(2));
  check('a disabled helper is never sent', r.end.why === 'branch' && r.paths === 'duel', r);
  r = await run(trio(br('skip', 2)), answers(2));
  check('skip jumps forward and reports the right position', r.end.t === 'reqDone' && r.paths === 'duel,refill' && r.did.join() === '1,2', r);
  r = await run(trio(br('stop')), answers(2));
  check('finish ends the run at once', r.end.t === 'reqDone' && r.paths === 'duel', r);
  r = await run(trio(br('skip', 3)), answers(1, 2), { loops: { from: 0, to: 2, max: 2, gap: 300 } });
  check('inside a loop a skip past the end closes that round', r.end.t === 'reqDone' && r.paths === 'duel,next,refill,duel', r);
  await browser.close();
  done();
})();
