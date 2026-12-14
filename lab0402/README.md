# **Отчет по лабораторной работе №4: «Навигация и жизненный цикл Activity в Jetpack Compose»**

## **Сведения о студенте**

**Дата:** 2026-12-13  
**Семестр:** 3 курс, 5 семестр  
**Группа:** ПИН-б-о-24-1  
**Дисциплина:** Программирование мобильных устройств  
**Студент:** Макаров Роман Дмитриевич

### **Ссылка на репозиторий GitHub**

```
https://github.com/drrrm471/PIN_MakarovRD_Mobile
```

Справочник на Navigation Compose содержит пять тестовых профилей. Клик по карточке открывает сведения, а редактор возвращает изменённое имя в общий список.

**Технологии** · Kotlin, Android Studio, Jetpack Compose, Material 3, API 24+

[Исходные файлы](app/src/main/java/com/example/navigation/)

### **Структура проекта**

```text
lab0402/
├── app/
│   ├── src/main/
│   │   ├── java/com/example/navigation/
│   │   │   ├── MainActivity.kt
│   │   │   ├── components/
│   │   │   │   ├── DetailCard.kt
│   │   │   │   └── UserCard.kt
│   │   │   ├── data/
│   │   │   │   └── User.kt
│   │   │   ├── navigation/
│   │   │   │   └── NavGraph.kt
│   │   │   ├── screens/
│   │   │   │   ├── EditScreen.kt
│   │   │   │   ├── UserDetailScreen.kt
│   │   │   │   └── UserListScreen.kt
│   │   │   └── theme/
│   │   │       └── Theme.kt
│   │   ├── res/drawable/person.xml
│   │   └── AndroidManifest.xml
│   └── build.gradle.kts
├── screenshots/
│   ├── detail.png
│   ├── edit.png
│   ├── list.png
│   ├── restored.png
│   ├── saved.png
│   ├── scrolled.png
│   ├── toast.png
│   └── updated.png
├── logcat.txt
├── README.md
├── build.gradle.kts
└── settings.gradle.kts
```

### **1. ЦЕЛЬ РАБОТЫ**

> 1. Настроить навигацию между экранами одной Activity и передать идентификатор пользователя через маршрут.
> 2. Сохранить результат редактирования при возврате и проследить события жизненного цикла Android.

### **2. ЗАДАЧИ РАБОТЫ**

> 1. Создать локальный каталог из пяти пользователей с постоянными идентификаторами.
> 2. Вывести карточки в LazyColumn и обработать нажатие по элементу.
> 3. Описать граф NavHost с маршрутами списка, карточки и редактора.
> 4. Передать id типа Int, обработать неизвестный идентификатор и реализовать возврат.
> 5. Добавить редактирование с сохранением и отменой, Toast и анимацию переходов.
> 6. Сохранять позицию списка и пользовательский ввод, выводить события Activity в Logcat.

### **3. ХОД ВЫПОЛНЕНИЯ РАБОТЫ**

#### **3.1. Настройка Android-проекта**

Для работы подготовлен отдельный проект `lab0402` с модулем `app`. Для сборки использована конфигурация первой лабораторной. В файле [app/build.gradle.kts](app/build.gradle.kts) указаны пространство имён и идентификатор приложения `com.example.navigation`. Разные идентификаторы позволяют установить оба приложения на один эмулятор.

| Параметр | Значение в проекте | Назначение |
|---|---|---|
| minSdk | 24 | Минимальный уровень API для установки |
| compileSdk / targetSdk | 37 / 37 | Набор API для компиляции и целевой уровень Android |
| Интерфейс | Compose, Material 3 | Компоненты, компоновка и тема экрана |
| Сборка | Gradle Wrapper, Kotlin DSL | Версия Gradle задаётся в проекте |
| Проверка | Windows, Android Emulator, Pixel 6 | Установка debug APK и проверка действий пользователя |

В п. 4.2 методички приведён блок dependencies модуля app. Compose BOM задаёт согласованные версии компонентов. Navigation Compose отвечает за маршруты, а lifecycle-runtime-compose подключает поддержку жизненного цикла для Compose. Для запуска Activity, стрелки «Назад» и предпросмотра добавлены три зависимости.

