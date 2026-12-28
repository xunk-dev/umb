const fs = require('fs');
const os = require('os');
const path = require('path');
const { execFileSync } = require('child_process');
const { chromium } = require('playwright');
const dir = path.join(__dirname, '../../app/src/main/assets/zerox/');
const names = ['media_guard.js', 'media_overlay.js', 'media_sharp.js', 'media_mse.js', 'media.js'];
const code = 'window.__out=[];window.MxMedia={postMessage:function(m){window.__out.push(JSON.parse(m))}};\n' +
  '(function(){var kit={};\n' + names.map((n) => fs.readFileSync(dir + n, 'utf8')).join('\n') + '\n})();';
const tmp = fs.mkdtempSync(path.join(os.tmpdir(), 'mse-'));
const make = (args, name) => {
  execFileSync('ffmpeg', ['-v', 'error', '-f', 'lavfi', ...args, '-t', '2', path.join(tmp, name)]);
  return fs.readFileSync(path.join(tmp, name));
};
const clips = {
  '/v.webm': make(['-i', 'testsrc=size=320x240:rate=25', '-c:v', 'libvpx'], 'v.webm'),
  '/a.webm': make(['-i', 'sine', '-c:a', 'libopus'], 'a.webm'),
};
const html = `<body style="margin:0"><video muted style="width:400px;height:300px"></video><script>
  const source = new MediaSource(), video = document.querySelector('video');
  video.src = URL.createObjectURL(source);
  source.onsourceopen = async () => {
    const tracks = [['/a.webm', 'audio/webm; codecs="opus"'], ['/v.webm', 'video/webm; codecs="vp8"']]
      .map(([url, mime]) => [url, source.addSourceBuffer(mime)]);
    for (const [url, buffer] of tracks) {
      const data = await (await fetch(url)).arrayBuffer();
      buffer.appendBuffer(data.slice(0, 1000));
      await new Promise((r) => buffer.addEventListener('updateend', r, { once: true }));
      buffer.appendBuffer(data.slice(1000));
      await new Promise((r) => buffer.addEventListener('updateend', r, { once: true }));
    }
    window.__ready = true;
  };
</script>`;
(async () => {
  const browser = await chromium.launch();
  const context = await browser.newContext({ viewport: { width: 400, height: 700 }, hasTouch: true });
  const tab = await context.newPage();
  await context.route('https://**/*', (route) => {
    const name = new URL(route.request().url()).pathname;
    route.fulfill(clips[name] ? { contentType: 'video/webm', body: clips[name] } : { contentType: 'text/html', body: html });
  });
  await tab.addInitScript(code);
  await tab.goto('https://site.test/');
  await tab.waitForFunction(() => window.__ready);
  await tab.touchscreen.tap(100, 100);
  await tab.evaluate(() => window.__mxPick());
  await tab.waitForFunction(() => window.__out.some((m) => m.t === 'found'));
  await tab.evaluate(() => window.MxMedia.onmessage({ data: 'get' }));
  await tab.waitForFunction(() => window.__out.filter((m) => m.t === 'end').length === 2);
  const out = await tab.evaluate(() => window.__out);
  const tracks = [];
  out.forEach((m) => {
    if (m.t === 'open') tracks.push({ mime: m.mime, of: m.of, data: [] });
    if (m.t === 'data') tracks[tracks.length - 1].data.push(Buffer.from(m.d, 'base64'));
  });
  const ok = tracks.length === 2 && tracks[0].mime === 'video/webm' && tracks[0].of === 2 &&
    Buffer.concat(tracks[0].data).equals(clips['/v.webm']) && Buffer.concat(tracks[1].data).equals(clips['/a.webm']);
  console.log((ok ? 'PASS' : 'FAIL') + ' segmented playback is collected as video then audio');
  await browser.close();
  fs.rmSync(tmp, { recursive: true, force: true });
  process.exit(ok ? 0 : 1);
})();
