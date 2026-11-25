package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  MiesTheme(
    themeMode = if (darkTheme) MiesThemeMode.DARK else MiesThemeMode.LIGHT,
    content = content,
  )
}
