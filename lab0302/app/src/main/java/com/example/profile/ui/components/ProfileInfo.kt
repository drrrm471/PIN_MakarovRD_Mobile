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
