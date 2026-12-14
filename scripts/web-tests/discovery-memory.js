const { launch, open, events, log, stored, PRELUDE } = require('./harness');
let failed = 0;
const check = (name, ok, extra) => { console.log((ok ? 'PASS ' : 'FAIL ') + name + (ok ? '' : ' ' + JSON.stringify(extra))); if (!ok) failed++; };
const wait = (ms) => new Promise((r) => setTimeout(r, ms));
const slot = (m) => Object.values(m || {})[0] || {};

const plain = `<html lang="en"><body>${PRELUDE}
<div style="position:fixed;bottom:0;left:0;right:0;display:flex">
 <textarea style="flex:1;height:36px"></textarea>
 <button id="m" data-tt="mm" style="width:40px;height:40px" onclick="startRec('manual')">m</button>
 <button id="sendbtn" data-tt="done" style="display:none;width:40px;height:40px" onclick="stopRec('done')">d</button>
</div></body></html>`;

const decoyOnly = `<html lang="en"><body>${PRELUDE}
<div style="position:fixed;bottom:0;left:0;right:0;display:flex">
 <textarea style="flex:1;height:36px"></textarea>
 <button id="decoy" style="width:40px;height:40px" onclick="window.__log.push('decoy')">x</button>
</div></body></html>`;

const hideOnType = `<html lang="en"><body>${PRELUDE}
<div style="position:fixed;bottom:0;left:0;right:0;display:flex">
 <textarea id="t" style="flex:1;height:36px" oninput="document.getElementById('m').style.display=this.value?'none':'inline-block'"></textarea>
 <button id="m" style="width:40px;height:40px" onclick="startRec('typed')"><svg width="20" height="20"><rect x="4" y="4" width="8" height="8"/></svg></button>
 <button id="e" style="width:40px;height:40px" onclick="window.__log.push('emoji-decoy')"><svg width="20" height="20"><circle cx="10" cy="10" r="6"/></svg></button>
 <button id="sendbtn" aria-label="Send" style="display:none;width:40px;height:40px" onclick="stopRec('send')">s</button>
</div></body></html>`;

(async () => {
  const browser = await launch();

  let { page } = await open(browser, { host: 'chat.learn.test', key: 'learn', html: plain });
  await page.click('#m');
  await wait(400);
  await page.click('#sendbtn');
  await wait(600);
  let m = JSON.parse(await stored(page) || '{}');
  check('trusted taps teach the mic selector', slot(m).mic && slot(m).mic.sel === '#m', m);
  check('and the send selector from the mic closing', slot(m).send && slot(m).send.sel === '#sendbtn', m);
  await page.evaluate(() => { window.__events.length = 0; window.__log.length = 0; });
  await page.evaluate(() => window.__mx.auto(1, 0, 0));
  await wait(2200);
  let ev = await events(page), lg = await log(page);
  m = JSON.parse(await stored(page) || '{}');
  check('learned selectors drive the next auto run', ev.includes('sent') && lg.join() === 'mic:manual,stop:done' && slot(m).mic.ok >= 2 && slot(m).send.ok >= 2, { ev, lg, m });

  ({ page } = await open(browser, { host: 'chat.stale.test', key: 'stale', html: decoyOnly }));
  const version = await page.evaluate(() => window.__mx.cfg.adapters.version);
  await page.evaluate((v) => {
    const slotKey = 'stale|en|' + v;
    localStorage.setItem('__mxm', JSON.stringify({ [slotKey]: { mic: { sel: '#decoy', ok: 5, fail: 0, streak: 0 } } }));
  }, version);
  await page.evaluate(() => window.__mx.auto(1, 0, 0));
  await wait(3800);
  m = JSON.parse(await stored(page) || '{}');
  check('first failure keeps a remembered selector', slot(m).mic && slot(m).mic.streak === 1 && slot(m).mic.fail === 1, m);
  await page.evaluate(() => window.__mx.auto(1, 0, 0));
  await wait(3800);
  m = JSON.parse(await stored(page) || '{}');
  check('second failure in a row removes it', !slot(m).mic, m);
  ev = await events(page);
  check('a run that finds nothing reports miss|mic', ev.includes('miss|mic'), ev);

  ({ page } = await open(browser, { host: 'chat.typed.test', key: 'typed', html: hideOnType }));
  await page.click('#t');
  await page.keyboard.type('hi');
  await wait(600);
  await page.fill('#t', '');
  await page.evaluate(() => document.getElementById('m').style.display = 'inline-block');
  await page.evaluate(() => window.__mx.auto(1, 0, 0));
  await wait(3500);
  ev = await events(page); lg = await log(page);
  check('typing teaches which button is the mic (decoy not clicked)', lg[0] === 'mic:typed' && !lg.includes('emoji-decoy') && ev.includes('sent'), { ev, lg });

  await browser.close();
  console.log(failed ? failed + ' failed' : 'all passed');
  process.exit(failed ? 1 : 0);
})();
