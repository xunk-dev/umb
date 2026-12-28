const { launch, open, events, log, PRELUDE } = require('./harness');

const check = (name, ok, extra) => {
  console.log((ok ? 'PASS ' : 'FAIL ') + name + (ok ? '' : ' ' + JSON.stringify(extra)));
  if (!ok) process.exitCode = 1;
};
const BUTTON = '<button aria-label="Send" onclick="__log.push(\'SEND\')">Send</button>';

(async () => {
  const browser = await launch();
  const call = await open(browser, { host: 'instagram.com', key: 'instagram', html: PRELUDE + BUTTON });
  await call.page.evaluate(async () => {
    const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
    window.peer = new RTCPeerConnection();
    window.peer.addTrack(stream.getAudioTracks()[0].clone(), stream);
  });
  const answer = await call.page.evaluate(() => window.__mx.auto(1, 0, 0));
  await call.page.waitForTimeout(2500);
  check('a call plays the sound and presses nothing', answer === 'call' && (await log(call.page)).length === 0 &&
    (await events(call.page)).includes('end'), { answer, log: await log(call.page) });

  const proto = await call.page.evaluate(() => MediaDevices.prototype.getUserMedia
    .call(navigator.mediaDevices, { audio: true }).then((s) => s.getAudioTracks().length, (e) => e.name));
  check('the prototype call gets the substitute stream', proto === 1, proto);

  const stuck = await open(browser, { host: 'instagram.com', key: 'instagram', html: PRELUDE + BUTTON });
  await stuck.page.evaluate(() => navigator.mediaDevices.getUserMedia({ audio: true }).then((s) => { window.s = s; }));
  await stuck.page.evaluate(() => window.__mx.auto(1, 0, 0));
  await stuck.page.waitForTimeout(8000);
  const said = await events(stuck.page);
  check('a send that changes nothing is not reported as sent', said.includes('unsure') && !said.includes('sent'), said);

  const processed = await open(browser, { host: 'instagram.com', key: 'instagram', html: PRELUDE + BUTTON });
  await processed.page.evaluate(async () => {
    const mic = await navigator.mediaDevices.getUserMedia({ audio: true });
    const context = new AudioContext();
    const out = context.createMediaStreamDestination();
    context.createMediaStreamSource(mic).connect(out);
    window.peer = new RTCPeerConnection();
    window.peer.addTrack(out.stream.getAudioTracks()[0], out.stream);
  });
  const during = await processed.page.evaluate(() => window.__mx.auto(1, 0, 0));
  check('a call with processed sound is still a call', during === 'call', during);
  await processed.page.evaluate(() => window.peer.close());
  check('a closed peer is no longer a call', await processed.page.evaluate(() => window.__mx.call()) === false);

  const context = await browser.newContext();
  await context.addInitScript(() => {
    const Native = window.AudioContext;
    window.made = [];
    window.AudioContext = function (options) { const made = new Native(options); window.made.push(made); return made; };
  });
  const paused = await open(browser, { host: 'example.com', key: 'x', html: '<p></p>', context });
  await paused.page.evaluate(() => navigator.mediaDevices.getUserMedia({ audio: true }).then((s) => { window.s = s; }));
  await paused.page.waitForTimeout(300);
  await paused.page.evaluate(() => window.made[window.made.length - 1].suspend());
  await paused.page.waitForTimeout(800);
  const state = await paused.page.evaluate(() => window.made[window.made.length - 1].state);
  check('a paused audio context comes back while the mic is open', state === 'running', state);

  const framed = await open(browser, { host: 'example.com', key: 'x', html: '<p></p>' });
  await framed.page.evaluate(() => {
    const frame = document.createElement('iframe');
    frame.src = 'https://example.com/f';
    document.body.appendChild(frame);
  });
  await framed.page.waitForTimeout(800);
  const child = framed.page.frames()[1];
  await child.evaluate(() => navigator.mediaDevices.getUserMedia({ audio: true }).then((s) => {
    window.s = s;
    window.heard = [];
    window.__mx.listen((m) => window.heard.push(m));
  }));
  await framed.page.waitForTimeout(200);
  const semi = await framed.page.evaluate(() => window.__mx.semi(1, 0, 0));
  await framed.page.waitForTimeout(2500);
  const heard = await child.evaluate(() => window.heard);
  check('semi plays into a mic open in a frame', semi === 'played' && heard.includes('end'), { semi, heard });
  await child.evaluate(() => window.s.getTracks().forEach((t) => t.stop()));
  await framed.page.waitForTimeout(200);
  check('a closed frame mic no longer counts', await framed.page.evaluate(() => window.__mx.live()) === 0);
  await browser.close();
})();
