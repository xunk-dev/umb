const { launch, open, until, play, check, done } = require('./replay-fixture');

(async () => {
  const browser = await launch();
  const page = await open(browser);
  await page.evaluate(() => {
    const box = document.createElement('div');
    box.innerHTML = ['a', 'b', 'c', 'locked'].map((n) => '<div class="item"><button id="o_' + n + '">' + n + '</button></div>').join('');
    box.addEventListener('click', (e) => { (window.__picked = window.__picked || []).push(e.target.id); });
    document.body.appendChild(box);
  });
  const step = { t: 'click', d: 0, rn: true, sel: { tag: 'button', id: 'o_a', css: '#o_a' } };
  await play(page, Array(12).fill(step));
  const end = await until(page, 'done', 30000);
  const got = await page.evaluate(() => window.__picked || []);
  check('similar items are picked at random', end && new Set(got).size > 1, got);
  check('a locked item is never picked', !got.includes('o_locked'), got);
  check('the same item is not picked twice in a row', got.every((id, i) => i === 0 || id !== got[i - 1]), got);
  await done(browser);
})();
