const fx = require('./replay-fixture');
const kit = require('./replay-reqkit');

const byId = (id) => ({ tag: 'button', id, css: '#' + id });
const click = (id, cd) => Object.assign({ t: 'click', d: 0, sel: byId(id) }, cd ? { cd } : {});

async function uiCount(browser, steps, loops) {
  const page = await fx.open(browser);
  await fx.send(page, { cmd: 'play', steps, from: 0, loops, opts: { jitter: 0, timeout: 500, retries: 0 } });
  const end = await fx.until(page, 'done', 8000);
  const bad = await fx.msgs(page, 'fail');
  return { end, bad, count: await fx.text(page, '#count') };
}

async function reqCount(browser, cd) {
  const state = kit.newState('m', () => ({ j: { ok: true } }));
  const page = await kit.open(browser, state);
  const reqs = await kit.record(page, async () => {
    await fetch('/api/a');
    await fetch('/api/b', { method: 'POST', headers: { 'content-type': 'application/json' }, body: '{"x":1}' });
  });
  reqs[1].cd = cd;
  state.log.length = 0;
  await kit.play(page, reqs);
  const end = await kit.until(page, 'reqDone', 8000);
  return { end, a: kit.sent(state, '/api/a').length, b: kit.sent(state, '/api/b').length, fails: (await kit.msgs(page, 'reqFail')).length };
}

(async () => {
  const browser = await fx.launch();

  let r = await uiCount(browser, [click('add'), click('add', { k: 'visible', sel: '#late' }), click('add')]);
  fx.check('a step whose element is not visible is skipped and the macro goes on', r.end && r.end.n === 3 && r.count === '2' && r.bad.length === 0, r);

  r = await uiCount(browser, [click('add', { k: 'gone', sel: '#late' })]);
  fx.check('a not visible condition runs the step when the element is absent', r.end && r.count === '1', r);

  r = await uiCount(browser, [click('add', { k: 'text', sel: 'h1', text: 'Dress up' }), click('add', { k: 'notext', sel: 'h1', text: 'Dress up' })]);
  fx.check('text and not-text conditions pick the right step', r.end && r.count === '1', r);

  r = await uiCount(browser, [click('ghost', { k: 'visible', sel: '#ghost' }), click('add')]);
  fx.check('a skipped step that points at a missing element does not fail the run', r.end && r.bad.length === 0 && r.count === '1', r);

  r = await uiCount(browser, [click('add'), click('add', { k: 'visible', sel: '#nothing' })], { from: 0, to: 1, max: 3, gap: 300, left: 60000 });
  fx.check('a loop keeps iterating when its last step is skipped', r.end && r.count === '3', r);

  let q = await reqCount(browser, { k: 'visible', sel: '#nope' });
  fx.check('a request with an unmet condition is not sent', q.end && q.a === 1 && q.b === 0 && q.fails === 0, q);

  q = await reqCount(browser, { k: 'text', sel: 'body', text: 'app' });
  fx.check('a request with a met condition is sent', q.end && q.a === 1 && q.b === 1, q);

  q = await reqCount(browser, { k: 'notext', sel: 'body', text: 'app' });
  fx.check('a not-text condition skips the request when the text is there', q.end && q.b === 0, q);

  await browser.close();
  fx.done();
})();
