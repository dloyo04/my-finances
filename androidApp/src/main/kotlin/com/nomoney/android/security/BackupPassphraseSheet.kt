package com.nomoney.android.security

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.sp
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.dimension.dockClearance
import com.nomoney.ui.color.onColorFor
import com.nomoney.ui.modal.NoMoneyBottomSheet

/**
 * Prompts the user for an optional AES-256-GCM passphrase before exporting a JSON backup.
 */
@Composable
fun ExportBackupEncryptionSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    onConfirmEncrypted: (passphrase: String) -> Unit,
    onConfirmPlaintext: () -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography
    var passphrase by remember(visible) { mutableStateOf("") }
    var confirm by remember(visible) { mutableStateOf("") }
    var error by remember(visible) { mutableStateOf<String?>(null) }

    NoMoneyBottomSheet(visible = visible, onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.xl, vertical = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            BasicText(
                text = "CIFRAR RESPALDO (AES-256)",
                style = typography.display.copy(fontSize = 16.sp, color = colors.onSurface),
            )
            BasicText(
                text = "Protege tu archivo de respaldo con contraseña antes de guardarlo.",
                style = typography.caption.copy(color = colors.onSurfaceVariant),
            )
            PassphraseField(
                label = "CONTRASEÑA (MÍN. 6 CARACTERES)",
                value = passphrase,
                onValueChange = {
                    passphrase = it
                    error = null
                },
            )
            PassphraseField(
                label = "CONFIRMAR CONTRASEÑA",
                value = confirm,
                onValueChange = {
                    confirm = it
                    error = null
                },
            )
            if (error != null) {
                BasicText(
                    text = error!!,
                    style = typography.caption.copy(color = colors.primary),
                )
            }
            val canEncrypt = passphrase.length >= 6 && confirm.length >= 6
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(NoMoneyTheme.shapes.pill)
                    .background(
                        if (canEncrypt) colors.primary.copy(alpha = 0.70f) else colors.surfaceVariant.copy(alpha = 0.40f),
                        NoMoneyTheme.shapes.pill,
                    )
                    .clickable(enabled = canEncrypt) {
                        if (passphrase != confirm) {
                            error = "Las contraseñas no coinciden."
                        } else {
                            onConfirmEncrypted(passphrase)
                        }
                    }
                    .padding(vertical = spacing.md),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = "EXPORTAR CIFRADO",
                    style = typography.monoLabel.copy(
                        color = if (canEncrypt) onColorFor(colors.primary) else colors.onSurface3,
                    ),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(NoMoneyTheme.shapes.pill)
                    .background(colors.surfaceVariant.copy(alpha = 0.70f), NoMoneyTheme.shapes.pill)
                    .clickable(onClick = onConfirmPlaintext)
                    .padding(vertical = spacing.md),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = "EXPORTAR SIN CIFRAR",
                    style = typography.monoLabel.copy(color = colors.onSurface),
                )
            }
            Spacer(modifier = Modifier.height(dockClearance))
        }
    }
}

/**
 * Prompts the user for the passphrase to decrypt an AES-256-GCM encrypted backup file.
 */
@Composable
fun ImportBackupPassphraseSheet(
    visible: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onConfirmPassphrase: (String) -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography
    var passphrase by remember(visible) { mutableStateOf("") }

    NoMoneyBottomSheet(visible = visible, onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.xl, vertical = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            BasicText(
                text = "RESPALDO CIFRADO",
                style = typography.display.copy(fontSize = 16.sp, color = colors.onSurface),
            )
            BasicText(
                text = "Ingresa la contraseña con la que cifraste este respaldo para restaurarlo.",
                style = typography.caption.copy(color = colors.onSurfaceVariant),
            )
            PassphraseField(
                label = "CONTRASEÑA",
                value = passphrase,
                onValueChange = { passphrase = it },
            )
            if (errorMessage != null) {
                BasicText(
                    text = errorMessage,
                    style = typography.caption.copy(color = colors.primary),
                )
            }
            val canSubmit = passphrase.isNotEmpty()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(NoMoneyTheme.shapes.pill)
                    .background(
                        if (canSubmit) colors.primary.copy(alpha = 0.70f) else colors.surfaceVariant.copy(alpha = 0.40f),
                        NoMoneyTheme.shapes.pill,
                    )
                    .clickable(enabled = canSubmit) { onConfirmPassphrase(passphrase) }
                    .padding(vertical = spacing.md),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = "DESCIFRAR Y RESTAURAR",
                    style = typography.monoLabel.copy(
                        color = if (canSubmit) onColorFor(colors.primary) else colors.onSurface3,
                    ),
                )
            }
            Spacer(modifier = Modifier.height(dockClearance))
        }
    }
}

@Composable
private fun PassphraseField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography

    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
        BasicText(text = label, style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            cursorBrush = SolidColor(colors.primary),
            textStyle = typography.bodyStrong.copy(color = colors.onSurface),
            modifier = Modifier
                .fillMaxWidth()
                .clip(NoMoneyTheme.shapes.input)
                .background(colors.surfaceVariant.copy(alpha = 0.40f), NoMoneyTheme.shapes.input)
                .padding(horizontal = spacing.md, vertical = spacing.md),
        )
    }
}
