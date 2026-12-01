package com.example.ui.shell

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.ui.components.MiesAdaptiveActionButton
import com.example.ui.components.MiesCard
import com.example.ui.components.MiesDisplaySafePadding
import com.example.ui.components.MiesIconButton
import com.example.ui.components.MiesIcons
import com.example.ui.components.MiesNumericStepper
import com.example.ui.components.MiesSelectableChip
import com.example.ui.components.MiesSwitch
import com.example.ui.model.AppBuildFeatures
import com.example.ui.model.AppLanguage
import com.example.ui.model.DownloadManagerUiState
import com.example.ui.model.MenuSection
import com.example.ui.model.RibbonState
import com.example.ui.model.SpeedUnit
import com.example.ui.model.accentLabel
import com.example.ui.model.themeModeLabel
import com.example.ui.telemetry.ResourceTelemetrySnapshot
import com.example.ui.theme.MiesAccent
import com.example.ui.theme.MiesDimens
import com.example.ui.theme.MiesTheme
import com.example.ui.theme.MiesThemeMode

@Composable
fun MiesApplicationMenu(
  state: DownloadManagerUiState,
  safePadding: MiesDisplaySafePadding,
  telemetrySnapshot: ResourceTelemetrySnapshot,
  onToggleSection: (MenuSection) -> Unit,
  onSelectDownloadFolder: (String, String?) -> Unit,
  onTogglePauseOnMetered: (Boolean) -> Unit,
  onToggleAutoStart: (Boolean) -> Unit,
  onSelectLanguage: (AppLanguage) -> Unit,
  onToggleShowRibbon: (Boolean) -> Unit,
  onToggleShowRibbonIcons: (Boolean) -> Unit,
  onToggleAutoHideRibbon: (Boolean) -> Unit,
  onToggleShowStatusBar: (Boolean) -> Unit,
  onToggleShowButtonLabels: (Boolean) -> Unit,
  onToggleShowButtonIcons: (Boolean) -> Unit,
  onSelectDefaultSegments: (Int) -> Unit,
  onSelectMaxConcurrent: (Int) -> Unit,
  onSelectThemeMode: (MiesThemeMode) -> Unit,
  onSelectAccent: (MiesAccent) -> Unit,
  onToggleScheduler: (Boolean) -> Unit,
  onAdjustScheduleStart: (Int) -> Unit,
  onAdjustScheduleEnd: (Int) -> Unit,
  onToggleSpeedLimiter: (Boolean) -> Unit,
  onUpdateDownloadLimit: (Int?, SpeedUnit?) -> Unit,
  onUpdateUploadLimit: (Int?, SpeedUnit?) -> Unit,
  onExitApp: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MiesTheme.colors
  val strings = MiesTheme.strings
  val context = LocalContext.current
  val uriHandler = LocalUriHandler.current

  val folderPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
      if (uri != null) {
        runCatching {
          context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
          )
        }
        val decoded = Uri.decode(uri.lastPathSegment ?: "Downloads/xDownloader")
        val readablePath = decoded.substringAfter(':', decoded).ifEmpty { "Downloads/xDownloader" }
        onSelectDownloadFolder(readablePath, uri.toString())
      }
    }

  val panelEdgePad = MiesDimens.space2
  val startPad = maxOf(panelEdgePad, safePadding.cutoutStart)

  Column(
    modifier =
      modifier
        .width(304.dp + startPad)
        .fillMaxHeight()
        .background(colors.background)
  ) {
    val isRibbonExpanded = state.showRibbon && state.ribbonState != RibbonState.COLLAPSED

    // Row 1: Aligned 1:1 with Ribbon Tabs row -> [Logo] xDownloader v1.0.0
    val logoShape = RoundedCornerShape(MiesDimens.radiusButton)
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .testTag("menu_brand_header")
          .background(colors.background)
          .padding(
            top = safePadding.topInset,
            start = startPad,
            end = panelEdgePad,
          )
          .height(48.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier.size(26.dp)
            .clip(logoShape)
            .background(colors.surfaceElevated)
            .border(MiesDimens.borderWidth, colors.border, logoShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          painter = painterResource(R.drawable.ic_brand_logo),
          contentDescription = strings.menuBrandTitle,
          tint = colors.textPrimary,
          modifier = Modifier.size(16.dp),
        )
      }
      Spacer(Modifier.width(MiesDimens.space2))
      Text(
        text = strings.menuBrandTitle,
        style = MiesTheme.typography.sectionTitle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
        color = colors.textPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f, fill = false),
      )
      Spacer(Modifier.width(6.dp))
      Text(
        text = "v${BuildConfig.VERSION_NAME}",
        style = MiesTheme.typography.caption.copy(fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold),
        color = colors.accent,
        maxLines = 1,
      )
    }

    HorizontalDivider(thickness = MiesDimens.borderWidth, color = colors.border)

    // Row 2: Aligned 1:1 with Ribbon Command Icons row when Ribbon is expanded
    AnimatedVisibility(
      visible = isRibbonExpanded,
      enter = expandVertically(tween(220)) + fadeIn(tween(200)),
      exit = shrinkVertically(tween(210)) + fadeOut(tween(170)),
    ) {
      Column(modifier = Modifier.fillMaxWidth().background(colors.surface)) {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .padding(
                start = startPad,
                end = panelEdgePad,
              )
              .height(48.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = strings.appSubtitle,
            style =
              MiesTheme.typography.secondary.copy(
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Normal,
              ),
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        HorizontalDivider(thickness = MiesDimens.borderWidth, color = colors.border)
      }
    }

    // Accordion sections: uniform 8.dp (space2) left/right/top/bottom margins matching Downloads box
    Column(
      modifier =
        Modifier.weight(1f)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(
            start = startPad,
            end = panelEdgePad,
            top = panelEdgePad,
            bottom = panelEdgePad,
          ),
      verticalArrangement = Arrangement.spacedBy(MiesDimens.space2),
    ) {
      // ── SECTION 1: Settings (FIRST) ─────────────────────────────────────────
      val settingsExpanded = state.expandedMenuSection == MenuSection.SETTINGS
      MiesCard(
        backgroundColor = colors.surfaceElevated,
        borderColor = colors.border,
        cornerRadius = MiesDimens.radiusPanel,
        padding = PaddingValues(MiesDimens.space3),
      ) {
        AccordionHeaderRow(
          icon = MiesIcons.Settings,
          title = strings.settings,
          expanded = settingsExpanded,
          onClick = { onToggleSection(MenuSection.SETTINGS) },
          testTag = "menu_section_settings",
        )

        AnimatedVisibility(
          visible = settingsExpanded,
          enter = expandVertically(tween(150)),
          exit = shrinkVertically(tween(130)),
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(top = MiesDimens.space3)) {
            Text(
              text = strings.downloadFolder,
              style = MiesTheme.typography.secondary,
              color = colors.textSecondary,
            )
            Spacer(Modifier.height(4.dp))
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(MiesDimens.radiusButton))
                  .background(colors.surface)
                  .border(
                    MiesDimens.borderWidth,
                    colors.border,
                    RoundedCornerShape(MiesDimens.radiusButton),
                  )
                  .clickable(
                    role = Role.Button,
                    onClick = { runCatching { folderPickerLauncher.launch(null) } },
                  )
                  .padding(horizontal = MiesDimens.space2, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = MiesIcons.Folder,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(MiesDimens.space2))
              Text(
                text = state.defaultDownloadFolder,
                style = MiesTheme.typography.secondary,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              Text(
                text = strings.browse,
                style = MiesTheme.typography.caption.copy(fontWeight = FontWeight.Medium),
                color = colors.accent,
              )
            }

            Spacer(Modifier.height(MiesDimens.space2))

            Text(
              text = strings.networkModeLabel,
              style = MiesTheme.typography.caption,
              color = colors.textSecondary,
            )
            Spacer(Modifier.height(6.dp))
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(MiesDimens.radiusButton))
                  .background(colors.background)
                  .border(
                    MiesDimens.borderWidth,
                    colors.border,
                    RoundedCornerShape(MiesDimens.radiusButton),
                  )
                  .padding(3.dp),
              horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              val networkOptions =
                listOf(
                  Triple(false, strings.networkAnyOption, "menu_network_any"),
                  Triple(true, strings.networkWifiOnlyOption, "menu_network_wifi"),
                )
              networkOptions.forEach { (wifiOnlyValue, optionLabel, tag) ->
                val selected = state.pauseOnMetered == wifiOnlyValue
                val itemShape = RoundedCornerShape(MiesDimens.radiusSmall)
                Box(
                  modifier =
                    Modifier.weight(1f)
                      .testTag(tag)
                      .heightIn(min = 32.dp)
                      .clip(itemShape)
                      .background(if (selected) colors.surfaceElevated else Color.Transparent)
                      .then(
                        if (selected) {
                          Modifier.border(MiesDimens.borderWidth, colors.border, itemShape)
                        } else {
                          Modifier
                        }
                      )
                      .clickable(
                        role = Role.RadioButton,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = colors.accent),
                        onClick = { onTogglePauseOnMetered(wifiOnlyValue) },
                      ),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = optionLabel,
                    style =
                      MiesTheme.typography.caption.copy(
                        fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal
                      ),
                    color = if (selected) colors.textPrimary else colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 4.dp),
                  )
                }
              }
            }

            Spacer(Modifier.height(MiesDimens.space2))

            MenuToggleRow(
              label = strings.autoStartQueue,
              checked = state.autoStartQueue,
              onCheckedChange = onToggleAutoStart,
              testTag = "menu_toggle_autostart",
            )

            HorizontalDivider(
              thickness = MiesDimens.borderWidth,
              color = colors.border,
              modifier = Modifier.padding(vertical = MiesDimens.space2),
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = strings.segments,
                style = MiesTheme.typography.secondary,
                color = colors.textSecondary,
              )
              MiesNumericStepper(
                title = strings.defaultSegmentsTitle,
                value = state.defaultSegments,
                minValue = 1,
                maxValue = 32,
                step = 1,
                onValueChange = onSelectDefaultSegments,
                testTagPrefix = "menu_segments",
              )
            }

            Spacer(Modifier.height(MiesDimens.space2))
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = strings.parallelSlots,
                style = MiesTheme.typography.secondary,
                color = colors.textSecondary,
              )
              MiesNumericStepper(
                title = strings.parallelDownloadsTitle,
                value = state.maxConcurrent,
                minValue = 1,
                maxValue = 32,
                step = 1,
                onValueChange = onSelectMaxConcurrent,
                testTagPrefix = "menu_parallel",
              )
            }
          }
        }
      }

      // ── SECTION 2: Interface (Language, Theme, Accent & Layout Toggles) ─────
      val appearanceExpanded = state.expandedMenuSection == MenuSection.APPEARANCE
      MiesCard(
        backgroundColor = colors.surfaceElevated,
        borderColor = colors.border,
        cornerRadius = MiesDimens.radiusPanel,
        padding = PaddingValues(MiesDimens.space3),
      ) {
        AccordionHeaderRow(
          icon = MiesIcons.Palette,
          title = strings.appearance,
          expanded = appearanceExpanded,
          onClick = { onToggleSection(MenuSection.APPEARANCE) },
          testTag = "menu_section_appearance",
        )

        AnimatedVisibility(
          visible = appearanceExpanded,
          enter = expandVertically(tween(150)),
          exit = shrinkVertically(tween(130)),
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(top = MiesDimens.space3)) {
            if (AppBuildFeatures.ENABLE_LANGUAGE_SWITCHER == 1) {
              Text(
                text = strings.languageLabel,
                style = MiesTheme.typography.caption,
                color = colors.textSecondary,
              )
              Spacer(Modifier.height(6.dp))
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(MiesDimens.radiusButton))
                    .background(colors.background)
                    .border(
                      MiesDimens.borderWidth,
                      colors.border,
                      RoundedCornerShape(MiesDimens.radiusButton),
                    )
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
              ) {
                AppLanguage.entries.forEach { candidate ->
                  val selected = candidate == state.language
                  val itemShape = RoundedCornerShape(MiesDimens.radiusSmall)
                  Box(
                    modifier =
                      Modifier.weight(1f)
                        .testTag("menu_language_${candidate.name.lowercase()}")
                        .heightIn(min = 32.dp)
                        .clip(itemShape)
                        .background(if (selected) colors.surfaceElevated else Color.Transparent)
                        .then(
                          if (selected) {
                            Modifier.border(MiesDimens.borderWidth, colors.border, itemShape)
                          } else {
                            Modifier
                          }
                        )
                        .clickable(
                          role = Role.RadioButton,
                          interactionSource = remember { MutableInteractionSource() },
                          indication = ripple(color = colors.accent),
                          onClick = { onSelectLanguage(candidate) },
                        ),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = candidate.label,
                      style =
                        MiesTheme.typography.caption.copy(
                          fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal
                        ),
                      color = if (selected) colors.textPrimary else colors.textSecondary,
                    )
                  }
                }
              }

              Spacer(Modifier.height(MiesDimens.space3))
            }

            Text(
              text = strings.themeLabel,
              style = MiesTheme.typography.caption,
              color = colors.textSecondary,
            )
            Spacer(Modifier.height(6.dp))
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(MiesDimens.radiusButton))
                  .background(colors.background)
                  .border(
                    MiesDimens.borderWidth,
                    colors.border,
                    RoundedCornerShape(MiesDimens.radiusButton),
                  )
                  .padding(3.dp),
              horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              MiesThemeMode.entries.forEach { mode ->
                val selected = mode == state.themeMode
                val itemShape = RoundedCornerShape(MiesDimens.radiusSmall)
                Box(
                  modifier =
                    Modifier.weight(1f)
                      .testTag("menu_theme_${mode.name.lowercase()}")
                      .heightIn(min = 32.dp)
                      .clip(itemShape)
                      .background(if (selected) colors.surfaceElevated else Color.Transparent)
                      .then(
                        if (selected) {
                          Modifier.border(MiesDimens.borderWidth, colors.border, itemShape)
                        } else {
                          Modifier
                        }
                      )
                      .clickable(
                        role = Role.RadioButton,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = colors.accent),
                        onClick = { onSelectThemeMode(mode) },
                      ),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = strings.themeModeLabel(mode),
                    style =
                      MiesTheme.typography.caption.copy(
                        fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal
                      ),
                    color = if (selected) colors.textPrimary else colors.textSecondary,
                  )
                }
              }
            }

            Spacer(Modifier.height(MiesDimens.space3))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = strings.accentColor,
                style = MiesTheme.typography.caption,
                color = colors.textSecondary,
              )
              Text(
                text = strings.accentLabel(state.accent),
                style = MiesTheme.typography.caption,
                color = colors.accent,
              )
            }
            Spacer(Modifier.height(MiesDimens.space2))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              MiesAccent.entries.forEach { candidate ->
                val isSelected = candidate == state.accent
                Box(
                  modifier =
                    Modifier.size(26.dp)
                      .testTag("menu_accent_${candidate.name.lowercase()}")
                      .clip(CircleShape)
                      .background(candidate.baseColor)
                      .border(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) colors.textPrimary else colors.border,
                        shape = CircleShape,
                      )
                      .clickable(
                        role = Role.RadioButton,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onSelectAccent(candidate) },
                      )
                      .semantics { contentDescription = strings.accentLabel(candidate) },
                  contentAlignment = Alignment.Center,
                ) {
                  if (isSelected) {
                    Box(
                      modifier = Modifier.size(6.dp).clip(CircleShape).background(colors.onAccent)
                    )
                  }
                }
              }
            }

            HorizontalDivider(
              thickness = MiesDimens.borderWidth,
              color = colors.border,
              modifier = Modifier.padding(vertical = MiesDimens.space3),
            )

            MenuToggleRow(
              label = strings.showRibbon,
              checked = state.showRibbon,
              onCheckedChange = onToggleShowRibbon,
              testTag = "menu_toggle_ribbon",
            )
            MenuToggleRow(
              label = strings.expandRibbonLabel,
              checked = state.ribbonState != RibbonState.COLLAPSED,
              onCheckedChange = onToggleShowRibbonIcons,
              testTag = "menu_toggle_ribbon_icons",
            )
            MenuToggleRow(
              label = strings.autoHideRibbon,
              checked = state.autoHideRibbon,
              onCheckedChange = onToggleAutoHideRibbon,
              testTag = "menu_toggle_autohide_ribbon",
            )
            MenuToggleRow(
              label = strings.showStatusBar,
              checked = state.showStatusBar,
              onCheckedChange = onToggleShowStatusBar,
              testTag = "menu_toggle_statusbar",
            )
            MenuToggleRow(
              label = strings.showButtonLabels,
              checked = state.showButtonLabels,
              onCheckedChange = onToggleShowButtonLabels,
              testTag = "menu_toggle_button_labels",
            )
            AnimatedVisibility(
              visible = state.showButtonLabels,
              enter = expandVertically(tween(140)),
              exit = shrinkVertically(tween(120)),
            ) {
              MenuToggleRow(
                label = strings.showButtonIcons,
                checked = state.showButtonIcons,
                onCheckedChange = onToggleShowButtonIcons,
                modifier = Modifier.padding(start = MiesDimens.space3),
                testTag = "menu_toggle_button_icons",
              )
            }
          }
        }
      }

      // ── SECTION 3: Scheduler (Start & End Time, hidden when OFF) ────────────
      val schedulerExpanded = state.expandedMenuSection == MenuSection.SCHEDULER
      MiesCard(
        backgroundColor = colors.surfaceElevated,
        borderColor = colors.border,
        cornerRadius = MiesDimens.radiusPanel,
        padding = PaddingValues(MiesDimens.space3),
      ) {
        AccordionHeaderRow(
          icon = MiesIcons.Clock,
          title = strings.scheduler,
          expanded = schedulerExpanded,
          onClick = { onToggleSection(MenuSection.SCHEDULER) },
          trailingSwitch = {
            MiesSwitch(
              checked = state.schedulerEnabled,
              onCheckedChange = onToggleScheduler,
              contentDescription = strings.scheduler,
              testTag = "menu_scheduler_switch",
            )
          },
          testTag = "menu_section_scheduler",
        )

        AnimatedVisibility(
          visible = schedulerExpanded && state.schedulerEnabled,
          enter = expandVertically(tween(150)),
          exit = shrinkVertically(tween(130)),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(top = MiesDimens.space3),
            verticalArrangement = Arrangement.spacedBy(MiesDimens.space2),
          ) {
            TimeStepperRow(
              label = strings.startTime,
              formattedTime = state.scheduleStartFormatted,
              onDecrease = { onAdjustScheduleStart(-15) },
              onIncrease = { onAdjustScheduleStart(15) },
              testTagPrefix = "menu_schedule_start",
            )
            TimeStepperRow(
              label = strings.endTime,
              formattedTime = state.scheduleEndFormatted,
              onDecrease = { onAdjustScheduleEnd(-15) },
              onIncrease = { onAdjustScheduleEnd(15) },
              testTagPrefix = "menu_schedule_end",
            )
          }
        }
      }

      // ── SECTION 4: Speed Limiter (hidden when OFF) ──────────────────────────
      val limiterExpanded = state.expandedMenuSection == MenuSection.SPEED_LIMITER
      MiesCard(
        backgroundColor = colors.surfaceElevated,
        borderColor = colors.border,
        cornerRadius = MiesDimens.radiusPanel,
        padding = PaddingValues(MiesDimens.space3),
      ) {
        AccordionHeaderRow(
          icon = MiesIcons.Gauge,
          title = strings.speedLimiter,
          expanded = limiterExpanded,
          onClick = { onToggleSection(MenuSection.SPEED_LIMITER) },
          trailingSwitch = {
            MiesSwitch(
              checked = state.speedLimiterEnabled,
              onCheckedChange = onToggleSpeedLimiter,
              contentDescription = strings.speedLimiter,
              testTag = "menu_speed_limiter_switch",
            )
          },
          testTag = "menu_section_speed_limiter",
        )

        AnimatedVisibility(
          visible = limiterExpanded && state.speedLimiterEnabled,
          enter = expandVertically(tween(150)),
          exit = shrinkVertically(tween(130)),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(top = MiesDimens.space3),
            verticalArrangement = Arrangement.spacedBy(MiesDimens.space2),
          ) {
            SpeedLimitControlRow(
              label = strings.downloadLabel,
              capLabel = strings.capLabel,
              value = state.downloadLimitValue,
              unit = state.downloadLimitUnit,
              onValueChange = { onUpdateDownloadLimit(it, null) },
              onUnitChange = { newUnit ->
                val converted =
                  if (newUnit == state.downloadLimitUnit) state.downloadLimitValue
                  else if (newUnit == SpeedUnit.KB_S) (state.downloadLimitValue * 1024).coerceAtMost(50000)
                  else (state.downloadLimitValue / 1024).coerceAtLeast(1)
                onUpdateDownloadLimit(converted, newUnit)
              },
              testTagPrefix = "menu_dl_limit",
            )

            HorizontalDivider(thickness = MiesDimens.borderWidth, color = colors.border)

            SpeedLimitControlRow(
              label = strings.uploadLabel,
              capLabel = strings.capLabel,
              value = state.uploadLimitValue,
              unit = state.uploadLimitUnit,
              onValueChange = { onUpdateUploadLimit(it, null) },
              onUnitChange = { newUnit ->
                val converted =
                  if (newUnit == state.uploadLimitUnit) state.uploadLimitValue
                  else if (newUnit == SpeedUnit.KB_S) (state.uploadLimitValue * 1024).coerceAtMost(50000)
                  else (state.uploadLimitValue / 1024).coerceAtLeast(1)
                onUpdateUploadLimit(converted, newUnit)
              },
              testTagPrefix = "menu_ul_limit",
            )
          }
        }
      }

      // ── SECTION 5: Speed Monitor (8s moving average sampled every 0.5s) ─────
      val speedMonitorExpanded = state.expandedMenuSection == MenuSection.SPEED_MONITOR
      MiesCard(
        backgroundColor = colors.surfaceElevated,
        borderColor = colors.border,
        cornerRadius = MiesDimens.radiusPanel,
        padding = PaddingValues(MiesDimens.space3),
      ) {
        AccordionHeaderRow(
          icon = MiesIcons.Activity,
          title = strings.speedMonitor,
          expanded = speedMonitorExpanded,
          onClick = { onToggleSection(MenuSection.SPEED_MONITOR) },
          testTag = "menu_section_speed_monitor",
        )

        AnimatedVisibility(
          visible = speedMonitorExpanded,
          enter = expandVertically(tween(150)),
          exit = shrinkVertically(tween(130)),
        ) {
          SpeedMonitorPanel(
            history = state.speedMonitor,
            modifier = Modifier.padding(top = MiesDimens.space3),
          )
        }
      }

      if (AppBuildFeatures.ENABLE_RESOURCE_USAGE == 1) {
        // ── SECTION 5: Resource Usage (0.5s Task-Manager-style live monitors) ────
        val resourceExpanded = state.expandedMenuSection == MenuSection.RESOURCE_USAGE
        MiesCard(
          backgroundColor = colors.surfaceElevated,
          borderColor = colors.border,
          cornerRadius = MiesDimens.radiusPanel,
          padding = PaddingValues(MiesDimens.space3),
        ) {
          AccordionHeaderRow(
            icon = MiesIcons.Activity,
            title = strings.resourceUsage,
            expanded = resourceExpanded,
            onClick = { onToggleSection(MenuSection.RESOURCE_USAGE) },
            testTag = "menu_section_resource_usage",
          )

          AnimatedVisibility(
            visible = resourceExpanded,
            enter = expandVertically(tween(150)),
            exit = shrinkVertically(tween(130)),
          ) {
            ResourceUsagePanel(
              snapshot = telemetrySnapshot,
              modifier = Modifier.padding(top = MiesDimens.space3),
            )
          }
        }
      }
    }

    // ── BOTTOM BAR: Status-bar-aligned strip with developer, website, email, copyright, & Exit ──
    val showLabels = state.showButtonLabels
    val showIcons = !state.showButtonLabels || state.showButtonIcons
    val footerCaptionStyle =
      MiesTheme.typography.caption.copy(fontSize = 10.5.sp, lineHeight = 14.sp)
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .background(colors.background)
          .padding(bottom = safePadding.bottomInset),
    ) {
      HorizontalDivider(thickness = MiesDimens.borderWidth, color = colors.border)
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .heightIn(min = MiesDimens.statusBarMinHeight)
            .padding(
              start = maxOf(MiesDimens.space3, safePadding.cutoutStart),
              end = panelEdgePad,
              top = 6.dp,
              bottom = 6.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = strings.developedByPrefix,
              style = footerCaptionStyle,
              color = colors.textSecondary,
              maxLines = 1,
            )
            Text(
              text = strings.studioName,
              style =
                footerCaptionStyle.copy(
                  fontWeight = FontWeight.Medium,
                  textDecoration = TextDecoration.Underline,
                ),
              color = colors.accent,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier =
                Modifier.testTag("menu_studio_link")
                  .clip(RoundedCornerShape(MiesDimens.radiusSmall))
                  .clickable(
                    role = Role.Button,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = colors.accent),
                    onClick = { runCatching { uriHandler.openUri(strings.websiteUrl) } },
                  )
                  .padding(horizontal = 2.dp, vertical = 1.dp),
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = strings.websiteDisplay,
              style = footerCaptionStyle.copy(fontSize = 10.sp, textDecoration = TextDecoration.Underline),
              color = colors.accent,
              maxLines = 1,
              modifier =
                Modifier.testTag("menu_website_link")
                  .clip(RoundedCornerShape(MiesDimens.radiusSmall))
                  .clickable(
                    role = Role.Button,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = colors.accent),
                    onClick = { runCatching { uriHandler.openUri(strings.websiteUrl) } },
                  )
                  .padding(vertical = 1.dp),
            )
            Text(
              text = "·",
              style = footerCaptionStyle.copy(fontSize = 10.sp),
              color = colors.textTertiary,
            )
            Text(
              text = strings.developerEmail,
              style = footerCaptionStyle.copy(fontSize = 10.sp, textDecoration = TextDecoration.Underline),
              color = colors.accent,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier =
                Modifier.testTag("menu_email_link")
                  .weight(1f, fill = false)
                  .clip(RoundedCornerShape(MiesDimens.radiusSmall))
                  .clickable(
                    role = Role.Button,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = colors.accent),
                    onClick = {
                      runCatching { uriHandler.openUri("mailto:${strings.developerEmail}") }
                    },
                  )
                  .padding(vertical = 1.dp),
            )
          }
          Text(
            text = strings.copyrightNotice,
            style = footerCaptionStyle.copy(fontSize = 10.sp),
            color = colors.textTertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Spacer(Modifier.width(MiesDimens.space2))

        MiesAdaptiveActionButton(
          icon = MiesIcons.LogOut,
          label = strings.exit,
          contentDescription = strings.exit,
          showLabel = showLabels,
          showIcon = showIcons,
          onClick = onExitApp,
          buttonSize = 36.dp,
          iconSize = 18.dp,
          surfaceBackground = true,
          testTag = "menu_exit_button",
        )
      }
    }
  }
}

