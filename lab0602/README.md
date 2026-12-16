# **Отчет по лабораторной работе №6. «Локальное хранилище данных. Room Persistence Library»**

## **Сведения о студенте**

**Дата:** 2026-12-13  
**Семестр:** 3 курс, 5 семестр  
**Группа:** ПИН-б-о-24-1  
**Дисциплина:** Программирование мобильных устройств  
**Студент:** Макаров Роман Дмитриевич

Приложение «Список задач» хранит дела в локальной базе Room. Название и категория задаются в диалоге. Задачи можно отмечать выполненными, редактировать, удалять, искать и сортировать.

[Исходники](app/src/main/java/com/example/todolist/)

### **Структура проекта**

```text
lab0602/
├── app/
│   ├── src/main/
│   │   ├── java/com/example/todolist/
│   │   │   ├── MainActivity.kt
│   │   │   ├── data/
│   │   │   │   ├── AppDatabase.kt
│   │   │   │   ├── Task.kt
│   │   │   │   ├── TaskDao.kt
│   │   │   │   └── TaskRepository.kt
│   │   │   ├── theme/
│   │   │   │   └── Theme.kt
│   │   │   ├── ui/
│   │   │   │   ├── AddTaskDialog.kt
│   │   │   │   ├── TaskListScreen.kt
│   │   │   │   └── components/
│   │   │   │       └── TaskItem.kt
│   │   │   └── viewmodel/
│   │   │       ├── TaskViewModel.kt
│   │   │       └── TaskViewModelFactory.kt
│   │   └── AndroidManifest.xml
│   └── build.gradle.kts
├── screenshots/
│   ├── empty.png
│   ├── create.png
│   ├── list.png
│   ├── edit.png
│   ├── alpha.png
│   ├── filter.png
│   └── restart.png
├── README.md
├── build.gradle.kts
└── settings.gradle.kts
```

### **1. ЦЕЛЬ РАБОТЫ**

1. Изучить библиотеку **Room** для работы с локальной базой данных SQLite.
2. Освоить создание **Entity**, **DAO** и **Database**.
3. Научиться использовать **корутины** для асинхронных запросов к БД.
4. Реализовать реактивное обновление UI через **Flow**.
5. Создать полноценное приложение «Список задач» (To-Do) с сохранением данных.

### **2. ЗАДАЧИ РАБОТЫ**

1. Подключить Room и создать схему версии 1.
2. Реализовать DAO и репозиторий с приостанавливаемыми операциями записи.
3. Подключить TaskViewModel через фабрику и получить StateFlow списка.
4. Отобразить загрузку, пустое состояние и карточки в LazyColumn.
5. Добавить создание через диалог, Checkbox и удаление свайпом влево.
6. Реализовать три сортировки, долгий клик для редактирования, категории с фильтром и поиск.

### **3. ХОД ВЫПОЛНЕНИЯ РАБОТЫ**

#### **3.1. Создание проекта и зависимости**

Проект lab0602 использует Kotlin, Compose и Material 3. Идентификатор приложения — com.example.todolist. Минимальный API 24, компиляция и целевой API 37. Сборка выполнена через Gradle Wrapper в Windows с JBR Android Studio. Проверка проведена на Android Emulator, модель Pixel 6.

По п. 4.2 зависимости объявлены в [app/build.gradle.kts](app/build.gradle.kts). Версии Compose согласованы через BOM 2024.09.00. Для ViewModel и Lifecycle указана версия 2.8.0.

**Совместимость сборки.** В п. 4.2 указана Room 2.6.1. Её процессор не прочитал метаданные Kotlin 2.2. В проекте все три зависимости Room имеют версию 2.7.2. Для обработки аннотаций через kapt используется плагин com.android.legacy-kapt.

```kotlin
dependencies {
    // Jetpack Compose
    implementation(platform("androidx.compose:compose-bom:2024.09.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")

    // ViewModel и Lifecycle
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.0")

    // Room
    implementation("androidx.room:room-runtime:2.7.2")
    kapt("androidx.room:room-compiler:2.7.2")
    implementation("androidx.room:room-ktx:2.7.2")

    // Kotlin Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")

    // Запуск Activity и предпросмотр
    implementation("androidx.activity:activity-compose:1.8.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
    implementation("androidx.compose.material:material-icons-core")
}
```

#### **3.2. Что было сделано и как проходят данные**

