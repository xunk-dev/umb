const fs = require('fs');
const path = require('path');
const { chromium } = require('playwright');
const dir = path.join(__dirname, '../../app/src/main/assets/zerox/');
const FILES = ['replay_core.js', 'replay_sel.js', 'replay_rec.js', 'replay_act.js', 'replay_play.js', 'replay_tok.js', 'replay_dom.js', 'replay_md5.js', 'replay_sign.js', 'replay_reqx.js', 'replay_reqrec.js', 'replay_check.js', 'replay_extract.js', 'replay_verdict.js', 'replay_native.js', 'replay_wait.js', 'replay_vary.js', 'replay_loop.js', 'replay_ws.js', 'replay_wsrun.js', 'replay_req.js'];
const PORT = 'window.__rp=[];window.MxReplay={onmessage:null,postMessage:function(m){window.__rp.push(JSON.parse(m))}};';
const BUNDLE = PORT + FILES.map((n) => fs.readFileSync(dir + n, 'utf8')).join('\n');

const PAGE = `<html lang="en"><body>
<h1>Dress up</h1>
<button id="add" data-testid="add-hat">Add hat</button> <span id="count">0</span>
<input id="name" placeholder="Name">
<select id="color"><option value="r">Red</option><option value="b">Blue</option></select>
<button id="reveal">Reveal</button><div id="slot"></div>
<input type="password" id="pw" name="password">
<input name="card-number" id="cc">
<div id="log"></div>
<div style="height:2500px">tall</div>
<script>
var seen = window.__seen = [];
['pointerdown','mousedown','pointerup','mouseup','click','input','change','keydown'].forEach(function (t) {
  document.addEventListener(t, function (e) { seen.push(t + ':' + e.isTrusted); }, true);
});
document.getElementById('add').onclick = function () {
  var c = document.getElementById('count'); c.textContent = String(+c.textContent + 1);
};
document.getElementById('reveal').onclick = function () {
  setTimeout(function () {
    var b = document.createElement('button');
    b.id = 'late'; b.textContent = 'Late'; b.onclick = function () { document.getElementById('log').textContent += 'late;'; };
    document.getElementById('slot').appendChild(b);
  }, 700);
};
</script></body></html>`;

let failed = 0;
const check = (name, ok, extra) => {
  console.log((ok ? 'PASS ' : 'FAIL ') + name + (ok ? '' : ' ' + JSON.stringify(extra)));
  if (!ok) failed++;
};
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const launch = () => chromium.launch();

async function open(browser, html) {
  const context = await browser.newContext({ viewport: { width: 400, height: 700 } });
  const page = await context.newPage();
  await context.route('https://replay.test/**', (route) =>
    route.fulfill({ contentType: 'text/html', body: route.request().url().includes('/api/') ? '{}' : (html || PAGE) }));
  await page.addInitScript(BUNDLE);
  await page.goto('https://replay.test/');
  return page;
}

const send = (page, cmd) => page.evaluate((c) => window.MxReplay.onmessage({ data: JSON.stringify(c) }), cmd);
const msgs = (page, type) => page.evaluate((t) => window.__rp.filter((m) => !t || m.t === t), type);
const text = (page, sel) => page.textContent(sel);

async function until(page, type, ms) {
  const end = Date.now() + (ms || 5000);
  while (Date.now() < end) {
    const found = await msgs(page, type);
    if (found.length) return found[found.length - 1];
    await sleep(50);
  }
  return null;
}

async function record(page, act) {
  await page.evaluate(() => { window.__rp.length = 0; });
  await send(page, { cmd: 'rec' });
  await act();
  await send(page, { cmd: 'stopRec' });
  const all = await msgs(page);
  return { steps: all.filter((m) => m.t === 'step').map((m) => m.s), net: all.filter((m) => m.t === 'net').map((m) => m.n), all };
}

const play = (page, steps, opts, from) => send(page, { cmd: 'play', steps, from: from || 0, opts: Object.assign({ jitter: 0 }, opts || {}) });
const done = () => process.exit(failed ? 1 : 0);
module.exports = { BUNDLE, launch, open, send, msgs, until, record, play, text, check, sleep, done, PAGE };
