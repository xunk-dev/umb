const fs = require('fs');
const path = require('path');

const source = fs.readFileSync(path.join(__dirname, '../../app/src/main/java/com/zerox00/browser/web/PageCss.kt'), 'utf8');
const block = /STYLE_JS = ([\s\S]*?)\n\n/.exec(source)[1];
const template = (block.match(/"((?:[^"\\]|\\.)*)"/g) || []).map((part) => part.slice(1, -1)).join('');
const script = template.replace('__CSS__', '".x{display:none}"');

function environment() {
  const watchers = [];
  const styles = [];
  const root = { appendChild: (child) => { child.isConnected = true; child.parent = root; } };
  const head = { appendChild: (child) => { child.isConnected = true; child.parent = head; } };
  const doc = {
    documentElement: null,
    head: null,
    createElement: () => { const style = { isConnected: false, parent: null }; styles.push(style); return style; },
    addEventListener: () => {},
  };
  class Watcher {
    constructor(callback) { this.callback = callback; watchers.push(this); }
    observe(target) { if (!target) throw new TypeError('observe needs a node'); }
  }
  const notify = () => watchers.forEach((watcher) => watcher.callback());
  return { doc, Watcher, styles, root, head, notify };
}

const results = [];
function check(name, ok) {
  results.push(ok);
  console.log((ok ? 'PASS ' : 'FAIL ') + name);
}

const env = environment();
let threw = false;
try {
  new Function('document', 'MutationObserver', script)(env.doc, env.Watcher);
} catch (e) {
  threw = true;
}
check('runs when the page has no root element yet', !threw);
check('waits while there is nowhere to put the style', env.styles[0] && !env.styles[0].isConnected);
env.doc.documentElement = env.root;
env.notify();
check('attaches to the root once it exists', env.styles[0].parent === env.root);
env.doc.head = env.head;
env.styles[0].isConnected = false;
env.notify();
check('moves into the head when the page replaces it', env.styles[0].parent === env.head);

process.exit(results.every(Boolean) ? 0 : 1);
