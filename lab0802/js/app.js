/**
 * Приложение «Список задач» (PWA)
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */

// ============ МОДЕЛЬ (Model) ============

const STORAGE_KEY = 'tasks_pwa';

/**
 * Класс для работы с задачами.
 * Хранит данные в localStorage.
 */
class TaskModel {
    constructor() {
        this.tasks = this.loadTasks();
        this.nextId = this.tasks.length > 0
            ? Math.max(...this.tasks.map(t => t.id)) + 1
            : 1;
    }

    /**
     * Загрузить задачи из localStorage.
     */
    loadTasks() {
        try {
            const data = localStorage.getItem(STORAGE_KEY);
            return data ? JSON.parse(data) : [];
        } catch {
            return [];
        }
    }

    /**
     * Сохранить задачи в localStorage.
     */
    saveTasks() {
        localStorage.setItem(STORAGE_KEY, JSON.stringify(this.tasks));
        window.dispatchEvent(new Event('tasksChanged'));
    }

    /**
     * Получить все задачи.
     */
    getAll() {
        return [...this.tasks];
    }

    /**
     * Добавить новую задачу.
     */
    add(title) {
        const task = {
            id: this.nextId++,
            title: title.trim(),
            completed: false,
            createdAt: Date.now()
        };
        this.tasks.push(task);
        this.saveTasks();
        return task;
    }

    /**
     * Переключить статус задачи.
     */
    toggle(id) {
        const task = this.tasks.find(t => t.id === id);
        if (task) {
            task.completed = !task.completed;
            this.saveTasks();
            return task;
        }
        return null;
    }

    /**
     * Удалить задачу.
     */
    delete(id) {
        this.tasks = this.tasks.filter(t => t.id !== id);
        this.saveTasks();
    }

    /**
     * Получить задачи по фильтру.
     */
    getFiltered(filter) {
        switch(filter) {
            case 'active': return this.tasks.filter(t => !t.completed);
            case 'completed': return this.tasks.filter(t => t.completed);
            default: return [...this.tasks];
        }
    }

    /**
     * Получить количество активных задач.
     */
    getActiveCount() {
        return this.tasks.filter(t => !t.completed).length;
    }
}

// ============ ПРЕДСТАВЛЕНИЕ (View) ============

class TaskView {
    constructor() {
        this.taskList = document.getElementById('taskList');
        this.taskInput = document.getElementById('taskInput');
        this.addButton = document.getElementById('addButton');
        this.taskCount = document.getElementById('taskCount');
        this.filterButtons = document.querySelectorAll('.filter-btn');
        this.onlineStatus = document.getElementById('onlineStatus');
    }

    /**
     * Отобразить список задач.
     */
    render(tasks, filter) {
        this.taskList.innerHTML = '';

        if (tasks.length === 0) {
            this.taskList.innerHTML = `
                <div style="text-align: center; padding: 40px 20px; color: #999;">
                    <div style="font-size: 48px; margin-bottom: 12px;">📭</div>
                    <p>Список задач пуст</p>
                    <p style="font-size: 14px; margin-top: 4px;">
                        ${filter === 'all' ? 'Добавьте новую задачу!' :
                          filter === 'active' ? 'Все задачи выполнены! 🎉' :
                          'Нет выполненных задач'}
                    </p>
                </div>
            `;
            return;
        }

        tasks.forEach(task => {
            const li = document.createElement('li');
            li.className = `task-item${task.completed ? ' completed' : ''}`;
            li.dataset.id = task.id;

            // Чекбокс
            const checkbox = document.createElement('div');
            checkbox.className = 'checkbox';
            checkbox.addEventListener('click', () => {
                this._onToggle(task.id);
            });

            // Название
            const title = document.createElement('span');
            title.className = 'task-title';
            title.textContent = task.title;

            // Кнопка удаления
            const deleteBtn = document.createElement('button');
            deleteBtn.className = 'task-delete';
            deleteBtn.textContent = '×';
            deleteBtn.addEventListener('click', () => {
                this._onDelete(task.id);
            });

            li.appendChild(checkbox);
            li.appendChild(title);
            li.appendChild(deleteBtn);
            this.taskList.appendChild(li);
        });
    }

    /**
     * Обновить счётчик задач.
     */
    updateCounter(count) {
        const text = count === 0 ? 'Нет задач' :
                     count === 1 ? '1 задача' :
                     count < 5 ? `${count} задачи` :
                     `${count} задач`;
        this.taskCount.textContent = text;
    }