По п. 3.2 экран передаёт действия в TaskViewModel. Далее TaskRepository вызывает DAO, а Room публикует обновлённый список. По п. 3.3 добавлены сортировка по дате, названию и статусу, долгое нажатие для правки, категории и поиск.

#### **3.3. MainActivity.kt**

Метод onCreate вызывает setContent. Внутри темы Surface заполняет доступное пространство и отображает основной экран.

```kotlin
package com.example.todolist

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.todolist.ui.TaskListScreen
import com.example.todolist.theme.ToDoListTheme

/**
 * Главная Activity приложения.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @version 1.0
 * @since 2026-12-13
 */
class MainActivity : ComponentActivity() {

    /** Устанавливает интерфейс при создании Activity. */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ToDoListTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    TaskListScreen()
                }
            }
        }
    }
}
```

#### **3.4. Theme.kt**

Цветовая схема Material 3 передаётся дочерним компонентам через MaterialTheme. Изменение primary влияет на основные элементы управления.

```kotlin
package com.example.todolist.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Задаёт цвета элементов управления и фона для содержимого [content].
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
@Composable
fun ToDoListTheme(content: @Composable () -> Unit) {
    val colors = lightColorScheme(
        primary = Color(0xFF126955),
        primaryContainer = Color(0xFFD1F3E6),
        onPrimaryContainer = Color(0xFF064E40),
        background = Color(0xFFF7F9FD)
    )
    MaterialTheme(colorScheme = colors, content = content)
}
```

#### **3.5. Task.kt**

Каждая строка таблицы tasks содержит идентификатор, название, признак выполнения, время создания и категорию. Для фильтра и диалога доступны категории «Личное», «Учёба» и «Работа». В п. 5.1 требуется автогенерация id. За неё отвечает @PrimaryKey(autoGenerate = true).

```kotlin
package com.example.todolist.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entity, представляющий задачу в базе данных.
 *
 * @property id Уникальный идентификатор задачи (автогенерация).
 * @property title Название задачи.
 * @property isCompleted Статус выполнения задачи.
 * @property createdAt Дата создания (опционально).
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val title: String,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val category: String = "Личное"
) {
    companion object {
        /**
         * Доступные категории задач.
         *
         * @author Макаров Р. Д. (ПИН-б-о-24-1)
         * @since 2026-12-13
         */
        val categories = listOf("Личное", "Учёба", "Работа")
    }
}
```

#### **3.6. TaskDao.kt**

Аннотации @Insert, @Update и @Delete описывают операции записи. getAllTasks выдаёт Flow со списком по убыванию времени создания. getTasksByStatus отбирает строки по признаку выполнения.

```kotlin
package com.example.todolist.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * DAO (Data Access Object) для работы с задачами.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
@Dao
interface TaskDao {

    /**
     * Добавить новую задачу в базу данных.
     *
     * @param task Задача для добавления.
     * @return ID добавленной задачи.
     */
    @Insert
    suspend fun insert(task: Task): Long

    /**
     * Обновить существующую задачу.
     *
     * @param task Задача с обновлёнными данными.
     */
    @Update
    suspend fun update(task: Task)

    /**
     * Удалить задачу из базы данных.
     *
     * @param task Задача для удаления.
     */
    @Delete
    suspend fun delete(task: Task)

    /**
     * Получить все задачи в виде Flow (реактивное обновление).
     *
     * @return Поток списка всех задач, отсортированных по дате создания.
     */
    @Query("SELECT * FROM tasks ORDER BY createdAt DESC")
    fun getAllTasks(): Flow<List<Task>>

    /**
     * Получить задачи по статусу выполнения.
     *
     * @param isCompleted Статус выполнения.
     * @return Поток списка задач с указанным статусом.
     */
    @Query("SELECT * FROM tasks WHERE isCompleted = :isCompleted")
    fun getTasksByStatus(isCompleted: Boolean): Flow<List<Task>>
}
```

#### **3.7. AppDatabase.kt**

Версия схемы равна 1. getInstance использует applicationContext и повторно проверяет INSTANCE внутри synchronized. Доступ к DAO выполняется через taskDao(). По п. 4.2 файл базы называется task_database.

```kotlin
package com.example.todolist.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Класс базы данных приложения.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
@Database(
    entities = [Task::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    /** Предоставляет доступ к запросам задач. */
    abstract fun taskDao(): TaskDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * Получить экземпляр базы данных (синглтон).
         *
         * @param context Контекст приложения.
         * @return Экземпляр AppDatabase.
         */
        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE?.let { return it }
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "task_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
```