```kotlin
dependencies {
    // Jetpack Compose
    implementation(platform("androidx.compose:compose-bom:2024.09.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")

    // Navigation для Compose
    implementation("androidx.navigation:navigation-compose:2.7.7")

    // Жизненный цикл
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.0")

    // Запуск Activity, иконка «Назад» и предпросмотр экранов
    implementation("androidx.activity:activity-compose:1.8.0")
    implementation("androidx.compose.material:material-icons-core")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
```

#### **3.2. Что было сделано**

Справочник на Navigation Compose содержит пять тестовых профилей. Клик по карточке открывает сведения, а редактор возвращает изменённое имя в общий список.

#### **3.3. MainActivity.kt**

По шаблону из п. 4.2 метод onCreate вызывает setContent. Внутри NavigationTheme и Surface размещён NavGraph. Методы жизненного цикла из п. 2.1 регистрируют события с тегом Lab04.

```kotlin
package com.example.navigation

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.navigation.navigation.NavGraph
import com.example.navigation.theme.NavigationTheme

/**
 * Главная Activity приложения.
 * Использует NavGraph для управления навигацией между экранами.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @version 1.0
 * @since 2026-12-13
 */
class MainActivity : ComponentActivity() {

    /**
     * Создаёт интерфейс и записывает событие в журнал.
     * @param savedInstanceState Сохранённое состояние или null при первом запуске.
     *
     * @author Макаров Р. Д. (ПИН-б-о-24-1)
     * @since 2026-12-13
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d("Lab04", "onCreate")
        setContent {
            NavigationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    NavGraph()
                }
            }
        }
    }

    /**
     * Записывает переход Activity в видимое состояние.
     *
     * @author Макаров Р. Д. (ПИН-б-о-24-1)
     * @since 2026-12-13
     */
    override fun onStart() {
        super.onStart()
        Log.d("Lab04", "onStart")
    }

    /**
     * Отмечает готовность Activity к взаимодействию с пользователем.
     *
     * @author Макаров Р. Д. (ПИН-б-о-24-1)
     * @since 2026-12-13
     */
    override fun onResume() {
        super.onResume()
        Log.d("Lab04", "onResume")
    }

    /**
     * Регистрирует приостановку Activity.
     *
     * @author Макаров Р. Д. (ПИН-б-о-24-1)
     * @since 2026-12-13
     */
    override fun onPause() {
        super.onPause()
        Log.d("Lab04", "onPause")
    }

    /**
     * Отмечает момент, когда Activity перестаёт быть видимой.
     *
     * @author Макаров Р. Д. (ПИН-б-о-24-1)
     * @since 2026-12-13
     */
    override fun onStop() {
        super.onStop()
        Log.d("Lab04", "onStop")
    }

    /**
     * Регистрирует повторный запуск после остановки.
     *
     * @author Макаров Р. Д. (ПИН-б-о-24-1)
     * @since 2026-12-13
     */
    override fun onRestart() {
        super.onRestart()
        Log.d("Lab04", "onRestart")
    }

    /**
     * Записывает событие уничтожения Activity.
     *
     * @author Макаров Р. Д. (ПИН-б-о-24-1)
     * @since 2026-12-13
     */
    override fun onDestroy() {
        super.onDestroy()
        Log.d("Lab04", "onDestroy")
    }
}
```

#### **3.4. Theme.kt**

NavigationTheme применяет MaterialTheme к содержимому. Файл лежит в каталоге theme по структуре из п. 4.1.

```kotlin
package com.example.navigation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

/**
 * Применяет тему Material 3 к содержимому.
 *
 * @param content Содержимое темы.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
@Composable
fun NavigationTheme(content: @Composable () -> Unit) {
    MaterialTheme(content = content)
}
```

#### **3.5. User.kt**

В заглушке getSampleUsers пять пользователей из п. 4.2. У каждой записи есть постоянный id. Вторая запись — Мария Иванова из Санкт-Петербурга. При изменении имени её id остаётся равным 2.

