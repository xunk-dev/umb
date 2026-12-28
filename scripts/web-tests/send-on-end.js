const { launch, open, log, PRELUDE } = require('./harness');

const check = (name, ok, extra) => {
  console.log((ok ? 'PASS ' : 'FAIL ') + name + (ok ? '' : ' ' + JSON.stringify(extra)));
  if (!ok) process.exitCode = 1;
};
const PAGE = PRELUDE + '<button aria-label="Send" onclick="__log.push(\'SEND\')">Send</button>';
const PIXEL = 'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==';
const sends = async (page) => (await log(page)).filter((line) => line === 'SEND').length;

async function record(browser, constraints) {
  const cam = !!constraints.video;
  const { page } = await open(browser, { host: 'instagram.com', key: 'instagram', html: PAGE, cam });
  if (cam) await page.evaluate((data) => window.__mx.camLoad('a', 0, 1, data), PIXEL);
  await page.evaluate((wanted) => navigator.mediaDevices.getUserMedia(wanted).then((s) => { window.s = s; }), constraints);
  return page;
}

(async () => {
  const browser = await launch();
  const semi = await record(browser, { audio: true });
  await semi.evaluate(() => window.__mx.semi(1, 0, 0));
  await semi.waitForTimeout(1500);
  check('a sound played into the site\'s own recording is sent when it ends', await sends(semi) === 1, await log(semi));

  const video = await record(browser, { audio: true, video: true });
  await video.evaluate(() => window.__mx.auto(1, 0, 0));
  await video.waitForTimeout(1500);
  check('a video recording is sent when the sound ends', await sends(video) === 1, await log(video));

  const cancelled = await record(browser, { audio: true });
  await cancelled.evaluate(() => window.__mx.semi(1, 0, 0));
  await cancelled.evaluate(() => window.s.getTracks().forEach((t) => t.stop()));
  await cancelled.waitForTimeout(1500);
  check('a cancelled recording sends nothing', await sends(cancelled) === 0, await log(cancelled));
  await browser.close();
})();
