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