```kotlin
package com.example.navigation.data

/**
 * Data class, представляющий пользователя.
 *
 * @property id Уникальный идентификатор пользователя.
 * @property name Имя пользователя.
 * @property age Возраст пользователя.
 * @property city Город проживания.
 * @property email Электронная почта.
 * @property avatarUrl URL аватара (опционально).
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
data class User(
    val id: Int,
    val name: String,
    val age: Int,
    val city: String,
    val email: String = "",
    val avatarUrl: String? = null
)

/**
 * Заглушка с данными для тестирования.
 */
fun getSampleUsers(): List<User> = listOf(
    User(1, "Алексей Смирнов", 25, "Москва", "alex@mail.ru"),
    User(2, "Мария Иванова", 30, "Санкт-Петербург", "maria@mail.ru"),
    User(3, "Иван Петров", 22, "Казань", "ivan@mail.ru"),
    User(4, "Екатерина Сидорова", 28, "Новосибирск", "ekaterina@mail.ru"),
    User(5, "Дмитрий Козлов", 35, "Екатеринбург", "dmitry@mail.ru")
)
```

#### **3.6. UserCard.kt**

В п. 4.2 уже задана разметка карточки. Внешний отступ равен 8 dp, внутренний — 16 dp, высота тени — 4 dp. Имя отображается стилем titleMedium, возраст и город — bodyMedium. Нажатие вызывает onClick.

```kotlin
package com.example.navigation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.navigation.data.User

/**
 * Компонент карточки пользователя для отображения в списке.
 *
 * @param user Данные пользователя.
 * @param onClick Обработчик нажатия на карточку.
 * @param modifier Модификатор для настройки внешнего вида.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
@Composable
fun UserCard(
    user: User,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(8.dp)
            .clickable { onClick() },
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = user.name,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Возраст: ${user.age}, Город: ${user.city}",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
```

#### **3.7. DetailCard.kt**

Компонент из структуры проекта (п. 4.1) показывает векторный аватар, имя, возраст, город и адрес электронной почты.

```kotlin
package com.example.navigation.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.navigation.R
import com.example.navigation.data.User

/**
 * Показывает аватар и контактные данные выбранного пользователя.
 *
 * @param user Данные пользователя.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
@Composable
fun DetailCard(user: User) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            painter = painterResource(R.drawable.person),
            contentDescription = "Аватар пользователя",
            modifier = Modifier.size(100.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Text(
            text = user.name,
            style = MaterialTheme.typography.headlineSmall
        )
        Text(text = "Возраст: ${user.age} лет")
        Text(text = "Город: ${user.city}")
        Text(text = "Email: ${user.email}")
    }
}
```

#### **3.8. UserListScreen.kt**

По п. 6.1.2 экран использует Scaffold и TopAppBar. Внутри Column расположен LazyColumn. Функция items создаёт карточки для getSampleUsers(). При нажатии на вторую карточку контроллер открывает user_detail/2 и появляется Toast. Для дополнительного задания из п. 3.3 rememberSaveable с LazyListState.Saver сохраняет индекс и смещение. Если в записи списка сохранено новое имя, карточка получает копию пользователя с этим именем.

```kotlin
package com.example.navigation.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.navigation.components.UserCard
import com.example.navigation.data.getSampleUsers

/**
 * Экран со списком пользователей.
 *
 * @param navController Контроллер навигации для переходов.
 * @param modifier Модификатор для настройки внешнего вида.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserListScreen(
    navController: NavController,
    modifier: Modifier = Modifier
) {
    val users = getSampleUsers()
    val context = LocalContext.current
    val names = remember { navController.currentBackStackEntry?.savedStateHandle }
    val listState = rememberSaveable(saver = LazyListState.Saver) {
        LazyListState()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Список пользователей") }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = listState
            ) {
                items(users) { user ->
                    val name = names?.get<String>("name_${user.id}") ?: user.name

                    UserCard(
                        user = user.copy(name = name),
                        onClick = {
                            navController.navigate("user_detail/${user.id}")
                            Toast.makeText(context, "Открыт профиль", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        }
    }
}

/** Предпросмотр экрана списка. */
@Preview(showBackground = true)
@Composable
private fun UserListScreenPreview() {
    UserListScreen(navController = rememberNavController())
}
```

#### **3.9. UserDetailScreen.kt**