@Composable
private fun AccordionHeaderRow(
  icon: ImageVector,
  title: String,
  expanded: Boolean,
  onClick: () -> Unit,
  trailingSwitch: (@Composable () -> Unit)? = null,
  testTag: String,
) {
  val colors = MiesTheme.colors
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .testTag(testTag)
        .clip(RoundedCornerShape(MiesDimens.radiusSmall))
        .clickable(
          role = Role.Button,
          interactionSource = remember { MutableInteractionSource() },
          indication = ripple(color = colors.accent),
          onClick = onClick,
        )
        .padding(vertical = 2.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = colors.accent,
      modifier = Modifier.size(16.dp),
    )
    Spacer(Modifier.width(MiesDimens.space2))
    Text(
      text = title,
      style = MiesTheme.typography.body.copy(fontWeight = FontWeight.SemiBold),
      color = colors.textPrimary,
      modifier = Modifier.weight(1f),
    )
    if (trailingSwitch != null) {
      trailingSwitch()
      Spacer(Modifier.width(MiesDimens.space2))
    }
    Icon(
      imageVector = if (expanded) MiesIcons.ChevronUp else MiesIcons.ChevronDown,
      contentDescription = title,
      tint = colors.iconSecondary,
      modifier = Modifier.size(16.dp),
    )
  }
}