#### **3.8. TaskRepository.kt**

Репозиторий предоставляет операции из п. 4.2 и скрывает работу с DAO. Для изменения статуса создаётся копия задачи с противоположным значением isCompleted, после чего вызывается updateTask.

```kotlin
package com.example.todolist.data

import kotlinx.coroutines.flow.Flow

/**
 * Репозиторий для работы с задачами.
 * Инкапсулирует доступ к базе данных.
 *
 * @param taskDao DAO для работы с задачами.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
class TaskRepository(
    private val taskDao: TaskDao
) {

    /**
     * Получить все задачи.
     */
    fun getAllTasks(): Flow<List<Task>> = taskDao.getAllTasks()

    /**
     * Добавить новую задачу.
     */
    suspend fun insertTask(task: Task) {
        taskDao.insert(task)
    }

    /**
     * Обновить задачу.
     */
    suspend fun updateTask(task: Task) {
        taskDao.update(task)
    }

    /**
     * Удалить задачу.
     */
    suspend fun deleteTask(task: Task) {
        taskDao.delete(task)
    }

    /**
     * Изменить статус выполнения задачи.
     */
    suspend fun toggleTaskCompletion(task: Task) {
        val updatedTask = task.copy(isCompleted = !task.isCompleted)
        updateTask(updatedTask)
    }
}
```

#### **3.9. TaskViewModel.kt**

В init вызывается loadTasks. Корутина в viewModelScope подписывается на repository.getAllTasks(). После получения списка обновляется _tasks и снимается флаг загрузки. Добавление пропускает пустое название. Для редактирования используется copy с сохранением идентификатора.

```kotlin
package com.example.todolist.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.todolist.data.Task
import com.example.todolist.data.TaskRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel для экрана списка задач.
 *
 * @param repository Репозиторий для доступа к данным.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
class TaskViewModel(
    private val repository: TaskRepository
) : ViewModel() {

    private val _tasks = MutableStateFlow<List<Task>>(emptyList())
    val tasks: StateFlow<List<Task>> = _tasks.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private var observation: Job? = null

    init {
        loadTasks()
    }

    /**
     * Загрузить все задачи из базы данных.
     * Подписывается на Flow из репозитория.
     */
    fun loadTasks() {
        if (observation?.isActive == true) return

        _isLoading.value = true
        observation = viewModelScope.launch {
            repository.getAllTasks().collect { taskList ->
                _tasks.value = taskList
                _isLoading.value = false
            }
        }
    }

    /**
     * Добавить новую задачу.
     *
     * @param title Название задачи.
     */
    fun addTask(title: String, category: String = "Личное") {
        if (title.isBlank()) return

        viewModelScope.launch {
            val task = Task(title = title.trim(), category = category)
            repository.insertTask(task)
        }
    }

    /**
     * Удалить задачу.
     *
     * @param task Задача для удаления.
     */
    fun deleteTask(task: Task) {
        viewModelScope.launch {
            repository.deleteTask(task)
        }
    }

    /**
     * Переключить статус выполнения задачи.
     *
     * @param task Задача для изменения.
     */
    fun toggleTaskCompletion(task: Task) {
        viewModelScope.launch {
            repository.toggleTaskCompletion(task)
        }
    }

    /** Обновляет название и категорию выбранной задачи. */
    fun editTask(task: Task, title: String, category: String) {
        if (title.isBlank()) return

        viewModelScope.launch {
            val updatedTask = task.copy(title = title.trim(), category = category)
            repository.updateTask(updatedTask)
        }
    }
}
```

#### **3.10. TaskViewModelFactory.kt**

Фабрика передаёт готовый репозиторий в конструктор TaskViewModel. Проверка modelClass защищает от создания модели неподходящего типа. Класс приведён в п. 8.2, вызов из Compose — в п. 8.3.

```kotlin
package com.example.todolist.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.todolist.data.TaskRepository

/** Создаёт TaskViewModel и передаёт ей репозиторий задач. */
class TaskViewModelFactory(
    private val repository: TaskRepository
) : ViewModelProvider.Factory {
    /** Возвращает модель запрошенного класса. */
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TaskViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return TaskViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
```

#### **3.11. TaskItem.kt**

