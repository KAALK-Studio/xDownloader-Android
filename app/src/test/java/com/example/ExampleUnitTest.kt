package com.example

import androidx.compose.ui.graphics.Color
import com.example.ui.DownloadManagerViewModel
import com.example.ui.model.AppBuildFeatures
import com.example.ui.model.AppLanguage
import com.example.ui.model.EnglishStrings
import com.example.ui.model.PersianStrings
import com.example.ui.theme.MiesAccent
import com.example.ui.theme.MiesPalettes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun languageToggleAndDependentButtonSwitchesBehaveCorrectly() {
    val vm = DownloadManagerViewModel()
    assertEquals(1, AppBuildFeatures.ENABLE_LANGUAGE_SWITCHER)
    assertEquals(AppLanguage.ENGLISH, vm.uiState.value.language)
    assertFalse(vm.uiState.value.showButtonLabels)
    assertTrue(vm.uiState.value.showButtonIcons)

    vm.setLanguage(AppLanguage.PERSIAN)
    assertEquals(AppLanguage.PERSIAN, vm.uiState.value.language)
    assertTrue(AppLanguage.PERSIAN.isRtl)

    vm.toggleShowButtonLabels(true)
    vm.toggleShowButtonIcons(false)
    assertTrue(vm.uiState.value.showButtonLabels)
    assertFalse(vm.uiState.value.showButtonIcons)

    // Toggling labels off preserves the saved icon preference
    vm.toggleShowButtonLabels(false)
    assertFalse(vm.uiState.value.showButtonLabels)
    assertFal se(vm.uiState.value.showButtonIcons)

    assertEquals("دانلودها", PersianStrings.downloadsTitle)
    assertEquals("Downloads", EnglishStrings.downloadsTitle)
    assertEquals("Set Location", EnglishStrings.setLocation)
  }

  @Test
  fun miesV23LightAndDarkPalettesMatchExactSpecHexes() {
    assertEquals(MiesAccent.MUTED_BLUE, DownloadManagerViewModel().uiState.value.accent)

    val light = MiesPalettes.light(MiesAccent.MUTED_BLUE)
    assertEquals(Color(0xFFE7E7E5), light.background)
    assertEquals(Color(0xFFEEEEEC), light.surface)
    assertEquals(Color(0xFFF3F3F1), light.surfaceElevated)
    assertEquals(Color(0xFF333331), light.textPrimary)
    assertEquals(Color(0xFF686865), light.textSecondary)
    assertEquals(Color(0xFF8A8A86), light.textTertiary)
    assertEquals(Color(0xFFC9C9C5), light.border)
    assertEquals(Color(0xFFD8D8D4), light.divider)
    assertEquals(Color(0xFFB8B8B3), light.disabled)
    assertEquals(Color(0xFF555550), light.iconPrimary)
    assertEquals(Color(0xFF858580), light.iconSecondary)
    assertEquals(Color(0xFFF3F3F1), light.onAccent)

    val dark = MiesPalettes.dark(MiesAccent.MUTED_BLUE)
    assertEquals(Color(0xFF292A29), dark.background)
    assertNotEquals(Color(0xFF3B3C3A), dark.background)
    assertEquals(Color(0xFF323332), dark.surface)
    assertEquals(Color(0xFF3B3C3A), dark.surfaceElevated)
    assertEquals(Color(0xFFE4E4E0), dark.textPrimary)
    assertEquals(Color(0xFFB0B0AA), dark.textSecondary)
    assertEquals(Color(0xFF8D8D87), dark.textTertiary)
    assertEquals(Color(0xFF555651), dark.border)
    assertEquals(Color(0xFF41423F), dark.divider)
    assertEquals(Color(0xFF666760), dark.disabled)
    assertEquals(Color(0xFFD0D0CA), dark.iconPrimary)
    assertEquals(Color(0xFFA2A29B), dark.iconSecondary)
    assertEquals(Color(0xFF292A29), dark.onAccent)
  }
}
