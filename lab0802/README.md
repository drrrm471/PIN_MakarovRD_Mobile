# PWA To-Do List — прогрессивное веб-приложение

**Отчёт по лабораторной работе №8 «Гибридные технологии и Progressive Web Apps (PWA)»**

## Автор

**Макаров Роман Дмитриевич** — студент группы ПИН-б-о-24-1, курс 3.  
**Дисциплина:** Программирование мобильных устройств  
**Дата:** 13.12.2026

[Методичка](../other/tasks/0802_lab.md) · [Протокол проверки](REPORT.md) · [Сравнение с нативной ЛР №7](COMPARISON.md)

## Описание проекта

Список задач открывается в браузере как PWA и в Android как приложение Capacitor. В браузере после первой загрузки можно отключить сеть, открыть список повторно и добавить задачу. Когда связь восстановится, приложение передаст обновлённый список локальному серверу. В APK тот же интерфейс работает в WebView и позволяет сделать снимок камерой.

## Технологии

- HTML5 и CSS3 для разметки и адаптивных стилей.
- JavaScript (ES6+), localStorage и IndexedDB для списка и очереди отправки.
- Web App Manifest, Service Worker, Cache Storage и Push API для PWA.
- Node.js и web-push для локального сервера и отправки уведомлений.
- Capacitor 5.7.8, Camera 5.0.10 и Android WebView для гибридного приложения.

## Функциональность

| Действие | Где проверить |
|---|---|
| Ввести название и нажать «+» или Enter | Обе версии. Пустая строка вызывает сообщение |
| Нажать круг рядом с названием | Обе версии. Выполненная задача зачёркивается, счётчик активных уменьшается |
| Выбрать «Все», «Активные» или «Выполненные» | Обе версии. Меняется только видимая часть списка |
| Нажать «×» и подтвердить | Обе версии. Задача удаляется из хранилища |
| Установить через меню браузера, работать без сети, синхронизировать и получить Push | PWA в поддерживаемом браузере |
| Сделать и подтвердить снимок | APK на Android |

## Структура проекта

```text
lab0802/
├── index.html
├── css/
│   └── style.css
├── js/
│   └── app.js
├── manifest.json
├── sw.js
├── icons/
│   ├── icon-192.png
│   └── icon-512.png
├── capacitor.config.json
├── package.json
├── package-lock.json
├── build.js
├── server.js
├── android/
│   ├── app/src/main/
│   │   ├── AndroidManifest.xml
│   │   ├── java/com/example/pwa/todolist/MainActivity.java
│   │   └── res/
│   ├── gradle/wrapper/
│   ├── gradlew
│   ├── gradlew.bat
│   ├── build.gradle
│   ├── settings.gradle
│   └── variables.gradle
├── screenshots/
│   ├── 01-empty.png
│   ├── 02-list.png
│   ├── 03-completed.png
│   ├── 04-offline.png
│   ├── 05-sync.png
│   ├── 06-android.png
│   ├── 07-camera.png
│   ├── 08-photo.png
│   ├── 09-restart.png
│   └── 10-push.png
├── COMPARISON.md
├── REPORT.md
└── README.md
```

Дерево показывает основные файлы. Имя пакета npm осталось pwa-todolist из п. 4.1. Каталог android создан командой cap add android. npm создаёт node_modules, скрипт сборки создаёт www, сервер создаёт .data. Эти три каталога исключены из Git.

## 1. Цель работы

Изучить устройство PWA, реализовать офлайн-запуск и установку через манифест, собрать APK с помощью Capacitor и сопоставить результат с нативным приложением предыдущей работы (пп. 1, 2.1–2.3).

## 2. Задачи работы

По п. 3.2 требуется подготовить интерфейс и логику списка, подключить манифест и Service Worker, добавить платформу Android, собрать и проверить APK. Дополнительно по п. 3.3 требуется реализовать Push API, синхронизацию с сервером через IndexedDB, работу с камерой и отдельное сравнение с нативным приложением.

## 3. Ход выполнения работы

