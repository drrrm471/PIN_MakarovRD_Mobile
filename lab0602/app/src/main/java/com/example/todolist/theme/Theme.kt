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
