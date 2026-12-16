# **Отчет по лабораторной работе №7. «Асинхронность и работа с сетью. Retrofit»**

## **Сведения о студенте**

**Дата:** 2026-12-13  
**Семестр:** 3 курс, 5 семестр  
**Группа:** ПИН-б-о-24-1  
**Дисциплина:** Программирование мобильных устройств  
**Студент:** Макаров Роман Дмитриевич

Приложение «Список задач» расширяет ЛР №6. Оно загружает страницы JSONPlaceholder, показывает их из Room, позволяет работать без связи и отправляет операции добавления и удаления при последующей синхронизации.

[Исходники](app/src/main/java/com/example/todolist/)

### **Структура проекта**

```text
lab0702/
├── app/
│   ├── src/main/
│   │   ├── java/com/example/todolist/
│   │   │   ├── MainActivity.kt
│   │   │   ├── data/
│   │   │   │   ├── local/
│   │   │   │   │   ├── AppDatabase.kt
│   │   │   │   │   ├── Task.kt
│   │   │   │   │   └── TaskDao.kt
│   │   │   │   ├── remote/
│   │   │   │   │   ├── ApiService.kt
│   │   │   │   │   ├── RetrofitClient.kt
│   │   │   │   │   ├── RetryPolicy.kt
│   │   │   │   │   └── TaskDTO.kt
│   │   │   │   └── repository/
│   │   │   │       └── TaskRepository.kt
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
│   ├── first.png
│   ├── second.png
│   ├── cache.png
│   ├── error.png
│   ├── create.png
│   ├── offline.png
│   ├── added.png
│   └── third.png
├── network.log
├── README.md
├── build.gradle.kts
└── settings.gradle.kts
```

### **1. ЦЕЛЬ РАБОТЫ**

1. Изучить библиотеку **Retrofit** для выполнения HTTP-запросов.
2. Освоить сериализацию/десериализацию JSON с помощью **kotlinx.serialization**.
3. Научиться выполнять асинхронные сетевые запросы с использованием **корутин**.
4. Реализовать кеширование данных: комбинация сети и локальной БД (Room).
5. Создать приложение с загрузкой данных из удалённого API.

### **2. ЗАДАЧИ РАБОТЫ**

1. Подключить Retrofit, OkHttp, Gson и kotlinx.serialization и разрешения Android.
2. Описать формат ответа и методы GET, POST и DELETE.
3. Разделить слой данных на локальные модели, сетевые объекты и репозиторий.
4. Организовать постраничное чтение с кешированием, сроком актуальности и ручным обновлением.
5. Передавать состояние загрузки и ошибки через ViewModel, предложить повтор из Snackbar.
6. Сохранить функции ЛР №6 и проверить работу при отключении сети и возврате подключения.

### **3. ХОД ВЫПОЛНЕНИЯ РАБОТЫ**

#### **3.1. Создание проекта и зависимости**

Проект lab0702 использует Kotlin, Compose и Material 3. Идентификатор приложения — com.example.todolist.network. Минимальный API 24, компиляция и целевой API 37. Сборка выполнена через Gradle Wrapper в Windows с JBR Android Studio. Проверка проведена на Android Emulator, модель Pixel 6.

По п. 4.2 зависимости объявлены в [app/build.gradle.kts](app/build.gradle.kts). Версии Compose согласованы через BOM 2024.09.00. Для ViewModel и Lifecycle указана версия 2.8.0.

**Совместимость сборки.** В п. 4.2 указана Room 2.6.1. Её процессор не прочитал метаданные Kotlin 2.2. В проекте все три зависимости Room имеют версию 2.7.2. Для обработки аннотаций через kapt используется плагин com.android.legacy-kapt.

