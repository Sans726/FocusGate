package com.cherry.focusgate.presentation.schedule

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cherry.focusgate.LocalFocusGatePalette
import com.cherry.focusgate.core.enforcement.ScheduleEditDenial
import com.cherry.focusgate.core.model.FocusCategory
import com.cherry.focusgate.core.model.ScheduleWindow
import com.cherry.focusgate.data.state.GateStateRefresher
import com.cherry.focusgate.presentation.main.PassIconV23
import com.cherry.focusgate.presentation.profile.AmbientMotionLayer
import com.cherry.focusgate.presentation.profile.IconCircleButton
import com.cherry.focusgate.presentation.profile.ProfileHeroThemeLandscapeV63
import com.cherry.focusgate.presentation.profile.DiscardChangesDialog
import com.cherry.focusgate.presentation.profile.profileAccentV61
import com.cherry.focusgate.presentation.profile.profileGlassV61
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dayNames = listOf(
    "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo"
)
private val dayShortNames = listOf("L", "M", "X", "J", "V", "S", "D")

@Composable
fun WeeklyScheduleScreen(
    viewModel: WeeklyScheduleViewModel,
    onClose: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val fg = LocalFocusGatePalette.current
    val context = LocalContext.current
    val entrance = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    var discardAndClose by rememberSaveable { mutableStateOf(false) }
    var displayedEditor by remember { mutableStateOf(state.editor) }

    val close: () -> Unit = {
        scope.launch {
            entrance.animateTo(0f, tween(durationMillis = 220, easing = FastOutSlowInEasing))
            onClose()
        }
        Unit
    }
    val requestClose: () -> Unit = {
        if (state.saveStatus != ScheduleSaveStatus.SAVING) {
            if (state.hasChanges || state.editor != null) {
                discardAndClose = true
                confirmDiscard = true
            } else close()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.load()
        entrance.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
        )
        GateStateRefresher.refreshIfStale(context)
        delay(1_400L)
        viewModel.refresh()
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(2_000L)
            GateStateRefresher.refreshIfStale(context, maxAgeMs = 4_000L)
            viewModel.refresh()
        }
    }

    LaunchedEffect(state.editor) {
        if (state.editor != null) displayedEditor = state.editor
    }

    BackHandler(enabled = state.editor == null) { requestClose() }
    BackHandler(enabled = state.editor != null) { viewModel.closeEditor() }

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(fg.bg0, fg.bg1, fg.bg2)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
    ) {
        ProfileHeroThemeLandscapeV63(
            Modifier
                .fillMaxWidth()
                .height(250.dp)
                .align(Alignment.TopCenter)
        )
        AmbientMotionLayer()

        Column(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = entrance.value
                    translationY = (1f - entrance.value) * 26f
                }
        ) {
            WeeklyScheduleTopBar(
                enabled = state.draft.enabled,
                onBack = requestClose
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(
                    start = 18.dp,
                    end = 18.dp,
                    top = 8.dp,
                    bottom = 18.dp
                )
            ) {
                item("hero") {
                    ScheduleHeroCard(
                        state = state,
                        onToggle = viewModel::toggleEnabled
                    )
                }

                if (state.notice != null) {
                    item("notice") {
                        ScheduleNoticeCard(
                            text = state.notice!!,
                            error = state.saveStatus == ScheduleSaveStatus.ERROR ||
                                state.needsPassForDraft
                        )
                    }
                }

                item("day-selector") {
                    Spacer(Modifier.height(18.dp))
                    ScheduleDaySelector(
                        selectedDay = state.selectedDay,
                        counts = (1..7).associateWith { day ->
                            state.draft.windowsForDay(day).size
                        },
                        onSelect = viewModel::selectDay
                    )
                }

                item("day-heading") {
                    Spacer(Modifier.height(18.dp))
                    ScheduleDayHeading(
                        day = state.selectedDay,
                        count = state.dayWindows.size
                    )
                }

                if (state.dayWindows.isEmpty()) {
                    item("empty") {
                        ScheduleEmptyDayCard(
                            day = state.selectedDay,
                            onAdd = viewModel::openNewWindow
                        )
                    }
                } else {
                    items(state.dayWindows, key = { it.id }) { window ->
                        ScheduleWindowCard(
                            window = window,
                            onEdit = { viewModel.openEditWindow(window) },
                            onDelete = { viewModel.deleteWindow(window.id) }
                        )
                    }
                }

                item("add") {
                    ScheduleAddWindowButton(
                        day = state.selectedDay,
                        onClick = viewModel::openNewWindow
                    )
                }
            }

            ScheduleSaveDock(
                state = state,
                onDiscard = {
                    discardAndClose = false
                    confirmDiscard = true
                },
                onSave = viewModel::save
            )
        }

        AnimatedVisibility(
            visible = state.editor != null,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(160)),
            modifier = Modifier.fillMaxSize()
        ) {
            (state.editor ?: displayedEditor)?.let { editor ->
                ScheduleEditorOverlay(
                    editor = editor,
                    onClose = viewModel::closeEditor,
                    onStartChange = viewModel::updateEditorStart,
                    onEndChange = viewModel::updateEditorEnd,
                    onToggleCategory = viewModel::toggleEditorCategory,
                    onCommit = viewModel::commitEditor
                )
            }
        }
        if (confirmDiscard) {
            DiscardChangesDialog(
                fg = fg,
                title = if (discardAndClose) "¿Salir sin guardar?" else "¿Descartar el borrador?",
                description = "El horario guardado seguirá activo. Puedes conservar tus cambios y seguir editando, o descartarlos.",
                dismiss = { confirmDiscard = false },
                discard = {
                    confirmDiscard = false
                    viewModel.discardChanges()
                    if (discardAndClose) close()
                }
            )
        }
    }
}