@Composable
private fun MenuToggleRow(
  label: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
  testTag: String? = null,
) {
  val colors = MiesTheme.colors
  Row(
    modifier = modifier.fillMaxWidth().padding(vertical = 5.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MiesTheme.typography.secondary,
      color = colors.textPrimary,
      modifier = Modifier.weight(1f).padding(end = MiesDimens.space2),
    )
    MiesSwitch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      contentDescription = label,
      testTag = testTag,
    )
  }
}

@Composable
private fun TimeStepperRow(
  label: String,
  formattedTime: String,
  onDecrease: () -> Unit,
  onIncrease: () -> Unit,
  testTagPrefix: String,
) {
  val colors = MiesTheme.colors
  val boxShape = RoundedCornerShape(MiesDimens.radiusButton)
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = label,
      style = MiesTheme.typography.secondary,
      color = colors.textSecondary,
    )
    Row(
      modifier =
        Modifier.clip(boxShape)
          .background(colors.surface)
          .border(MiesDimens.borderWidth, colors.border, boxShape),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      MiesIconButton(
        icon = MiesIcons.Minus,
        contentDescription = label,
        onClick = onDecrease,
        iconSize = 14.dp,
        touchSize = 32.dp,
        testTag = "${testTagPrefix}_minus",
      )
      Text(
        text = formattedTime,
        style = MiesTheme.typography.body.copy(fontWeight = FontWeight.Medium),
        color = colors.textPrimary,
        modifier = Modifier.padding(horizontal = MiesDimens.space2),
      )
      MiesIconButton(
        icon = MiesIcons.Plus,
        contentDescription = label,
        onClick = onIncrease,
        iconSize = 14.dp,
        touchSize = 32.dp,
        testTag = "${testTagPrefix}_plus",
      )
    }
  }
}

