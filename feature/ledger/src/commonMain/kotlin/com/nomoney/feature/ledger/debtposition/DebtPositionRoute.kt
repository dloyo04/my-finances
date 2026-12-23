package com.nomoney.feature.ledger.debtposition

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.CaretLeft
import com.nomoney.designsystem.LocalSurfaceStyle
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.surface.SurfaceRole
import com.nomoney.ledger.domain.Account
import com.nomoney.ledger.domain.ActiveProfileConfig
import com.nomoney.ledger.domain.DebtDirection
import com.nomoney.ledger.domain.DebtMovementKind
import com.nomoney.ledger.repository.AccountRepository
import com.nomoney.ledger.repository.DebtRecord
import com.nomoney.ledger.repository.DebtRepository
import com.nomoney.ledger.repository.LinkedDebtMovement
import com.nomoney.money.CurrencyCode
import com.nomoney.money.CurrencyDefinition
import com.nomoney.money.Money
import com.nomoney.ui.button.PrimaryCtaButton
import com.nomoney.ui.feedback.LocalNoMoneyFeedback
import com.nomoney.ui.icon.NoMoneyIcon
import com.nomoney.ui.modal.PlatformBackHandler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import org.koin.compose.koinInject
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** Standard Nothing OS sub-screen circular back disc (`40dp`). */
private val routeHeaderButtonSize: Dp = 40.dp

/** Header red status dot diameter (`6dp`). */
private val routeHeaderDotSize: Dp = 6.dp

private sealed interface DebtPage {
    data object ListPage : DebtPage
    data object WaitingEdit : DebtPage
    data class Detail(val id: String) : DebtPage
    data class Create(val draft: DebtCreationDraft, val errors: Boolean = false) : DebtPage
    data class EditCommitment(
        val id: String,
        val expectedRevision: Long,
        val delivered: Money,
        val draft: DebtCreationDraft,
        val errors: Boolean = false,
    ) : DebtPage
    data class Movement(
        val commitmentId: String,
        val kind: DebtMovementKind,
        val draft: DebtMovementDraft,
        val revision: Long?,
        val originalTime: Instant?,
        val editing: Boolean,
        val errors: Boolean = false,
    ) : DebtPage
}

private data class DebtSnapshot(val records: List<DebtRecord>, val accounts: List<Account>)

