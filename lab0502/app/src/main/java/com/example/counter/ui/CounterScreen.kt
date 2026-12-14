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
