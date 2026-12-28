const { launch, open, events, log, PRELUDE } = require('./harness');
let failed = 0;
const check = (name, ok, extra) => { console.log((ok ? 'PASS ' : 'FAIL ') + name + (ok ? '' : ' ' + JSON.stringify(extra))); if (!ok) failed++; };
const wait = (ms) => new Promise((r) => setTimeout(r, ms));

const control = `<html lang="en"><body>${PRELUDE}
<div style="position:fixed;bottom:0;left:0;right:0;display:flex">
 <textarea id="t" style="flex:1;height:36px"></textarea>
 <button id="m" style="width:40px;height:40px" onclick="startRec('typed')"><svg width="20" height="20"><rect x="4" y="4" width="8" height="8"/></svg></button>
 <button id="e" style="width:40px;height:40px" onclick="window.__log.push('emoji-decoy')"><svg width="20" height="20"><circle cx="10" cy="10" r="6"/></svg></button>
</div></body></html>`;

(async () => {
  const browser = await launch();
  const { page } = await open(browser, { host: 'chat.control.test', key: 'control', html: control });
  await page.evaluate(() => window.__mx.auto(1, 0, 0));
  await wait(6500);
  const lg = await log(page), ev = await events(page);
  check('control: without typing the end-side decoy is tried first', lg[0] === 'emoji-decoy', lg);
  check('then the real mic still opens', lg.includes('mic:typed'), lg);
  check('no send button anywhere reports miss|send', ev.includes('miss|send') && !ev.includes('sent'), ev);
  await browser.close();
  console.log(failed ? failed + ' failed' : 'all passed');
  process.exit(failed ? 1 : 0);
})();
