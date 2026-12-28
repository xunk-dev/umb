const { launch, open, events } = require('./harness');
let failed = 0;
const check = (name, ok, extra) => { console.log((ok ? 'PASS ' : 'FAIL ') + name + (ok ? '' : ' ' + JSON.stringify(extra))); if (!ok) failed++; };
const wait = (ms) => new Promise((r) => setTimeout(r, ms));

function wavBytes(seconds) {
  const rate = 8000, n = Math.round(rate * seconds), buf = Buffer.alloc(44 + n * 2);
  buf.write('RIFF', 0); buf.writeUInt32LE(36 + n * 2, 4); buf.write('WAVEfmt ', 8);
  buf.writeUInt32LE(16, 16); buf.writeUInt16LE(1, 20); buf.writeUInt16LE(1, 22);
  buf.writeUInt32LE(rate, 24); buf.writeUInt32LE(rate * 2, 28); buf.writeUInt16LE(2, 32);
  buf.writeUInt16LE(16, 34); buf.write('data', 36); buf.writeUInt32LE(n * 2, 40);
  for (let i = 0; i < n; i++) buf.writeInt16LE(Math.round(8000 * Math.sin(i / 8)), 44 + i * 2);
  return buf;
}

function adler(buf) {
  let a = 1, b = 0;
  for (const x of buf) { a = (a + x) % 65521; b = (b + a) % 65521; }
  return ((b << 16) | a) >>> 0;
}

const html = '<html><body></body></html>';
const parts = (buf, size) => {
  const out = [];
  for (let i = 0; i < buf.length; i += size) out.push(buf.subarray(i, i + size).toString('base64'));
  return out;
};

(async () => {
  const browser = await launch();
  const { page } = await open(browser, { host: 'chat.sound.test', key: 'sound', html });
  const file = wavBytes(1.2);
  const chunks = parts(file, 4000);
  const total = chunks.length;
  const send = (id, i, data, size, sum) => page.evaluate((a) => window.__mx.load(a[0], a[1], a[2], a[3], a[4], a[5]), [id, i, total, data, size, sum]);

  let answer;
  for (let i = 0; i < total; i++) answer = await send('good', i, chunks[i], file.length, adler(file));
  check('a full verified upload reports done', answer === 'done', answer);
  check('and becomes ready', await page.evaluate(() => window.__mx.ready('good')) === true);

  for (let i = 0; i < total; i++) answer = await send('badsum', i, chunks[i], file.length, adler(file) + 1);
  check('a wrong checksum is rejected', answer === 'bad:sum', answer);
  check('and the rejected id is not ready', await page.evaluate(() => window.__mx.ready('badsum')) === false);
  check('the earlier good sound stays ready', await page.evaluate(() => window.__mx.ready('good')) === true);

  for (let i = 0; i < total; i++) answer = await send('badsize', i, chunks[i], file.length + 1, adler(file));
  check('a wrong size is rejected', answer === 'bad:size', answer);

  await send('skip', 0, chunks[0], file.length, adler(file));
  answer = await send('skip', 2, chunks[2], file.length, adler(file));
  check('a skipped chunk is rejected', answer === 'bad:seq', answer);
  answer = await send('skip', 1, chunks[1], file.length, adler(file));
  check('and the broken upload stays dead until it restarts', answer === 'bad:seq', answer);

  answer = await send('late', 1, chunks[1], file.length, adler(file));
  check('a stray middle chunk with no start is rejected', answer === 'bad:seq', answer);

  for (let i = 0; i < total; i++) answer = await send('again', i, chunks[i], file.length, adler(file));
  check('a clean retry after failures succeeds', answer === 'done', answer);

  await page.evaluate(() => { window.__events.length = 0; });
  await page.evaluate(() => window.__mx.play(1, 0, 0));
  await page.evaluate(() => navigator.mediaDevices.getUserMedia({ audio: true }).then((s) => { window.__s = s; }));
  await page.evaluate(() => window.__mx.play(1, 0, 0));
  await wait(2500);
  const seen = await events(page);
  check('playback reports play then end', seen.some((m) => m.indexOf('play|') === 0) && seen.includes('end'), seen);

  await page.evaluate(() => { window.__events.length = 0; });
  await page.evaluate(() => window.__mx.play(1, 0, 0));
  await wait(700);
  await page.evaluate(() => { window.__r = new MediaRecorder(window.__s); window.__r.start(); });
  await wait(1200);
  const replays = (await events(page)).filter((m) => m.indexOf('play|') === 0).length;
  check('a recorder that starts late restarts the sound once', replays === 2, replays);

  await page.evaluate(() => { window.__events.length = 0; window.__r.stop(); });
  await page.evaluate(() => window.__mx.play(1, 0, 0));
  await wait(500);
  await page.evaluate(() => {
    const other = new MediaStream();
    window.__q = new MediaRecorder(other);
    try { window.__q.start(); } catch (e) {}
  });
  await wait(600);
  const unrelated = (await events(page)).filter((m) => m.indexOf('play|') === 0).length;
  check('a recorder on another stream does not restart it', unrelated === 1, unrelated);

  await browser.close();
  console.log(failed ? 'FAILED ' + failed : 'all passed');
  process.exit(failed ? 1 : 0);
})();