    /**
     * Установить активный фильтр.
     */
    setActiveFilter(filter) {
        this.filterButtons.forEach(btn => {
            btn.classList.toggle('active', btn.dataset.filter === filter);
        });
    }

    /**
     * Получить текущий фильтр.
     */
    getCurrentFilter() {
        const active = document.querySelector('.filter-btn.active');
        return active ? active.dataset.filter : 'all';
    }

    /**
     * Обновить статус онлайн/офлайн.
     */
    setOnlineStatus(isOnline) {
        this.onlineStatus.textContent = isOnline ? '🟢 Онлайн' : '🔴 Офлайн';
        this.onlineStatus.style.color = isOnline ? 'green' : 'red';
    }

    /**
     * Обработчики событий.
     */
    onAdd(callback) {
        this.addButton.addEventListener('click', callback);
        this.taskInput.addEventListener('keydown', (e) => {
            if (e.key === 'Enter') callback();
        });
    }

    onToggle(callback) {
        this._onToggle = callback;
    }

    onDelete(callback) {
        this._onDelete = callback;
    }

    onFilter(callback) {
        this.filterButtons.forEach(btn => {
            btn.addEventListener('click', () => {
                this.filterButtons.forEach(b => b.classList.remove('active'));
                btn.classList.add('active');
                callback(btn.dataset.filter);
            });
        });
    }

    /**
     * Получить текст из поля ввода и очистить его.
     */
    getTaskInput() {
        const value = this.taskInput.value.trim();
        this.taskInput.value = '';
        this.taskInput.focus();
        return value;
    }

    /**
     * Показать уведомление (простой toast).
     */
    showToast(message) {
        const toast = document.getElementById('toast');
        toast.textContent = message;
        toast.hidden = false;
        clearTimeout(this.timer);
        this.timer = setTimeout(() => {
            toast.hidden = true;
        }, 2500);
        console.log(`[Toast] ${message}`);
    }
}

// ============ КОНТРОЛЛЕР (Controller / Presenter) ============

class TaskController {
    constructor() {
        this.model = new TaskModel();
        this.view = new TaskView();
        this.currentFilter = 'all';

        this.init();
    }

    init() {
        // Обработчики
        this.view.onAdd(() => this.addTask());
        this.view.onToggle((id) => this.toggleTask(id));
        this.view.onDelete((id) => this.deleteTask(id));
        this.view.onFilter((filter) => this.changeFilter(filter));

        // Статус сети
        this.view.setOnlineStatus(navigator.onLine);
        window.addEventListener('online', () => this.view.setOnlineStatus(true));
        window.addEventListener('offline', () => this.view.setOnlineStatus(false));

        // Регистрация Service Worker
        if (!window.Capacitor?.isNativePlatform()) {
            this.registerServiceWorker();
        }

        // Первоначальный рендеринг
        this.render();
    }

    /**
     * Добавить задачу.
     */
    addTask() {
        const title = this.view.getTaskInput();
        if (!title) {
            this.view.showToast('Введите название задачи');
            return;
        }

        this.model.add(title);
        this.render();
    }

    /**
     * Переключить статус задачи.
     */
    toggleTask(id) {
        this.model.toggle(id);
        this.render();
    }

    /**
     * Удалить задачу.
     */
    deleteTask(id) {
        const task = this.model.tasks.find(t => t.id === id);
        if (task && confirm(`Удалить задачу "${task.title}"?`)) {
            this.model.delete(id);
            this.render();
        }
    }

    /**
     * Изменить фильтр.
     */
    changeFilter(filter) {
        this.currentFilter = filter;
        this.view.setActiveFilter(filter);
        this.render();
    }

    /**
     * Обновить представление.
     */
    render() {
        const filtered = this.model.getFiltered(this.currentFilter);
        const activeCount = this.model.getActiveCount();

        this.view.render(filtered, this.currentFilter);
        this.view.updateCounter(activeCount);
    }

    /**
     * Зарегистрировать Service Worker.
     */
    registerServiceWorker() {
        if ('serviceWorker' in navigator) {
            navigator.serviceWorker
                .register('sw.js')
                .then(registration => {
                    console.log('Service Worker зарегистрирован:', registration.scope);

                    // Проверка обновлений
                    registration.addEventListener('updatefound', () => {
                        console.log('Новая версия Service Worker найдена');
                    });
                })
                .catch(error => {
                    console.error('Ошибка регистрации Service Worker:', error);
                });
        } else {
            console.log('Service Worker не поддерживается');
        }
    }
}

