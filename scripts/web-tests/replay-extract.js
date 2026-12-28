const kit = require('./replay-reqkit');
const fx = require('./replay-fixture');
const { check, done, until } = fx;

const req = (id, path, extra) => Object.assign({ id, m: 'POST', u: kit.ORIGIN + path, page: kit.ORIGIN + '/app', h: {}, bk: 'none', b: [], s: 200, ok: true, c: -1 }, extra || {});
const from = (w, n, s) => ({ w, n, s: Object.assign({ k: 'resp', i: 0, pk: 'first' }, s) });
const LIST = { items: [{ id: 11 }, { id: 22 }, { id: 33 }], html: '<a data-lady-id="501"></a><a data-lady-id="502"></a>' };

(async () => {
  const browser = await fx.launch();
  const run = async (second, list) => {
    const state = kit.newState('t', (q) => ({ j: q.p === '/api/list' ? list || LIST : {} }));
    const page = await kit.open(browser, state);
    await kit.play(page, [req(0, '/api/list'), req(1, '/api/use', second)]);
    const end = await Promise.race([until(page, 'reqDone', 8000), until(page, 'reqFail', 8000)]);
    return { end, sent: kit.sent(state, '/api/use') };
  };
  const form = (s) => ({ bk: 'form', bd: 'winner=1', b: [from('f', 'winner', s)] });
  let r = await run(form({ p: 'items.*.id', pk: 'last' }));
  check('the last match of a wildcard path is sent', r.sent[0] && r.sent[0].b === 'winner=33', r);
  r = await run(form({ p: 'html', bf: 'data-lady-id="', af: '"' }));
  check('text between two markers is taken from a field', r.sent[0] && r.sent[0].b === 'winner=501', r);
  r = await run(form({ bf: 'data-lady-id=\\"', af: '\\"', pk: 'last' }));
  check('markers also work on the whole response text', r.sent[0] && r.sent[0].b === 'winner=502', r);
  const seen = new Set();
  for (let i = 0; i < 8; i++) seen.add((await run(form({ p: 'items.*.id', pk: 'random' }))).sent[0].b);
  check('random picks more than one value over several runs', seen.size > 1 && [...seen].every((v) => /^winner=(11|22|33)$/.test(v)), [...seen]);
  r = await run({ bk: 'json', bd: '{"item":{"id":1}}', b: [from('j', 'item.id', { p: 'items.*.id' })] });
  check('a numeric body field stays a number', r.sent[0] && r.sent[0].b === '{"item":{"id":11}}', r);
  r = await run(form({ p: 'items.*.id' }), { items: [] });
  check('no match stops the run and sends nothing', r.end.why === 'extract' && r.sent.length === 0 && /winner/.test(r.end.d), r);
  await browser.close();
  done();
})();