@Composable
private fun SpeedLimitControlRow(
  label: String,
  capLabel: String,
  value: Int,
  unit: SpeedUnit,
  onValueChange: (Int) -> Unit,
  onUnitChange: (SpeedUnit) -> Unit,
  testTagPrefix: String,
) {
  val colors = MiesTheme.colors
  val maxVal = if (unit == SpeedUnit.KB_S) 50000 else 500
  val step = if (unit == SpeedUnit.KB_S) 64 else 1

  Column(verticalArrangement = Arrangement.spacedBy(MiesDimens.space1)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = label,
        style = MiesTheme.typography.secondary,
        color = colors.textSecondary,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        SpeedUnit.entries.forEach { candidate ->
          MiesSelectableChip(
            label = candidate.label,
            selected = candidate == unit,
            onClick = { onUnitChange(candidate) },
            testTag = "${testTagPrefix}_unit_${candidate.name.lowercase()}",
          )
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = capLabel,
        style = MiesTheme.typography.caption,
        color = colors.textTertiary,
      )
      MiesNumericStepper(
        title = "$label (${unit.label})",
        value = value,
        minValue = 1,
        maxValue = maxVal,
        step = step,
        suffix = unit.label,
        onValueChange = onValueChange,
        testTagPrefix = testTagPrefix,
      )
    }
  }
}
