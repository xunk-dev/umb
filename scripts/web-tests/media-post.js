const fs = require('fs');
const path = require('path');
const { chromium } = require('playwright');
const code = fs.readFileSync(path.join(__dirname, '../../app/src/main/assets/zerox/media_post.js'), 'utf8');

let failed = false;
function check(name, ok, seen) {
  console.log((ok ? 'PASS ' : 'FAIL ') + name + (ok ? '' : ' ' + JSON.stringify(seen)));
  if (!ok) failed = true;
}

const PORT = 'window.MxForm={postMessage:function(m){(window.__sent=window.__sent||[]).push(JSON.parse(m))}};' +
  'window.__port=window.MxForm;';
const PAGE = '<iframe id="inner" src="https://b.test/form"></iframe>';
const FORM = '<iframe name="sink"></iframe>' +
  '<form id="f" method="post" action="https://c.test/export" target="sink" enctype="multipart/form-data">' +
  '<input name="q" value="a b&amp;c"><input type="file" name="doc"><button id="go" name="kind" value="pdf">go</button></form>';

async function collect(frame) {
  const form = await frame.evaluate(() => window.__sent.filter((m) => m.t === 'form').pop());
  await frame.evaluate((id) => window.__port.onmessage({ data: id }), form.id);
  await frame.waitForFunction(() => window.__sent.some((m) => m.t === 'done'));
  const sent = await frame.evaluate(() => window.__sent.splice(0));
  const head = sent.find((m) => m.t === 'head');
  const body = Buffer.concat(sent.filter((m) => m.t === 'part').map((m) => Buffer.from(m.d, 'base64')));
  return { form, head, body };
}

(async () => {
  const browser = await chromium.launch();
  const context = await browser.newContext();
  await context.route('https://*.test/**', (route) => {
    const url = route.request().url();
    const body = url.startsWith('https://a.test') ? PAGE : url.endsWith('/form') ? FORM : 'ok';
    return route.fulfill({ contentType: 'text/html', body });
  });
  const page = await context.newPage();
  await page.addInitScript(PORT + code);
  await page.goto('https://a.test/');
  const frame = await (await page.waitForSelector('#inner')).contentFrame();
  await frame.waitForSelector('#go');
  check('the bridge is not left on the window', await frame.evaluate(() => !('MxForm' in window)));
  const file = Buffer.alloc(2000000, 7);
  await frame.setInputFiles('input[type=file]', { name: 'ملف.bin', mimeType: 'application/x-test', buffer: file });
  await frame.click('#go');
  const got = await collect(frame);
  check('a cross-origin form in a frame is announced', got.form.url === 'https://c.test/export', got.form);
  check('the announced size matches', got.head.size === got.body.length, got.head);
  const data = await new Response(got.body, { headers: { 'content-type': got.head.type } }).formData();
  const doc = data.get('doc');
  check('fields and the button are kept', data.get('q') === 'a b&c' && data.get('kind') === 'pdf', [...data.keys()]);
  check('the attached file arrives byte for byte',
    doc.name === 'ملف.bin' && doc.type === 'application/x-test' && Buffer.from(await doc.arrayBuffer()).equals(file), doc.name);
  await frame.evaluate(() => { f.enctype = ''; f.submit(); });
  const simple = await collect(frame);
  check('a scripted urlencoded submit is encoded', simple.body.toString() === 'q=a+b%26c&doc=%D9%85%D9%84%D9%81.bin', simple.body.toString());

  await browser.close();
  process.exit(failed ? 1 : 0);
})();
