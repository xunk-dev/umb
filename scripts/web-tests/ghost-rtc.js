const fs = require('fs');
const path = require('path');
const { chromium } = require('playwright');

const dir = path.join(__dirname, '../../app/src/main/assets/umbra/');
const ORDER = ['ghost_kit', 'ghost_nav', 'ghost_env', 'ghost_media', 'ghost_device', 'ghost_input', 'ghost_apis', 'ghost_voices', 'ghost_fonts', 'ghost_gl', 'ghost_noise', 'ghost_rects', 'ghost_audio', 'ghost_perm', 'ghost_zone', 'ghost_intl', 'ghost_worker', 'ghost'];
const FILES = ORDER.map((n) => fs.readFileSync(dir + n + '.js', 'utf8')).join('\n');
let failed = 0;
const check = (name, ok, extra) => {
  console.log((ok ? 'PASS ' : 'FAIL ') + name + (ok ? '' : ' ' + JSON.stringify(extra)));
  if (!ok) failed++;
};

async function run(browser, cfg, fn) {
  const ctx = await browser.newContext();
  if (cfg) await ctx.addInitScript('self.__mxGhost=' + JSON.stringify(cfg) + ';\n' + FILES);
  await ctx.route('https://rtc.test/**', (route) => route.fulfill({ contentType: 'text/html', body: '<body></body>' }));
  const page = await ctx.newPage();
  await page.goto('https://rtc.test/');
  const out = await page.evaluate(fn);
  await ctx.close();
  return out;
}

async function stats() {
  const a = new RTCPeerConnection();
  const b = new RTCPeerConnection();
  a.onicecandidate = (e) => e.candidate && b.addIceCandidate(e.candidate);
  b.onicecandidate = (e) => e.candidate && a.addIceCandidate(e.candidate);
  a.createDataChannel('x');
  await a.setLocalDescription();
  await b.setRemoteDescription(a.localDescription);
  await b.setLocalDescription();
  await a.setRemoteDescription(b.localDescription);
  await new Promise((done) => setTimeout(done, 1500));
  const report = await a.getStats();
  const all = [...report.values(), ...[...report].map((p) => p[1])];
  report.forEach((v) => all.push(v));
  report.forEach((v, key) => all.push(report.get(key)));
  const local = all.filter((s) => s.type === 'local-candidate' && s.candidateType === 'host');
  return { count: local.length, leaks: local.map((s) => s.address || s.ip || '').filter((x) => x && !/\.local$/.test(x)) };
}

const probe = () => [typeof RTCPeerConnection, navigator.platform, navigator.language, navigator.hardwareConcurrency, screen.width, String(Worker)];

(async () => {
  const browser = await chromium.launch({ args: ['--disable-features=WebRtcHideLocalIpsWithMdns'] });
  try {
    const plain = await run(browser, null, stats);
    const hidden = await run(browser, { rtc: true }, stats);
    check('stats: without the Ghost a raw address is visible', plain.leaks.length > 0, plain);
    check('stats: host candidates exist and show no raw address', hidden.count > 0 && hidden.leaks.length === 0, hidden);
    const before = await run(browser, null, probe);
    const only = await run(browser, { rtcBlock: true, only: 'rtc' }, probe);
    check('proxy only: WebRTC is gone', only[0] === 'undefined', only);
    check('proxy only: nothing else changes', before.slice(1).join() === only.slice(1).join(), { before, only });
  } finally {
    await browser.close();
  }
  process.exit(failed ? 1 : 0);
})();