### 3.1. Интерфейс и модель данных (пп. 3.2, 4.2)

На странице index.html предусмотрены форма, счётчик, три фильтра, список и статус сети. CSS ограничивает ширину 500 пикселями и меняет отступы для мобильных экранов. Для отметки выполненной задачи используется класс completed.

В качестве примера рассмотрю ввод «Настроить манифест».

1. TaskView.onAdd реагирует на «+» или Enter и вызывает обработчик контроллера.
2. TaskController.addTask читает строку через getTaskInput. Если после trim она пуста, showToast показывает подсказку на 2,5 секунды.
3. TaskModel.add создаёт объект с id, title, completed и createdAt. Значение completed изначально равно false.
4. saveTasks преобразует массив в JSON и записывает его под ключом tasks_pwa. Событие tasksChanged сообщает об изменении очереди синхронизации.
5. Контроллер получает отфильтрованный массив и отдельно число всех активных задач. Представление заново строит строки и меняет счётчик. Поэтому при фильтре «Выполненные» можно увидеть одну строку и счётчик «2 задачи».
6. Нажатие на круг инвертирует completed. При удалении контроллер запрашивает подтверждение, модель оставляет элементы с другим id.

**Исправления готового кода п. 4.2.** В updateCounter заменил this.taskList.textContent на this.taskCount.textContent, иначе после отрисовки пропадали все строки. В обработчиках клика вызвал this._onToggle(task.id) и this._onDelete(task.id). Методы onToggle и onDelete нужны для регистрации этих функций, повторный вызов с числом заменял функцию идентификатором.

### 3.2. Установка и офлайн-режим (пп. 2.2, 4.2, 5.1)

В manifest.json указаны название, короткое имя, начальный адрес /, режим standalone, ориентация portrait, цвета и две иконки PNG размером 192 и 512 пикселей. Страница подключает манифест через link. Проверка установки в Edge не обнаружила ошибок.

При install обработчик открывает pwa-todolist-v1 и сохраняет семь адресов, включая / и /index.html. waitUntil удерживает событие до окончания операции. При activate удаляется старый кеш, а clients.claim передаёт открытые страницы под управление Service Worker.

В fetch используется stale-while-revalidate. Если ресурс уже есть, браузер сразу получает сохранённую копию, а параллельный запрос освежает её. При отсутствии копии выполняется запрос в сеть. Для навигации без сети предусмотрен возврат корневой страницы. Запросы /api/ исключены из кеширования, чтобы не возвращать устаревшие задачи.

### 3.3. Дополнительные задания (п. 3.3)

**1. Push API.** После нажатия кнопки браузер запрашивает разрешение и открытый VAPID-ключ. PushManager создаёт подписку. Сервер получает её, проверяет адрес службы доставки и передаёт сообщение через web-push. Событие push в sw.js показывает системное уведомление. При нажатии notificationclick переводит фокус в приложение или открывает его. Подписка не сохраняется на сервере для фоновых рассылок.

**2. IndexedDB.** В базе tasks_pwa хранится очередь queue с ключом pending. Каждое изменение заменяет ожидающий снимок всего списка. После восстановления связи sync отправляет PUT /api/tasks. После успешной записи снимок удаляется, если за время запроса список не успел измениться. Когда очередь пуста, GET получает список с сервера. При ошибке можно нажать строку повторной попытки. Реализация рассчитана на одного пользователя. При параллельной работе выигрывает последняя запись, автоматического объединения изменений нет.

**3. Камера.** В WebView доступен объект Capacitor. При нажатии на кнопку getPhoto открывает камеру Android. После подтверждения webPath передаётся элементу img. Снимок показывается до перезапуска, на сервер не отправляется.

**4. Сравнение.** В [отдельном файле](COMPARISON.md) сопоставлены PWA, APK и нативное приложение с Room из ЛР №7.

### 3.4. Сборка и проверка (пп. 3.2, 8.2)