В п. 3.2 упоминается kotlinx.serialization, а в п. 4.2 показан Gson. Ответ сервера читает GsonConverterFactory. Для POST функция buildJsonObject из kotlinx.serialization.json формирует JSON без локального id. В [AndroidManifest.xml](app/src/main/AndroidManifest.xml) указаны INTERNET и ACCESS_NETWORK_STATE.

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

    // Retrofit
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")

    // OkHttp (для логов)
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")

    // Kotlin Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")

    // Запуск Activity и предпросмотр
    implementation("androidx.activity:activity-compose:1.8.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
    implementation("androidx.compose.material:material-icons-core")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.1")
}
```

#### **3.2. Что было сделано и как проходят данные**

По п. 3.2 источником данных для экрана остаётся Room. Retrofit получает данные и обновляет базу. По п. 3.3 реализованы страницы по 10 задач, синхронизация POST и DELETE, срок актуальности пять минут и повторные запросы при временных ошибках.

#### **3.3. MainActivity.kt**

В onCreate создаётся TaskRepository с DAO и ApiService. Внутри Surface вызывается viewModel с TaskViewModelFactory. Полученная модель передаётся в TaskListScreen по п. 4.2.

```kotlin
package com.example.todolist

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.todolist.data.local.AppDatabase
import com.example.todolist.data.remote.RetrofitClient
import com.example.todolist.data.repository.TaskRepository
import com.example.todolist.ui.TaskListScreen
import com.example.todolist.theme.ToDoListTheme
import com.example.todolist.viewmodel.TaskViewModel
import com.example.todolist.viewmodel.TaskViewModelFactory

/** Создаёт репозиторий и открывает список задач. */
class MainActivity : ComponentActivity() {

    /** Устанавливает интерфейс при создании Activity. */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val repository = TaskRepository(
            taskDao = AppDatabase.getInstance(this).taskDao(),
            apiService = RetrofitClient.apiService
        )

