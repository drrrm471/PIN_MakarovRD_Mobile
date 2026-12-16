/**
 * Локальный сервер для PWA, синхронизации и проверки Push API (п. 3.3).
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
const http = require('node:http');
const fs = require('node:fs');
const push = require('web-push');

// Закрытый ключ и задачи остаются на компьютере.
fs.mkdirSync('.data', { recursive: true });
if (!fs.existsSync('.data/keys.json')) {
    fs.writeFileSync('.data/keys.json', JSON.stringify(push.generateVAPIDKeys()));
}
const keys = JSON.parse(fs.readFileSync('.data/keys.json', 'utf8'));
push.setVapidDetails('mailto:student@example.com', keys.publicKey, keys.privateKey);

const files = {
    '/index.html': 'text/html',
    '/css/style.css': 'text/css',
    '/js/app.js': 'text/javascript',
    '/sw.js': 'text/javascript',
    '/manifest.json': 'application/manifest+json',
    '/icons/icon-192.png': 'image/png',
    '/icons/icon-512.png': 'image/png'
};

// Принимаем только JSON от приложения на этом компьютере.
async function readJson(request) {
    if (request.headers['content-type'] !== 'application/json') throw new Error();
    let data = '';
    request.setEncoding('utf8');
    for await (const part of request) {
        data += part;
        if (data.length > 1000000) throw new Error();
    }
    return JSON.parse(data);
}

http.createServer(async (req, res) => {
    const path = req.url === '/' ? '/index.html' : req.url;
    res.setHeader('Cache-Control', 'no-store');
    if (!['localhost:3000', '127.0.0.1:3000'].includes(req.headers.host)) {
        return res.writeHead(403).end();
    }

    try {
        if (req.method === 'GET' && files[path]) {
            res.setHeader('Content-Type', files[path] + '; charset=utf-8');
            return res.end(fs.readFileSync('.' + path));
        }

        if (path === '/api/tasks' && req.method === 'GET') {
            res.setHeader('Content-Type', 'application/json');
            const file = '.data/tasks.json';
            return res.end(fs.existsSync(file) ? fs.readFileSync(file) : 'null');
        }

        if (path === '/api/tasks' && req.method === 'PUT') {
            const tasks = await readJson(req);
            if (!Array.isArray(tasks)) return res.writeHead(400).end();
            fs.writeFileSync('.data/tasks.json', JSON.stringify(tasks));
            return res.writeHead(204).end();
        }

        if (path === '/api/key' && req.method === 'GET') {
            return res.end(keys.publicKey);
        }

        if (path === '/api/push' && req.method === 'POST') {
            const subscription = await readJson(req);
            const url = new URL(subscription.endpoint);
            const allowed = ['fcm.googleapis.com', 'updates.push.services.mozilla.com',
                'web.push.apple.com', 'wns.windows.com', 'notify.windows.com'];
            if (url.protocol !== 'https:' || url.port || !allowed.some(host =>
                url.hostname === host || url.hostname.endsWith('.' + host))) {
                return res.writeHead(400).end();
            }
            await push.sendNotification(subscription, JSON.stringify({
                title: 'Список задач PWA',
                body: 'Пора проверить активные задачи.',
                url: '/'
            }), { TTL: 60 });
            return res.writeHead(204).end();
        }

        res.writeHead(404).end();
    } catch (error) {
        console.error('Ошибка запроса', error.statusCode || error.name);
        res.writeHead(400).end();
    }
}).listen(3000, '127.0.0.1', () => {
    console.log('Список задач PWA — http://localhost:3000');
});