Экран принимает userId и navController по шаблону п. 4.2. Функция find ищет запись по id. При отсутствии записи появляется сообщение об ошибке. Из предыдущей записи стека, то есть списка, экран получает сохранённое имя. Стрелка вызывает popBackStack(), кнопка редактирования открывает edit/2 для второго пользователя.

```kotlin
package com.example.navigation.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.navigation.components.DetailCard
import com.example.navigation.data.getSampleUsers

/**
 * Детальный экран пользователя.
 *
 * @param userId Идентификатор пользователя (передаётся через навигацию).
 * @param navController Контроллер навигации для возврата.
 * @param modifier Модификатор для настройки внешнего вида.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserDetailScreen(
    userId: Int,
    navController: NavController,
    modifier: Modifier = Modifier
) {
    val user = getSampleUsers().find { it.id == userId }
    val names = remember { navController.previousBackStackEntry?.savedStateHandle }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Профиль пользователя") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Назад"
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            if (user == null) {
                Text(text = "Пользователь не найден")
            } else {
                val name = names?.get<String>("name_$userId") ?: user.name

                DetailCard(user = user.copy(name = name))

                Button(
                    onClick = { navController.navigate("edit/$userId") }
                ) {
                    Text(text = "Редактировать")
                }
            }
        }
    }
}

/** Предпросмотр экрана профиля. */
@Preview(showBackground = true)
@Composable
private fun UserDetailScreenPreview() {
    UserDetailScreen(userId = 1, navController = rememberNavController())
}
```

#### **3.10. EditScreen.kt**

Третий экран выполняет п. 3.3. Переменная draft хранит ввод через rememberSaveable. Кнопка «Сохранить» записывает имя в savedStateHandle маршрута user_list под ключом name_2 для второго пользователя и закрывает редактор. Список и профиль читают значение по тому же ключу. «Отмена» и стрелка возвращают назад без записи. Пустое имя сохранить нельзя.

```kotlin
package com.example.navigation.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.navigation.data.getSampleUsers

/**
 * Экран редактирования имени пользователя.
 *
 * @param userId Идентификатор пользователя.
 * @param navController Контроллер навигации для возврата в профиль.
 * @param modifier Модификатор для настройки внешнего вида.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditScreen(
    userId: Int,
    navController: NavController,
    modifier: Modifier = Modifier
) {
    val user = getSampleUsers().find { it.id == userId }
    val names = remember {
        navController.currentBackStackEntry?.let {
            navController.getBackStackEntry("user_list").savedStateHandle
        }
    }
    var draft by rememberSaveable {
        mutableStateOf(names?.get<String>("name_$userId") ?: user?.name.orEmpty())
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Редактирование") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Назад"
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            if (user == null) {
                Text(text = "Пользователь не найден")
            } else {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = { Text("Имя и фамилия") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        names?.set("name_$userId", draft.trim())
                        navController.popBackStack()
                    },
                    enabled = draft.isNotBlank()
                ) {
                    Text(text = "Сохранить")
                }

                TextButton(
                    onClick = { navController.popBackStack() }
                ) {
                    Text(text = "Отмена")
                }
            }
        }
    }
}

/** Предпросмотр экрана редактирования. */
@Preview(showBackground = true)
@Composable
private fun EditScreenPreview() {
    EditScreen(userId = 1, navController = rememberNavController())
}
```

#### **3.11. NavGraph.kt**

Начальный маршрут — user_list. Оба маршрута с параметром объявляют userId как NavType.IntType. Функция getInt извлекает идентификатор из backStackEntry.arguments. В дополнение к двум маршрутам шаблона добавлены edit/{userId} и плавные переходы fadeIn и fadeOut по п. 3.3.

```kotlin
package com.example.navigation.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.navigation.screens.EditScreen
import com.example.navigation.screens.UserDetailScreen
import com.example.navigation.screens.UserListScreen

/**
 * Навигационный граф приложения.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
@Composable
fun NavGraph() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "user_list",
        enterTransition = { fadeIn() },
        exitTransition = { fadeOut() }
    ) {
        composable(route = "user_list") {
            UserListScreen(navController = navController)
        }

        composable(
            route = "user_detail/{userId}",
            arguments = listOf(
                navArgument("userId") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            val userId = backStackEntry.arguments?.getInt("userId") ?: 0
            UserDetailScreen(
                userId = userId,
                navController = navController
            )
        }

        composable(
            route = "edit/{userId}",
            arguments = listOf(
                navArgument("userId") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            val userId = backStackEntry.arguments?.getInt("userId") ?: 0
            EditScreen(
                userId = userId,
                navController = navController
            )
        }
    }
}
```