В шаблоне capacitor.config.json корень проекта указан как webDir. Для сборки я указал www и добавил build.js. Скрипт копирует только клиентские файлы, исключая android, зависимости и секреты. Скрипт start запускает server.js, поскольку статический сервер из п. 5.2 не обрабатывает PUT и Push. Для камеры и уведомлений добавлены зависимости @capacitor/camera и web-push. В сгенерированном проекте выбран compileSdk 34, Gradle 8.0.2 bin и исправлен идентификатор пакета в примере инструментального теста.

На Pixel 6 с Android 17 APK запустился, камера вернула снимок, две задачи сохранились после перезапуска. В WebView ресурсы читаются из APK, поэтому там отключены регистрация Service Worker и обращения к серверу PWA. Сборка assembleDebug, стандартный модульный тест и lintDebug завершились успешно. Android Lint показал 0 ошибок и 18 предупреждений, в том числе о версиях библиотек и ресурсах шаблона. Инструментальный тест отдельно не запускался.

### 3.5. Результаты проверки

[Протокол и наблюдения по каждому сценарию](REPORT.md)

| Пустое поле | Сохранённые задачи |
|---|---|
| <img src="screenshots/01-empty.png" width="270" alt="Пустое поле"> | <img src="screenshots/02-list.png" width="270" alt="Сохранённые задачи"> |

| Выполненные задачи | Перезагрузка офлайн |
|---|---|
| <img src="screenshots/03-completed.png" width="270" alt="Выполненные задачи"> | <img src="screenshots/04-offline.png" width="270" alt="Перезагрузка офлайн"> |

| Синхронизация | Подтверждение отправки Push |
|---|---|
| <img src="screenshots/05-sync.png" width="270" alt="Синхронизация"> | <img src="screenshots/10-push.png" width="270" alt="Подтверждение отправки Push"> |

| Список в APK | Камера эмулятора |
|---|---|
| <img src="screenshots/06-android.png" width="270" alt="Список в APK"> | <img src="screenshots/07-camera.png" width="270" alt="Камера эмулятора"> |

| Снимок в WebView | Повторный запуск APK |
|---|---|
| <img src="screenshots/08-photo.png" width="270" alt="Снимок в WebView"> | <img src="screenshots/09-restart.png" width="270" alt="Повторный запуск APK"> |

### 3.6. Полные листинги

#### [index.html](index.html)

<details>
<summary>Показать листинг</summary>

```html
<!DOCTYPE html>
<!-- Список задач PWA. Макаров Р. Д. (ПИН-б-о-24-1), 2026-12-13. -->
<html lang="ru">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">

    <!-- Подключение манифеста -->
    <link rel="manifest" href="manifest.json">

    <!-- Иконки для различных устройств -->
    <link rel="icon" href="icons/icon-192.png" sizes="192x192">
    <link rel="apple-touch-icon" href="icons/icon-192.png">

    <!-- Заголовок -->
    <title>Список задач PWA</title>

    <!-- Стили -->
    <link rel="stylesheet" href="css/style.css">
</head>
<body>
    <div id="app">
        <!-- Шапка -->
        <header>
            <h1>📋 Список задач</h1>
            <span id="taskCount">0 задач</span>
        </header>

        <!-- Форма добавления задачи -->
        <div class="add-task">
            <input type="text" id="taskInput" placeholder="Новая задача..." />
            <button id="addButton">+</button>
        </div>

        <!-- Фильтры -->
        <div class="filters">
            <button class="filter-btn active" data-filter="all">Все</button>
            <button class="filter-btn" data-filter="active">Активные</button>
            <button class="filter-btn" data-filter="completed">Выполненные</button>
        </div>

        <!-- Список задач -->
        <ul id="taskList">
            <!-- Задачи будут добавляться сюда -->
        </ul>

        <!-- Дополнительные задания, п. 3.3 -->
        <button id="pushButton" hidden>Включить уведомления</button>
        <button id="cameraButton" hidden>Сделать фото</button>
        <img id="photo" alt="Фото с камеры" hidden>

        <!-- Офлайн-статус -->
        <div id="status">
            <span id="onlineStatus">🟢 Онлайн</span>
            <div id="syncStatus" role="status"></div>
        </div>
        <div id="toast" role="status" hidden></div>
    </div>

    <!-- JavaScript -->
    <script src="js/app.js"></script>
</body>
</html>
```

