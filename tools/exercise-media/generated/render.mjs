// Renders every exercise in exercises.js (or the ids given) to out/png/<id>_1.png and _2.png with headless
// Chrome/Edge via playwright-core. Usage: node render.mjs [id ...]
import fs from 'node:fs';
import path from 'node:path';
import http from 'node:http';
import { fileURLToPath } from 'node:url';
import { chromium } from 'playwright-core';
import { findChromeExecutable } from './browser.mjs';

const here = path.dirname(fileURLToPath(import.meta.url));
const outDir = path.join(here, 'out', 'png');
fs.mkdirSync(outDir, { recursive: true });

const types = { '.html': 'text/html', '.js': 'text/javascript', '.mjs': 'text/javascript' };
const server = http.createServer((req, res) => {
  const p = path.join(here, decodeURIComponent(new URL(req.url, 'http://x').pathname));
  if (!p.startsWith(here) || !fs.existsSync(p) || fs.statSync(p).isDirectory()) { res.writeHead(404); res.end(); return; }
  res.writeHead(200, { 'content-type': types[path.extname(p)] ?? 'application/octet-stream', 'cache-control': 'no-store' });
  fs.createReadStream(p).pipe(res);
});
await new Promise((r) => server.listen(0, '127.0.0.1', r));
const port = server.address().port;

const browser = await chromium.launch({ headless: true, executablePath: findChromeExecutable() ?? undefined });
const page = await browser.newPage({ viewport: { width: 1600, height: 1066 } });
const errors = [];
page.on('pageerror', (e) => errors.push(String(e)));
page.on('console', (m) => { if (m.type() === 'error') errors.push(m.text()); });
await page.goto(`http://127.0.0.1:${port}/page.html`);
await page.waitForFunction(() => window.ready === true, null, { timeout: 15000 }).catch(() => {});
if (errors.length) { console.error(errors.join('\n')); }
const all = await page.evaluate(() => window.exerciseIds());
const ids = process.argv.slice(2).length ? process.argv.slice(2) : all;
let n = 0;
for (const id of ids) {
  try {
    const urls = await page.evaluate((i) => window.renderExercise(i), id);
    urls.forEach((u, k) => fs.writeFileSync(path.join(outDir, `${id}_${k + 1}.png`), Buffer.from(u.split(',')[1], 'base64')));
    n++;
  } catch (e) { console.error(id, String(e).split('\n')[0]); }
}
if (errors.length) console.error(errors.join('\n'));
console.log(`rendered ${n}/${ids.length}`);
await browser.close();
server.close();
