const { launch, open, send, msgs, until, record, play, text, check, sleep, done } = require('./replay-fixture');

const byId = (id, extra) => Object.assign({ tag: 'button', id, css: '#' + id }, extra || {});
const click = (id, d) => ({ t: 'click', d: d || 0, sel: byId(id) });

(async () => {
  const browser = await launch();
  let page = await open(browser);

  await play(page, [click('add'), click('add'), { t: 'input', d: 0, sel: { tag: 'input', id: 'name', css: '#name' }, v: 'Zed' },
    { t: 'select', d: 0, sel: { tag: 'select', id: 'color', css: '#color' }, v: 'b', vi: 1, vt: 'Blue' }]);
  let end = await until(page, 'done');
  check('click, input and select steps all replay and finish', end && end.n === 4 && await text(page, '#count') === '2' &&
    await page.inputValue('#name') === 'Zed' && await page.inputValue('#color') === 'b', end);

  const seen = await page.evaluate(() => window.__seen.filter((s) => /^(pointerdown|mousedown|pointerup|mouseup|click|input|change)/.test(s)));
  const order = seen.slice(0, 5).map((s) => s.split(':')[0]).join();
  check('a click fires the full pointer, mouse, click sequence in order', order === 'pointerdown,mousedown,pointerup,mouseup,click', seen);
  check('input and change events follow a typed value', seen.some((s) => s.startsWith('input')) && seen.some((s) => s.startsWith('change')), seen);

  page = await open(browser);
  const r = await record(page, async () => {
    await page.click('#add'); await sleep(200); await page.fill('#name', 'Mia'); await sleep(200);
    await page.focus('#color'); await page.keyboard.press('ArrowDown'); await sleep(100); await page.click('#add');
  });
  page = await open(browser);
  const t0 = Date.now();
  await play(page, r.steps);
  end = await until(page, 'done', 6000);
  check('a recorded macro replays on a fresh page with the same result', end && await text(page, '#count') === '2' &&
    await page.inputValue('#name') === 'Mia' && await page.inputValue('#color') === 'b', end);
  check('recorded delays are respected', Date.now() - t0 >= 400, Date.now() - t0);

  page = await open(browser);
  await play(page, [click('reveal'), { t: 'click', d: 0, sel: byId('late') }], { timeout: 3000 });
  end = await until(page, 'done');
  check('a delayed element is awaited and then clicked', end && await text(page, '#log') === 'late;', end);

  page = await open(browser);
  await play(page, [click('add'), { t: 'click', d: 0, sel: byId('ghost') }, click('add')], { timeout: 300, retries: 1 });
  const bad = await until(page, 'fail', 4000);
  check('a missing element stops replay and names the failed step', bad && bad.i === 1 && bad.why === 'missing' && bad.type === 'click' && bad.sel === 'button#ghost', bad);
  check('steps after the failure never run', await text(page, '#count') === '1' && (await msgs(page, 'done')).length === 0, null);

  page = await open(browser);
  const t1 = Date.now();
  await play(page, [{ t: 'click', d: 0, sel: byId('ghost') }], { timeout: 300, retries: 2 });
  await until(page, 'fail', 4000);
  check('retries add attempts before giving up', Date.now() - t1 >= 800, Date.now() - t1);

  page = await open(browser);
  await play(page, [{ t: 'click', d: 0, sel: { tag: 'button', id: 'old', a: { 'data-testid': 'add-hat' }, ai: 0, css: '#none' } }]);
  await until(page, 'done');
  check('falls back to a data attribute when the id changed', await text(page, '#count') === '1', null);

  page = await open(browser);
  await play(page, [{ t: 'click', d: 0, sel: { tag: 'button', tx: 'Add hat', ti: 0, css: '#none' } }]);
  await until(page, 'done');
  check('falls back to visible text next', await text(page, '#count') === '1', null);

  page = await open(browser);
  await play(page, [{ t: 'click', d: 0, sel: { tag: 'button', css: 'body > nope', px: 39, py: 77, pw: 400, ph: 700 } }], { timeout: 200, retries: 1 });
  await until(page, 'done', 4000);
  check('last resort is the recorded position, on the retry only', await text(page, '#count') === '1', null);

  page = await open(browser);
  await play(page, [click('add', 300), click('add', 300), click('add', 300)]);
  await until(page, 'prog');
  await send(page, { cmd: 'pause' });
  const c1 = (await msgs(page, 'did')).length;
  await sleep(1000);
  const c2 = (await msgs(page, 'did')).length;
  check('pause freezes progress', c2 - c1 <= 1 && (await msgs(page, 'done')).length === 0, { c1, c2 });
  await send(page, { cmd: 'resume' });
  end = await until(page, 'done', 4000);
  check('resume carries on to the end', end && await text(page, '#count') === '3', end);

  page = await open(browser);
  await play(page, [click('add', 400), click('add', 400), click('add', 400)]);
  await until(page, 'prog');
  await send(page, { cmd: 'stop' });
  await sleep(1500);
  check('stop ends replay for good', await text(page, '#count') !== '3' && (await msgs(page, 'done')).length === 0, null);

  page = await open(browser);
  await play(page, [{ t: 'manual', d: 0, sel: byId('pw') }, click('add')]);
  const ask = await until(page, 'manual');
  await sleep(400);
  check('a manual step waits for the user', ask && ask.i === 0 && await text(page, '#count') === '0', ask);
  await send(page, { cmd: 'resume' });
  await until(page, 'done');
  check('replay continues after the manual step is resumed', await text(page, '#count') === '1', null);

  page = await open(browser);
  await play(page, [click('add'), { t: 'nav', d: 0, url: 'https://replay.test/next' }, click('add')]);
  const nav = await until(page, 'nav');
  await sleep(200);
  check('a nav step hands the url to the app and stops the script', nav && nav.i === 1 && nav.url.endsWith('/next') && (await msgs(page, 'done')).length === 0, nav);
  await play(page, [click('add'), click('add')], {}, 1);
  await until(page, 'done');
  check('replay resumes from a given step after navigation', await text(page, '#count') === '2', null);

  page = await open(browser);
  const spread = await page.evaluate(() => { const v = []; for (let i = 0; i < 200; i++) v.push(window.__mxr.jitter(1000, { jitter: 0.15 })); return [Math.min(...v), Math.max(...v)]; });
  check('jitter stays within 15 percent plus a small constant', spread[0] >= 840 && spread[1] <= 1215 && spread[0] !== spread[1], spread);

  page = await open(browser);
  await page.exposeBinding('realClick', async (_s, x, y) => { await page.mouse.click(x, y); });
  await page.evaluate(() => {
    const port = window.MxReplay, orig = port.postMessage;
    port.postMessage = (m) => { orig(m); const o = JSON.parse(m); if (o.t === 'tap') setTimeout(async () => { await window.realClick(o.x, o.y); port.onmessage({ data: JSON.stringify({ cmd: 'ack' }) }); }, 20); };
  });
  await play(page, [click('add')], { trusted: true });
  end = await until(page, 'done');
  const trusted = await page.evaluate(() => window.__seen.filter((s) => s.startsWith('click')));
  check('trusted mode asks the app for a real tap and waits for the ack', end && trusted.join() === 'click:true' && await text(page, '#count') === '1', trusted);

  page = await open(browser, '<html><body><button id="go" style="position:absolute;left:20px;top:100px">Go</button><div id="log"></div><script>var b=document.getElementById("go");var n=0;b.onclick=function(){document.getElementById("log").textContent+="go;"};var iv=setInterval(function(){n++;b.style.left=(20+n*30)+"px";if(n>=8)clearInterval(iv)},50);</script></body></html>');
  await play(page, [{ t: 'click', d: 0, sel: byId('go') }]);
  end = await until(page, 'done');
  check('a moving element is clicked only after it stops', end && await text(page, '#log') === 'go;', end);

  page = await open(browser, '<html><body><button id="go" style="position:absolute;left:20px;top:100px;width:80px;height:40px">Go</button><div id="cover" style="position:absolute;left:0;top:0;width:400px;height:300px;background:#fff"></div><div id="log"></div><script>document.getElementById("go").onclick=function(){document.getElementById("log").textContent+="go;"};setTimeout(function(){document.getElementById("cover").remove()},600);</script></body></html>');
  await play(page, [{ t: 'click', d: 0, sel: byId('go') }]);
  end = await until(page, 'done');
  check('a click waits for a covering overlay to go away', end && await text(page, '#log') === 'go;', end);

  page = await open(browser, '<html><body><button id="go" disabled>Go</button><div id="log"></div></body></html>');
  await play(page, [{ t: 'click', d: 0, sel: byId('go') }], { timeout: 300, retries: 0 });
  const blocked = await until(page, 'fail', 3000);
  check('an element that exists but stays disabled fails as blocked', blocked && blocked.why === 'blocked', blocked);

  page = await open(browser, '<html><body><button id="go" disabled>Go</button><div id="log"></div><script>document.getElementById("go").onclick=function(){document.getElementById("log").textContent+="go;"};setTimeout(function(){document.getElementById("go").disabled=false},500);</script></body></html>');
  await play(page, [{ t: 'click', d: 0, sel: byId('go') }]);
  end = await until(page, 'done');
  check('a disabled element is awaited until it is enabled', end && await text(page, '#log') === 'go;', end);

  page = await open(browser);
  await play(page, [{ t: 'click', d: 0, sel: { tag: 'button', tx: 'add hats now', ti: 0, css: '#none' } }, { t: 'click', d: 0, sel: { tag: 'button', tx: 'Add', ti: 0, css: '#none2' } }], { timeout: 300, retries: 1 });
  end = await until(page, 'done', 6000);
  check('a retry finds an element whose text changed a little', end && await text(page, '#count') === '2', end);

  await browser.close();
  done();
})();
