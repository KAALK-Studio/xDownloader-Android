package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.MiesDimens
import com.example.ui.theme.MiesTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MiesTooltip(
  text: String,
  enabled: Boolean = true,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  if (!enabled || text.isBlank()) {
    content()
    return
  }
  val colors = MiesTheme.colors
  val tooltipState = rememberTooltipState()
  TooltipBox(
    positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
    tooltip = {
      PlainTooltip(
        containerColor = colors.surfaceElevated,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(MiesDimens.radiusButton),
        shadowElevation = 2.dp,
        modifier =
          Modifier.border(
            MiesDimens.borderWidth,
            colors.border,
            RoundedCornerShape(MiesDimens.radiusButton),
          ),
      ) {
        Text(
          text = text,
          style = MiesTheme.typography.caption.copy(fontWeight = FontWeight.Medium),
          color = colors.textPrimary,
        )
      }
    },
    state = tooltipState,
    modifier = modifier,
    content = content,
  )
}

@Composable
fun MiesPrimaryButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  destructive: Boolean = false,
  icon: ImageVector? = null,
  testTag: String? = null,
) {
  val colors = MiesTheme.colors
  val shape = RoundedCornerShape(MiesDimens.radiusButton)
  val bg =
    when {
      !enabled -> colors.disabled
      else -> colors.accent
    }
  val fg = if (enabled) colors.onAccent else colors.textTertiary

  Row(
    modifier =
      modifier
        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
        .heightIn(min = 40.dp)
        .clip(shape)
        .background(bg)
        .clickable(
          enabled = enabled,
          role = Role.Button,
          interactionSource = remember { MutableInteractionSource() },
          indication = ripple(color = fg),
          onClick = onClick,
        )
        .padding(horizontal = MiesDimens.space4, vertical = MiesDimens.space2),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center,
  ) {
    if (icon != null) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = fg,
        modifier = Modifier.size(18.dp),
      )
      Spacer(Modifier.width(MiesDimens.space2))
    }
    Text(
      text = text,
      style = MiesTheme.typography.button,
      color = fg,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
fun MiesSecondaryButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  destructive: Boolean = false,
  icon: ImageVector? = null,
  testTag: String? = null,
) {
  val colors = MiesTheme.colors
  val shape = RoundedCornerShape(MiesDimens.radiusButton)
  val fg = if (enabled) colors.textPrimary else colors.disabled
  val borderColor = if (enabled) colors.border else colors.divider

  Row(
    modifier =
      modifier
        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
        .heightIn(min = 40.dp)
        .clip(shape)
        .background(colors.surface)
        .border(MiesDimens.borderWidth, borderColor, shape)
        .clickable(
          enabled = enabled,
          role = Role.Button,
          interactionSource = remember { MutableInteractionSource() },
          indication = ripple(color = fg),
          onClick = onClick,
        )
        .padding(horizontal = MiesDimens.space4, vertical = MiesDimens.space2),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center,
  ) {
    if (icon != null) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = fg,
        modifier = Modifier.size(18.dp),
      )
      Spacer(Modifier.width(MiesDimens.space2))
    }
    Text(
      text = text,
      style = MiesTheme.typography.button,
      color = fg,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
fun MiesTextButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  color: Color? = null,
  testTag: String? = null,
) {
  val colors = MiesTheme.colors
  val shape = RoundedCornerShape(MiesDimens.radiusButton)
  val fg =
    when {
      !enabled -> colors.disabled
      color != null -> color
      else -> colors.accent
    }

  Box(
    modifier =
      modifier
        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
        .heightIn(min = 40.dp)
        .clip(shape)
        .clickable(
          enabled = enabled,
          role = Role.Button,
          interactionSource = remember { MutableInteractionSource() },
          indication = ripple(color = fg),
          onClick = onClick,
        )
        .padding(horizontal = MiesDimens.space3, vertical = MiesDimens.space2),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = text,
      style = MiesTheme.typography.button,
      color = fg,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
fun MiesIconButton(
  icon: ImageVector,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  selected: Boolean = false,
  tint: Color? = null,
  iconSize: Dp = 20.dp,
  touchSize: Dp = MiesDimens.minTouchTarget,
  showTooltip: Boolean = true,
  testTag: String? = null,
) {
  val colors = MiesTheme.colors
  val shape = RoundedCornerShape(MiesDimens.radiusSmallContainer)
  val resolvedTint =
    when {
      !enabled -> colors.disabled
      tint != null -> tint
      selected -> colors.accent
      else -> colors.iconPrimary
    }

  MiesTooltip(text = contentDescription, enabled = showTooltip, modifier = modifier) {
    Box(
      modifier =
        Modifier.then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
          .size(touchSize)
          .clip(shape)
          .then(
            if (selected) {
              Modifier.background(colors.accentContainer)
                .border(MiesDimens.borderWidth, colors.accent.copy(alpha = 0.45f), shape)
            } else {
              Modifier
            }
          )
          .clickable(
            enabled = enabled,
            role = Role.Button,
            interactionSource = remember { MutableInteractionSource() },
            indication = ripple(bounded = true, color = resolvedTint),
            onClick = onClick,
          )
          .semantics { this.contentDescription = contentDescription },
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = resolvedTint,
        modifier = Modifier.size(iconSize),
      )
    }
  }
}

@Composable
fun MiesOutlinedIconButton(
  icon: ImageVector,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  primary: Boolean = false,
  destructive: Boolean = false,
  buttonSize: Dp = 40.dp,
  iconSize: Dp = 18.dp,
  showTooltip: Boolean = true,
  testTag: String? = null,
) {
  val colors = MiesTheme.colors
  val shape = RoundedCornerShape(MiesDimens.radiusButton)
  val bg =
    when {
      !enabled -> colors.disabled
      primary -> colors.accent
      else -> colors.surface
    }
  val borderColor =
    when {
      !enabled -> colors.divider
      primary -> colors.accent
      else -> colors.border
    }
  val fg =
    when {
      !enabled -> colors.textTertiary
      primary -> colors.onAccent
      else -> colors.iconPrimary
    }

  MiesTooltip(text = contentDescription, enabled = showTooltip, modifier = modifier) {
    Box(
      modifier =
        Modifier.then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
          .size(buttonSize)
          .clip(shape)
          .background(bg)
          .border(MiesDimens.borderWidth, borderColor, shape)
          .clickable(
            enabled = enabled,
            role = Role.Button,
            interactionSource = remember { MutableInteractionSource() },
            indication = ripple(color = fg),
            onClick = onClick,
          )
          .semantics { this.contentDescription = contentDescription },
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = fg,
        modifier = Modifier.size(iconSize),
      )
    }
  }
}

