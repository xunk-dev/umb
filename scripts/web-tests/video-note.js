const { launch, open, PRELUDE } = require('./harness');

const check = (name, ok, extra) => {
  console.log((ok ? 'PASS ' : 'FAIL ') + name + (ok ? '' : ' ' + JSON.stringify(extra)));
  if (!ok) process.exitCode = 1;
};

const PAGE = PRELUDE + `<button aria-label="Send" onclick="__log.push('SEND')">Send</button>
<script>
window.clip = async (ms, sound) => {
  const c = document.createElement('canvas'); c.width = 320; c.height = 180;
  const g = c.getContext('2d');
  const paint = setInterval(() => { g.fillStyle = 'hsl(' + (Date.now() % 360) + ',80%,50%)'; g.fillRect(0, 0, 320, 180); }, 30);
  const tracks = c.captureStream(30).getVideoTracks();
  if (sound) {
    const audio = new AudioContext(), tone = audio.createOscillator(), out = audio.createMediaStreamDestination();
    tone.connect(out); tone.start(); tracks.push(out.stream.getAudioTracks()[0]);
  }
  const rec = new MediaRecorder(new MediaStream(tracks), { mimeType: sound ? 'video/webm;codecs=vp8,opus' : 'video/webm;codecs=vp8' });
  const parts = []; rec.ondataavailable = (e) => parts.push(e.data);
  const stopped = new Promise((done) => { rec.onstop = done; });
  rec.start(); await new Promise((done) => setTimeout(done, ms)); rec.stop(); await stopped; clearInterval(paint);
  const bytes = new Uint8Array(await new Blob(parts).arrayBuffer());
  let text = ''; bytes.forEach((b) => { text += String.fromCharCode(b); });
  return btoa(text);
};
window.film = async () => {
  window.s = await navigator.mediaDevices.getUserMedia({ audio: true, video: { width: { ideal: 720 }, height: { ideal: 720 } } });
};
window.record = () => {
  window.rec = new MediaRecorder(window.s);
  window.rec.start();
};
</script>`;

const VIDEO_MS = 2500;
const sends = (page) => page.evaluate(() => window.__log.filter((line) => line === 'SEND').length);
const wait = (page, ms) => page.waitForTimeout(ms);

async function camera(browser, sound) {
  const { page } = await open(browser, { host: 'instagram.com', key: 'instagram', html: PAGE, cam: true });
  const data = await page.evaluate(([ms, on]) => window.clip(ms, on), [VIDEO_MS, sound]);
  await page.evaluate((bytes) => {
    window.__mx.camSet({ on: true, kind: 'video', id: 'v', mime: 'video/webm', loop: true, speed: 1, tall: true });
    window.__mx.camLoad('v', 0, 1, bytes);
  }, data);
  return page;
}

async function inject(page) {
  await page.evaluate(async () => { window.__mx.arm(1, 0, 0); await window.film(); window.record(); });
}

(async () => {
  const browser = await launch();

  let page = await camera(browser, true);
  await inject(page);
  const size = await page.evaluate(() => { const s = window.s.getVideoTracks()[0].getSettings(); return [s.width, s.height]; });
  check('a square request gets a square picture', size[0] === 720 && size[1] === 720, size);
  await wait(page, 1500);
  check('the chosen sound does not end a video note early', await sends(page) === 0);
  await wait(page, 2500);
  check('the note is sent when the video ends', await sends(page) === 1);

  page = await camera(browser, true);
  await inject(page);
  await wait(page, 500);
  await page.evaluate(() => window.rec.pause());
  await wait(page, 3500);
  check('a paused recording is not sent', await sends(page) === 0);
  await page.evaluate(() => window.rec.resume());
  await wait(page, 3500);
  check('and is sent once after it resumes', await sends(page) === 1);

  page = await camera(browser, true);
  await inject(page);
  await wait(page, 500);
  await page.evaluate(() => { window.rec.stop(); window.s.getTracks().forEach((t) => t.stop()); });
  await wait(page, 3500);
  check('a cancelled note sends nothing', await sends(page) === 0);

  page = await camera(browser, true);
  await page.evaluate(async () => { await window.film(); window.record(); });
  await wait(page, 3800);
  check('recording without inject is never sent by itself', await sends(page) === 0);
  await page.evaluate(() => window.__mx.play(1, 0, 0));
  await wait(page, 1500);
  check('inject into a running recording starts the video again', await sends(page) === 0);
  await wait(page, 2500);
  check('and sends at its end', await sends(page) === 1);

  page = await camera(browser, false);
  await inject(page);
  await wait(page, 1800);
  check('a silent video leaves the sound in charge', await sends(page) === 1);

  await browser.close();
})();
