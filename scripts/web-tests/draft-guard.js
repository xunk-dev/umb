const { launch, open, log, PRELUDE } = require('./harness');
let failed = 0;
const check = (name, ok, extra) => { console.log((ok ? 'PASS ' : 'FAIL ') + name + (ok ? '' : ' ' + JSON.stringify(extra))); if (!ok) failed++; };
const wait = (ms) => new Promise((r) => setTimeout(r, ms));

const page = (value) => `<html lang="en"><body>${PRELUDE}
<div style="position:fixed;bottom:0;left:0;right:0;display:flex">
 <textarea style="flex:1;height:36px">${value}</textarea>
 <button id="m" aria-label="Voice message" style="width:40px;height:40px" onclick="startRec('mic')">m</button>
</div></body></html>`;

(async () => {
  const browser = await launch();
  let { page: p } = await open(browser, { host: 'chat.draft.test', key: 'draft', html: page('hello there') });
  const answer = await p.evaluate(() => window.__mx.auto(1, 0, 0));
  await wait(800);
  check('a draft in the chat box stops the automatic run', answer === 'draft', answer);
  check('and nothing on the page was clicked', !(await log(p)).length, await log(p));

  ({ page: p } = await open(browser, { host: 'chat.empty.test', key: 'draft', html: page('') }));
  const started = await p.evaluate(() => window.__mx.auto(1, 0, 0));
  await wait(1200);
  check('an empty chat box still runs', started === 'started', started);
  check('and the mic was pressed', (await log(p)).some((l) => l.indexOf('mic:') === 0), await log(p));

  await browser.close();
  console.log(failed ? 'FAILED ' + failed : 'all passed');
  process.exit(failed ? 1 : 0);
})();