Карточка TaskItem следует шаблону ЛР 6. Checkbox переключает статус, выполненное название зачёркивается. Ниже показаны категория и дата. В том же файле SwipeTaskItem оборачивает карточку в SwipeToDismissBox. Долгое нажатие открывает редактор, свайп влево удаляет задачу.

```kotlin
package com.example.todolist.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.todolist.data.Task
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Компонент для отображения одной задачи в списке.
 *
 * @param task Задача для отображения.
 * @param onToggle Обработчик переключения статуса выполнения.
 * @param modifier Модификатор для настройки внешнего вида.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
@Composable
fun TaskItem(
    task: Task,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = task.isCompleted,
                onCheckedChange = { onToggle() }
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 8.dp)
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    textDecoration = if (task.isCompleted) {
                        TextDecoration.LineThrough
                    } else {
                        TextDecoration.None
                    }
                )
                val date = SimpleDateFormat(
                    "dd.MM.yyyy HH:mm",
                    Locale.getDefault()
                ).format(Date(task.createdAt))
                Text(
                    text = "${task.category} · $date",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

/**
 * Обрабатывает свайп влево и долгое нажатие на карточку.
 *
 * @param task Задача в списке.
 * @param onToggle Изменение отметки выполнения.
 * @param onEdit Открытие редактора.
 * @param onDelete Удаление после свайпа.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SwipeTaskItem(
    task: Task,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val state = rememberSwipeToDismissBoxState()

    LaunchedEffect(state.currentValue) {
        if (state.currentValue == SwipeToDismissBoxValue.EndToStart) {
            onDelete()
        }
    }

    SwipeToDismissBox(
        state = state,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(
                modifier = Modifier.fillMaxSize().padding(end = 16.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Text(text = "Удалить", color = MaterialTheme.colorScheme.error)
            }
        }
    ) {
        TaskItem(
            task = task,
            onToggle = onToggle,
            modifier = Modifier.combinedClickable(
                onClick = onToggle,
                onLongClick = onEdit
            )
        )
    }
}
```

#### **3.12. AddTaskDialog.kt**

Диалог из шаблона вынесен в AddTaskDialog по структуре п. 4.1 ЛР 6. При создании поле пустое, а при редактировании в него подставляется прежнее название. Кнопка подтверждения недоступна для пустой строки. Отмена закрывает диалог без записи.

```kotlin
package com.example.todolist.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.todolist.data.Task

/**
 * Диалог создания и редактирования задачи.
 *
 * @param task Текущая задача или null при создании.
 * @param onSave Передаёт название и категорию в модель экрана.
 * @param onDismiss Закрывает диалог без сохранения.
 */
@Composable
fun AddTaskDialog(
    task: Task?,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var newTaskTitle by rememberSaveable(task?.id) { mutableStateOf(task?.title.orEmpty()) }
    var category by rememberSaveable(task?.id) { mutableStateOf(task?.category ?: "Личное") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (task == null) "Новая задача" else "Изменить задачу") },
        text = {
            Column {
                OutlinedTextField(
                    value = newTaskTitle,
                    onValueChange = { newTaskTitle = it },
                    label = { Text("Название задачи") },
                    singleLine = true
                )
                Text(text = "Категория", modifier = Modifier.padding(top = 12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Task.categories.forEach { item ->
                        FilterChip(
                            selected = category == item,
                            onClick = { category = item },
                            label = { Text(item) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(newTaskTitle.trim(), category) },
                enabled = newTaskTitle.isNotBlank()
            ) {
                Text(if (task == null) "Добавить" else "Сохранить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        }
    )
}
```

#### **3.13. TaskListScreen.kt**

Экран читает tasks и isLoading через collectAsState. Scaffold содержит TopAppBar и FloatingActionButton со значком «+». Для поиска и сортировки filterTasks формирует отображаемый список. Выбор категории и порядка выполняется через ChoiceMenu. Ключ элемента LazyColumn — id. Переменная editId хранит идентификатор редактируемой строки.