#### **Проверка на эмуляторе и скриншоты**

| Действие на Pixel 6 | Результат |
|---|---|
| Выбор Марии Ивановой | Открылся профиль с адресом maria@mail.ru и появилось уведомление |
| Сокращение фамилии и поворот экрана | В редакторе осталось «Мария И.» |
| Сохранение | Новое имя появилось в профиле |
| Повторное изменение и отмена | Осталось имя «Мария И.» |
| Стрелка «Назад» | Вторая карточка в списке показала сохранённое имя |
| Поворот в альбомную ориентацию и прокрутка | Виден последний пользователь Дмитрий Козлов |
| Возврат в портретную ориентацию, сворачивание и возврат | Имя «Мария И.» сохранилось. В журнале видны onRestart, onStart, onResume |

Все пять карточек помещаются в портретной ориентации. Для проверки прокрутки использована альбомная ориентация. В отдельном тесте после завершения фонового процесса возврат в прежнюю задачу Android восстановил положение списка. При новом запуске без восстановления задачи список начинается с первой записи.

Стек маршрутов при выборе второй записи и сохранении имени:

```text
user_list
user_list → user_detail/2
user_list → user_detail/2 → edit/2
user_list → user_detail/2
user_list
```

<img src="screenshots/list.png" width="300" alt="Список из пяти пользователей">

*Рисунок 1. Список из пяти пользователей.*

<img src="screenshots/toast.png" width="300" alt="Уведомление при переходе к профилю">

*Рисунок 2. Уведомление при переходе к профилю.*

<img src="screenshots/detail.png" width="300" alt="Мария Иванова, идентификатор 2">

*Рисунок 3. Мария Иванова, идентификатор 2.*

<img src="screenshots/edit.png" width="300" alt="Черновик «Мария И.» после поворота и возврата в портретную ориентацию">

*Рисунок 4. Черновик «Мария И.» после поворота и возврата в портретную ориентацию.*

<img src="screenshots/saved.png" width="300" alt="Профиль после сохранения имени">

*Рисунок 5. Профиль после сохранения имени.*

<img src="screenshots/updated.png" width="300" alt="После отмены повторной правки в списке осталось имя «Мария И.»">

*Рисунок 6. После отмены повторной правки в списке осталось имя «Мария И.».*

<img src="screenshots/scrolled.png" width="600" alt="Прокрутка в альбомной ориентации до Дмитрия Козлова">

*Рисунок 7. Прокрутка в альбомной ориентации до Дмитрия Козлова.*

<img src="screenshots/restored.png" width="300" alt="После поворота и возврата из фона вторая карточка сохранила имя «Мария И.»">

*Рисунок 8. После поворота и возврата из фона вторая карточка сохранила имя «Мария И.».*

#### **Наблюдение за жизненным циклом**

В выборке ниже приведены запуск, один поворот и сворачивание с возвратом. [Полный журнал Lab04](logcat.txt).

```text
12-13 14:51:37.260  7522  7522 D Lab04   : onCreate
12-13 14:51:37.404  7522  7522 D Lab04   : onStart
12-13 14:51:37.416  7522  7522 D Lab04   : onResume
12-13 14:52:09.295  7522  7522 D Lab04   : onPause
12-13 14:52:09.309  7522  7522 D Lab04   : onStop
12-13 14:52:09.350  7522  7522 D Lab04   : onDestroy
12-13 14:52:09.381  7522  7522 D Lab04   : onCreate
12-13 14:52:09.421  7522  7522 D Lab04   : onStart
12-13 14:52:09.426  7522  7522 D Lab04   : onResume
12-13 14:52:49.100  7522  7522 D Lab04   : onPause
12-13 14:52:49.620  7522  7522 D Lab04   : onStop
12-13 14:52:51.117  7522  7522 D Lab04   : onRestart
12-13 14:52:51.117  7522  7522 D Lab04   : onStart
12-13 14:52:51.131  7522  7522 D Lab04   : onResume
```

