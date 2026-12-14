# **Отчет по лабораторной работе №5. «Архитектура Android-приложений. MVVM и StateFlow»**

## **Сведения о студенте**

**Дата:** 2026-12-13  
**Семестр:** 3 курс, 5 семестр  
**Группа:** ПИН-б-о-24-1  
**Дисциплина:** Программирование мобильных устройств  
**Студент:** Макаров Роман Дмитриевич

Счётчик с выбором шага и историей показывает, как действия пользователя проходят через ViewModel и возвращаются в Compose в виде нового состояния.

[Исходники](app/src/main/java/com/example/counter/)

### **Структура проекта**

```text
lab0502/
├── app/
│   ├── src/main/
│   │   ├── java/com/example/counter/
│   │   │   ├── MainActivity.kt
│   │   │   ├── data/
│   │   │   │   └── CounterState.kt
│   │   │   ├── ui/
│   │   │   │   ├── CounterScreen.kt
│   │   │   │   └── theme/
│   │   │   │       └── Theme.kt
│   │   │   └── viewmodel/
│   │   │       └── CounterViewModel.kt
│   │   └── AndroidManifest.xml
│   └── build.gradle.kts
├── screenshots/
│   ├── initial.png
│   ├── history.png
│   ├── restored.png
│   └── reset.png
├── README.md
├── build.gradle.kts
└── settings.gradle.kts
```

### **1. ЦЕЛЬ РАБОТЫ**

1. Изучить архитектурный паттерн **MVVM** (Model-View-ViewModel).
2. Освоить работу с **StateFlow** и **MutableStateFlow** для реактивного программирования.
3. Научиться использовать **ViewModel** для хранения состояния и бизнес-логики.
4. Реализовать приложение с сохранением состояния при повороте экрана.
5. Подготовить основу для работы с локальной базой данных (Room) в следующей ЛР.

### **2. ЗАДАЧИ РАБОТЫ**

1. Создать неизменяемую модель состояния и ограничить доступ к изменяемому потоку.
2. Перенести расчёты из обработчиков UI в CounterViewModel.
3. Загрузить начальное число 42 с задержкой в одну секунду.
4. Добавить изменение числа с шагом 1, 5, 10 или 25 и сброс.
5. Анимировать изменение значения, ограничить диапазон и показывать историю.
6. Проверить поворот экрана и восстановление через SavedStateHandle.

### **3. ХОД ВЫПОЛНЕНИЯ РАБОТЫ**

#### **3.1. Создание проекта и зависимости**

Проект lab0502 использует Kotlin, Compose и Material 3. Идентификатор приложения — com.example.counter. Минимальный API 24, компиляция и целевой API 37. Сборка выполнена через Gradle Wrapper в Windows с JBR Android Studio. Проверка проведена на Android Emulator, модель Pixel 6.

По п. 4.2 зависимости объявлены в [app/build.gradle.kts](app/build.gradle.kts). Версии Compose согласованы через BOM 2024.09.00. Для ViewModel и Lifecycle указана версия 2.8.0.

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

    // Kotlin Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")

    // Запуск Activity и предпросмотр
    implementation("androidx.activity:activity-compose:1.8.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
```

#### **3.2. Что было сделано и как проходят данные**

По п. 3.2 кнопка передаёт событие модели, модель меняет состояние, а Compose обновляет число. По п. 3.3 добавлены история, ограничение 100, анимация и сохранение через SavedStateHandle.

#### **3.3. MainActivity.kt**

Метод onCreate вызывает setContent. Внутри темы Surface заполняет доступное пространство и отображает основной экран.

```kotlin
package com.example.counter

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.counter.ui.CounterScreen
import com.example.counter.ui.theme.CounterTheme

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
            CounterTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    CounterScreen()
                }
            }
        }
    }
}
```

#### **3.4. Theme.kt**

Цветовая схема Material 3 передаётся дочерним компонентам через MaterialTheme. Изменение primary влияет на основные элементы управления.

```kotlin
package com.example.counter.ui.theme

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
fun CounterTheme(content: @Composable () -> Unit) {
    val colors = lightColorScheme(
        primary = Color(0xFF285A98),
        primaryContainer = Color(0xFFDFEBFF),
        onPrimaryContainer = Color(0xFF102E56),
        background = Color(0xFFF7F9FD)
    )
    MaterialTheme(colorScheme = colors, content = content)
}
```

#### **3.5. CounterState.kt**

Поля count, step, maxValue и history соответствуют шаблону из п. 4.2. Дополнительный флаг loading нужен для индикации загрузки. Все поля объявлены через val. Метод copy создаёт новое состояние.

```kotlin
package com.example.counter.data