</details>

#### [css/style.css](css/style.css)

<details>
<summary>Показать листинг</summary>

```css
/* Стили списка задач PWA. Макаров Р. Д. (ПИН-б-о-24-1), 2026-12-13. */
* {
    margin: 0;
    padding: 0;
    box-sizing: border-box;
}

body {
    font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
    background-color: #f5f7fa;
    color: #333;
    padding: 16px;
    max-width: 500px;
    margin: 0 auto;
}

/* Шапка */
header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 16px 0;
    border-bottom: 2px solid #e1e5ea;
    margin-bottom: 20px;
}

header h1 {
    font-size: 24px;
    font-weight: 700;
}

#taskCount {
    font-size: 14px;
    color: #666;
    background: #eef2f7;
    padding: 4px 12px;
    border-radius: 20px;
}

/* Форма добавления */
.add-task {
    display: flex;
    gap: 8px;
    margin-bottom: 20px;
}

#taskInput {
    flex: 1;
    padding: 12px 16px;
    border: 2px solid #ddd;
    border-radius: 12px;
    font-size: 16px;
    outline: none;
    transition: border-color 0.3s;
}

#taskInput:focus {
    border-color: #4a90d9;
}

#addButton {
    width: 48px;
    height: 48px;
    background: #4a90d9;
    color: white;
    border: none;
    border-radius: 12px;
    font-size: 24px;
    cursor: pointer;
    transition: background 0.3s;
}

#addButton:hover {
    background: #357abd;
}

/* Фильтры */
.filters {
    display: flex;
    gap: 8px;
    margin-bottom: 16px;
}

.filter-btn {
    flex: 1;
    padding: 8px 12px;
    background: #eef2f7;
    border: none;
    border-radius: 20px;
    font-size: 14px;
    cursor: pointer;
    transition: all 0.3s;
}

.filter-btn.active {
    background: #4a90d9;
    color: white;
}

/* Список задач */
#taskList {
    list-style: none;
    padding: 0;
}

.task-item {
    display: flex;
    align-items: center;
    padding: 12px 16px;
    background: white;
    border-radius: 12px;
    margin-bottom: 8px;
    box-shadow: 0 2px 8px rgba(0,0,0,0.06);
    transition: opacity 0.3s, transform 0.3s;
}

.task-item.completed .task-title {
    text-decoration: line-through;
    color: #999;
}

.task-item .checkbox {
    width: 24px;
    height: 24px;
    border: 2px solid #ddd;
    border-radius: 50%;
    cursor: pointer;
    margin-right: 12px;
    flex-shrink: 0;
    transition: all 0.3s;
}

.task-item.completed .checkbox {
    background: #4a90d9;
    border-color: #4a90d9;
    position: relative;
}

.task-item.completed .checkbox::after {
    content: "✓";
    color: white;
    position: absolute;
    top: 50%;
    left: 50%;
    transform: translate(-50%, -50%);
    font-size: 14px;
}

.task-title {
    flex: 1;
    font-size: 16px;
    word-break: break-word;
}

.task-delete {
    background: none;
    border: none;
    color: #ccc;
    font-size: 20px;
    cursor: pointer;
    padding: 0 8px;
    transition: color 0.3s;
}

.task-delete:hover {
    color: #e74c3c;
}

/* Статус */
#status {
    margin-top: 20px;
    padding: 12px 16px;
    background: #eef2f7;
    border-radius: 12px;
    text-align: center;
    font-size: 14px;
    color: #666;
}

/* Анимация удаления */
.task-item.removing {
    opacity: 0;
    transform: translateX(50px);
}

/* Responsive */
@media (max-width: 480px) {
    body {
        padding: 12px;
    }
    header h1 {
        font-size: 20px;
    }
    #taskInput {
        font-size: 14px;
        padding: 10px 14px;
    }
}

/* Дополнительные действия и всплывающее сообщение */
#pushButton, #cameraButton {
    width: 100%;
    padding: 12px;
    color: #285d96;
    background: white;
    border: 1px solid #4a90d9;
    border-radius: 12px;
    font-size: 15px;
    cursor: pointer;
}

#photo {
    margin-top: 12px;
    width: 100%;
    border-radius: 12px;
}

#syncStatus:not(:empty) {
    margin-top: 6px;
}

#toast {
    position: fixed;
    bottom: 24px;
    left: 50%;
    transform: translateX(-50%);
    background: #333;
    color: white;
    padding: 12px 16px;
    border-radius: 12px;
    text-align: center;
}

@media (max-width: 360px) {
    .filter-btn {
        padding: 8px 4px;
        font-size: 13px;
    }
    #taskInput {
        min-width: 0;
    }
}
```

