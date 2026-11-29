package com.example.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.MiesDialog
import com.example.ui.components.MiesIconButton
import com.example.ui.components.MiesIcons
import com.example.ui.components.MiesPrimaryButton
import com.example.ui.components.MiesTextButton
import com.example.ui.components.MiesTextField
import com.example.ui.model.PendingHttpPrompt
import com.example.ui.theme.MiesDimens
import com.example.ui.theme.MiesTheme

@Composable
fun HttpPromptDialogHost(
  prompt: PendingHttpPrompt?,
  showIcons: Boolean,
  onSubmitAuth: (taskId: String, username: String, password: String) -> Unit,
  onApproveSecurity: (taskId: String) -> Unit,
  onDismissPrompt: (taskId: String) -> Unit,
) {
  when (prompt) {
    null -> Unit
    is PendingHttpPrompt.AuthRequired ->
      HttpAuthPromptDialog(
        prompt = prompt,
        showIcons = showIcons,
        onSubmit = { user, pass -> onSubmitAuth(prompt.taskId, user, pass) },
        onDismiss = { onDismissPrompt(prompt.taskId) },
      )
    is PendingHttpPrompt.InsecureRedirect ->
      InsecureRedirectPromptDialog(
        prompt = prompt,
        showIcons = showIcons,
        onConfirm = { onApproveSecurity(prompt.taskId) },
        onDismiss = { onDismissPrompt(prompt.taskId) },
      )
    is PendingHttpPrompt.UntrustedSsl ->
      UntrustedSslPromptDialog(
        prompt = prompt,
        showIcons = showIcons,
        onConfirm = { onApproveSecurity(prompt.taskId) },
        onDismiss = { onDismissPrompt(prompt.taskId) },
      )
  }
}

@Composable
private fun HttpAuthPromptDialog(
  prompt: PendingHttpPrompt.AuthRequired,
  showIcons: Boolean,
  onSubmit: (username: String, password: String) -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = MiesTheme.colors
  val strings = MiesTheme.strings
  var username by remember(prompt.taskId, prompt.previousUsername) {
    mutableStateOf(prompt.previousUsername)
  }
  var password by remember(prompt.taskId) { mutableStateOf("") }
  var passwordVisible by remember(prompt.taskId) { mutableStateOf(false) }

  val canSubmit = username.isNotBlank() || password.isNotEmpty()

  MiesDialog(
    title = if (prompt.isProxy) strings.httpProxyAuthTitle else strings.httpAuthTitle,
    subtitle = strings.httpAuthSubtitleFormat.format(prompt.host),
    onDismiss = onDismiss,
    actions = {
      MiesTextButton(
        text = strings.cancel,
        onClick = onDismiss,
        testTag = "http_auth_cancel",
      )
      MiesPrimaryButton(
        text = strings.httpSignInDownload,
        icon = if (showIcons) MiesIcons.Lock else null,
        enabled = canSubmit,
        onClick = { onSubmit(username.trim(), password) },
        testTag = "http_auth_submit",
      )
    },
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(MiesDimens.space3),
    ) {
      PromptInfoBox(
        rows =
          buildList {
            add(strings.filesLabel to prompt.fileName)
            add(strings.hostLabel to prompt.host)
            if (!prompt.realm.isNullOrBlank()) {
              add(strings.httpRealmPrefix to prompt.realm)
            }
          }
      )

      if (prompt.wrongCredentials) {
        Text(
          text = strings.httpAuthWrongCredentials,
          style = MiesTheme.typography.secondary.copy(fontWeight = FontWeight.Medium),
          color = colors.accent,
        )
      }

      MiesTextField(
        value = username,
        onValueChange = { username = it },
        label = strings.httpUsernameLabel,
        placeholder = strings.httpUsernamePlaceholder,
        leadingIcon = MiesIcons.Lock,
        testTag = "http_auth_username",
      )

      MiesTextField(
        value = password,
        onValueChange = { password = it },
        label = strings.httpPasswordLabel,
        placeholder = strings.httpPasswordPlaceholder,
        visualTransformation =
          if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        trailingContent = {
          MiesIconButton(
            icon = if (passwordVisible) MiesIcons.EyeOff else MiesIcons.Eye,
            contentDescription =
              if (passwordVisible) strings.hidePasswordDesc else strings.showPasswordDesc,
            onClick = { passwordVisible = !passwordVisible },
            iconSize = 16.dp,
            touchSize = 32.dp,
            showTooltip = false,
            testTag = "http_auth_toggle_password",
          )
        },
        testTag = "http_auth_password",
      )
    }
  }
}

