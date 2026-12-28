const fs = require('fs');
const path = require('path');
const { chromium } = require('playwright');
const code = fs.readFileSync(path.join(__dirname, '../../app/src/main/assets/zerox/stealth.js'), 'utf8');
let failed = 0;
const check = (name, ok, extra) => { console.log((ok ? 'PASS ' : 'FAIL ') + name + (ok ? '' : ' ' + JSON.stringify(extra))); if (!ok) failed++; };
const FAKE = 'window.__frames=[];window.WebSocket=function(){};window.WebSocket.prototype.send=function(d){window.__frames.push(typeof d==="string"?d:new TextDecoder().decode(d))};';

async function open(browser, host) {
  const context = await browser.newContext();
  const page = await context.newPage();
  const sent = [];
  await context.route('https://**/*', (route) => {
    const req = route.request();
    if (!req.isNavigationRequest()) sent.push(req.url().split(host)[1] + ' ' + (req.postData() || ''));
    return route.fulfill({ contentType: 'text/html', body: '<p>x</p>' });
  });
  await page.addInitScript(FAKE + code);
  await page.goto('https://' + host + '/');
  return { page, sent };
}

const post = (page, url, body) => page.evaluate(([u, b]) => fetch(u, { method: 'POST', body: b }).then((r) => r.status), [url, body]);
const xhr = (page, url, body) => page.evaluate(([u, b]) => new Promise((done) => {
  const x = new XMLHttpRequest();
  x.open('POST', u);
  x.onload = () => done(x.status);
  x.send(b);
}), [url, body]);

(async () => {
  const browser = await chromium.launch();
  let t = await open(browser, 'www.instagram.com');
  const a = await post(t.page, '/graphql/query', 'fb_api_req_friendly_name=PolarisStoriesV3SeenMutation');
  const b = await xhr(t.page, '/api/graphql', 'fb_api_req_friendly_name=useIGDMarkThreadAsReadMutation');
  check('story seen and DM read are not sent but look successful', a === 200 && b === 200 && t.sent.length === 0, t.sent);
  await post(t.page, '/graphql/query', 'fb_api_req_friendly_name=PolarisStoriesV3ReelPageGalleryQuery');
  await post(t.page, '/api/send', 'text=PolarisStoriesV3SeenMutation');
  check('other requests still go out', t.sent.length === 2, t.sent);
  const frames = await t.page.evaluate(() => {
    const s = new WebSocket();
    s.send(new TextEncoder().encode('/ls_req {"payload":"{\\"label\\":\\"21\\"}"}'));
    s.send('{"type":"typing_activity"}');
    s.send('{"payload":"{\\"label\\":\\"46\\",\\"text\\":\\"typing_activity\\"}"}');
    s.send('{"payload":"hello"}');
    return window.__frames;
  });
  check('read and typing frames are dropped, messages are kept', frames.length === 2 && frames[0].includes('46'), frames);

  t = await open(browser, 'discord.com');
  await post(t.page, '/api/v9/channels/1/messages/2/ack', '{}');
  await post(t.page, '/api/v9/channels/1/typing', '');
  await post(t.page, '/api/v9/channels/1/messages', '{"content":"hi"}');
  check('discord ack and typing are blocked, sending works', t.sent.length === 1 && t.sent[0].includes('/channels/1/messages '), t.sent);

  t = await open(browser, 'web.whatsapp.com');
  const wa = await t.page.evaluate(() => new Promise((done) => {
    const log = [];
    const mods = {
      WAWebUpdateUnreadChatAction: { sendSeen: () => log.push('seen'), sendText: () => log.push('text') },
      WAWebChatStateBridge: { sendChatStateComposing: () => log.push('typing') },
      WAWebStreamModel: { Stream: { markAvailable: () => log.push('online') } }
    };
    window.require = (n) => { if (!mods[n]) throw new Error(n); return mods[n]; };
    document.body.innerHTML = '<div id="pane-side"></div>';
    setTimeout(() => {
      mods.WAWebUpdateUnreadChatAction.sendSeen();
      mods.WAWebChatStateBridge.sendChatStateComposing();
      mods.WAWebStreamModel.Stream.markAvailable();
      mods.WAWebUpdateUnreadChatAction.sendText();
      done(log);
    }, 800);
  }));
  check('whatsapp read, typing and online calls are silenced, sending works', wa.join() === 'text', wa);

  t = await open(browser, 'example.com');
  await post(t.page, '/stories/reel/seen', '');
  check('other sites are untouched', t.sent.length === 1, t.sent);

  await browser.close();
  process.exit(failed ? 1 : 0);
})();
