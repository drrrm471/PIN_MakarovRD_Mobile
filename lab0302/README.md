# **Отчет по лабораторной работе №3: «Пользовательский интерфейс в Jetpack Compose. Базовые компоненты»**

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

Экран профиля на Jetpack Compose позволяет менять имя, подписываться на обновления, считать нажатия и переключать светлую и тёмную темы.

**Технологии** · Kotlin, Android Studio, Jetpack Compose, Material 3, API 24+

[Исходные файлы](app/src/main/java/com/example/profile/)

### **Структура проекта**

```text
lab0302/
├── app/
│   ├── src/main/
│   │   ├── java/com/example/profile/
│   │   │   ├── MainActivity.kt
│   │   │   ├── data/
│   │   │   │   └── User.kt
│   │   │   └── ui/
│   │   │       ├── ProfileScreen.kt
│   │   │       ├── components/
│   │   │       │   ├── ActionButtons.kt
│   │   │       │   ├── Avatar.kt
│   │   │       │   └── ProfileInfo.kt
│   │   │       └── theme/
│   │   │           └── Theme.kt
│   │   └── AndroidManifest.xml
│   └── build.gradle.kts
├── screenshots/
│   ├── dark.png
│   ├── profile.png
│   └── reset.png
├── README.md
├── build.gradle.kts
└── settings.gradle.kts
```

### **1. ЦЕЛЬ РАБОТЫ**

> 1. Построить экран профиля из компонентов Material 3.
> 2. Связать ввод, подписку и счётчик с состоянием и объяснить, что вызывает рекомпозицию.

### **2. ЗАДАЧИ РАБОТЫ**

> 1. Описать исходные данные профиля в модели User.
> 2. Выделить аватар, блок сведений и кнопки в самостоятельные компоненты.
> 3. Разместить компоненты в прокручиваемой колонке, настроить выравнивание и разделитель.
> 4. Реализовать редактирование имени и возврат к исходному значению.
> 5. Связать подписку с числом подписчиков и анимировать цвет кнопки.
> 6. Добавить независимый счётчик, переключатель темы и предпросмотр компонентов.

### **3. ХОД ВЫПОЛНЕНИЯ РАБОТЫ**

#### **3.1. Настройка Android-проекта**

Для работы подготовлен отдельный проект `lab0302` с модулем `app`. Для сборки использована конфигурация первой лабораторной. В файле [app/build.gradle.kts](app/build.gradle.kts) указаны пространство имён и идентификатор приложения `com.example.profile`. Разные идентификаторы позволяют установить оба приложения на один эмулятор.

| Параметр | Значение в проекте | Назначение |
|---|---|---|
| minSdk | 24 | Минимальный уровень API для установки |
| compileSdk / targetSdk | 37 / 37 | Набор API для компиляции и целевой уровень Android |
| Интерфейс | Compose, Material 3 | Компоненты, компоновка и тема экрана |
| Сборка | Gradle Wrapper, Kotlin DSL | Версия Gradle задаётся в проекте |
| Проверка | Windows, Android Emulator, Pixel 6 | Установка debug APK и проверка действий пользователя |

#### **3.2. Что было сделано**

Экран профиля на Jetpack Compose позволяет менять имя, подписываться на обновления, считать нажатия и переключать светлую и тёмную темы.

#### **3.3. MainActivity.kt**

В onCreate метод setContent создаёт композицию. Внутри ProfileTheme и Surface вызывается ProfileScreen. Переключатель на экране управляет вложенной темой.

[Листинг 1. MainActivity.kt](app/src/main/java/com/example/profile/MainActivity.kt)

```kotlin
package com.example.profile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.profile.ui.ProfileScreen
import com.example.profile.ui.theme.ProfileTheme

/**
 * Главная Activity приложения.
 * Отображает экран профиля с использованием Jetpack Compose.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @version 1.0
 * @since 2026-12-13
 */
class MainActivity : ComponentActivity() {

    /**
     * Устанавливает интерфейс при создании Activity.
     *
     * @author Макаров Р. Д. (ПИН-б-о-24-1)
     * @since 2026-12-13
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ProfileTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    ProfileScreen()
                }
            }
        }
    }
}
```

#### **3.4. User.kt**

