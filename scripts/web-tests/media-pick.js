const fs = require('fs');
const path = require('path');
const { chromium } = require('playwright');
const dir = path.join(__dirname, '../../app/src/main/assets/zerox/');
const read = (n) => fs.readFileSync(dir + n, 'utf8');
const bundle = (mods, main) => '(function(){var kit={};\n' + [...mods, main].map(read).join('\n') + '\n})();';
const PORT = 'window.__out=[];window.MxMedia={postMessage:function(m){window.__out.push(JSON.parse(m))}};\n';
const RECALL = 'window.__out=[];window.MxRecall={postMessage:function(m){window.__out.push(JSON.parse(m))}};\n';
const CODE = PORT + bundle(['media_guard.js', 'media_overlay.js', 'media_sharp.js', 'media_mse.js'], 'media.js');
let failed = 0;
const check = (name, ok, extra) => { console.log((ok ? 'PASS ' : 'FAIL ') + name + (ok ? '' : ' ' + JSON.stringify(extra))); if (!ok) failed++; };
const wait = (ms) => new Promise((r) => setTimeout(r, ms));
const png = (w, h) => makePng(w, h);

function makePng(w, h) {
  const zlib = require('zlib');
  const crc = (b) => { let c = ~0; for (const x of b) { c ^= x; for (let i = 0; i < 8; i++) c = (c >>> 1) ^ (0xedb88320 & -(c & 1)); } return (~c) >>> 0; };
  const chunk = (type, data) => {
    const body = Buffer.concat([Buffer.from(type), data]);
    const out = Buffer.alloc(body.length + 8);
    out.writeUInt32BE(data.length, 0); body.copy(out, 4); out.writeUInt32BE(crc(body), body.length + 4);
    return out;
  };
  const head = Buffer.alloc(13); head.writeUInt32BE(w, 0); head.writeUInt32BE(h, 4); head[8] = 8; head[9] = 0;
  const rows = Buffer.alloc((w + 1) * h, 128);
  for (let y = 0; y < h; y++) rows[y * (w + 1)] = 0;
  return Buffer.concat([Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]), chunk('IHDR', head), chunk('IDAT', zlib.deflateSync(rows)), chunk('IEND', Buffer.alloc(0))]);
}

async function page(browser, body, script) {
  const context = await browser.newContext({ viewport: { width: 400, height: 700 }, hasTouch: true });
  const tab = await context.newPage();
  await context.route('https://**/*', (route) => {
    const url = new URL(route.request().url());
    if (url.pathname === '/small.png') return route.fulfill({ contentType: 'image/png', body: png(50, 50) });
    if (url.pathname === '/full.png') return route.fulfill({ contentType: 'image/png', body: png(800, 800) });
    const html = url.hostname === 'other.test' ? '<img src="/full.png">' : '<!doctype html><body style="margin:0">' + body + '</body>';
    return route.fulfill({ contentType: 'text/html', body: html });
  });
  await tab.addInitScript(script || CODE);
  await tab.goto('https://site.test/');
  return tab;
}

async function press(tab, x, y) {
  await tab.evaluate(([x, y]) => {
    const t = new Touch({ identifier: 1, target: document.body, clientX: x, clientY: y });
    dispatchEvent(new TouchEvent('touchstart', { touches: [t] }));
    dispatchEvent(new TouchEvent('touchend', { touches: [] }));
    window.__out.length = 0;
    window.__mxPick();
  }, [x, y]);
  await wait(500);
  return tab.evaluate(() => window.__out.slice());
}

const box = 'width:200px;height:200px;display:block';
const img = (extra) => `<img src="/small.png" style="${box}" ${extra || ''}>`;

(async () => {
  const browser = await chromium.launch();
  let tab, out;

  tab = await page(browser, img() + `<div id="cover" style="position:absolute;top:0;left:0;${box}"></div>`);
  out = await press(tab, 100, 100);
  check('a transparent cover is removed and the image is offered', out.length === 1 && out[0].url.endsWith('/small.png') && await tab.evaluate(() => cover.style.display === 'none' && !!document.querySelector('img')), out);

  tab = await page(browser, img() + `<div id="cover" style="position:absolute;top:0;left:0;${box}">Subscribe</div>`);
  await press(tab, 100, 100);
  const left = await tab.evaluate(() => document.getElementById('cover').getAttribute('style'));
  check('a layer with content is left alone', !left.includes('display: none'), left);

  tab = await page(browser, img('data-full="/full.png"'));
  out = await press(tab, 100, 100);
  check('the larger version is chosen', out[0] && out[0].url.endsWith('/full.png'), out);

  tab = await page(browser, `<div aria-label="View once photo">${img()}</div>`);
  out = await press(tab, 100, 100);
  check('view-once media is refused', out.length === 1 && out[0].why === 'once', out);

  tab = await page(browser, `<iframe srcdoc="<body style='margin:0'><img src='https://site.test/small.png' style='${box}'>" style="${box};border:0"></iframe>`);
  await wait(300);
  out = await press(tab, 100, 100);
  check('a same-origin frame is read', out[0] && out[0].url && out[0].url.endsWith('/small.png'), out);

  tab = await page(browser, `<img id="b" style="${box}">`);
  await tab.evaluate(() => {
    b.src = URL.createObjectURL(new Blob([new Uint8Array(2000000).fill(7)], { type: 'video/mp4' }));
  });
  out = await press(tab, 100, 100);
  await tab.evaluate(() => { window.__out.length = 0; window.MxMedia.onmessage({ data: 'get' }); });
  await wait(1500);
  out = await tab.evaluate(() => window.__out);
  const bytes = out.filter((m) => m.t === 'data').reduce((n, m) => n + Buffer.from(m.d, 'base64').length, 0);
  check('a blob is sent whole with its size', out[0].t === 'open' && out[0].size === 2000000 && bytes === 2000000 && out[out.length - 1].t === 'end', out.map((m) => m.t));

  const row = (id, extra) => `<div class="m" id="${id}" style="height:40px">${extra || ''}text ${id}</div>`;
  const list = `<div id="list">${row('a')}${row('b')}${row('c')}</div><button id="del" onclick="b.remove()">Delete</button>`;
  const recall = RECALL + bundle(['media_guard.js'], 'recall.js');
  for (const own of [true, false]) {
    tab = await page(browser, list, recall);
    await tab.evaluate(() => window.MxRecall.onmessage({ data: '#list' }));
    if (own) await tab.click('#del'); else await tab.evaluate(() => b.remove());
    await wait(900);
    const seen = await tab.evaluate(() => [...document.querySelectorAll('#list > .m')].map((n) => n.textContent));
    check(own ? 'own delete stays in place, marked as yours' : 'other removal keeps the old label',
      seen.length === 3 && seen[1].startsWith('text b') && seen[1].endsWith(own ? 'حذفتها أنت' : 'محذوفة'), seen);
  }

  tab = await page(browser, `<div id="list">${row('a')}${row('b', '<i data-icon="view-once"></i>')}${row('c')}</div>`, recall);
  await tab.evaluate(() => window.MxRecall.onmessage({ data: '#list' }));
  await tab.evaluate(() => b.remove());
  await wait(900);
  check('a view-once message is never retained', await tab.evaluate(() => list.children.length === 2));

  await browser.close();
  process.exit(failed ? 1 : 0);
})();