/** The host owns navigation and refresh; aggregate mode is read-only until a profile is selected. */
@Composable
fun DebtPositionRoute(
    onBack: () -> Unit,
    onOpenLegacyMovements: () -> Unit,
    onEditEntry: (String) -> Unit,
    editEntryId: String? = null,
    onSaved: () -> Unit = {},
    dailyRate: (CurrencyCode, CurrencyCode) -> String? = { _, _ -> null },
) {
    val repository = koinInject<DebtRepository>()
    val profiles = koinInject<ActiveProfileConfig>()
    val accountRepository = koinInject<AccountRepository>()
    val feedback = LocalNoMoneyFeedback.current
    val profileId by profiles.activeProfileIdFlow.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val timeZone = remember { TimeZone.currentSystemDefault() }
    var page by remember(profileId, editEntryId) {
        mutableStateOf<DebtPage>(if (editEntryId == null) DebtPage.ListPage else DebtPage.WaitingEdit)
    }
    var snapshot by remember(profileId, editEntryId) { mutableStateOf<DebtSnapshot?>(null) }
    var loadingError by remember(profileId, editEntryId) { mutableStateOf(false) }
    var saveError by remember(profileId, editEntryId) { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var retry by remember(profileId, editEntryId) { mutableIntStateOf(0) }

    PlatformBackHandler(enabled = page is DebtPage.Detail || page is DebtPage.EditCommitment) {
        page = when (val current = page) {
            is DebtPage.EditCommitment -> DebtPage.Detail(current.id)
            else -> DebtPage.ListPage
        }
    }

    LaunchedEffect(repository, accountRepository, profileId, retry, editEntryId) {
        loadingError = false
        try {
            combine(repository.observe(profileId), accountRepository.getActive()) { records, accounts ->
                DebtSnapshot(records, accounts)
            }.collect { loaded ->
                snapshot = loaded
                if (page is DebtPage.WaitingEdit && editEntryId != null) {
                    val matches = loaded.records.flatMap { record ->
                        record.links.filter { it.movement.ledgerEntryId == editEntryId }.map { record to it }
                    }
                    val match = matches.singleOrNull()
                    if (match != null) {
                        val (record, link) = match
                        page = DebtPage.Movement(
                            record.commitment.id,
                            link.movement.kind,
                            debtEditDraft(link, timeZone),
                            link.revision,
                            link.occurredAt,
                            true,
                        )
                    }
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Throwable) {
            loadingError = true
        }
    }

    val loaded = snapshot
    if (loadingError) {
        DebtRouteMessage("No se pudieron cargar las deudas.", onBack = onBack, onRetry = { snapshot = null; retry++ })
        return
    }
    if (loaded == null) {
        Box(modifier = Modifier.fillMaxSize())
        return
    }

    val activeRecords = remember(loaded.records) {
        loaded.records.filter { it.archivedAt == null }
    }
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography
    val motion = NoMoneyTheme.motion
    val style = LocalSurfaceStyle.current

    Box(modifier = Modifier.fillMaxSize()) {
        when (val current = page) {
            DebtPage.WaitingEdit -> DebtRouteMessage(
                "No se encontró el movimiento vinculado en este perfil.",
                onBack = onBack,
                onRetry = { retry++ },
            )
            DebtPage.ListPage -> DebtPositionListScreen(
                items = activeRecords.map {
                    DebtPositionItem(it.commitment, it.commitment.position(it.links.map { link -> link.movement }))
                },
                onBack = onBack,
                onCreate = {
                    if (profileId == null) {
                        val msg = "Selecciona un perfil antes de crear un compromiso."
                        saveError = msg
                        feedback.error(msg)
                    } else {
                        saveError = null
                        val currency = loaded.accounts.firstOrNull { it.profileId == profileId && it.archivedAt == null }?.currency
                            ?: CurrencyCode(CurrencyDefinition.all.first().code)
                        page = DebtPage.Create(DebtCreationDraft(newDebtId(), DebtDirection.OWE, "", currency, ""))
                    }
                },
                onSelect = {
                    saveError = null
                    page = DebtPage.Detail(it)
                },
                onViewLegacy = onOpenLegacyMovements,
            )
            is DebtPage.Detail -> {
                val record = activeRecords.singleOrNull { it.commitment.id == current.id }
                if (record == null) {
                    DebtRouteMessage("No se encontró el compromiso.", onBack = { page = DebtPage.ListPage }, onRetry = { retry++ })
                } else {
                    val position = record.commitment.position(record.links.map { it.movement })
                    val datesById = remember(record.links, timeZone) {
                        record.links.associate { it.movement.id to it.occurredAt.toLocalDateTime(timeZone).date }
                    }
                    DebtPositionDetailScreen(
                        commitment = record.commitment,
                        position = position,
                        movements = record.links.map { it.movement },
                        movementDates = datesById,
                        onBack = { page = DebtPage.ListPage },
                        onDelivery = {
                            if (profileId == null || profileId != record.profileId) {
                                val msg = "Selecciona el perfil del compromiso para registrar movimientos."
                                saveError = msg
                                feedback.error(msg)
                            } else {
                                saveError = null
                                page = newMovementPage(record, DebtMovementKind.DELIVERY)
                            }
                        },
                        onRepayment = {
                            if (profileId == null || profileId != record.profileId) {
                                val msg = "Selecciona el perfil del compromiso para registrar movimientos."
                                saveError = msg
                                feedback.error(msg)
                            } else {
                                saveError = null
                                page = newMovementPage(record, DebtMovementKind.REPAYMENT)
                            }
                        },
                        onEditMovement = onEditEntry,
                        onEditCommitment = {
                            if (profileId == null || profileId != record.profileId) {
                                val msg = "Selecciona el perfil del compromiso para editarlo."
                                saveError = msg
                                feedback.error(msg)
                            } else {
                                saveError = null
                                page = DebtPage.EditCommitment(
                                    id = record.commitment.id,
                                    expectedRevision = record.revision,
                                    delivered = position.delivered,
                                    draft = DebtCreationDraft(
                                        id = record.commitment.id,
                                        direction = record.commitment.direction,
                                        counterpartyName = record.commitment.counterpartyName,
                                        currency = record.commitment.promised.currency,
                                        amount = record.commitment.promised.amount.toStringExpanded(),
                                    ),
                                )
                            }
                        },
                        onArchiveCommitment = {
                            val owner = profileId
                            if (owner == null || owner != record.profileId || profiles.activeProfileId != owner) {
                                val msg = "Selecciona el perfil del compromiso para archivarlo."
                                saveError = msg
                                feedback.error(msg)
                            } else if (!busy) {
                                busy = true
                                saveError = null
                                scope.launch {
                                    try {
                                        repository.archiveCommitment(owner, record.commitment.id, record.revision)
                                    } catch (cancelled: CancellationException) {
                                        busy = false
                                        throw cancelled
                                    } catch (_: Throwable) {
                                        busy = false
                                        val msg = "No se pudo archivar el compromiso. Inténtalo de nuevo."
                                        saveError = msg
                                        feedback.error(msg)
                                        return@launch
                                    }
                                    busy = false
                                    page = DebtPage.ListPage
                                    feedback.delete("Compromiso archivado")
                                    onSaved()
                                }
                            }
                        },
                    )
                }
            }
            is DebtPage.EditCommitment -> DebtEditFormScreen(
                draft = current.draft,
                delivered = current.delivered,
                showErrors = current.errors,
                busy = busy,
                onDraftChange = { page = current.copy(draft = it) },
                onBack = { page = DebtPage.Detail(current.id) },
                onInvalid = { page = current.copy(errors = true) },
                onSave = { updated ->
                    val owner = profileId
                    val record = activeRecords.singleOrNull { it.commitment.id == current.id }
                    if (!busy && owner != null && record != null && owner == record.profileId && profiles.activeProfileId == owner) {
                        busy = true
                        saveError = null
                        scope.launch {
                            try {
                                repository.editCommitment(
                                    profileId = owner,
                                    commitmentId = current.id,
                                    expectedRevision = current.expectedRevision,
                                    counterpartyName = updated.counterpartyName,
                                    promised = updated.promised,
                                )
                            } catch (cancelled: CancellationException) {
                                busy = false
                                throw cancelled
                            } catch (_: Throwable) {
                                busy = false
                                val msg = "No se pudo actualizar el compromiso. Verifica el monto entregado e inténtalo de nuevo."
                                saveError = msg
                                feedback.error(msg)
                                return@launch
                            }
                            busy = false
                            page = DebtPage.Detail(current.id)
                            feedback.success("Compromiso actualizado")
                            onSaved()
                        }
                    } else if (owner == null || profiles.activeProfileId != owner) {
                        val msg = "Selecciona el perfil del compromiso para guardar los cambios."
                        saveError = msg
                        feedback.error(msg)
                    }
                },
            )
            is DebtPage.Create -> DebtCreationFormScreen(
                draft = current.draft,
                showErrors = current.errors,
                busy = busy,
                onDraftChange = { page = current.copy(draft = it) },
                onBack = { page = DebtPage.ListPage },
                onInvalid = { page = current.copy(errors = true) },
                onCreate = { commitment ->
                    val owner = profileId
                    if (!busy && owner != null && profiles.activeProfileId == owner && commitment.id == current.draft.id) {
                        busy = true
                        saveError = null
                        scope.launch {
                            try {
                                repository.create(owner, commitment)
                            } catch (cancelled: CancellationException) {
                                busy = false
                                throw cancelled
                            } catch (_: Throwable) {
                                busy = false
                                val msg = "No se pudo crear el compromiso. Revisa los datos e inténtalo de nuevo."
                                saveError = msg
                                feedback.error(msg)
                                return@launch
                            }
                            busy = false
                            page = DebtPage.ListPage
                            feedback.success("Compromiso creado")
                            onSaved()
                        }
                    } else if (owner == null || profiles.activeProfileId != owner) {
                        val msg = "Selecciona un perfil antes de crear un compromiso."
                        saveError = msg
                        feedback.error(msg)
                    }
                },
            )
            is DebtPage.Movement -> {
                val record = loaded.records.singleOrNull { it.commitment.id == current.commitmentId }
                if (record == null) {
                    DebtRouteMessage(
                        "No se encontró el compromiso.",
                        onBack = if (current.editing) onBack else ({ page = DebtPage.ListPage }),
                        onRetry = { retry++ },
                    )
                } else {
                    val eligible = loaded.accounts.filter { it.archivedAt == null && it.profileId == record.profileId }
                        .map { DebtAccountOption(it.id, it.name, it.currency) }
                    val today = Clock.System.todayIn(timeZone)
                    DebtMovementFormScreen(
                        commitment = record.commitment,
                        kind = current.kind,
                        draft = current.draft,
                        accounts = eligible,
                        today = today,
                        showErrors = current.errors,
                        editing = current.editing,
                        busy = busy,
                        dailyRate = dailyRate,
                        onDraftChange = { page = current.copy(draft = it) },
                        onBack = if (current.editing) onBack else ({ page = DebtPage.Detail(record.commitment.id) }),
                        onInvalid = { page = current.copy(errors = true) },
                        onDelete = if (current.editing && current.revision != null) {
                            {
                                val owner = profileId
                                if (owner == null || owner != record.profileId || profiles.activeProfileId != owner) {
                                    val msg = "Selecciona el perfil del compromiso para eliminar este movimiento."
                                    saveError = msg
                                    feedback.error(msg)
                                } else if (!busy) {
                                    busy = true
                                    saveError = null
                                    scope.launch {
                                        try {
                                            repository.archiveMovement(owner, current.draft.id, current.revision)
                                        } catch (cancelled: CancellationException) {
                                            busy = false
                                            throw cancelled
                                        } catch (_: Throwable) {
                                            busy = false
                                            val msg = "No se pudo eliminar. Si el movimiento cambió, vuelve a abrirlo."
                                            saveError = msg
                                            feedback.error(msg)
                                            return@launch
                                        }
                                        busy = false
                                        feedback.delete("Movimiento eliminado")
                                        onSaved()
                                        onBack()
                                    }
                                }
                            }
                        } else null,
                        onSubmit = { submission ->
                            val owner = profileId
                            val freshToday = Clock.System.todayIn(timeZone)
                            val checked = validateDebtMovement(current.draft, record.commitment, current.kind, eligible, freshToday)
                            if (owner == null || owner != record.profileId || profiles.activeProfileId != owner) {
                                val msg = "Selecciona el perfil del compromiso para registrar movimientos."
                                saveError = msg
                                feedback.error(msg)
                            } else if (checked !is DebtFormResult.Valid || checked.value != submission) {
                                page = current.copy(errors = true)
                            } else if (!busy) {
                                busy = true
                                saveError = null
                                scope.launch {
                                    try {
                                        val occurredAt = debtOccurredAt(submission.date, current.originalTime, timeZone)
                                        repository.saveMovement(owner, submission.movement, submission.accountId, occurredAt, current.revision)
                                    } catch (cancelled: CancellationException) {
                                        busy = false
                                        throw cancelled
                                    } catch (_: Throwable) {
                                        busy = false
                                        val msg = "No se pudo guardar. Si el movimiento cambió, vuelve a abrirlo antes de intentar otra vez."
                                        saveError = msg
                                        feedback.error(msg)
                                        return@launch
                                    }
                                    busy = false
                                    if (!current.editing) {
                                        feedback.success("Movimiento registrado")
                                        page = DebtPage.Detail(record.commitment.id)
                                    }
                                    onSaved()
                                    if (current.editing) onBack()
                                }
                            }
                        },
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = saveError != null,
            enter = fadeIn(tween(motion.quick, easing = motion.enter)),
            exit = fadeOut(tween(motion.quick, easing = motion.exit)),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            saveError?.let { message ->
                Row(
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(horizontal = spacing.xl, vertical = spacing.md)
                        .fillMaxWidth()
                        .then(style.surfaceModifier(NoMoneyTheme.shapes.card, SurfaceRole.Modal))
                        .clickable { saveError = null }
                        .padding(horizontal = spacing.lg, vertical = spacing.md),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(
                        text = message,
                        style = typography.body.copy(color = colors.onSurface),
                        modifier = Modifier.weight(1f).padding(end = spacing.md),
                    )
                    BasicText(
                        text = "CERRAR",
                        style = typography.monoLabel.copy(color = colors.primary),
                    )
                }
            }
        }
    }
}

/** Nothing OS sub-screen error/empty message view matching Deudas chrome. */
@Composable
private fun DebtRouteMessage(message: String, onBack: (() -> Unit)?, onRetry: (() -> Unit)? = null) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography
    val style = LocalSurfaceStyle.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = spacing.xl, vertical = spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.xl),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            if (onBack != null) {
                Box(
                    modifier = Modifier
                        .size(routeHeaderButtonSize)
                        .then(style.surfaceModifier(CircleShape, SurfaceRole.Card))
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
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                Box(modifier = Modifier.size(routeHeaderDotSize).background(colors.primary, CircleShape))
                BasicText(
                    text = "DEUDAS",
                    style = typography.display.copy(fontSize = 18.sp, color = colors.onSurface),
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            BasicText(message, style = typography.body.copy(color = colors.onSurfaceVariant))
            if (onRetry != null) PrimaryCtaButton(label = "Reintentar", onClick = onRetry)
        }
    }
}

private fun newMovementPage(record: DebtRecord, kind: DebtMovementKind): DebtPage.Movement = DebtPage.Movement(
    commitmentId = record.commitment.id,
    kind = kind,
    draft = DebtMovementDraft(newDebtId(), newDebtId(), null, null, "", "", ""),
    revision = null,
    originalTime = null,
    editing = false,
)

@OptIn(ExperimentalUuidApi::class)
private fun newDebtId(): String = Uuid.random().toString()

internal fun debtEditDraft(link: LinkedDebtMovement, timeZone: TimeZone): DebtMovementDraft = DebtMovementDraft(
    id = link.movement.id,
    ledgerEntryId = link.movement.ledgerEntryId,
    accountId = link.accountId,
    date = link.occurredAt.toLocalDateTime(timeZone).date,
    actualAmount = link.movement.actualAmount.amount.toStringExpanded(),
    commitmentAmount = link.movement.commitmentAmount.amount.toStringExpanded(),
    rate = link.movement.confirmedRate?.rate?.toStringExpanded() ?: "",
)

internal fun debtOccurredAt(date: LocalDate, original: Instant?, timeZone: TimeZone): Instant =
    if (original != null && original.toLocalDateTime(timeZone).date == date) original else date.atStartOfDayIn(timeZone)