Исходный профиль Романа Макарова содержит 128 подписчиков. Свойства val защищают исходные значения от перезаписи. Для отображения текущих значений экран создаёт копию через copy. При сбросе он берёт имя из исходной модели.

[Листинг 2. User.kt](app/src/main/java/com/example/profile/data/User.kt)

```kotlin
package com.example.profile.data

/**
 * Data class, представляющий пользователя.
 *
 * @property name Имя пользователя.
 * @property surname Фамилия пользователя.
 * @property status Статус пользователя (например, "Онлайн").
 * @property followers Количество подписчиков.
 * @property isSubscribed Подписан ли текущий пользователь.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
data class User(
    val name: String = "Роман",
    val surname: String = "Макаров",
    val status: String = "Занимаюсь мобильной разработкой 📱",
    val followers: Int = 128,
    val isSubscribed: Boolean = false
)
```

#### **3.5. Theme.kt**

Переключатель меняет Boolean dark. В зависимости от значения функция выбирает darkColorScheme или lightColorScheme. MaterialTheme передаёт палитру дочерним элементам, включая фон Surface, иконку и кнопки.

[Листинг 3. Theme.kt](app/src/main/java/com/example/profile/ui/theme/Theme.kt)

```kotlin
package com.example.profile.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview

/**
 * Выбирает палитру Material 3.
 * @param dark Включает тёмные цвета.
 * @param content Содержимое темы.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
@Composable
fun ProfileTheme(dark: Boolean = false, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme(), content = content)
}

/**
 * Образец тёмной палитры.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
@Preview
@Composable
private fun ThemePreview() {
    ProfileTheme(true) { Surface { Text("Профиль") } }
}
```

#### **3.6. Avatar.kt**

Icon получает размер 120 × 120 dp. Модификатор clip(CircleShape) ограничивает отрисовку кругом. В параметр imageVector передаётся стандартная иконка Icons.Default.Person.

[Листинг 4. Avatar.kt](app/src/main/java/com/example/profile/ui/components/Avatar.kt)

```kotlin
package com.example.profile.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person

/**
 * Компонент отображения аватара пользователя.
 *
 * Использует стандартную иконку [Icons.Default.Person] в круглой обёртке.
 *
 * @param modifier Модификатор для настройки внешнего вида.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
@Composable
fun Avatar(modifier: Modifier = Modifier) {
    Icon(
        imageVector = Icons.Default.Person,
        contentDescription = "Аватар пользователя",
        modifier = modifier
            .size(120.dp)
            .clip(CircleShape)
    )
}

/**
 * Предпросмотр аватара.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
@Preview
@Composable
private fun AvatarPreview() { Avatar() }
```

#### **3.7. ProfileInfo.kt**

Заголовок объединяет имя и фамилию. Для него выбран жирный шрифт 24 sp, для статуса — 16 sp и цвет secondary, для числа подписчиков — 14 sp.

[Листинг 5. ProfileInfo.kt](app/src/main/java/com/example/profile/ui/components/ProfileInfo.kt)

```kotlin
package com.example.profile.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import com.example.profile.data.User

/**
 * Компонент отображения информации о пользователе.
 *
 * @param user Данные пользователя.
 * @param modifier Модификатор для настройки внешнего вида.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
@Composable
fun ProfileInfo(
    user: User,
    modifier: Modifier = Modifier
) {
    Text(
        text = "${user.name} ${user.surname}",
        fontSize = 24.sp,
        fontWeight = FontWeight.Bold
    )
    Text(
        text = user.status,
        fontSize = 16.sp,
        color = MaterialTheme.colorScheme.secondary
    )
    Text(
        text = "Подписчиков: ${user.followers}",
        fontSize = 14.sp
    )
}

/**
 * Исходный профиль в редакторе макета.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
@Preview(showBackground = true)
@Composable
private fun InfoPreview() { Column { ProfileInfo(User()) } }
```

#### **3.8. ActionButtons.kt**

Кнопки передают события родителю через две лямбды. При подписке меняются подпись и целевой цвет. animateColorAsState вычисляет промежуточные значения цвета. Сброс вызывает отдельный обработчик имени, поэтому число нажатий и подписка сохраняются.

[Листинг 6. ActionButtons.kt](app/src/main/java/com/example/profile/ui/components/ActionButtons.kt)

