/**
 * Service Worker для PWA «Список задач»
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */

const CACHE_NAME = 'pwa-todolist-v1';
const ASSETS = [
    '/',
    '/index.html',
    '/css/style.css',
    '/js/app.js',
    '/manifest.json',
    '/icons/icon-192.png',
    '/icons/icon-512.png'
];

// ============ Установка ============

self.addEventListener('install', event => {
    console.log('[SW] Установка...');

    event.waitUntil(
        caches.open(CACHE_NAME)
            .then(cache => {
                console.log('[SW] Кеширование ресурсов...');
                return cache.addAll(ASSETS);
            })
            .then(() => {
                console.log('[SW] Ресурсы закешированы');
                return self.skipWaiting();
            })
    );
});

// ============ Активация ============

self.addEventListener('activate', event => {
    console.log('[SW] Активация...');

    event.waitUntil(
        caches.keys()
            .then(keys => {
                return Promise.all(
                    keys.filter(key => key !== CACHE_NAME)
                        .map(key => {
                            console.log('[SW] Удаление старого кеша:', key);
                            return caches.delete(key);
                        })
                );
            })
            .then(() => {
                console.log('[SW] Кеш очищен');
                return self.clients.claim();
            })
    );
});

// ============ Перехват запросов ============

self.addEventListener('fetch', event => {
    // Данные сервера и ключ Push API всегда запрашиваем из сети.
    if (new URL(event.request.url).pathname.startsWith('/api/')) return;

    event.respondWith(
        caches.match(event.request)
            .then(cachedResponse => {
                // Если ресурс есть в кеше — возвращаем его
                if (cachedResponse) {
                    // Проверяем, нужно ли обновить кеш (стратегия stale-while-revalidate)
                    if (event.request.method === 'GET') {
                        fetch(event.request)
                            .then(networkResponse => {
                                if (networkResponse.ok) {
                                    caches.open(CACHE_NAME)
                                        .then(cache => {
                                            cache.put(event.request, networkResponse);
                                        });
                                }
                            })
                            .catch(() => {});
                    }
                    return cachedResponse;
                }

                // Если нет в кеше — запрашиваем из сети
                return fetch(event.request)
                    .then(networkResponse => {
                        // Кешируем ответ для будущих запросов
                        if (networkResponse.ok && event.request.method === 'GET') {
                            const responseClone = networkResponse.clone();
                            caches.open(CACHE_NAME)
                                .then(cache => {
                                    cache.put(event.request, responseClone);
                                });
                        }
                        return networkResponse;
                    })
                    .catch(() => {
                        // Если сеть недоступна — показываем страницу офлайн
                        if (event.request.mode === 'navigate') {
                            return caches.match('/');
                        }
                        return new Response('Офлайн-режим', {
                            status: 503,
                            statusText: 'Service Unavailable'
                        });
                    });
            })
    );
});

// ============ Push-уведомления ============

self.addEventListener('push', event => {
    console.log('[SW] Получено push-уведомление:', event.data?.text());

    const data = event.data?.json() || {
        title: 'Уведомление',
        body: 'Новое сообщение',
        icon: '/icons/icon-192.png'
    };

    event.waitUntil(
        self.registration.showNotification(data.title, {
            body: data.body,
            icon: data.icon || '/icons/icon-192.png',
            badge: '/icons/icon-192.png',
            vibrate: [200, 100, 200],
            data: new URL(data.url || '/', self.location.origin).href
        })
    );
});

self.addEventListener('notificationclick', event => {
    event.notification.close();

    event.waitUntil(
        clients.matchAll({ type: 'window' })
            .then(windowClients => {
                // Если есть открытое окно — фокусируем его
                for (const client of windowClients) {
                    if (client.url === event.notification.data && 'focus' in client) {
                        return client.focus();
                    }
                }
                // Иначе открываем новое окно
                if (clients.openWindow) {
                    return clients.openWindow(event.notification.data || '/');
                }
            })
    );
});
