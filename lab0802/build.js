// Копирование только веб-ресурсов для Android WebView.
const fs = require('node:fs');

fs.mkdirSync('www', { recursive: true });
for (const file of ['index.html', 'css', 'js', 'manifest.json', 'sw.js', 'icons']) {
    fs.cpSync(file, 'www/' + file, { recursive: true });
}