        setContent {
            ToDoListTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val viewModel: TaskViewModel = viewModel(
                        factory = TaskViewModelFactory(repository)
                    )
                    TaskListScreen(viewModel = viewModel)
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

Для записей сервера используются положительные id. При создании локальной задачи репозиторий выделяет свободный отрицательный id. remoteId хранит ответ сервера. Поля edited и deleted защищают локальные изменения, а page указывает номер страницы. CachedPage содержит время синхронизации и признак продолжения.

```kotlin
package com.example.todolist.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entity, представляющий задачу в базе данных.
 *
 * @property id Уникальный идентификатор задачи.
 * @property title Название задачи.
 * @property isCompleted Статус выполнения задачи.
 * @property userId Идентификатор пользователя (из API).
 * @property createdAt Дата создания.
 * @property isSynced Флаг синхронизации с сервером.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = false)
    val id: Int,
    val title: String,
    val isCompleted: Boolean = false,
    val userId: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = true,
    val category: String = "Личное",
    val remoteId: Int? = null,
    val edited: Boolean = false,
    val deleted: Boolean = false,
    val page: Int = 0
) {
    companion object {
        /**
         * Категории для диалога и фильтра.
         *
         * @author Макаров Р. Д. (ПИН-б-о-24-1)
         * @since 2026-12-13
         */
        val categories = listOf("Личное", "Учёба", "Работа")
    }
}

/**
 * Метаданные успешно загруженной страницы, включая время записи.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
@Entity(tableName = "pages")
data class CachedPage(
    @PrimaryKey val number: Int,
    val savedAt: Long,
    val hasMore: Boolean
)
```

#### **3.6. TaskDao.kt**

Запрос getAllTasks отбирает строки с deleted = 0. Метод savePage выполняется в транзакции. Он заменяет только неизменённые строки одной страницы и обновляет её метаданные. pending возвращает ещё не отправленные изменения.

```kotlin
package com.example.todolist.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** Запросы к задачам и метаданным страниц. */
@Dao
interface TaskDao {

    /** Записывает одну задачу. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: Task): Long

    /** Записывает полученные задачи. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tasks: List<Task>)

    /** Обновляет запись по идентификатору. */
    @Update
    suspend fun update(task: Task)

    /** Удаляет локальную запись. */
    @Delete
    suspend fun delete(task: Task)

    /** Очищает таблицу задач. */
    @Query("DELETE FROM tasks")
    suspend fun deleteAll()

    /** Наблюдает за списком без удалённых задач. */
    @Query("SELECT * FROM tasks WHERE deleted = 0 ORDER BY createdAt DESC")
    fun getAllTasks(): Flow<List<Task>>

    /** Отбирает видимые задачи по статусу. */
    @Query("SELECT * FROM tasks WHERE deleted = 0 AND isCompleted = :isCompleted")
    fun getTasksByStatus(isCompleted: Boolean): Flow<List<Task>>

    /** Читает сведения о последней открытой странице. */
    @Query("SELECT * FROM pages ORDER BY number DESC LIMIT 1")
    fun lastPage(): Flow<CachedPage?>

    /** Возвращает загруженные страницы по порядку. */
    @Query("SELECT * FROM pages ORDER BY number")
    suspend fun pages(): List<CachedPage>

    /** Сохраняет время успешной загрузки. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun mark(page: CachedPage)

    /** Находит свободный отрицательный идентификатор. */
    @Query("SELECT MIN(COALESCE(MIN(id), 0), 0) - 1 FROM tasks")
    suspend fun nextId(): Int

    /** Возвращает очередь локальных изменений. */
    @Query("SELECT * FROM tasks WHERE isSynced = 0 ORDER BY createdAt")
    suspend fun pending(): List<Task>

    /** Читает актуальное состояние перед записью. */
    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun find(id: Int): Task?

    /** Удаляет только неизменённые записи одной страницы. */
    @Query("DELETE FROM tasks WHERE page = :number AND edited = 0 AND deleted = 0")
    suspend fun clearPage(number: Int)

    /** Отмечает успешную отправку операции. */
    @Query("UPDATE tasks SET isSynced = 1, remoteId = :remoteId WHERE id = :id")
    suspend fun confirm(id: Int, remoteId: Int)

    /** Обновляет кеш и время страницы одной транзакцией, сохраняя локальные правки. */
    @Transaction
    suspend fun savePage(tasks: List<Task>, page: CachedPage) {
        clearPage(page.number)
        val incoming = tasks.filter { task ->
            val old = find(task.id)
            old?.edited != true && old?.deleted != true
        }
        insertAll(incoming)
        mark(page)
    }
}
```

#### **3.7. AppDatabase.kt**

Схема версии 1 включает таблицы tasks и pages. Состояние очереди и время обновления страниц хранятся в файле tasks.db.

```kotlin
package com.example.todolist.data.local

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
    entities = [Task::class, CachedPage::class],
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
                    "tasks.db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
```

#### **3.8. TaskDTO.kt**

TaskDTO повторяет поля JSONPlaceholder. DTO содержит completed, а в таблице Room это поле называется isCompleted. Временный идентификатор локальной записи не передаётся в теле POST.

```kotlin
package com.example.todolist.data.remote

import kotlinx.serialization.Serializable

/**
 * DTO (Data Transfer Object) для задач из удалённого API.
 *
 * @property id Идентификатор задачи.
 * @property userId Идентификатор пользователя.
 * @property title Название задачи.
 * @property completed Статус выполнения.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
@Serializable
data class TaskDTO(
    val id: Int,
    val userId: Int,
    val title: String,
    val completed: Boolean
)
```

#### **3.9. ApiService.kt**

В интерфейсе оставлен getTasks() из п. 4.2. Для постраничной загрузки используется getPage с параметрами _page и _limit. Методы addTask и deleteTask выполняют POST и DELETE.

```kotlin
package com.example.todolist.data.remote

import okhttp3.RequestBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Интерфейс для взаимодействия с удалённым API.
 * Retrofit автоматически генерирует реализацию.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
interface ApiService {

    /**
     * Получить список всех задач.
     *
     * @return Список задач в формате TaskDTO.
     */
    @GET("todos")
    suspend fun getTasks(): List<TaskDTO>

    /** Загружает одну страницу для дополнительного задания. */
    @GET("todos")
    suspend fun getPage(
        @Query("_page") page: Int,
        @Query("_limit") limit: Int
    ): List<TaskDTO>

    /** Отправляет JSON с новой задачей. */
    @POST("todos")
    suspend fun addTask(@Body task: RequestBody): TaskDTO

    /** Удаляет запись по серверному идентификатору. */
    @DELETE("todos/{id}")
    suspend fun deleteTask(@Path("id") id: Int)
}
```

#### **3.10. RetrofitClient.kt**

Адрес сервера задаёт BASE_URL. OkHttp использует тайм-ауты соединения и чтения по 30 секунд. Уровень BODY из учебного шаблона записывает в Logcat и тело запроса. Для демонстрации использованы тестовые данные.

```kotlin
package com.example.todolist.data.remote

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Клиент Retrofit для выполнения сетевых запросов.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
object RetrofitClient {

    private const val BASE_URL = "https://jsonplaceholder.typicode.com/"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor(
                HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BODY
                }
            )
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    val apiService: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}
```

#### **3.11. RetryPolicy.kt**

При временной ошибке транспорта, коде 408, 429 или 5xx запрос повторяется с паузами 500 и 1000 мс. Всего возможно три попытки. В реальном сервисе для повторов POST нужно учитывать риск дублирования записи.

```kotlin
package com.example.todolist.data.remote

import java.io.IOException
import kotlinx.coroutines.delay
import retrofit2.HttpException

/**
 * До трёх попыток с паузами 500 и 1000 мс при временных ошибках.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
object RetryPolicy {
    /**
     * Повторяет [request] при сбое транспорта, HTTP 408, 429 или 5xx.
     *
     * @author Макаров Р. Д. (ПИН-б-о-24-1)
     * @since 2026-12-13
     */
    suspend fun <T> execute(request: suspend () -> T): T {
        var pause = 500L
        repeat(2) {
            try {
                return request()
            } catch (e: HttpException) {
                if (e.code() !in 500..599 && e.code() !in listOf(408, 429)) throw e
            } catch (_: IOException) {
                // Повтор возможен после восстановления связи.
            }
            delay(pause)
            pause *= 2
        }
        return request()
    }
}
```

#### **3.12. TaskRepository.kt**

Метод fetchTasksFromNetwork получает страницу, преобразует DTO в Task и сохраняет результаты в Room. При ошибке возвращается null, прежние строки остаются доступными. refreshPages проверяет возраст каждой страницы. Для ручного обновления возраст игнорируется. Mutex не допускает параллельной отправки одних и тех же изменений. Для задачи с сервера после удаления остаётся скрытая отметка, чтобы тестовый API не вернул её при следующей загрузке.

```kotlin
package com.example.todolist.data.repository

import com.example.todolist.data.local.CachedPage
import com.example.todolist.data.local.Task
import com.example.todolist.data.local.TaskDao
import com.example.todolist.data.remote.ApiService
import com.example.todolist.data.remote.RetryPolicy
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException

/**
 * Репозиторий для работы с задачами.
 * Объединяет локальные (Room) и удалённые (API) источники данных.
 *
 * @param taskDao DAO для работы с локальной БД.
 * @param apiService Сервис для работы с удалённым API.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
class TaskRepository(
    private val taskDao: TaskDao,
    private val apiService: ApiService
) {

    private val sending = Mutex()

    companion object {
        const val TTL = 5 * 60 * 1000L
        private const val LIMIT = 10
    }

    /** Номер страницы и признак продолжения списка. */
    fun lastPage(): Flow<CachedPage?> = taskDao.lastPage()

    /**
     * Получить все задачи (из локального кеша).
     * Подписывается на Flow из Room.
     */
    fun getAllTasks(): Flow<List<Task>> = taskDao.getAllTasks()

    /**
     * Загрузить задачи из сети и сохранить в кеш.
     *
     * @return Список задач или null при ошибке.
     */
    suspend fun fetchTasksFromNetwork(page: Int = 1): List<Task>? {
        return try {
            // 1. Загрузить данные из API
            val taskDTOs = RetryPolicy.execute {
                apiService.getPage(page, LIMIT)
            }
            val now = System.currentTimeMillis()

            // 2. Преобразовать DTO в Entity
            val tasks = taskDTOs.map { dto ->
                Task(
                    id = dto.id,
                    title = dto.title,
                    isCompleted = dto.completed,
                    userId = dto.userId,
                    isSynced = true,
                    remoteId = dto.id,
                    page = page,
                    createdAt = now
                )
            }

            // 3. Сохранить в базу данных
            val metadata = CachedPage(page, now, tasks.size == LIMIT)
            taskDao.savePage(tasks, metadata)

            tasks
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            // Ошибка сети
            null
        } catch (e: Exception) {
            // Другие ошибки
            null
        }
    }

    /**
     * Добавить новую задачу (локально).
     */
    suspend fun insertTask(task: Task) {
        sending.withLock {
            taskDao.insert(task.copy(id = taskDao.nextId()))
        }
    }

    /**
     * Обновить задачу.
     */
    suspend fun updateTask(task: Task) {
        sending.withLock {
            val current = taskDao.find(task.id) ?: return
            val updated = current.copy(
                title = task.title,
                category = task.category,
                isCompleted = task.isCompleted,
                edited = true
            )
            taskDao.update(updated)
        }
    }

    /**
     * Удалить задачу.
     */
    suspend fun deleteTask(task: Task) {
        sending.withLock {
            val current = taskDao.find(task.id) ?: return
            if (current.remoteId == null) {
                taskDao.delete(current)
            } else {
                taskDao.update(current.copy(deleted = true, isSynced = false))
            }
        }
    }

    /**
     * Переключить статус выполнения задачи.
     */
    suspend fun toggleTaskCompletion(task: Task) {
        val updatedTask = task.copy(isCompleted = !task.isCompleted)
        updateTask(updatedTask)
    }

    /** При ручном обновлении проверяет все страницы, иначе только устаревшие. */
    suspend fun refreshPages(force: Boolean): Boolean {
        val pages = taskDao.pages()
        if (pages.isEmpty()) return fetchTasksFromNetwork() != null

        for (page in pages) {
            val age = System.currentTimeMillis() - page.savedAt
            if (force || age !in 0L until TTL) {
                if (fetchTasksFromNetwork(page.number) == null) return false
            }
        }
        return true
    }

    /** Повторяет незавершённые отправки при появлении связи. */
    suspend fun syncPending() {
        sending.withLock {
            for (task in taskDao.pending()) {
                if (task.deleted) {
                    sendDelete(task)
                } else {
                    sendNewTask(task)
                }
            }
        }
    }

    /** Формирует тело POST с помощью kotlinx.serialization. */
    private suspend fun sendNewTask(task: Task) {
        val json = buildJsonObject {
            put("title", task.title)
            put("completed", task.isCompleted)
            put("userId", task.userId)
        }
        val body = json.toString().toRequestBody("application/json".toMediaType())
        val response = RetryPolicy.execute { apiService.addTask(body) }
        require(response.id > 0)
        taskDao.confirm(task.id, response.id)
    }

    /** Для тестового API сохраняет отметку удаления серверной записи. */
    private suspend fun sendDelete(task: Task) {
        val id = requireNotNull(task.remoteId)
        try {
            RetryPolicy.execute { apiService.deleteTask(id) }
        } catch (e: HttpException) {
            if (e.code() != 404) throw e
        }
        if (task.id < 0) {
            taskDao.delete(task)
        } else {
            taskDao.confirm(task.id, id)
        }
    }
}
```

#### **3.13. TaskViewModel.kt**

Подписка на Room и запрос сети выполняются в отдельных корутинах viewModelScope. loadTasks проверяет кеш при запуске и затем через интервалы в пять минут, пока существует модель. refresh принудительно обновляет открытые страницы. nextPage запрашивает следующую. При ошибке меняется errorMessage, а очередь неподтверждённых операций сохраняется.

```kotlin
package com.example.todolist.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.todolist.data.local.Task
import com.example.todolist.data.repository.TaskRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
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

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    val lastPage = repository.lastPage().stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init {
        // Подписываемся на изменения в БД
        viewModelScope.launch {
            repository.getAllTasks().collect { taskList ->
                _tasks.value = taskList
            }
        }

        // Загружаем начальные данные
        loadTasks()
        viewModelScope.launch {
            while (isActive) {
                delay(TaskRepository.TTL)
                loadTasks()
            }
        }
    }

    /**
     * Загрузить задачи.
     * Сначала показывает кеш, затем обновляет из сети.
     */
    fun loadTasks() {
        if (_isLoading.value || _isRefreshing.value) return
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            try {
                // 1. Сначала пробуем загрузить из кеша (уже подписаны через Flow)
                // 2. Затем обновляем из сети
                refreshFromNetwork()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorMessage.value = "Ошибка загрузки данных: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * Обновить данные из сети.
     */
    private suspend fun refreshFromNetwork() {
        val success = repository.refreshPages(force = _isRefreshing.value)
        if (!success) {
            _errorMessage.value = "Не удалось загрузить данные из сети"
        } else {
            _errorMessage.value = null
            syncChanges()
        }
    }

    /**
     * Принудительное обновление (свайп вниз).
     */
    fun refresh() {
        if (_isLoading.value || _isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            _errorMessage.value = null

            try {
                refreshFromNetwork()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorMessage.value = "Ошибка обновления: ${e.message}"
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    /**
     * Добавить новую задачу.
     */
    fun addTask(title: String, category: String = "Личное") {
        if (title.isBlank()) return

        viewModelScope.launch {
            val task = Task(
                id = 0,
                title = title.trim(),
                category = category,
                userId = 1,
                isSynced = false
            )
            repository.insertTask(task)
            syncChanges()
        }
    }

    /**
     * Удалить задачу.
     */
    fun deleteTask(task: Task) {
        viewModelScope.launch {
            repository.deleteTask(task)
            syncChanges()
        }
    }

    /**
     * Переключить статус выполнения задачи.
     */
    fun toggleTaskCompletion(task: Task) {
        viewModelScope.launch {
            repository.toggleTaskCompletion(task)
        }
    }

    /**
     * Сбросить сообщение об ошибке.
     */
    fun clearError() {
        _errorMessage.value = null
    }

    /** Загружает следующую страницу только после завершения предыдущей. */
    fun nextPage() {
        val page = lastPage.value ?: return
        if (!page.hasMore || _isRefreshing.value || _isLoading.value) return

        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                if (repository.fetchTasksFromNetwork(page.number + 1) == null) {
                    _errorMessage.value = "Не удалось загрузить следующую страницу"
                }
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    /** Сообщает пользователю о локально сохранённых изменениях. */
    private suspend fun syncChanges() {
        try {
            repository.syncPending()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _errorMessage.value = "Не удалось отправить изменения. Они сохранены на устройстве."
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

#### **3.14. TaskViewModelFactory.kt**

По п. 4.2 фабрика создаёт TaskViewModel с переданным репозиторием. При неизвестном классе выбрасывается исключение.

```kotlin
package com.example.todolist.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.todolist.data.repository.TaskRepository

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

#### **3.15. TaskItem.kt**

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
import com.example.todolist.data.local.Task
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
                    text = "${task.category} · $date" + if (task.isSynced) "" else " · В очереди",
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

#### **3.16. AddTaskDialog.kt**

Диалог из шаблона вынесен в AddTaskDialog по структуре п. 4.1 ЛР 6. При создании поле пустое, а при редактировании в него подставляется прежнее название. Кнопка подтверждения недоступна для пустой строки. Отмена закрывает диалог без записи.

```kotlin
package com.example.todolist.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.todolist.data.local.Task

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

#### **3.17. TaskListScreen.kt**

Экран читает tasks и isLoading через collectAsState. Scaffold содержит TopAppBar и FloatingActionButton со значком «+». Для поиска и сортировки filterTasks формирует отображаемый список. Выбор категории и порядка выполняется через ChoiceMenu. Ключ элемента LazyColumn — id. Переменная editId хранит идентификатор редактируемой строки. Дополнительно наблюдаются isRefreshing, errorMessage и последняя страница. Индикатор не перекрывает уже загруженные записи. Snackbar предлагает повторить обновление. Кнопка со стрелкой обновляет список, «Загрузить ещё» запрашивает следующую страницу.

```kotlin
package com.example.todolist.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.todolist.data.local.Task
import com.example.todolist.ui.components.SwipeTaskItem
import com.example.todolist.viewmodel.TaskViewModel

/**
 * Показывает задачи из кеша и состояние сетевых запросов.
 *
 * @param viewModel Модель экрана задач.
 * @param modifier Модификатор для настройки внешнего вида.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskListScreen(
    viewModel: TaskViewModel,
    modifier: Modifier = Modifier
) {
    val tasks by viewModel.tasks.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    var showDialog by rememberSaveable { mutableStateOf(false) }
    var editId by rememberSaveable { mutableStateOf<Int?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("Все") }
    var order by rememberSaveable { mutableStateOf("По дате") }

    val visibleTasks = remember(tasks, query, category, order) {
        filterTasks(tasks, query, category, order)
    }

    val page by viewModel.lastPage.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    // Обработка ошибок
    if (errorMessage != null) {
        LaunchedEffect(errorMessage) {
            val result = snackbarHostState.showSnackbar(
                message = errorMessage.orEmpty(),
                actionLabel = "Повторить",
                duration = SnackbarDuration.Long
            )
            viewModel.clearError()
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.refresh()
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Список задач") },
                actions = {
                    if (isRefreshing) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    }
                    IconButton(onClick = { viewModel.refresh() }) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = "Обновить"
                        )
                    }
                }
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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Задач: ${visibleTasks.size}")
                if (page?.hasMore == true) {
                    TextButton(
                        onClick = { viewModel.nextPage() },
                        enabled = !isRefreshing
                    ) {
                        Text("Загрузить ещё")
                    }
                }
            }
            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    isLoading && tasks.isEmpty() -> {
                        CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                    tasks.isEmpty() -> {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Список задач пуст")
                            Button(
                                onClick = { viewModel.refresh() },
                                modifier = Modifier.padding(top = 16.dp)
                            ) {
                                Text("Загрузить из сети")
                            }
                        }
                    }
                    visibleTasks.isEmpty() -> {
                        Text("Задачи не найдены", modifier = Modifier.align(Alignment.Center))
                    }
                    else -> {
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
| GET первой и второй страниц | Ответы 200, получено 10 и затем 20 задач |
| Отключение Wi-Fi и мобильных данных, повторный запуск | Отображаются 20 задач из Room |
| Ручное обновление без сети | После трёх попыток появился Snackbar, сохранённый список остался доступен |
| Добавление Retrofit POST без сети | В списке 21 запись, у новой задачи есть отметка очереди |
| Восстановление связи и нажатие кнопки обновления | Сервер вернул 201 на POST. Задача найдена поиском без отметки очереди |
| Удаление задачи и загрузка следующей страницы | DELETE /todos/201 вернул 200. После GET третьей страницы доступно 30 задач |

[Журнал запросов и ответов](network.log) содержит методы, адреса, коды и сетевые ошибки. В журнал не включены тела сообщений. При запуске после истечения пяти минут приложение запросило страницы 1–3 и получило три ответа 200 (15:52:32–15:52:34 в журнале). При немедленном повторном запуске новых GET-запросов не было.

**Ограничение демонстрации.** JSONPlaceholder имитирует операции записи и удаления. Ответ 201 подтверждает приём запроса, но запись на тестовом сервере не сохраняется навсегда. После восстановления связи отправка запускается при обновлении или очередной проверке кеша.

#### **Скриншоты**

<img src="screenshots/first.png" width="300" alt="Первая страница из десяти задач">

*Рисунок 1. Первая страница из десяти задач.*

<img src="screenshots/second.png" width="300" alt="Две загруженные страницы, всего 20 задач">

*Рисунок 2. Две загруженные страницы, всего 20 задач.*

<img src="screenshots/cache.png" width="300" alt="Повторный запуск без сети с 20 записями из Room">

*Рисунок 3. Повторный запуск без сети с 20 записями из Room.*

<img src="screenshots/error.png" width="300" alt="Ошибка ручного обновления и кнопка «Повторить»">

*Рисунок 4. Ошибка ручного обновления и кнопка «Повторить».*

<img src="screenshots/create.png" width="300" alt="Ввод задачи Retrofit POST">

*Рисунок 5. Ввод задачи Retrofit POST.*

<img src="screenshots/offline.png" width="300" alt="Задача в очереди до восстановления связи">

*Рисунок 6. Задача в очереди до восстановления связи.*

<img src="screenshots/added.png" width="300" alt="После успешной отправки отметка очереди исчезла. Выполнен поиск по слову Retrofit">

*Рисунок 7. После успешной отправки отметка очереди исчезла. Выполнен поиск по слову Retrofit.*

<img src="screenshots/third.png" width="300" alt="После удаления локальной задачи и загрузки третьей страницы доступны 30 задач">

*Рисунок 8. После удаления локальной задачи и загрузки третьей страницы доступны 30 задач.*

### **4. ОТВЕТЫ НА КОНТРОЛЬНЫЕ ВОПРОСЫ**

#### **1. Что такое Retrofit и для чего он используется?**

Retrofit строит реализацию Kotlin-интерфейса по аннотациям HTTP. В приложении он формирует запросы к JSONPlaceholder и передаёт ответ конвертеру JSON.

#### **2. Как создать интерфейс API в Retrofit?**

В ApiService объявляется suspend-метод. Аннотация @GET задаёт путь todos, а два параметра @Query соответствуют номеру страницы и лимиту. Retrofit.create возвращает реализацию этого интерфейса.

#### **3. Что такое DTO и зачем он нужен?**

DTO описывает поля передачи данных. Пример — completed в ответе сервера. В локальной модели этому значению соответствует isCompleted. Отметки синхронизации и категория принадлежат локальной базе.

#### **4. Как выполнить асинхронный сетевой запрос с корутинами?**

ViewModel запускает корутину через viewModelScope.launch. Репозиторий вызывает приостанавливаемый метод Retrofit. Пока запрос выполняется, основной поток обрабатывает ввод и отрисовку.

#### **5. Как обработать ошибки сети в Retrofit?**

Сбой транспорта приводит к IOException, ответ с ошибочным HTTP-статусом — к HttpException. Временные сбои обрабатывает RetryPolicy. Ошибку после последней попытки ViewModel переводит в текст для Snackbar. CancellationException передаётся дальше.

#### **6. Что такое кеширование данных и как его реализовать?**

В локальной таблице сохраняются данные предыдущего успешного запроса. Для каждой страницы хранится время записи. При открытии приложения база Room сразу отдаёт доступную выборку, а устаревшие страницы обновляются в фоне.

#### **7. В чём преимущество комбинации Room + Retrofit?**

Retrofit получает свежие данные, Room сохраняет их между запусками. Наблюдение за одним запросом Room позволяет выводить одинаковый список и при подключении, и в автономном режиме.

#### **8. Как настроить OkHttp Interceptor для логирования?**

Создаётся HttpLoggingInterceptor с уровнем BODY, который передаётся в addInterceptor у OkHttpClient.Builder. В Logcat можно отфильтровать строки по тегу okhttp.OkHttpClient и увидеть HTTP-код и длительность.

#### **9. Как реализовать принудительное обновление данных (pull-to-refresh)?**

Для жеста обновления в Compose можно подключить PullToRefreshBox, передать isRefreshing и связать onRefresh с методом refresh. В реализованном варианте этот метод вызывает предусмотренная заданием кнопка «Обновить». Запрос игнорирует возраст кеша.

#### **10. Как отобразить индикатор загрузки при выполнении сетевого запроса?**

Экран читает isLoading и isRefreshing через collectAsState. При первом обращении без данных отображается CircularProgressIndicator. При обновлении существующая выборка остаётся видимой. В finally модель завершает индикацию.

### **5. ВЫВОДЫ**

Создано расширение приложения ЛР №6 с сетевым слоем Retrofit. Поступление ответов, изменения локальных записей и фильтры сходятся в одном потоке данных для интерфейса. Проверка без подключения показала, что сохранённые задачи остаются доступными даже при ошибке принудительного обновления.

### **Использованные источники**

Методические указания к ЛР №7 «Асинхронность и работа с сетью. Retrofit», разделы 3–4 и критерии оценки.

[Руководство JSONPlaceholder, особенности записи и удаления](https://jsonplaceholder.typicode.com/guide/) · [Retrofit](https://square.github.io/retrofit/) · [Перехватчики OkHttp](https://square.github.io/okhttp/interceptors/) · [Асинхронные запросы Room](https://developer.android.com/training/data-storage/room/async-queries)
