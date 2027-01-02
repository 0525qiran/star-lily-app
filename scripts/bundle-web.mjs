// 把 card2-starfield 里真正上线用到的网页文件复制进 www/，再交给 Capacitor 打进 APK。
// 本地：默认取 ../web/card2-starfield；CI：WEB_SRC=$PWD/web（checkout 的 star-lily 仓库）。
import { cpSync, existsSync, mkdirSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const here = dirname(fileURLToPath(import.meta.url));
const root = resolve(here, '..');
const src = resolve(process.env.WEB_SRC || join(root, '..', 'web', 'card2-starfield'));
const dest = join(root, 'www');

const items = [
  'star.html',
  'main3.html',
  'subpage.html',
  'memory-write.html',
  'album.html',
  'capacitor.js',
  'orientation-ask.js',
  'cloud2.js',
  'fullscreen.js',
  'app-update.js',
  'visit-log.js',
  'launch.js',
  'launch.css',
  'launch-lily.png',
  'launch-arcs.png',
  'fullscreen.css',
  'lunar.js',
  'widgets.css',
  'widgets.js',
  'manifest.json',
  'icon-192.png',
  'icon-512.png',
  'assets'
];

if (!existsSync(src)) {
  console.error('web source not found: ' + src);
  process.exit(1);
}
rmSync(dest, { recursive: true, force: true });
mkdirSync(dest, { recursive: true });
for (const item of items) {
  const from = join(src, item);
  if (!existsSync(from)) {
    console.error('missing web file: ' + from);
    process.exit(1);
  }
  cpSync(from, join(dest, item), { recursive: true });
}

// 把当前 App 版本写进 APK 包里的 app-info.js（只在 APK 里有；网页上没有这个文件，app-update.js 会直接跳过）
const gradle = readFileSync(join(root, 'android', 'app', 'build.gradle'), 'utf8');
const vc = /versionCode\s+(\d+)/.exec(gradle);
const vn = /versionName\s+"([^"]+)"/.exec(gradle);
const info = { versionCode: vc ? Number(vc[1]) : 0, versionName: vn ? vn[1] : '0' };
writeFileSync(join(dest, 'app-info.js'),
  'window.__STARLILY_APP_INFO__ = ' + JSON.stringify(info) + ';\n', 'utf8');
console.log('app-info: versionCode=' + info.versionCode + ' versionName=' + info.versionName);
// App launcher: App 打开后先进入主界面；网页根的 index.html 仍然是「先星河」
writeFileSync(join(dest, 'index.html'),
  '<!doctype html>\n<html lang="zh-CN">\n<head>\n<meta charset="utf-8">\n' +
  '<meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover">\n' +
  '<meta name="theme-color" content="#04070e">\n<title>YL</title>\n' +
  '<script>location.replace(\'main3.html\');</script>\n</head>\n<body></body>\n</html>\n', 'utf8');
console.log('bundled ' + items.length + ' items into ' + dest + ' from ' + src + ' (+ app launcher index.html)');