/**
 * Состояние счётчика.
 *
 * @property count Текущее значение счётчика.
 * @property step Шаг изменения счётчика.
 * @property maxValue Максимальное допустимое значение.
 * @property history Список изменений (опционально).
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
data class CounterState(
    val count: Int = 0,
    val step: Int = 1,
    val maxValue: Int = 100,
    val history: List<Int> = emptyList(),
    val loading: Boolean = true
)
```

#### **3.6. CounterViewModel.kt**

Изменяемый поток _state доступен только модели. Экран получает state через asStateFlow. Если сохранённого числа нет, loadInitialValue после delay(1000) публикует 42. Методы increment и decrement изменяют число через update. При превышении 100 прибавление пропускается, при уходе ниже нуля устанавливается 0. В историю попадают только фактические изменения. takeLast(10) оставляет десять последних значений. reset очищает историю и устанавливает 0, сохраняя шаг. После изменения saveState записывает число, шаг и историю в SavedStateHandle.

```kotlin
package com.example.counter.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.counter.data.CounterState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel для экрана счётчика.
 * Хранит состояние и содержит бизнес-логику.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
class CounterViewModel(
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    // Приватный изменяемый поток состояния
    private val _state = MutableStateFlow(CounterState())

    // Публичный неизменяемый поток (только для чтения)
    val state: StateFlow<CounterState> = _state.asStateFlow()

    init {
        if (savedStateHandle.contains("count")) {
            _state.value = CounterState(
                count = savedStateHandle["count"] ?: 0,
                step = savedStateHandle["step"] ?: 1,
                history = savedStateHandle.get<IntArray>("history")?.toList().orEmpty(),
                loading = false
            )
        } else {
            loadInitialValue()
        }
    }

    /** Сохраняет значения для восстановления после завершения процесса. */
    private fun saveState() {
        val current = _state.value
        savedStateHandle["count"] = current.count
        savedStateHandle["step"] = current.step
        savedStateHandle["history"] = current.history.toIntArray()
    }

    /**
     * Увеличить счётчик на значение шага.
     * Если достигнут максимум, ничего не происходит.
     */
    fun increment() {
        val current = _state.value
        val next = current.count + current.step
        if (next > current.maxValue) return

        _state.update {
            it.copy(
                count = next,
                history = (it.history + next).takeLast(10)
            )
        }
        saveState()
    }

    /**
     * Уменьшить счётчик на значение шага.
     * Если счётчик станет отрицательным, установить 0.
     */
    fun decrement() {
        val current = _state.value
        if (current.count == 0) return

        val next = (current.count - current.step).coerceAtLeast(0)
        _state.update {
            it.copy(
                count = next,
                history = (it.history + next).takeLast(10)
            )
        }
        saveState()
    }

    /**
     * Сбросить счётчик в 0.
     * Очистить историю.
     */
    fun reset() {
        _state.update { it.copy(count = 0, history = emptyList()) }
        saveState()
    }

    /**
     * Установить шаг счётчика.
     *
     * @param newStep Новое значение шага (1, 5, 10, 25).
     */
    fun setStep(newStep: Int) {
        if (newStep !in listOf(1, 5, 10, 25)) return
        _state.update { it.copy(step = newStep) }
        saveState()
    }

    /**
     * Асинхронная загрузка начального значения.
     * Имитирует загрузку данных из сети или БД.
     */
    fun loadInitialValue() {
        viewModelScope.launch {
            delay(1000)
            _state.update { it.copy(count = 42, loading = false) }
            saveState()
        }
    }
}
```

#### **3.7. CounterScreen.kt**

Параметр viewModel получает модель текущей Activity. collectAsState преобразует поток в наблюдаемое состояние Compose. В Column стоят элементы с промежутками 16 dp. AnimatedContent анимирует число со стилем displayLarge. Две кнопки в Row имеют одинаковый вес. RadioButton передаёт выбранный шаг модели. Экран отвечает за отображение, все расчёты выполняются в CounterViewModel.

```kotlin
package com.example.counter.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.counter.viewmodel.CounterViewModel

