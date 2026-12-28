const fx = require('./replay-fixture');
const { check, sleep, done, msgs, until } = fx;

const page = (body) => '<html><body>' + body + '<div id="log"></div><script>document.addEventListener("click",function(e){var t=e.target.closest("button,div.cover,input");if(t)document.getElementById("log").textContent+=(t.id||t.className)+";"},true)</script></body></html>';

(async () => {
  const browser = await fx.launch();
  const run = async (html, step, opts) => {
    const p = await fx.open(browser, page(html));
    await fx.play(p, [step], Object.assign({ timeout: 600, retries: 1, steady: 500 }, opts));
    const end = await Promise.race([until(p, 'done', 6000), until(p, 'fail', 6000)]);
    await sleep(50);
    return { end, log: await p.textContent('#log') };
  };
  const click = (sel) => ({ t: 'click', d: 0, sel: Object.assign({ tag: 'button' }, sel) });

  let r = await run('<button id="a" style="position:fixed;top:40px;left:40px">Buy now</button>',
    click({ a: { 'data-act': 'vote' }, tx: 'Vote', css: '#gone', px: 70, py: 50, pw: 400, ph: 700 }));
  check('an unrelated button at the old position is not clicked', r.end.why === 'missing' && r.log === '', r);
  r = await run('<button id="x" name="go" title="Send vote">Cancel</button><button id="y" name="go2" title="Send vote">Vote now</button>',
    click({ a: { title: 'Send vote', name: 'gone' }, tx: 'Vote', css: '#gone' }));
  check('the best match across several clues wins', r.log === 'y;', r);
  r = await run('<button id="x" data-k="row">Open</button><button id="y" data-k="row">Open</button>',
    click({ a: { 'data-k': 'row', title: 'gone' }, tx: 'Opens', css: '#gone' }));
  check('two equally likely matches are not guessed', r.end.why === 'missing' && r.log === '', r);
  r = await run('<button id="b">Ok</button><div class="cover" style="position:fixed;inset:0"></div>', click({ id: 'b', css: '#b' }));
  check('a permanently covered element is reported as blocked', r.end.why === 'blocked' && r.log === '', r);
  r = await run('<input id="c" type="checkbox" style="position:absolute;top:10px;left:10px"><label for="c" style="position:absolute;top:0;left:0;width:60px;height:60px;background:#000"></label>',
    { t: 'click', d: 0, sel: { tag: 'input', id: 'c', css: '#c' } });
  check('a checkbox under its own label is still clicked', r.end.t === 'done', r);
  r = await run('<input id="n" readonly>', { t: 'input', d: 0, sel: { tag: 'input', id: 'n', css: '#n' }, v: 'z' });
  check('a read only field is not typed into', r.end.why === 'blocked', r);
  await browser.close();
  done();
})();