```kotlin
package com.example.todolist.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.todolist.data.AppDatabase
import com.example.todolist.data.Task
import com.example.todolist.data.TaskRepository
import com.example.todolist.ui.components.SwipeTaskItem
import com.example.todolist.viewmodel.TaskViewModel
import com.example.todolist.viewmodel.TaskViewModelFactory

/**
 * Экран со списком задач.
 *
 * @param viewModel ViewModel для управления задачами.
 * @param modifier Модификатор для настройки внешнего вида.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskListScreen(
    viewModel: TaskViewModel = viewModel(
        factory = TaskViewModelFactory(
            TaskRepository(AppDatabase.getInstance(LocalContext.current).taskDao())
        )
    ),
    modifier: Modifier = Modifier
) {
    val tasks by viewModel.tasks.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    var showDialog by rememberSaveable { mutableStateOf(false) }
    var editId by rememberSaveable { mutableStateOf<Int?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("Все") }
    var order by rememberSaveable { mutableStateOf("По дате") }

    val visibleTasks = remember(tasks, query, category, order) {
        filterTasks(tasks, query, category, order)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Список задач") }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showDialog = true }
            ) {
                Icon(Icons.Default.Add, contentDescription = "Добавить задачу")
            }
        }
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Поиск по названию") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ChoiceMenu("Категория: $category", listOf("Все") + Task.categories) {
                    category = it
                }
                ChoiceMenu(order, listOf("По дате", "По алфавиту", "По статусу")) {
                    order = it
                }
            }

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize()) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
            } else if (tasks.isEmpty()) {
                Text(text = "Список задач пуст", modifier = Modifier.padding(16.dp))
            } else if (visibleTasks.isEmpty()) {
                Text(text = "Задачи не найдены", modifier = Modifier.padding(16.dp))
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 90.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(
                        items = visibleTasks,
                        key = { it.id }
                    ) { task ->
                        SwipeTaskItem(
                            task = task,
                            onEdit = { editId = task.id },
                            onDelete = { viewModel.deleteTask(task) },
                            onToggle = {
                                viewModel.toggleTaskCompletion(task)
                            }
                        )
                    }
                }
            }
        }

        // Диалог добавления и редактирования задачи
        val selected = tasks.find { it.id == editId }
        if (showDialog || selected != null) {
            AddTaskDialog(
                task = selected,
                onSave = { title, group ->
                    if (selected == null) {
                        viewModel.addTask(title, group)
                    } else {
                        viewModel.editTask(selected, title, group)
                    }
                    showDialog = false
                    editId = null
                },
                onDismiss = {
                    showDialog = false
                    editId = null
                }
            )
        }
    }
}

/** Отбирает задачи по категории и названию и применяет выбранный порядок. */
private fun filterTasks(
    tasks: List<Task>,
    query: String,
    category: String,
    order: String
): List<Task> {
    val filtered = tasks.filter { task ->
        (category == "Все" || task.category == category) &&
            task.title.contains(query.trim(), ignoreCase = true)
    }

    return when (order) {
        "По алфавиту" -> filtered.sortedBy { it.title.lowercase() }
        "По статусу" -> filtered.sortedBy { it.isCompleted }
        else -> filtered.sortedByDescending { it.createdAt }
    }
}

/**
 * Выпадающее меню для выбора категории или сортировки.
 *
 * @param label Надпись на кнопке.
 * @param options Варианты выбора.
 * @param onSelect Обработчик выбора пункта.
 */
@Composable
private fun ChoiceMenu(
    label: String,
    options: List<String>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        TextButton(onClick = { expanded = true }) {
            Text(label)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { item ->
                DropdownMenuItem(
                    text = { Text(item) },
                    onClick = {
                        onSelect(item)
                        expanded = false
                    }
                )
            }
        }
    }
}
```

#### **Проверка работы на эмуляторе Pixel 6**

| Действие | Результат |
|---|---|
| Добавлены Room, Android и Kotlin | Появились три строки |
| Долгое нажатие на Kotlin | Название изменено на Kotlin Flow, категория на «Работа» |
| Нажатие на флажок и сортировка по алфавиту | Видны Android, Kotlin Flow и Room. Название Kotlin Flow зачёркнуто |
| Категория «Учёба» и поиск room | На экране осталась Room |
| Очистка поиска, удаление Android свайпом и повторный запуск | В базе остались Kotlin Flow и Room. Статус и категория сохранились |

**Наблюдение.** После смены сортировки индекс карточки может измениться. По этой причине идентификатор id используется для редактирования и как ключ в LazyColumn.

#### **Скриншоты**

<img src="screenshots/empty.png" width="300" alt="Первое открытие пустой базы">

*Рисунок 1. Первое открытие пустой базы.*

<img src="screenshots/create.png" width="300" alt="Создание задачи Room в категории «Учёба»">

