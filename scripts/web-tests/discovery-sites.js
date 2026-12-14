const { launch, open, events, log, stored, PRELUDE } = require('./harness');
let failed = 0;
const check = (name, ok, extra) => { console.log((ok ? 'PASS ' : 'FAIL ') + name + (ok ? '' : ' ' + JSON.stringify(extra))); if (!ok) failed++; };
const wait = (ms) => new Promise((r) => setTimeout(r, ms));

const whatsapp = `<html lang="en"><body>${PRELUDE}
<div style="position:fixed;bottom:0;left:0;right:0;display:flex">
 <div contenteditable="true" role="textbox" style="flex:1;height:36px;border:1px solid #888"></div>
 <button data-icon="ptt" style="width:40px;height:40px" onclick="startRec('ptt')">mic</button>
 <button id="sendbtn" data-icon="send" style="display:none;width:40px;height:40px" onclick="stopRec('send')">s</button>
</div></body></html>`;

const unknown = `<html lang="en"><body>${PRELUDE}
<div style="position:fixed;bottom:0;left:0;right:0;display:flex">
 <button aria-label="Attach file" style="width:40px;height:40px">+</button>
 <button aria-label="Take a photo with camera" style="width:40px;height:40px">c</button>
 <textarea style="flex:1;height:36px"></textarea>
 <button aria-label="Record voice message" style="width:40px;height:40px" onclick="startRec('rec')"><svg width="16" height="16"><path d="M1 1"/></svg></button>
 <button id="sendbtn" aria-label="Send now" style="display:none;width:40px;height:40px" onclick="stopRec('send')">s</button>
</div></body></html>`;

const material = 'M12 14c1.66 0 3-1.34 3-3V5c0-1.66-1.34-3-3-3S9 3.34 9 5v6c0 1.66 1.34 3 3 3zm5.3-3c0 3-2.54 5.1-5.3 5.1S6.7 14 6.7 11H5c0 3.41 2.72 6.23 6 6.72V21h2v-3.28c3.28-.48 6-3.3 6-6.72h-1.7z';
const icons = `<html lang="en"><body>${PRELUDE}
<div style="position:fixed;bottom:0;left:0;right:0;display:flex">
 <button style="width:40px;height:40px"><svg width="20" height="20"><path d="M3 3h10v10z"/></svg></button>
 <textarea style="flex:1;height:36px"></textarea>
 <button style="width:40px;height:40px" onclick="startRec('shape')"><svg width="20" height="20"><path d="${material}"/></svg></button>
 <button id="sendbtn" aria-label="Send" style="display:none;width:40px;height:40px" onclick="stopRec('send')">s</button>
</div></body></html>`;

const layoutOnly = `<html lang="en"><body>${PRELUDE}
<div style="position:fixed;bottom:0;left:0;right:0;display:flex">
 <button style="width:40px;height:40px" onclick="window.__log.push('start-side clicked')"><svg width="20" height="20"><path d="M3 3h10v10z"/></svg></button>
 <textarea style="flex:1;height:36px"></textarea>
 <button style="width:40px;height:40px" onclick="startRec('layout')"><svg width="20" height="20"><circle cx="10" cy="10" r="6"/></svg></button>
 <button id="sendbtn" aria-label="Send" style="display:none;width:40px;height:40px" onclick="stopRec('send')">s</button>
</div></body></html>`;

(async () => {
  const browser = await launch();

  let { page } = await open(browser, { host: 'web.whatsapp.com', key: 'whatsapp', html: whatsapp });
  let r = await page.evaluate(() => window.__mx.auto(1, 0, 0));
  await wait(1800);
  let ev = await events(page), lg = await log(page);
  check('adapter selectors: whole flow', r === 'started' && ev.includes('open') && ev.some(e => e.startsWith('play|')) && ev.includes('end') && ev.includes('sent') && lg.join() === 'mic:ptt,stop:send', { r, ev, lg });
  check('adapter selectors are not stored in memory', (await stored(page)) === null, await stored(page));

  ({ page } = await open(browser, { host: 'chat.unknown.test', key: 'custom1', html: unknown }));
  r = await page.evaluate(() => window.__mx.auto(1, 0, 0));
  await wait(5000);
  ev = await events(page); lg = await log(page);
  check('unknown site: semantic discovery + send guess', ev.includes('sent') && lg.join() === 'mic:rec,stop:send', { ev, lg });
  let mem = JSON.parse(await stored(page) || '{}');
  const rec = Object.values(mem)[0] || {};
  check('discovered mic and send are remembered', rec.mic && rec.send && rec.mic.ok === 1, mem);
  const memSel = rec.mic && rec.mic.sel;
  await page.evaluate(() => { window.__events.length = 0; window.__log.length = 0; });
  await page.evaluate(() => window.__mx.auto(1, 0, 0));
  await wait(2500);
  ev = await events(page); lg = await log(page);
  mem = JSON.parse(await stored(page) || '{}');
  const rec2 = Object.values(mem)[0] || {};
  check('second run uses memory and counts a success', ev.includes('sent') && rec2.mic && rec2.mic.ok === 2 && rec2.mic.sel === memSel, { ev, lg, mem });

  ({ page } = await open(browser, { host: 'chat.icons.test', key: 'custom2', html: icons }));
  await page.evaluate(() => window.__mx.auto(1, 0, 0));
  await wait(3500);
  ev = await events(page); lg = await log(page);
  check('svg path fingerprint finds an unlabeled mic', lg[0] === 'mic:shape' && ev.includes('sent'), { ev, lg });

  ({ page } = await open(browser, { host: 'chat.layout.test', key: 'custom3', html: layoutOnly }));
  await page.evaluate(() => window.__mx.auto(1, 0, 0));
  await wait(4500);
  ev = await events(page); lg = await log(page);
  check('layout strategy tries the end side first', lg[0] === 'mic:layout' && !lg.includes('start-side clicked') && ev.includes('sent'), { ev, lg });

  await browser.close();
  console.log(failed ? failed + ' failed' : 'all passed');
  process.exit(failed ? 1 : 0);
})();
