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