</details>

#### [js/app.js](js/app.js)

<details>
<summary>Показать листинг</summary>

```javascript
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
```

</details>

#### [manifest.json](manifest.json)

<details>
<summary>Показать листинг</summary>

```json
{
  "name": "Список задач PWA",
  "short_name": "Задачи PWA",
  "description": "Простое PWA-приложение для ведения списка задач",
  "start_url": "/",
  "display": "standalone",
  "background_color": "#f5f7fa",
  "theme_color": "#4a90d9",
  "orientation": "portrait",
  "icons": [
    {
      "src": "icons/icon-192.png",
      "sizes": "192x192",
      "type": "image/png",
      "purpose": "any maskable"
    },
    {
      "src": "icons/icon-512.png",
      "sizes": "512x512",
      "type": "image/png",
      "purpose": "any maskable"
    }
  ]
}
```

</details>

#### [sw.js](sw.js)

<details>
<summary>Показать листинг</summary>

```javascript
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
```

</details>

#### [server.js](server.js)

<details>
<summary>Показать листинг</summary>

```javascript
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
```

</details>

#### [build.js](build.js)

<details>
<summary>Показать листинг</summary>

```javascript
// Копирование только веб-ресурсов для Android WebView.
const fs = require('node:fs');

fs.mkdirSync('www', { recursive: true });
for (const file of ['index.html', 'css', 'js', 'manifest.json', 'sw.js', 'icons']) {
    fs.cpSync(file, 'www/' + file, { recursive: true });
}
```

</details>

#### [capacitor.config.json](capacitor.config.json)

<details>
<summary>Показать листинг</summary>

```json
{
  "appId": "com.example.pwa.todolist",
  "appName": "Список задач PWA",
  "webDir": "www",
  "bundledWebRuntime": false,
  "server": {
    "androidScheme": "https"
  },
  "android": {
    "allowMixedContent": true,
    "webContentsDebuggingEnabled": true
  },
  "plugins": {
    "SplashScreen": {
      "launchShowDuration": 2000,
      "backgroundColor": "#4a90d9",
      "androidSplashResourceName": "splash"
    }
  }
}
```

</details>

#### [package.json](package.json)

<details>
<summary>Показать листинг</summary>

```json
{
  "name": "pwa-todolist",
  "version": "1.0.0",
  "description": "PWA приложение «Список задач»",
  "scripts": {
    "build": "node build.js",
    "start": "node server.js",
    "capacitor-add-android": "npm run build && npx cap add android",
    "capacitor-build": "npm run build && npx cap copy android && npx cap sync android",
    "capacitor-open": "npx cap open android"
  },
  "dependencies": {
    "@capacitor/android": "^5.7.0",
    "@capacitor/core": "^5.7.0",
    "@capacitor/device": "^5.0.7",
    "@capacitor/camera": "^5.0.0",
    "web-push": "^3.6.7"
  },
  "devDependencies": {
    "@capacitor/cli": "^5.7.0"
  }
}
```

</details>

#### [android/app/src/main/java/com/example/pwa/todolist/MainActivity.java](android/app/src/main/java/com/example/pwa/todolist/MainActivity.java)

<details>
<summary>Показать листинг</summary>