@Composable
private fun WeeklyScheduleTopBar(
    enabled: Boolean,
    onBack: () -> Unit
) {
    val fg = LocalFocusGatePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconCircleButton(
            kind = "back",
            onClick = onBack,
            modifier = Modifier.semantics {
                contentDescription = "Volver a Reglas"
            }
        )
        Column(
            Modifier
                .weight(1f)
                .padding(horizontal = 13.dp)
        ) {
            Text(
                text = "HORARIO",
                color = profileAccentV61(fg),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.8.sp
            )
            Text(
                text = "Franjas de uso permitido",
                color = fg.text,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        ScheduleModePill(enabled = enabled)
    }
}

@Composable
private fun ScheduleModePill(enabled: Boolean) {
    val fg = LocalFocusGatePalette.current
    val tone = if (enabled) fg.success else fg.textMuted
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(profileGlassV61(fg, 0.62f))
            .border(1.dp, tone.copy(alpha = 0.34f), RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(tone)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = if (enabled) "ACTIVO" else "PAUSA",
            color = tone,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.8.sp
        )
    }
}

@Composable
private fun ScheduleHeroCard(
    state: WeeklyScheduleUiState,
    onToggle: () -> Unit
) {
    val fg = LocalFocusGatePalette.current
    val active = state.evaluation.enabled && state.evaluation.insideAllowedWindow
    val tone = when {
        !state.saved.enabled -> fg.textMuted
        !state.stateIsFresh -> fg.warning
        active -> fg.success
        else -> fg.warning
    }
    val title = when {
        !state.saved.enabled -> "Horario en pausa"
        !state.stateIsFresh -> "Sincronización pendiente"
        active -> "Ventana abierta"
        else -> "Fuera de franja"
    }
    val detail = when {
        !state.saved.enabled -> "El perímetro vuelve al control exclusivo de pases."
        !state.stateIsFresh -> "Las franjas no abren apps con el estado vencido. Un pase vigente conserva su concesión hasta expirar."
        active -> {
            val labels = state.evaluation.allowedCategoryIds.mapNotNull { id ->
                FocusCategory.fromId(id)?.label
            }
            if (labels.isEmpty()) "Esta franja no permite categorías."
            else "Permitido ahora: ${labels.joinToString(" · ")}"
        }
        else -> "Las apps restringidas están cerradas. Un pase activo aún puede abrirlas."
    }

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(profileGlassV61(fg, 0.74f))
            .border(1.dp, tone.copy(alpha = 0.30f), RoundedCornerShape(28.dp))
            .padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "AHORA",
                        color = tone,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.5.sp
                    )
                    if (state.hasChanges) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "BORRADOR",
                            color = fg.warning,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    text = title,
                    color = fg.text,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = detail,
                    color = fg.textMuted,
                    style = MaterialTheme.typography.bodySmall,
                    lineHeight = 17.sp
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.End) {
                ScheduleToggle(
                    checked = state.draft.enabled,
                    onChecked = onToggle
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    text = if (state.draft.enabled) "Activo" else "En pausa",
                    color = fg.textMuted,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(fg.bg0.copy(alpha = 0.28f))
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ScheduleMetric(
                label = "FRANJAS",
                value = state.draft.windowCount.toString(),
                modifier = Modifier.weight(1f)
            )
            Box(
                Modifier
                    .width(1.dp)
                    .height(30.dp)
                    .background(fg.border.copy(alpha = 0.55f))
            )
            ScheduleMetric(
                label = "PRÓXIMO CAMBIO",
                value = formatNextChange(state.evaluation),
                modifier = Modifier.weight(1.25f)
            )
        }
    }
}

