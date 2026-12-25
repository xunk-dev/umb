const { launch, open } = require('./harness');
let failed = 0;
const check = (name, ok, extra) => { console.log((ok ? 'PASS ' : 'FAIL ') + name + (ok ? '' : ' ' + JSON.stringify(extra))); if (!ok) failed++; };

const groupOf = (page) => page.evaluate(() => navigator.mediaDevices.enumerateDevices().then((list) => {
  const mic = list.find((d) => d.kind === 'audioinput');
  return { id: mic.deviceId, group: mic.groupId, json: mic.toJSON().groupId };
}));

(async () => {
  const browser = await launch();
  const a = await open(browser, { host: 'one.device.test', key: 'ids', html: '<p>a</p>' });
  const first = await groupOf(a.page);
  await a.page.reload();
  await a.page.evaluate(() => 0);
  const again = await groupOf(a.page);
  const b = await open(browser, { host: 'two.device.test', key: 'ids', html: '<p>b</p>' });
  const other = await groupOf(b.page);
  check('the default microphone keeps the id "default"', first.id === 'default', first);
  check('the group id looks like a hashed id', /^[0-9a-f]{64}$/.test(first.group) && first.json === first.group, first);
  check('the group id is stable for a site', again.group === first.group, [first, again]);
  check('the group id differs between sites', other.group !== first.group, [first, other]);
  await browser.close();
  if (failed) process.exit(1);
  console.log('OK: device id checks passed');
})();