/**
 * Экран счётчика.
 * Подписывается на состояние ViewModel и отображает UI.
 *
 * @param viewModel ViewModel для экрана.
 * @param modifier Модификатор для настройки внешнего вида.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CounterScreen(
    viewModel: CounterViewModel = viewModel(),
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("MVVM Счётчик") }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (state.loading) {
                CircularProgressIndicator()
                return@Column
            }

            AnimatedContent(
                targetState = state.count,
                label = "Смена числа"
            ) { count ->
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.displayLarge
                )
            }
            Text(text = "Максимум: ${state.maxValue}")

            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Button(
                    onClick = { viewModel.decrement() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("−")
                }
                Button(
                    onClick = { viewModel.increment() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("+")
                }
            }

            Text(text = "Шаг счёта")
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(1, 5, 10, 25).forEach { step ->
                    RadioButton(
                        selected = state.step == step,
                        onClick = { viewModel.setStep(step) }
                    )
                    Text(text = step.toString())
                }
            }

            Button(
                onClick = { viewModel.reset() }
            ) {
                Text("Сброс")
            }

            Text(text = "История", style = MaterialTheme.typography.titleMedium)
            Text(text = state.history.joinToString(", ").ifEmpty { "Изменений пока нет" })
        }
    }
}
```

#### **Проверка работы на эмуляторе Pixel 6**

| Действие | Результат |
|---|---|
| Открытие приложения | После загрузки показано 42 |
| Шаг 25, три нажатия «+» | Получены 67 и 92. Значение 117 отклонено |
| Поворот и возвращение в портретную ориентацию | Значение и шаг сохранились |
| Сворачивание, завершение фонового процесса и возврат в прежнюю задачу | Процесс сменился с 2481 на 4988. Восстановлены число 92, шаг 25 и история 67, 92 |
| Сброс, выбор шага 10 и нажатие «+» | Отображается 10, история содержит только 10 |

**Наблюдение.** При повороте доступен тот же экземпляр ViewModel. После завершения фонового процесса создаётся новый экземпляр, который читает восстановленные данные из SavedStateHandle. Для этого опыта важно вернуться в существующую задачу Android.

#### **Скриншоты**

<img src="screenshots/initial.png" width="300" alt="Значение 42 после загрузки">

*Рисунок 1. Значение 42 после загрузки.*

<img src="screenshots/history.png" width="300" alt="Шаг 25 и два успешных прибавления. Третье превысило бы 100">

*Рисунок 2. Шаг 25 и два успешных прибавления. Третье превысило бы 100.*

<img src="screenshots/restored.png" width="300" alt="После восстановления задачи Android сохранились 92, шаг 25 и история">

*Рисунок 3. После восстановления задачи Android сохранились 92, шаг 25 и история.*

<img src="screenshots/reset.png" width="300" alt="После сброса и первого нажатия с шагом 10 в истории осталось одно значение">

*Рисунок 4. После сброса и первого нажатия с шагом 10 в истории осталось одно значение.*

### **4. ОТВЕТЫ НА КОНТРОЛЬНЫЕ ВОПРОСЫ**

#### **1. Что такое MVVM? Для чего нужен этот паттерн?**

MVVM разделяет данные, представление и управление состоянием. Экран счётчика подписан на готовое значение и отправляет действия. Ограничения диапазона применяет CounterViewModel, поэтому при смене способа отображения правила счёта сохраняются.

#### **2. Какие компоненты есть в MVVM?**

Model описывает данные и предметные правила, View выводит состояние и принимает действия пользователя, ViewModel преобразует эти действия в новое состояние экрана. В работе снимок значений описан CounterState, интерфейс — CounterScreen, переходы между снимками — CounterViewModel.

#### **3. В чём отличие MutableStateFlow от StateFlow?**

MutableStateFlow разрешает изменять value и вызывать update. Интерфейс StateFlow оставляет чтение текущего значения и подписку. Свойство state получено через asStateFlow, поэтому код интерфейса передаёт событие через метод модели.

#### **4. Как ViewModel сохраняет состояние при повороте экрана?**

При смене конфигурации Android сохраняет ViewModelStore и предоставляет новому экземпляру Activity ту же модель. После уничтожения процесса нужен восстановленный SavedStateHandle. Из него конструктор читает число, шаг и массив истории.

#### **5. Для чего нужна функция `collectAsState()`?**

collectAsState подписывает композицию на поток и представляет последнее значение в виде State. При публикации нового снимка Compose повторно выполняет зависящие от него участки. При выходе из композиции подписка отменяется.

#### **6. В чём преимущество использования StateFlow перед LiveData?**

StateFlow имеет начальное значение и позволяет применять операторы Kotlin Flow, например combine и map. Он удобен в коде на корутинах. LiveData учитывает активность LifecycleOwner при наблюдении, а для такого же поведения с Flow в Android предусмотрен collectAsStateWithLifecycle. В этой работе применён collectAsState по условию.

#### **7. Как обновить состояние в MutableStateFlow?**

Вызов _state.update получает предыдущий снимок и возвращает новый. Например, copy(step = newStep) сохраняет все остальные поля. Функция преобразования может быть вызвана повторно при конкурирующих записях, поэтому сохранение в SavedStateHandle выполняется после update.

#### **8. Что такое `viewModelScope` и для чего он нужен?**

viewModelScope связывает время жизни корутин с ViewModel. В этой области запущена задержка при загрузке значения 42. Если модель окончательно очищена, работа отменяется.

#### **9. Как передать ViewModel в Composable-функцию?**

В CounterScreen параметр viewModel имеет значение по умолчанию viewModel(). Функция получает модель у текущего владельца ViewModelStore. В данном приложении владельцем служит Activity.

#### **10. Как организовать асинхронную загрузку данных в ViewModel?**

При создании модели проверяется наличие сохранённого числа. Для первого запуска loadInitialValue вызывает delay(1000) в корутине, затем публикует 42 и снимает признак загрузки. До получения данных экран показывает индикатор. При восстановлении даже сохранённый ноль распознаётся как уже загруженное значение.

### **5. ВЫВОДЫ**

Управление счётчиком вынесено в ViewModel. Экран получает один согласованный снимок числа, шага и истории. Опыт с 92 показал, что попытка превысить предел не меняет ни число, ни список последних действий.

### **Использованные источники**

Методические указания к ЛР №5 «Архитектура Android-приложений. MVVM и StateFlow», разделы 3–4 и критерии оценки.

[ViewModel](https://developer.android.com/topic/libraries/architecture/viewmodel) · [StateFlow](https://developer.android.com/kotlin/flow/stateflow-and-sharedflow) · [Сохранённое состояние](https://developer.android.com/topic/libraries/architecture/viewmodel/viewmodel-savedstate)