@Composable
fun MiesAdaptiveActionButton(
  icon: ImageVector,
  label: String,
  contentDescription: String,
  showLabel: Boolean,
  showIcon: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  primary: Boolean = false,
  highlighted: Boolean = false,
  destructive: Boolean = false,
  tint: Color? = null,
  buttonSize: Dp = 38.dp,
  iconSize: Dp = 17.dp,
  showTooltip: Boolean = !showLabel,
  surfaceBackground: Boolean = true,
  testTag: String? = null,
) {
  val colors = MiesTheme.colors
  val shape = RoundedCornerShape(MiesDimens.radiusButton)
  val effectiveShowIcon = !showLabel || showIcon
  val bg =
    when {
      !enabled -> if (surfaceBackground) colors.disabled else Color.Transparent
      primary -> colors.accent
      highlighted -> colors.accentContainer
      surfaceBackground -> colors.surface
      else -> Color.Transparent
    }
  val borderColor =
    when {
      !enabled -> if (surfaceBackground) colors.divider else Color.Transparent
      primary -> colors.accent
      highlighted -> colors.accent
      surfaceBackground -> colors.border
      else -> Color.Transparent
    }
  val fg =
    when {
      !enabled -> if (surfaceBackground) colors.textTertiary else colors.disabled
      tint != null -> tint
      primary -> colors.onAccent
      highlighted -> colors.accent
      else -> if (showLabel) colors.textPrimary else colors.iconPrimary
    }

  MiesTooltip(text = contentDescription, enabled = showTooltip, modifier = modifier) {
    Row(
      modifier =
        Modifier.then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
          .then(
            if (!showLabel) {
              Modifier.size(buttonSize)
            } else {
              Modifier.height(buttonSize).widthIn(min = buttonSize)
            }
          )
          .clip(shape)
          .background(bg)
          .then(
            if (borderColor != Color.Transparent) {
              Modifier.border(MiesDimens.borderWidth, borderColor, shape)
            } else {
              Modifier
            }
          )
          .clickable(
            enabled = enabled,
            role = Role.Button,
            interactionSource = remember { MutableInteractionSource() },
            indication = ripple(color = fg),
            onClick = onClick,
          )
          .then(
            if (showLabel) {
              Modifier.padding(horizontal = 10.dp)
            } else {
              Modifier
            }
          )
          .semantics { this.contentDescription = contentDescription },
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      if (effectiveShowIcon) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = fg,
          modifier = Modifier.size(iconSize),
        )
      }
      if (showLabel) {
        if (effectiveShowIcon) {
          Spacer(Modifier.width(5.dp))
        }
        Text(
          text = label,
          style = MiesTheme.typography.secondary.copy(fontWeight = FontWeight.Medium),
          color = fg,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
fun MiesDropdownChip(
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  leadingIcon: ImageVector? = null,
  active: Boolean = false,
  testTag: String? = null,
) {
  val colors = MiesTheme.colors
  val shape = RoundedCornerShape(MiesDimens.radiusButton)
  val bg = if (active) colors.accentContainer else colors.surfaceElevated
  val border = if (active) colors.accent.copy(alpha = 0.5f) else colors.border
  val fg = if (active) colors.textPrimary else colors.textPrimary

  Row(
    modifier =
      modifier
        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
        .heightIn(min = 36.dp)
        .clip(shape)
        .background(bg)
        .border(MiesDimens.borderWidth, border, shape)
        .clickable(
          role = Role.Button,
          interactionSource = remember { MutableInteractionSource() },
          indication = ripple(color = colors.accent),
          onClick = onClick,
        )
        .padding(horizontal = MiesDimens.space3, vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (leadingIcon != null) {
      Icon(
        imageVector = leadingIcon,
        contentDescription = null,
        tint = if (active) colors.accent else colors.iconSecondary,
        modifier = Modifier.size(16.dp),
      )
      Spacer(Modifier.width(6.dp))
    }
    Text(
      text = label,
      style = MiesTheme.typography.secondary,
      color = fg,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Spacer(Modifier.width(MiesDimens.space1))
    Icon(
      imageVector = MiesIcons.ChevronDown,
      contentDescription = null,
      tint = colors.iconSecondary,
      modifier = Modifier.size(14.dp),
    )
  }
}

@Composable
fun MiesTextField(
  value: String,
  onValueChange: (String) -> Unit,
  placeholder: String,
  modifier: Modifier = Modifier,
  label: String? = null,
  singleLine: Boolean = true,
  minLines: Int = 1,
  maxLines: Int = if (singleLine) 1 else 6,
  leadingIcon: ImageVector? = null,
  trailingContent: (@Composable RowScope.() -> Unit)? = null,
  visualTransformation: VisualTransformation = VisualTransformation.None,
  keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
  testTag: String? = null,
) {
  val colors = MiesTheme.colors
  val shape = RoundedCornerShape(MiesDimens.radiusInput)
  var focused by remember { mutableStateOf(false) }
  val isMultiLine = !singleLine || minLines > 1

  Column(modifier = modifier) {
    if (label != null) {
      Text(
        text = label,
        style = MiesTheme.typography.secondary,
        color = colors.textSecondary,
        modifier = Modifier.padding(bottom = MiesDimens.space1),
      )
    }
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .heightIn(min = if (isMultiLine) 104.dp else 44.dp)
          .clip(shape)
          .background(colors.surface)
          .border(
            width = MiesDimens.borderWidth,
            color = if (focused) colors.accent else colors.border,
            shape = shape,
          )
          .padding(horizontal = MiesDimens.space3, vertical = MiesDimens.space2),
      verticalAlignment = if (isMultiLine) Alignment.Top else Alignment.CenterVertically,
    ) {
      if (leadingIcon != null) {
        Icon(
          imageVector = leadingIcon,
          contentDescription = null,
          tint = colors.iconSecondary,
          modifier =
            Modifier.padding(top = if (isMultiLine) 2.dp else 0.dp).size(18.dp),
        )
        Spacer(Modifier.width(MiesDimens.space2))
      }
      Box(
        modifier = Modifier.weight(1f).padding(top = if (isMultiLine) 2.dp else 0.dp),
        contentAlignment = if (isMultiLine) Alignment.TopStart else Alignment.CenterStart,
      ) {
        if (value.isEmpty()) {
          Text(
            text = placeholder,
            style = MiesTheme.typography.body,
            color = colors.textTertiary,
            maxLines = if (isMultiLine) 4 else 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        BasicTextField(
          value = value,
          onValueChange = onValueChange,
          singleLine = singleLine,
          minLines = minLines,
          maxLines = maxLines,
          keyboardOptions = keyboardOptions,
          visualTransformation = visualTransformation,
          textStyle = MiesTheme.typography.body.copy(color = colors.textPrimary),
          cursorBrush = SolidColor(colors.accent),
          modifier =
            Modifier.fillMaxWidth()
              .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
              .onFocusChanged { focused = it.isFocused },
        )
      }
      if (trailingContent != null) {
        Spacer(Modifier.width(MiesDimens.space1))
        trailingContent()
      }
    }
  }
}

@Composable
fun MiesSwitch(
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
  contentDescription: String? = null,
  testTag: String? = null,
) {
  val colors = MiesTheme.colors
  val trackShape = RoundedCornerShape(12.dp)
  val thumbShape = RoundedCornerShape(9.dp)
  val trackColor = if (checked) colors.accent else colors.surface
  val borderColor = if (checked) colors.accent else colors.border
  val thumbColor = if (checked) colors.onAccent else colors.iconSecondary

  Box(
    modifier =
      modifier
        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
        .size(width = 44.dp, height = 24.dp)
        .clip(trackShape)
        .background(trackColor)
        .border(MiesDimens.borderWidth, borderColor, trackShape)
        .clickable(
          role = Role.Switch,
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = { onCheckedChange(!checked) },
        )
        .then(
          if (contentDescription != null) {
            Modifier.semantics { this.contentDescription = contentDescription }
          } else {
            Modifier
          }
        )
        .padding(3.dp),
    contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
  ) {
    Box(modifier = Modifier.size(16.dp).clip(thumbShape).background(thumbColor))
  }
}

@Composable
fun MiesCheckbox(
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
  indeterminate: Boolean = false,
  contentDescription: String = MiesTheme.strings.select,
  testTag: String? = null,
) {
  val colors = MiesTheme.colors
  val shape = RoundedCornerShape(MiesDimens.radiusSmall)
  val active = checked || indeterminate
  val bg = if (active) colors.accent else colors.surface
  val border = if (active) colors.accent else colors.border

  Box(
    modifier =
      modifier
        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
        .size(20.dp)
        .clip(shape)
        .background(bg)
        .border(MiesDimens.borderWidth, border, shape)
        .clickable(
          role = Role.Checkbox,
          interactionSource = remember { MutableInteractionSource() },
          indication = ripple(bounded = false, radius = 20.dp, color = colors.accent),
          onClick = { onCheckedChange(!checked) },
        )
        .semantics { this.contentDescription = contentDescription },
    contentAlignment = Alignment.Center,
  ) {
    when {
      checked ->
        Icon(
          imageVector = MiesIcons.Check,
          contentDescription = null,
          tint = colors.onAccent,
          modifier = Modifier.size(14.dp),
        )
      indeterminate ->
        Icon(
          imageVector = MiesIcons.Minus,
          contentDescription = null,
          tint = colors.onAccent,
          modifier = Modifier.size(14.dp),
        )
    }
  }
}

@Composable
fun MiesLinearProgressBar(
  progress: Float,
  color: Color,
  modifier: Modifier = Modifier,
  height: Dp = 4.dp,
) {
  val colors = MiesTheme.colors
  val clamped = progress.coerceIn(0f, 1f)
  val shape = RoundedCornerShape(2.dp)

  Box(
    modifier = modifier.fillMaxWidth().height(height).clip(shape).background(colors.divider)
  ) {
    if (clamped > 0f) {
      Box(
        modifier =
          Modifier.fillMaxWidth(clamped).height(height).clip(shape).background(color)
      )
    }
  }
}

@Composable
fun MiesCard(
  modifier: Modifier = Modifier,
  backgroundColor: Color = MiesTheme.colors.surface,
  borderColor: Color = MiesTheme.colors.border,
  cornerRadius: Dp = MiesDimens.radiusCard,
  padding: PaddingValues = PaddingValues(MiesDimens.space3),
  content: @Composable ColumnScope.() -> Unit,
) {
  val shape = RoundedCornerShape(cornerRadius)
  Column(
    modifier =
      modifier
        .clip(shape)
        .background(backgroundColor)
        .border(BorderStroke(MiesDimens.borderWidth, borderColor), shape)
        .padding(padding),
    content = content,
  )
}

@Composable
fun MiesDialog(
  title: String,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
  compact: Boolean = false,
  actions: @Composable RowScope.() -> Unit,
  content: @Composable ColumnScope.() -> Unit,
) {
  val colors = MiesTheme.colors
  val shape = RoundedCornerShape(MiesDimens.radiusDialog)
  val bodyPad = if (compact) MiesDimens.space3 else MiesDimens.space4

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Column(
      modifier =
        modifier
          .imePadding()
          .navigationBarsPadding()
          .padding(
            horizontal = if (compact) MiesDimens.space3 else MiesDimens.space4,
            vertical = if (compact) MiesDimens.space3 else MiesDimens.space6,
          )
          .widthIn(min = 280.dp, max = 520.dp)
          .heightIn(max = 720.dp)
          .fillMaxWidth()
          .clip(shape)
          .background(colors.surfaceElevated)
          .border(MiesDimens.borderWidth, colors.border, shape)
    ) {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .padding(
              start = bodyPad,
              end = MiesDimens.space2,
              top = if (compact) MiesDimens.space2 else MiesDimens.space3,
              bottom = if (compact) MiesDimens.space2 else MiesDimens.space3,
            ),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = title,
            style = MiesTheme.typography.sectionTitle,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (subtitle != null) {
            Spacer(Modifier.height(2.dp))
            Text(
              text = subtitle,
              style = MiesTheme.typography.secondary,
              color = colors.textSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        MiesIconButton(
          icon = MiesIcons.Close,
          contentDescription = MiesTheme.strings.closeDialogDesc,
          onClick = onDismiss,
          iconSize = 18.dp,
          touchSize = 38.dp,
          testTag = "dialog_close_button",
        )
      }
      HorizontalDivider(thickness = MiesDimens.borderWidth, color = colors.border)
      Column(
        modifier = Modifier.weight(1f, fill = false).fillMaxWidth().padding(bodyPad),
        content = content,
      )
      HorizontalDivider(thickness = MiesDimens.borderWidth, color = colors.border)
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .background(colors.surface)
            .padding(
              horizontal = bodyPad,
              vertical = if (compact) MiesDimens.space2 else MiesDimens.space3,
            ),
        horizontalArrangement = Arrangement.spacedBy(MiesDimens.space2, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
        content = actions,
      )
    }
  }
}

@Composable
fun MiesSelectableChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  testTag: String? = null,
) {
  val colors = MiesTheme.colors
  val shape = RoundedCornerShape(MiesDimens.radiusButton)
  val bg = if (selected) colors.accentContainer else colors.surface
  val border = if (selected) colors.accent else colors.border
  val fg = if (selected) colors.textPrimary else colors.textSecondary

  Box(
    modifier =
      modifier
        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
        .heightIn(min = 34.dp)
        .clip(shape)
        .background(bg)
        .border(MiesDimens.borderWidth, border, shape)
        .clickable(
          role = Role.RadioButton,
          interactionSource = remember { MutableInteractionSource() },
          indication = ripple(color = colors.accent),
          onClick = onClick,
        )
        .padding(horizontal = MiesDimens.space3, vertical = 6.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      style = MiesTheme.typography.secondary,
      color = fg,
      maxLines = 1,
    )
  }
}

/**
 * Stepper control with `-` on the left, `+` on the right, and a tappable center value
 * that opens direct manual numeric entry when clicked.
 */
@Composable
fun MiesNumericStepper(
  title: String,
  value: Int,
  minValue: Int,
  maxValue: Int,
  step: Int = 1,
  suffix: String = "",
  compact: Boolean = false,
  onValueChange: (Int) -> Unit,
  modifier: Modifier = Modifier,
  testTagPrefix: String? = null,
) {
  val colors = MiesTheme.colors
  val boxShape = RoundedCornerShape(MiesDimens.radiusButton)
  var showManualInput by remember { mutableStateOf(false) }
  val controlSize = if (compact) 28.dp else 34.dp

  Row(
    modifier =
      modifier
        .clip(boxShape)
        .background(colors.surface)
        .border(MiesDimens.borderWidth, colors.border, boxShape),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    MiesIconButton(
      icon = MiesIcons.Minus,
      contentDescription = "Decrease $title",
      enabled = value > minValue,
      onClick = { onValueChange((value - step).coerceIn(minValue, maxValue)) },
      iconSize = if (compact) 12.dp else 14.dp,
      touchSize = controlSize,
      showTooltip = false,
      testTag = testTagPrefix?.let { "${it}_minus" },
    )
    Box(
      modifier =
        Modifier.then(if (testTagPrefix != null) Modifier.testTag("${testTagPrefix}_value") else Modifier)
          .heightIn(min = controlSize)
          .widthIn(min = if (compact) 42.dp else 52.dp)
          .clip(RoundedCornerShape(MiesDimens.radiusSmall))
          .clickable(
            role = Role.Button,
            interactionSource = remember { MutableInteractionSource() },
            indication = ripple(color = colors.accent),
            onClick = { showManualInput = true },
          )
          .semantics { contentDescription = "Enter $title manually" }
          .padding(horizontal = MiesDimens.space2),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = if (suffix.isEmpty()) "$value" else "$value $suffix",
        style =
          MiesTheme.typography.body.copy(
            fontWeight = FontWeight.Medium,
            fontFeatureSettings = "tnum",
          ),
        color = colors.textPrimary,
        maxLines = 1,
      )
    }
    MiesIconButton(
      icon = MiesIcons.Plus,
      contentDescription = "Increase $title",
      enabled = value < maxValue,
      onClick = { onValueChange((value + step).coerceIn(minValue, maxValue)) },
      iconSize = if (compact) 12.dp else 14.dp,
      touchSize = controlSize,
      showTooltip = false,
      testTag = testTagPrefix?.let { "${it}_plus" },
    )
  }

  if (showManualInput) {
    val strings = MiesTheme.strings
    var draft by remember(value) { mutableStateOf(value.toString()) }
    MiesDialog(
      title = title,
      subtitle = strings.enterValueRangeFormat.format(minValue, maxValue),
      onDismiss = { showManualInput = false },
      actions = {
        MiesTextButton(text = strings.cancel, onClick = { showManualInput = false })
        MiesPrimaryButton(
          text = strings.apply,
          onClick = {
            val parsed = draft.trim().toIntOrNull()
            if (parsed != null) {
              onValueChange(parsed.coerceIn(minValue, maxValue))
            }
            showManualInput = false
          },
          testTag = "manual_number_apply",
        )
      },
    ) {
      val inputShape = RoundedCornerShape(MiesDimens.radiusInput)
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .heightIn(min = 44.dp)
            .clip(inputShape)
            .background(colors.surface)
            .border(MiesDimens.borderWidth, colors.accent, inputShape)
            .padding(horizontal = MiesDimens.space3, vertical = MiesDimens.space2),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        BasicTextField(
          value = draft,
          onValueChange = { raw -> draft = raw.filter { it.isDigit() } },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          textStyle = MiesTheme.typography.body.copy(color = colors.textPrimary),
          cursorBrush = SolidColor(colors.accent),
          modifier = Modifier.weight(1f).testTag("manual_number_input"),
        )
        if (suffix.isNotEmpty()) {
          Spacer(Modifier.width(MiesDimens.space2))
          Text(text = suffix, style = MiesTheme.typography.secondary, color = colors.textSecondary)
        }
      }
    }
  }
}
