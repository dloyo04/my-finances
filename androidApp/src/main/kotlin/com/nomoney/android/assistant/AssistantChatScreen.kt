package com.nomoney.android.assistant

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.CaretLeft
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.dimension.dockClearance
import com.nomoney.ui.button.CompactActionButton
import com.nomoney.ui.button.FilledButton
import com.nomoney.ui.chip.PixelActionChip
import com.nomoney.ui.icon.NoMoneyIcon
import com.nomoney.ui.field.NoMoneyTextField
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.time.Clock

private val suggestedPrompts = listOf(
    "¿En qué categorías gasté más este mes?",
    "¿Cuánto gasté respecto al mes anterior?",
    "¿Cuánto dinero disponible tengo hoy?",
    "¿Qué compromisos y recurrentes vienen pronto?",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AssistantChatScreen(
    activeProfileId: String?,
    chatService: LocalFinancialChatService,
    hasActiveLocalModel: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val shapes = NoMoneyTheme.shapes
    val typography = NoMoneyTheme.typography
    val scope = rememberCoroutineScope()

    var input by remember { mutableStateOf("") }
    var messages by remember { mutableStateOf<List<AssistantChatMessage>>(emptyList()) }
    var busyJob by remember { mutableStateOf<Job?>(null) }

    // Clear conversation history whenever the active profile changes to guarantee isolation.
    LaunchedEffect(activeProfileId) {
        busyJob?.cancel()
        busyJob = null
        messages = emptyList()
    }

    fun send(question: String) {
        val clean = question.trim()
        if (clean.isEmpty() || busyJob != null) return
        val userMsg = AssistantChatMessage(
            id = "user-${Clock.System.now().toEpochMilliseconds()}",
            fromUser = true,
            text = clean,
        )
        messages = messages + userMsg
        input = ""
        busyJob = scope.launch {
            try {
                val reply = chatService.answer(clean)
                messages = messages + reply
            } finally {
                busyJob = null
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = spacing.xl, vertical = spacing.lg)
            .padding(bottom = dockClearance),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceVariant)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                NoMoneyIcon(
                    icon = PhosphorIcons.Regular.CaretLeft,
                    contentDescription = "Volver",
                    tint = colors.onSurface,
                    size = 18.dp,
                )
            }
            Column {
                BasicText(
                    text = "ASISTENTE LOCAL",
                    style = typography.display.copy(fontSize = 18.sp, color = colors.onSurface),
                )
                BasicText(
                    text = if (hasActiveLocalModel) "IA LOCAL ACTIVA · SOLO LECTURA" else "MODO DETERMINISTA OFFLINE · SOLO LECTURA",
                    style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                )
            }
        }

        if (messages.isEmpty()) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                suggestedPrompts.forEach { prompt ->
                    PixelActionChip(
                        label = prompt,
                        highlighted = false,
                        onClick = { send(prompt) },
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(vertical = spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            items(messages, key = { it.id }) { msg ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shapes.card)
                        .background(if (msg.fromUser) colors.surfaceVariant else colors.surface.copy(alpha = 0.55f))
                        .padding(spacing.md),
                    verticalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    BasicText(
                        text = if (msg.fromUser) "TÚ" else if (msg.usedLocalModel) "NOMONEY IA" else "NOMONEY OFFLINE",
                        style = typography.monoLabel.copy(color = if (msg.fromUser) colors.onSurfaceVariant else colors.primary),
                    )
                    BasicText(
                        text = msg.text,
                        style = typography.body.copy(color = colors.onSurface),
                    )
                    if (msg.evidence != null) {
                        BasicText(
                            text = msg.evidence,
                            style = typography.caption.copy(color = colors.onSurfaceVariant),
                        )
                    }
                }
            }
        }

        if (busyJob != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    text = "Analizando datos del perfil activo...",
                    style = typography.caption.copy(color = colors.onSurfaceVariant),
                )
                CompactActionButton(
                    label = "Cancelar",
                    onClick = {
                        busyJob?.cancel()
                        busyJob = null
                    },
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NoMoneyTextField(
                value = input,
                onValueChange = { input = it },
                label = "Consulta",
                placeholder = "Pregunta sobre tus finanzas...",
                modifier = Modifier.weight(1f),
            )
            FilledButton(
                label = "Enviar",
                enabled = input.isNotBlank() && busyJob == null,
                onClick = { send(input) },
            )
        }
    }
}
