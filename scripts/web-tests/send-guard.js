const { launch, open, events, log, PRELUDE } = require('./harness');
let failed = 0;
const check = (name, ok, extra) => { console.log((ok ? 'PASS ' : 'FAIL ') + name + (ok ? '' : ' ' + JSON.stringify(extra))); if (!ok) failed++; };
const wait = (ms) => new Promise((r) => setTimeout(r, ms));

const BAR = 'position:fixed;bottom:0;left:0;right:0;display:flex';
const BOX = 'width:40px;height:40px';
const mic = `<button aria-label="Voice message" style="${BOX}" onclick="startRec('mic')">m</button>`;
const field = '<textarea style="flex:1;height:36px"></textarea>';
const reveal = (html) => `<script>
var __orig = startRec;
startRec = function (from) {
  __orig(from);
  setTimeout(function () { document.getElementById('bar').insertAdjacentHTML('beforeend', ${JSON.stringify(html)}); }, 50);
};
</script>`;

const pageOf = (shown, header) => `<html lang="en"><body>${PRELUDE}
${header || ''}
<div id="bar" style="${BAR}">${field}${mic}</div>
${reveal(shown)}</body></html>`;

const logged = (what) => `window.__log.push('${what}')`;

async function run(browser, host, html) {
  const { page } = await open(browser, { host, key: 'guard', html });
  await page.evaluate(() => window.__mx.auto(1, 0, 0));
  await wait(6500);
  return { ev: await events(page), lg: await log(page) };
}

(async () => {
  const browser = await launch();
  let r;

  r = await run(browser, 'chat.share.test', pageOf(`<button style="${BOX}" onclick="${logged('share')}">Share</button>`));
  check('a new button labelled Share is never pressed', !r.lg.includes('share') && r.ev.includes('miss|send') && !r.ev.includes('sent'), r);

  r = await run(browser, 'chat.arabic.test', pageOf(`<button style="${BOX}" aria-label="مشاركة" onclick="${logged('share-ar')}"><svg width="16" height="16"><path d="M1 1"/></svg></button>`));
  check('an Arabic Share label is never pressed', !r.lg.includes('share-ar') && !r.ev.includes('sent'), r);

  r = await run(browser, 'chat.unknownlabel.test', pageOf(`<button style="${BOX}" aria-label="Boost this chat" onclick="${logged('boost')}"><svg width="16" height="16"><path d="M1 1"/></svg></button>`));
  check('a new button with some other label is never pressed', !r.lg.includes('boost') && !r.ev.includes('sent'), r);

  r = await run(browser, 'chat.two.test', pageOf(`<button style="${BOX}" onclick="${logged('a')}"><svg width="16" height="16"><path d="M1 1"/></svg></button><button style="${BOX}" onclick="${logged('b')}"><svg width="16" height="16"><path d="M2 2"/></svg></button>`));
  check('two unlabeled new buttons are ambiguous so none is pressed', !r.lg.includes('a') && !r.lg.includes('b') && r.ev.includes('miss|send'), r);

  r = await run(browser, 'chat.far.test', pageOf('', `<div id="head"></div>`).replace('</body>', `<script>
var __o2 = startRec;
startRec = function (from) { __o2(from); setTimeout(function () { document.getElementById('head').innerHTML = '<button style="${BOX}" onclick="${logged('far')}"><svg width="16" height="16"><path d="M1 1"/></svg></button>'; }, 50); };
</script></body>`));
  check('a new unlabeled button outside the composer row is not pressed', !r.lg.includes('far') && r.ev.includes('miss|send'), r);

  r = await run(browser, 'chat.link.test', pageOf(`<a href="https://other.test/x" style="${BOX};display:inline-block" onclick="${logged('link')};return false"><svg width="16" height="16"><path d="M1 1"/></svg></a>`));
  check('a new unlabeled link is not pressed', !r.lg.includes('link') && !r.ev.includes('sent'), r);

  r = await run(browser, 'chat.lone.test', pageOf(`<button id="sendbtn" style="${BOX}" onclick="stopRec('lone')"><svg width="16" height="16"><path d="M1 1"/></svg></button>`));
  check('one unlabeled icon button in the composer row still works', r.ev.includes('sent') && r.lg.includes('stop:lone'), r);

  r = await run(browser, 'chat.named.test', pageOf(`<button style="${BOX}" onclick="${logged('share')}">Share</button><button id="sendbtn" aria-label="Send" style="${BOX}" onclick="stopRec('named')">s</button>`));
  check('a named Send button wins over a Share button', r.lg.includes('stop:named') && !r.lg.includes('share'), r);

  await browser.close();
  console.log(failed ? 'FAILED ' + failed : 'all passed');
  process.exit(failed ? 1 : 0);
})();
