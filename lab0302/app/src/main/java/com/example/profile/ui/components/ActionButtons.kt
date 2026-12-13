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