*Рисунок 2. Создание задачи Room в категории «Учёба».*

<img src="screenshots/list.png" width="300" alt="Три задачи по дате добавления">

*Рисунок 3. Три задачи по дате добавления.*

<img src="screenshots/edit.png" width="300" alt="Изменение названия и категории после долгого нажатия">

*Рисунок 4. Изменение названия и категории после долгого нажатия.*

<img src="screenshots/alpha.png" width="300" alt="Сортировка по алфавиту и отметка выполнения">

*Рисунок 5. Сортировка по алфавиту и отметка выполнения.*

<img src="screenshots/filter.png" width="300" alt="Поиск room в категории «Учёба»">

*Рисунок 6. Поиск room в категории «Учёба».*

<img src="screenshots/restart.png" width="300" alt="После удаления Android и перезапуска остались Kotlin Flow и Room">

*Рисунок 7. После удаления Android и перезапуска остались Kotlin Flow и Room.*

### **4. ОТВЕТЫ НА КОНТРОЛЬНЫЕ ВОПРОСЫ**

#### **1. Что такое Room и для чего он используется?**

Room предоставляет типизированный доступ к SQLite. В приложении данные хранятся в файле task_database, а компилятор Room проверяет соответствие запросов описанной схеме и создаёт реализацию DAO.

#### **2. Какие три основных компонента есть в Room?**

Entity описывает строку таблицы, DAO задаёт операции, а класс Database перечисляет сущности и выдаёт экземпляр DAO. Здесь роли выполняют Task, TaskDao и AppDatabase соответственно.

#### **3. Что такое Entity и как её создать?**

Аннотация @Entity(tableName = "tasks") связывает Task с таблицей. Свойства модели образуют столбцы, а @PrimaryKey(autoGenerate = true) поручает базе назначить идентификатор при добавлении записи с нулевым id.

#### **4. Что такое DAO и какие методы в нём бывают?**

Интерфейс TaskDao задаёт контракт доступа к данным. @Insert добавляет запись, @Update и @Delete используют первичный ключ, а @Query описывает собственный SQL. Например, смена статуса выполняется одним UPDATE.

#### **5. Как использовать корутины с Room?**

Методы записи объявлены suspend и вызываются из viewModelScope.launch. Для наблюдения используется Flow, поэтому изменения в таблице приводят к повторному получению актуальной выборки.

#### **6. В чём преимущество Flow перед LiveData?**

Операторы Flow позволяют преобразовать данные и объединять несколько источников. В приложении Flow сообщает о записях Room, а функция filterTasks учитывает поисковый запрос, категорию и сортировку. LiveData поддерживает наблюдение с учётом жизненного цикла Android.

#### **7. Как создать синглтон базы данных?**

getInstance сначала читает ссылку с @Volatile. Если экземпляра ещё нет, выполнение входит в synchronized и проверяет ссылку повторно. Для создания используется applicationContext, поэтому база не удерживает объект экрана.

#### **8. Что такое Repository и зачем он нужен?**

TaskRepository предоставляет операции над задачами. Экран передаёт событие модели представления, а детали SQL и доступ к DAO остаются в слое данных. Например, смена статуса передаёт в DAO идентификатор задачи.

#### **9. Как подписаться на изменения в БД из Compose?**

TaskViewModel получает Flow списка через репозиторий. При каждой публикации обновляется _tasks, доступный экрану через StateFlow. В TaskListScreen вызов collectAsState делает очередной результат доступным для чтения в композиции.

#### **10. Как обновить UI при изменении данных в БД?**

После изменения записи Room уведомляет наблюдателей запроса. После публикации в StateFlow экран заново применяет фильтры. LazyColumn использует id как ключ, поэтому при сортировке состояние элемента связано с нужной задачей.

### **5. ВЫВОДЫ**

Реализован полный цикл создания, просмотра, изменения и удаления задач. Сохранённые в SQLite сведения доступны после перезапуска приложения. Выбор категории и поисковая строка позволяют временно сократить выборку без удаления данных.

### **Использованные источники**

Методические указания к ЛР №6 «Локальное хранилище данных. Room Persistence Library», разделы 3–4 и критерии оценки.

[Room](https://developer.android.com/training/data-storage/room) · [Асинхронные запросы](https://developer.android.com/training/data-storage/room/async-queries) · [Flow в Android](https://developer.android.com/kotlin/flow)
