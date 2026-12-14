const fs = require('fs');
const path = require('path');
const { launch } = require('./harness');

const script = fs.readFileSync(path.join(__dirname, '../../app/src/main/assets/umbra/notify.js'), 'utf8');

(async () => {
  const browser = await launch();
  const page = await browser.newPage();
  await page.addInitScript('window.MxNotify={postMessage:function(){}};\n' + script);
  await page.route('https://notify.test/**', (route) => route.fulfill({ contentType: 'text/html', body: '<body></body>' }));
  await page.goto('https://notify.test/');
  const out = await page.evaluate(async () => {
    const status = await navigator.permissions.query({ name: 'notifications' });
    return [Notification.permission, status.state, status instanceof PermissionStatus];
  });
  await browser.close();
  const ok = out.join() === 'granted,granted,true';
  console.log((ok ? 'PASS ' : 'FAIL ') + 'notification permission answers agree ' + JSON.stringify(out));
  process.exit(ok ? 0 : 1);
})();