@Composable
private fun InsecureRedirectPromptDialog(
  prompt: PendingHttpPrompt.InsecureRedirect,
  showIcons: Boolean,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = MiesTheme.colors
  val strings = MiesTheme.strings

  MiesDialog(
    title = strings.unsafeRedirectTitle,
    subtitle = strings.unsafeRedirectSubtitle,
    onDismiss = onDismiss,
    actions = {
      MiesTextButton(
        text = strings.cancel,
        onClick = onDismiss,
        testTag = "unsafe_redirect_cancel",
      )
      MiesPrimaryButton(
        text = strings.continueAnyway,
        icon = if (showIcons) MiesIcons.AlertTriangle else null,
        onClick = onConfirm,
        testTag = "unsafe_redirect_continue",
      )
    },
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(MiesDimens.space3),
    ) {
      WarningBanner(text = strings.unsafeRedirectDescription)
      PromptInfoBox(
        rows =
          listOf(
            strings.filesLabel to prompt.fileName,
            strings.unsafeRedirectFromLabel to prompt.fromUrl,
            strings.unsafeRedirectToLabel to prompt.toUrl,
          ),
        highlightLastValueColor = colors.accent,
      )
    }
  }
}

@Composable
private fun UntrustedSslPromptDialog(
  prompt: PendingHttpPrompt.UntrustedSsl,
  showIcons: Boolean,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  val strings = MiesTheme.strings

  MiesDialog(
    title = strings.untrustedSslTitle,
    subtitle = strings.untrustedSslSubtitle,
    onDismiss = onDismiss,
    actions = {
      MiesTextButton(
        text = strings.cancel,
        onClick = onDismiss,
        testTag = "untrusted_ssl_cancel",
      )
      MiesPrimaryButton(
        text = strings.continueAnyway,
        icon = if (showIcons) MiesIcons.ShieldCheck else null,
        onClick = onConfirm,
        testTag = "untrusted_ssl_continue",
      )
    },
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(MiesDimens.space3),
    ) {
      WarningBanner(text = strings.untrustedSslDescription)
      PromptInfoBox(
        rows =
          buildList {
            add(strings.filesLabel to prompt.fileName)
            add(strings.hostLabel to prompt.host)
            add(strings.sslReasonLabel to prompt.reason)
            if (!prompt.certIssuer.isNullOrBlank()) {
              add(strings.sslIssuerLabel to prompt.certIssuer)
            }
            if (!prompt.certSha256.isNullOrBlank()) {
              add(strings.sslFingerprintLabel to prompt.certSha256)
            }
          }
      )
    }
  }
}

@Composable
private fun WarningBanner(text: String) {
  val colors = MiesTheme.colors
  val shape = RoundedCornerShape(MiesDimens.radiusButton)
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clip(shape)
        .background(colors.accentContainer)
        .border(MiesDimens.borderWidth, colors.accent.copy(alpha = 0.5f), shape)
        .padding(MiesDimens.space3),
    verticalAlignment = Alignment.Top,
  ) {
    Icon(
      imageVector = MiesIcons.AlertTriangle,
      contentDescription = null,
      tint = colors.accent,
      modifier = Modifier.padding(top = 1.dp).size(18.dp),
    )
    Spacer(Modifier.width(MiesDimens.space2))
    Text(
      text = text,
      style = MiesTheme.typography.secondary,
      color = colors.textPrimary,
      modifier = Modifier.weight(1f),
    )
  }
}

@Composable
private fun PromptInfoBox(
  rows: List<Pair<String, String>>,
  highlightLastValueColor: androidx.compose.ui.graphics.Color? = null,
) {
  val colors = MiesTheme.colors
  val shape = RoundedCornerShape(MiesDimens.radiusButton)
  Column(
    modifier =
      Modifier.fillMaxWidth()
        .clip(shape)
        .background(colors.surface)
        .border(MiesDimens.borderWidth, colors.border, shape)
        .padding(MiesDimens.space3),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    rows.forEachIndexed { index, (label, value) ->
      val valueColor =
        if (highlightLastValueColor != null && index == rows.lastIndex) highlightLastValueColor
        else colors.textSecondary
      Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Text(
          text = "$label:",
          style = MiesTheme.typography.caption.copy(fontWeight = FontWeight.Medium),
          color = colors.textTertiary,
          modifier = Modifier.padding(end = MiesDimens.space2),
        )
        Text(
          text = value,
          style = MiesTheme.typography.caption,
          color = valueColor,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}