#### **С какими сложностями столкнулись**

При непосредственной записи каждого изменения в общую модель отмена потеряла бы смысл. Локальный draft позволяет отделить ввод от подтверждения. Состояние прокрутки сохраняется отдельно через LazyListState.Saver, а сохранённые имена различаются по id.

#### **Что нового узнали**

По журналу видно, что во время перехода к карточке и редактору новый экземпляр Activity не создавался. При повороте зарегистрированы уничтожение и повторное создание Activity. Возврат после сворачивания прошёл через onRestart.

### **4. ОТВЕТЫ НА КОНТРОЛЬНЫЕ ВОПРОСЫ**

#### **1. Какие состояния жизненного цикла Activity вы знаете?**

Запуск: onCreate → onStart → onResume. Сворачивание: onPause → onStop. Возврат: onRestart → onStart → onResume. При обычном повороте прежняя Activity проходит onDestroy и создаётся новый экземпляр.

#### **2. Что такое NavController и для чего он используется?**

Управляет стеком назначений. Для второго пользователя он добавляет user_detail/2 поверх user_list.

#### **3. Как добавить навигацию в Compose-проект?**

Зависимость navigation-compose предоставляет rememberNavController, NavHost и composable.

#### **4. Как передать данные между экранами в Navigation Compose?**

В маршрут помещается id. Экран находит профиль по этому ключу. Длинные строки и объекты передавать не требуется.

#### **5. Что такое NavHost и как он работает?**

Связывает текущую запись стека с функцией экрана. Начальный маршрут — user_list.

#### **6. Как создать composable-маршрут с аргументом?**

user_detail/{userId} задаёт шаблон, navArgument объявляет IntType, backStackEntry.arguments?.getInt извлекает число.

#### **7. Как вернуться на предыдущий экран?**

popBackStack снимает верхнюю запись. Из редактора возвращаемся в карточку, затем в список.

#### **8. Что такое LazyColumn и в чём его преимущество перед Column?**

Компонует элементы по мере появления в области просмотра. Column в обычной реализации компонует всех детей сразу.

#### **9. Как обработать клик по элементу списка?**

Modifier.clickable вызывает onClick. В UserListScreen обработчик передаёт user.id в маршрут через navigate и показывает Toast.

#### **10. Как сохранить состояние списка при повороте экрана?**

rememberSaveable с LazyListState.Saver восстанавливает индекс и смещение списка. Имена хранятся в SavedStateHandle списка, а черновик — в rememberSaveable. Для долговременного хранения после нового запуска потребовалось бы постоянное хранилище.

### **5. ИСПОЛЬЗУЕМЫЕ КОМАНДЫ И ДЕЙСТВИЯ**

В Android Studio откройте через **File → Open** папку `lab0402`, где лежит `settings.gradle.kts`. После Gradle Sync запустите Pixel 6 через Device Manager, выберите конфигурацию app и нажмите **Run ▶**. Для запуска из PowerShell откройте терминал в той же папке.

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
$adb = "$env:ANDROID_HOME\platform-tools\adb.exe"
& $adb devices
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:installDebug
& $adb shell am start -n com.example.navigation/.MainActivity
& $adb logcat -s Lab04:D
```

assembleDebug создаёт APK в `app/build/outputs/apk/debug/`. installDebug устанавливает его на запущенное устройство. Перед установкой дождитесь загрузки рабочего стола Android; в выводе adb devices статус должен быть device.

### **6. ВЫВОДЫ**

Три экрана объединены графом Navigation Compose внутри одной Activity. Передача id позволила открыть нужную запись после смены имени. Общие данные обновляются только по команде сохранения; отмена сохраняет прежнюю запись. События Activity и операции со стеком маршрутов можно продемонстрировать отдельно через Logcat и экранные переходы.

### **Использованные источники**

Лабораторная работа №4, методические указания по дисциплине «Программирование мобильных устройств».

[Navigation Compose](https://developer.android.com/develop/ui/compose/navigation) · [Жизненный цикл Activity](https://developer.android.com/guide/components/activities/activity-lifecycle)

### Лицензия

MIT