```java
package com.example.pwa.todolist;

import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {}
```

</details>

## 4. Ответы на контрольные вопросы (п. 7)

#### 1. Что такое PWA и какие у него основные возможности?

Progressive Web App — веб-приложение с возможностью установки, офлайн-запуска и использования поддерживаемых браузером API. В нашей работе оно открывается по ссылке, сохраняет задачи и принимает уведомления (п. 2.1).

#### 2. Что такое Service Worker и для чего он нужен?

Service Worker — отдельный сценарий, запускаемый браузером по событиям. Он перехватывает запросы, управляет кешем и реагирует на Push. Прямого доступа к DOM у него нет. Регистрация выполняется из app.js, обработчики находятся в sw.js (пп. 2.2, 4.2).

#### 3. Как Service Worker позволяет работать в офлайн-режиме?

При первой загрузке с сетью install сохраняет файлы страницы в Cache Storage. Затем fetch находит их по адресу и возвращает даже при недоступном сервере. Сами задачи загружаются из localStorage, ожидающая отправка хранится в IndexedDB (пп. 4.2, 5.1).

#### 4. Что такое Web App Manifest и какие поля он содержит?

Это JSON-файл с параметрами запуска и отображения установленной PWA. В работе он содержит name, short_name, description, start_url, display, background_color, theme_color, orientation и icons. Например, standalone открывает приложение в отдельном окне (п. 4.2).

#### 5. Как установить PWA на устройство?

Открыть сайт в совместимом браузере по HTTPS либо на localhost, дождаться загрузки и выбрать установку в адресной строке или меню браузера. После подтверждения приложение можно открыть со значка. Для телефона localhost относится к самому телефону (пп. 2.1, 5.1).

#### 6. В чём отличие PWA от гибридного приложения?

PWA работает средствами браузера и устанавливается через него. Гибридное приложение собирается в пакет для конкретной платформы и запускает тот же веб-интерфейс в WebView. В ЛР №8 APK открывает камеру через плагин (п. 2.3).

#### 7. Что такое Capacitor и для чего он используется?

Capacitor добавляет нативный проект и связывает JavaScript с платформенными API. Команда cap add android создаёт оболочку, cap copy переносит веб-файлы, cap sync обновляет файлы и плагины, cap open открывает Android Studio. APK собирает Gradle (п. 8.2).

#### 8. Какие ограничения есть у PWA по сравнению с нативными приложениями?

Доступ к устройству зависит от разрешений, браузера и ОС. Возможности фоновой работы, уведомлений и интеграции с системой различаются. Для первого кеширования нужен доступ к сайту. В нативном проекте нужные Android API вызываются напрямую (п. 2.3).

#### 9. Как обновить Service Worker при изменении ресурсов?

Изменить sw.js, например заменить имя кеша на pwa-todolist-v2, обновить ASSETS и опубликовать новые ресурсы. Браузер обнаружит изменение при проверке. После успешного install новая версия активируется, старый кеш удалится. В шаблоне применяются skipWaiting и clients.claim (пп. 4.2, 5.1).

#### 10. Как проверить, что PWA работает офлайн?

Загрузить сайт онлайн, дождаться активного Service Worker, проверить Cache Storage в DevTools. Переключить сеть в Offline и выполнить обычную перезагрузку. Добавить задачу, снова перезагрузить, вернуть сеть и проверить список с сервера в другом профиле. Открытая без перезагрузки вкладка сама по себе не доказывает работу кеша (п. 5.1).


## 5. Выводы

Из одного набора HTML, CSS и JavaScript получены два варианта приложения. В PWA я проверил запуск без сети, передачу офлайн-изменений на сервер и доставку уведомления. В APK я проверил съёмку через плагин и сохранение задач после перезапуска. Для офлайн-работы браузеру понадобился кеш страницы, для Android оказалось достаточно ресурсов, включённых в APK.

## Использованные источники

- [Методические указания к ЛР №8, пп. 1–8](../other/tasks/0802_lab.md)
- [ЛР №7. Сетевой список задач](../lab0702/README.md)