@Composable
private fun ScheduleMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val fg = LocalFocusGatePalette.current
    Column(modifier.padding(horizontal = 3.dp)) {
        Text(
            text = label,
            color = fg.textMuted,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.8.sp
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            color = fg.text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ScheduleToggle(
    checked: Boolean,
    onChecked: () -> Unit
) {
    val fg = LocalFocusGatePalette.current
    val offset by animateFloatAsState(
        targetValue = if (checked) 24f else 0f,
        animationSpec = tween(180),
        label = "schedule-toggle"
    )
    val track = if (checked) fg.success else fg.textMuted
    Box(
        modifier = Modifier
            .width(54.dp)
            .height(30.dp)
            .clip(CircleShape)
            .background(track.copy(alpha = 0.28f))
            .border(1.dp, track.copy(alpha = 0.58f), CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onChecked
            )
            .semantics {
                role = Role.Switch
                stateDescription = if (checked) "Activo" else "En pausa"
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            Modifier
                .padding(start = 3.dp)
                .offset(x = offset.dp)
                .size(24.dp)
                .clip(CircleShape)
                .background(if (checked) fg.success else fg.textMuted)
        )
    }
}

@Composable
private fun ScheduleDaySelector(
    selectedDay: Int,
    counts: Map<Int, Int>,
    onSelect: (Int) -> Unit
) {
    val fg = LocalFocusGatePalette.current
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        dayShortNames.forEachIndexed { index, label ->
            val day = index + 1
            val selected = day == selectedDay
            val count = counts[day] ?: 0
            val tone = if (selected) profileAccentV61(fg) else fg.textMuted
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(17.dp))
                    .background(
                        if (selected) profileAccentV61(fg).copy(alpha = 0.15f)
                        else profileGlassV61(fg, 0.48f)
                    )
                    .border(
                        1.dp,
                        if (selected) profileAccentV61(fg).copy(alpha = 0.58f)
                        else fg.border.copy(alpha = 0.42f),
                        RoundedCornerShape(17.dp)
                    )
                    .clickable { onSelect(day) }
                    .semantics {
                        contentDescription = dayNames[index]
                        stateDescription = if (count == 1) "1 franja" else "$count franjas"
                    }
                    .padding(vertical = 9.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = label,
                    color = if (selected) fg.text else fg.textMuted,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Black
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (count == 0) "·" else count.toString(),
                    color = tone,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

@Composable
private fun ScheduleDayHeading(day: Int, count: Int) {
    val fg = LocalFocusGatePalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = dayNames[day - 1].uppercase(),
            color = profileAccentV61(fg),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.2.sp
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = if (count == 1) "1 FRANJA" else "$count FRANJAS",
            color = fg.textMuted,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun ScheduleEmptyDayCard(day: Int, onAdd: () -> Unit) {
    val fg = LocalFocusGatePalette.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(profileGlassV61(fg, 0.42f))
            .border(1.dp, fg.border.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
            .clickable(onClick = onAdd)
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Día cerrado",
            color = fg.text,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Black
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Sin franjas, ${dayNames[day - 1].lowercase()} no abre ninguna categoría.",
            color = fg.textMuted,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Añadir primera franja",
            color = profileAccentV61(fg),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
private fun ScheduleWindowCard(
    window: ScheduleWindow,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val fg = LocalFocusGatePalette.current
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(profileGlassV61(fg, 0.56f))
            .border(1.dp, fg.border.copy(alpha = 0.46f), RoundedCornerShape(22.dp))
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "${WeeklyScheduleViewModel.formatMinutes(window.startMinuteOfDay)} — " +
                        WeeklyScheduleViewModel.formatMinutes(window.endMinuteOfDay),
                    color = fg.text,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black
                )
                if (window.crossesMidnight) {
                    Text(
                        text = "Cruza medianoche · ${window.durationMinutes} min",
                        color = fg.warning,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Text(
                        text = "${window.durationMinutes} min",
                        color = fg.textMuted,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            ScheduleTextAction(
                text = "Editar",
                color = profileAccentV61(fg),
                onClick = onEdit
            )
            Spacer(Modifier.width(4.dp))
            ScheduleTextAction(
                text = "Quitar",
                color = fg.danger,
                onClick = onDelete
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FocusCategory.entries
                .filter { window.allowedCategoryIds.contains(it.id) }
                .forEach { category ->
                    ScheduleCategoryMiniChip(category = category)
                }
        }
    }
}

@Composable
private fun ScheduleTextAction(
    text: String,
    color: Color,
    onClick: () -> Unit
) {
    Text(
        text = text,
        color = color,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Black,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 6.dp)
    )
}

@Composable
private fun ScheduleCategoryMiniChip(category: FocusCategory) {
    val fg = LocalFocusGatePalette.current
    val tone = categoryTone(fg, category)
    Row(
        Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(tone.copy(alpha = 0.13f))
            .border(1.dp, tone.copy(alpha = 0.38f), RoundedCornerShape(999.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(tone)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = category.label,
            color = fg.text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun ScheduleAddWindowButton(day: Int, onClick: () -> Unit) {
    val fg = LocalFocusGatePalette.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
            .scale(if (pressed) 0.98f else 1f)
            .clip(RoundedCornerShape(20.dp))
            .background(profileAccentV61(fg).copy(alpha = 0.10f))
            .border(1.dp, profileAccentV61(fg).copy(alpha = 0.34f), RoundedCornerShape(20.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "+",
            color = profileAccentV61(fg),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Black
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "Añadir franja a ${dayNames[day - 1].lowercase()}",
            color = fg.text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Black
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = "PERMITIR",
            color = profileAccentV61(fg),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.7.sp
        )
    }
}

@Composable
private fun ScheduleNoticeCard(text: String, error: Boolean) {
    val fg = LocalFocusGatePalette.current
    val tone = if (error) fg.warning else fg.info
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(tone.copy(alpha = 0.11f))
            .border(1.dp, tone.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .padding(horizontal = 13.dp, vertical = 10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            Modifier
                .padding(top = 5.dp)
                .size(6.dp)
                .clip(CircleShape)
                .background(tone)
        )
        Spacer(Modifier.width(9.dp))
        Text(
            text = text,
            color = fg.text,
            style = MaterialTheme.typography.bodySmall,
            lineHeight = 17.sp
        )
    }
}

@Composable
private fun ScheduleSaveDock(
    state: WeeklyScheduleUiState,
    onDiscard: () -> Unit,
    onSave: () -> Unit
) {
    val fg = LocalFocusGatePalette.current
    Column(
        Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color.Transparent, fg.bg1.copy(alpha = 0.96f))
                )
            )
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        if (state.hasChanges && !state.editDecision.allowed) {
            Text(
                text = if (state.editDecision.denial == ScheduleEditDenial.STATE_NOT_FRESH) {
                    "Sincroniza con el servidor para autorizar esta ampliación."
                } else {
                    "Activa un pase de: " + state.editDecision.relaxedCategoryIds.mapNotNull {
                        FocusCategory.fromId(it)?.label
                    }.joinToString(", ") + ". Para Otros, usa las cinco categorías."
                },
                color = fg.warning,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
            )
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ScheduleDockButton(
                text = "Descartar",
                enabled = state.hasChanges && state.saveStatus != ScheduleSaveStatus.SAVING,
                primary = false,
                onClick = onDiscard,
                modifier = Modifier.weight(0.82f)
            )
            ScheduleDockButton(
                text = when (state.saveStatus) {
                    ScheduleSaveStatus.SAVING -> "Guardando…"
                    ScheduleSaveStatus.SUCCESS -> "Guardado"
                    else -> "Guardar"
                },
                enabled = state.canSave,
                primary = true,
                onClick = onSave,
                modifier = Modifier.weight(1.18f)
            )
        }
    }
}

@Composable
private fun ScheduleDockButton(
    text: String,
    enabled: Boolean,
    primary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fg = LocalFocusGatePalette.current
    val tone = if (primary) profileAccentV61(fg) else fg.text
    val background = if (primary) {
        tone.copy(alpha = if (enabled) 0.92f else 0.22f)
    } else {
        profileGlassV61(fg, 0.62f)
    }
    val textColor = if (primary && enabled) fg.bg0 else tone.copy(alpha = if (enabled) 0.94f else 0.42f)
    Box(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(background)
            .border(
                1.dp,
                if (primary) tone.copy(alpha = 0.55f) else fg.border.copy(alpha = 0.48f),
                RoundedCornerShape(18.dp)
            )
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = textColor,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Black,
            maxLines = 1
        )
    }
}

@Composable
private fun ScheduleEditorOverlay(
    editor: WindowEditorState,
    onClose: () -> Unit,
    onStartChange: (String) -> Unit,
    onEndChange: (String) -> Unit,
    onToggleCategory: (FocusCategory) -> Unit,
    onCommit: () -> Unit
) {
    val fg = LocalFocusGatePalette.current
    val scrimInteraction = remember { MutableInteractionSource() }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(
                interactionSource = scrimInteraction,
                indication = null,
                onClick = onClose
            )
    ) {
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                .background(fg.bg1)
                .border(
                    1.dp,
                    profileAccentV61(fg).copy(alpha = 0.24f),
                    RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .navigationBarsPadding()
                .statusBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (editor.id == null) "NUEVA FRANJA" else "EDITAR FRANJA",
                        color = profileAccentV61(fg),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.4.sp
                    )
                    Text(
                        text = dayNames[editor.dayOfWeek - 1],
                        color = fg.text,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black
                    )
                }
                Box(
                    Modifier
                        .size(48.dp)
                        .semantics { contentDescription = "Cerrar editor de franja" }
                        .clip(CircleShape)
                        .background(profileGlassV61(fg, 0.55f))
                        .border(1.dp, fg.border.copy(alpha = 0.45f), CircleShape)
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "×",
                        color = fg.text,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Light
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ScheduleTimeWheel(
                    label = "DESDE",
                    minuteOfDay = WeeklyScheduleViewModel.parseStartMinute(editor.startText) ?: 420,
                    onTimeChange = { onStartChange(WeeklyScheduleViewModel.formatMinutes(it)) },
                    modifier = Modifier.weight(1f)
                )
                ScheduleTimeWheel(
                    label = "HASTA",
                    minuteOfDay = WeeklyScheduleViewModel.parseEndMinute(editor.endText) ?: 900,
                    onTimeChange = { onEndChange(WeeklyScheduleViewModel.formatMinutes(it)) },
                    modifier = Modifier.weight(1f)
                )
            }
            val start = WeeklyScheduleViewModel.parseStartMinute(editor.startText) ?: 420
            val end = WeeklyScheduleViewModel.parseEndMinute(editor.endText) ?: 900
            Text(
                text = when {
                    start == end -> "Inicio y fin coinciden"
                    end < start -> "Finaliza al día siguiente"
                    end == 1440 -> "Hasta medianoche"
                    else -> "${(end - start) / 60} h · ${(end - start) % 60} min"
                },
                color = fg.textMuted,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(top = 7.dp, start = 3.dp)
            )

            Spacer(Modifier.height(16.dp))
            Text(
                text = "CATEGORÍAS PERMITIDAS",
                color = fg.textMuted,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.9.sp
            )
            Spacer(Modifier.height(8.dp))
            FocusCategory.entries.chunked(2).forEach { rowCategories ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowCategories.forEach { category ->
                        ScheduleCategoryChoice(
                            category = category,
                            selected = editor.selectedCategoryIds.contains(category.id),
                            onClick = { onToggleCategory(category) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowCategories.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            if (editor.error != null) {
                Text(
                    text = editor.error,
                    color = fg.danger,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }

            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ScheduleDockButton(
                    text = "Cancelar",
                    enabled = true,
                    primary = false,
                    onClick = onClose,
                    modifier = Modifier.weight(0.8f)
                )
                ScheduleDockButton(
                    text = "Guardar franja",
                    enabled = true,
                    primary = true,
                    onClick = onCommit,
                    modifier = Modifier.weight(1.2f)
                )
            }
        }
    }
}

@Composable
private fun ScheduleCategoryChoice(
    category: FocusCategory,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fg = LocalFocusGatePalette.current
    val tone = categoryTone(fg, category)
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(
                if (selected) tone.copy(alpha = 0.16f)
                else profileGlassV61(fg, 0.42f)
            )
            .border(
                1.dp,
                if (selected) tone.copy(alpha = 0.62f) else fg.border.copy(alpha = 0.38f),
                RoundedCornerShape(15.dp)
            )
            .toggleable(value = selected, role = Role.Checkbox, onValueChange = { onClick() })
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PassIconV23(
            kind = category.id,
            tone = tone,
            modifier = Modifier.size(22.dp),
            selected = selected
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = category.label,
            color = if (selected) fg.text else fg.textMuted,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = if (selected) "✓" else "",
            color = tone,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Black
        )
    }
}

private fun categoryTone(
    fg: com.cherry.focusgate.FocusGatePalette,
    category: FocusCategory
): Color = when (category) {
    FocusCategory.SHOPPING -> fg.warning
    FocusCategory.SOCIAL -> fg.info
    FocusCategory.STREAMING -> fg.danger
    FocusCategory.GAMING -> fg.pass
    FocusCategory.NSFW -> fg.profile
    FocusCategory.OTHER -> fg.accent
}

private fun formatNextChange(evaluation: com.cherry.focusgate.core.enforcement.ScheduleEvaluation): String {
    if (!evaluation.enabled) return "—"
    val next = evaluation.nextBoundaryEpochSeconds
    if (next <= 0L) return "Sin transición"

    val zone = runCatching { ZoneId.of(evaluation.zoneId) }
        .getOrDefault(ZoneId.systemDefault())
    val target = Instant.ofEpochSecond(next).atZone(zone)
    val now = if (evaluation.nowEpochSeconds > 0L) {
        Instant.ofEpochSecond(evaluation.nowEpochSeconds).atZone(zone)
    } else {
        target
    }
    val days = java.time.temporal.ChronoUnit.DAYS.between(now.toLocalDate(), target.toLocalDate())
    val dayLabel = when {
        days == 0L -> "hoy"
        days == 1L -> "mañana"
        else -> dayNames[target.dayOfWeek.value - 1].lowercase(Locale.getDefault())
    }
    val time = target.format(DateTimeFormatter.ofPattern("HH:mm"))
    return "$dayLabel · $time"
}