// ============ ЗАПУСК ============

document.addEventListener('DOMContentLoaded', () => {
    const app = new TaskController();

    // Экспорт для отладки
    window.app = app;
    if (window.Capacitor?.isNativePlatform()) {
        setupCamera(app.view);
    } else {
        setupPush(app.view);
        setupSync(app);
    }
});

// ============ Дополнительные задания (п. 3.3) ============

/** Получить подписку браузера и запросить проверочное уведомление. */
function setupPush(view) {
    const button = document.getElementById('pushButton');
    if (!('PushManager' in window) || !('serviceWorker' in navigator)) return;

    button.hidden = false;
    button.onclick = async () => {
        button.disabled = true;
        try {
            if (await Notification.requestPermission() !== 'granted') {
                view.showToast('Уведомления не разрешены');
                return;
            }
            const registration = await navigator.serviceWorker.ready;
            const key = await fetch('/api/key');
            if (!key.ok) throw new Error('Нет ключа сервера');

            const manager = registration.pushManager;
            const subscription = await manager.getSubscription() || await manager.subscribe({
                userVisibleOnly: true,
                applicationServerKey: await key.text()
            });
            const response = await fetch('/api/push', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(subscription)
            });
            if (!response.ok) throw new Error('Ошибка отправки');
            button.textContent = 'Повторить уведомление';
            view.showToast('Уведомление отправлено');
        } catch {
            view.showToast('Проверьте сервер и доступ к службе Push');
        } finally {
            button.disabled = false;
        }
    };
}

/** Открыть локальную очередь из одного последнего снимка списка. */
function openQueue() {
    return new Promise((resolve, reject) => {
        const request = indexedDB.open('tasks_pwa', 1);
        request.onupgradeneeded = () => request.result.createObjectStore('queue');
        request.onsuccess = () => resolve(request.result);
        request.onerror = () => reject(request.error);
    });
}

/** Загрузить список или отправить накопленные изменения после подключения. */
async function setupSync(app) {
    const status = document.getElementById('syncStatus');
    const db = await openQueue();
    const store = () => db.transaction('queue', 'readwrite').objectStore('queue');
    let syncing = false;
    let version = 0;

    function savePending() {
        version++;
        store().put(app.model.getAll(), 'pending');
        status.textContent = 'Изменения ожидают отправки';
        sync();
    }

    async function sync() {
        if (syncing || !navigator.onLine) return;
        syncing = true;
        const current = version;
        const request = store().get('pending');
        request.onsuccess = async () => {
            try {
                const pending = request.result;
                if (pending) {
                    const response = await fetch('/api/tasks', {
                        method: 'PUT',
                        headers: { 'Content-Type': 'application/json' },
                        body: JSON.stringify(pending)
                    });
                    if (!response.ok) throw new Error('Ошибка записи');
                    if (current === version) store().delete('pending');
                } else {
                    const response = await fetch('/api/tasks');
                    if (!response.ok) throw new Error('Ошибка чтения');
                    const tasks = await response.json();
                    if (current !== version) return;
                    if (tasks === null && app.model.tasks.length) {
                        savePending();
                        return;
                    }
                    if (tasks !== null) {
                        localStorage.setItem(STORAGE_KEY, JSON.stringify(tasks));
                        app.model = new TaskModel();
                        app.render();
                    }
                }
                status.textContent = 'Список синхронизирован';
            } catch {
                status.textContent = 'Сервер недоступен. Повторить ↻';
            } finally {
                syncing = false;
                if (current !== version) sync();
            }
        };
    }

    window.addEventListener('tasksChanged', savePending);
    window.addEventListener('online', sync);
    window.addEventListener('offline', () => {
        status.textContent = 'Данные на устройстве';
    });
    status.onclick = sync;
    sync();
}

/** Открыть камеру Android и показать сделанный снимок под списком. */
function setupCamera(view) {
    const button = document.getElementById('cameraButton');
    button.hidden = false;
    button.onclick = async () => {
        try {
            const result = await window.Capacitor.Plugins.Camera.getPhoto({
                source: 'CAMERA',
                resultType: 'uri',
                quality: 80
            });
            const photo = document.getElementById('photo');
            photo.src = result.webPath;
            photo.hidden = false;
        } catch {
            view.showToast('Снимок отменён или камера недоступна');
        }
    };
}