```kotlin
package com.example.profile.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.unit.dp
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.getValue

/**
 * Компонент с кнопками действий.
 *
 * @param isSubscribed Состояние подписки.
 * @param onSubscribeClick Обработчик нажатия на кнопку подписки.
 * @param onResetClick Обработчик нажатия на кнопку сброса.
 * @param modifier Модификатор для настройки внешнего вида.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
@Composable
fun ActionButtons(
    isSubscribed: Boolean,
    onSubscribeClick: () -> Unit,
    onResetClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = MaterialTheme.colorScheme
    val color by animateColorAsState(
        targetValue = if (isSubscribed) palette.tertiary else palette.primary,
        label = "Цвет кнопки подписки"
    )

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = onSubscribeClick,
            colors = ButtonDefaults.buttonColors(
                containerColor = color
            )
        ) {
            Text(text = if (isSubscribed) "Отписаться" else "Подписаться")
        }

        Button(
            onClick = onResetClick
        ) {
            Text(text = "Сбросить")
        }
    }
}

/**
 * Предпросмотр кнопок подписанного пользователя.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
@Preview
@Composable
private fun ButtonsPreview() {
    ActionButtons(
        isSubscribed = true,
        onSubscribeClick = {},
        onResetClick = {}
    )
}
```

#### **3.9. ProfileScreen.kt**

ProfileScreen получает исходный профиль через параметр user. Состояния имени, подписки, счётчика и темы хранятся через remember без ключа. При вводе текста обработчик onValueChange меняет name. Копия User содержит новое имя и рассчитанное число подписчиков. Divider отделяет поле ввода от кнопок.

[Листинг 7. ProfileScreen.kt](app/src/main/java/com/example/profile/ui/ProfileScreen.kt)

```kotlin
package com.example.profile.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.profile.data.User
import com.example.profile.ui.components.ActionButtons
import com.example.profile.ui.components.Avatar
import com.example.profile.ui.components.ProfileInfo
import com.example.profile.ui.theme.ProfileTheme

/**
 * Основной экран профиля пользователя.
 *
 * @param user Исходные данные пользователя.
 * @param modifier Модификатор для настройки внешнего вида.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
@Composable
fun ProfileScreen(
    user: User = User(),
    modifier: Modifier = Modifier
) {
    val initialUser = user
    var isSubscribed by remember { mutableStateOf(user.isSubscribed) }
    var clicks by remember { mutableStateOf(0) }
    var name by remember { mutableStateOf(user.name) }
    var dark by remember { mutableStateOf(false) }

    ProfileTheme(dark = dark) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(rememberScrollState()),
            color = MaterialTheme.colorScheme.background
        ) {
            val user = initialUser.copy(
                name = name,
                isSubscribed = isSubscribed,
                followers = when {
                    isSubscribed == initialUser.isSubscribed -> initialUser.followers
                    isSubscribed -> initialUser.followers + 1
                    else -> initialUser.followers - 1
                }
            )

            Column(
                modifier = modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Аватар
                Avatar()

                // Информация о пользователе
                ProfileInfo(user = user)

                TextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Имя") },
                    singleLine = true
                )

                // Разделитель
                Divider()

                // Кнопки действий
                ActionButtons(
                    isSubscribed = user.isSubscribed,
                    onSubscribeClick = { isSubscribed = !isSubscribed },
                    onResetClick = { name = initialUser.name }
                )

                Text(text = "Количество нажатий: $clicks")
                Button(
                    onClick = { clicks++ }
                ) {
                    Text(text = "+")
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(text = "Тёмная тема")
                    Switch(
                        checked = dark,
                        onCheckedChange = { dark = it }
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ProfileScreenPreview() {
    ProfileScreen()
}
```

#### **Проверка на эмуляторе и скриншоты**

| Действие на Pixel 6 | Результат |
|---|---|
| Открытие приложения | Роман Макаров, 128 подписчиков, счётчик 0 |
| Подписка и нажатие «+» | Появились «Отписаться», 129 подписчиков и значение 1 |
| Имя изменено с «Роман» на «Рома», включена тёмная тема | В заголовке видно «Рома Макаров», палитра изменилась |
| Сброс имени и отписка | Восстановилось имя «Роман Макаров», число подписчиков вернулось к 128 |

