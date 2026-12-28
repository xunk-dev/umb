const fs = require('fs');
const path = require('path');
const { chromium } = require('playwright');
const dir = path.join(__dirname, '../../app/src/main/assets/zerox/');
const read = (n) => fs.readFileSync(dir + n, 'utf8');
const adapters = JSON.parse(read('adapters.json'));

function wav() {
  const rate = 8000, n = 2400, buf = Buffer.alloc(44 + n * 2);
  buf.write('RIFF', 0); buf.writeUInt32LE(36 + n * 2, 4); buf.write('WAVEfmt ', 8);
  buf.writeUInt32LE(16, 16); buf.writeUInt16LE(1, 20); buf.writeUInt16LE(1, 22);
  buf.writeUInt32LE(rate, 24); buf.writeUInt32LE(rate * 2, 28); buf.writeUInt16LE(2, 32);
  buf.writeUInt16LE(16, 34); buf.write('data', 36); buf.writeUInt32LE(n * 2, 40);
  for (let i = 0; i < n; i++) buf.writeInt16LE(Math.round(8000 * Math.sin(i / 8)), 44 + i * 2);
  return buf.toString('base64');
}

function bundle(key, cam) {
  return (cam ? 'window.__mxCam={on:true,kind:"image",id:"a",mime:""};' : '') + 'window.__mxConfig={lead:0.05,tail:0.05,autoStop:false,auto:false,gain:1,from:0,to:0};' +
    'window.__mxAdapters=' + JSON.stringify(adapters) + ';window.__mxSite=' + JSON.stringify(key) + ';\n' +
    'window.__events=[];window.MxBridge={postMessage:function(m){window.__events.push(m)}};\n' +
    ['inject.js', 'engine.js', 'transfer.js', ...(cam ? ['camera_data.js', 'camera_kit.js', 'camera.js', 'camera_take.js'] : []), 'hooks.js', 'adapter.js', 'memory.js', 'discover.js'].map(read).join('\n');
}

async function open(browser, opts) {
  const context = opts.context || await browser.newContext({ viewport: { width: 400, height: 700 } });
  const page = await context.newPage();
  await context.route('https://' + opts.host + '/**', (route) =>
    route.fulfill({ contentType: 'text/html', body: opts.html }));
  await page.addInitScript(bundle(opts.key, opts.cam));
  await page.goto('https://' + opts.host + '/');
  await page.evaluate((data) => window.__mx.load('s1', 0, 1, data), wav());
  return { page, context };
}

async function launch() {
  return chromium.launch({ args: ['--autoplay-policy=no-user-gesture-required'] });
}

const PRELUDE = `
<script>
var rec = null;
window.__log = [];
function startRec(from) {
  navigator.mediaDevices.getUserMedia({ audio: true }).then(function (s) {
    rec = s; window.__log.push('mic:' + from);
    var send = document.getElementById('sendbtn');
    if (send) send.style.display = 'inline-block';
  });
}
function stopRec(what) {
  window.__log.push('stop:' + what);
  if (rec) rec.getTracks().forEach(function (t) { t.stop(); });
  rec = null;
  var send = document.getElementById('sendbtn');
  if (send) send.style.display = 'none';
}
</script>`;

const events = (page) => page.evaluate(() => window.__events.slice());
const log = (page) => page.evaluate(() => window.__log.slice());
const stored = (page) => page.evaluate(() => localStorage.getItem('__mxm'));
module.exports = { launch, open, events, log, stored, PRELUDE };