Снимки сделаны до изменения оформления аватара и кнопок. В текущей версии используется Icons.Default.Person без цветной подложки, а кнопка сброса подписана «Сбросить».

<img src="screenshots/profile.png" width="300" alt="Исходный профиль «Роман Макаров»">

*Рисунок 1. Исходный профиль «Роман Макаров».*

<img src="screenshots/dark.png" width="300" alt="Имя «Рома Макаров», 129 подписчиков и одно нажатие в тёмной теме">

*Рисунок 2. Имя «Рома Макаров», 129 подписчиков и одно нажатие в тёмной теме.*

<img src="screenshots/reset.png" width="300" alt="После сброса имени и отписки снова отображаются «Роман Макаров» и 128 подписчиков. Счётчик остался равен 1">

*Рисунок 3. После сброса имени и отписки снова отображаются «Роман Макаров» и 128 подписчиков. Счётчик остался равен 1.*

#### **С какими сложностями столкнулись**

При редактировании нужно сохранить исходное имя для сброса. Для этого исходный User хранится отдельно от изменяемого поля name. Если пользователь подписался, сброс меняет только имя. Число подписчиков вычисляется заново из базового значения, что исключает повторное прибавление при рекомпозиции.

#### **Что нового узнали**

В работе прослежена связь между обработчиком события и обновлением интерфейса. onValueChange меняет строку, а ProfileInfo получает обновлённую копию User. При пересоздании Activity состояния remember инициализируются заново.

### **4. ОТВЕТЫ НА КОНТРОЛЬНЫЕ ВОПРОСЫ**

#### **1. Что такое Jetpack Compose и в чём его отличие от XML-вёрстки?**

В Compose дерево UI задают функциями Kotlin. При XML-разметке структура хранится в ресурсах и загружается как дерево View.

#### **2. Что такое `@Composable`-функция?**

Аннотация разрешает описывать интерфейс и вызывать другие composable-функции в контексте композиции.

#### **3. Что такое `Modifier` и приведите примеры его использования.**

Цепочка операций задаёт размер, отступы и поведение. В Avatar размер Icon равен 120 dp.

#### **4. Как управлять состоянием в Compose? Что такое `remember`?**

mutableStateOf позволяет Compose наблюдать чтение значения. remember сохраняет объект между рекомпозициями. rememberSaveable дополнительно восстанавливает поддерживаемые значения при пересоздании Activity.

#### **5. Как работает рекомпозиция в Compose?**

Когда изменяется name, Compose повторно выполняет зависимые участки. Полное имя обновляется сразу после ввода.

#### **6. В чём разница между `Column` и `Row`?**

Column располагает элементы сверху вниз, Row — вдоль горизонтали. В профиле кнопки находятся в Row.

#### **7. Как использовать `TextField` в Compose?**

value задаёт отображаемую строку, onValueChange получает новый ввод и обновляет name.

#### **8. Что такое `Divider` и для чего он нужен?**

Divider визуально отделяет сведения от действий.

#### **9. Для чего нужна аннотация `@Preview`?**

Android Studio строит пример компонента с демонстрационными данными.

#### **10. Как вынести повторяющийся код в отдельный компонент?**

Значения передают вниз через параметры, события вверх через лямбды. ActionButtons можно проверить отдельно от ProfileScreen.


assembleDebug создаёт APK в `app/build/outputs/apk/debug/`. installDebug устанавливает его на запущенное устройство. Перед установкой дождитесь загрузки рабочего стола Android; в выводе adb devices статус должен быть device.

### **5. ВЫВОДЫ**

На одном экране реализованы четыре независимых изменения состояния. Число подписчиков вычисляется из модели и флага подписки, поэтому последовательность «подписаться → отписаться» возвращает исходное значение. Поле ввода и заголовок читают общее состояние имени. Выделение Avatar, ProfileInfo и ActionButtons позволяет менять оформление без переноса состояния из ProfileScreen.

### **Использованные источники**

Лабораторная работа №3, методические указания по дисциплине «Программирование мобильных устройств».

[Состояние Compose](https://developer.android.com/develop/ui/compose/state) · [Модификаторы](https://developer.android.com/develop/ui/compose/modifiers)

