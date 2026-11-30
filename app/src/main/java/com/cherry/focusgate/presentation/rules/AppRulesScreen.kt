package com.cherry.focusgate.presentation.rules

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cherry.focusgate.LocalFocusGatePalette
import com.cherry.focusgate.core.data.ScheduleSummary
import com.cherry.focusgate.presentation.profile.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun AppRulesScreen(
    viewModel: AppRulesViewModel,
    close: () -> Unit,
    openSchedule: () -> Unit = {}
) {
    val state by viewModel.state.collectAsState()
    val fg = LocalFocusGatePalette.current
    val scope = rememberCoroutineScope()
    val scene = remember { Animatable(0f) }
    var leaving by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.load()
        scene.animateTo(1f, tween(1050, easing = FastOutSlowInEasing))
    }

    fun leave() {
        if (leaving) return
        leaving = true
        scope.launch {
            scene.animateTo(0f, tween(540, easing = FastOutSlowInEasing))
            close()
        }
    }

    BackHandler(onBack = ::leave)

    Box(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(fg.bg2, fg.bg1, fg.bg0)))
            .graphicsLayer { alpha = scene.value }
    ) {
        ProfileHeroThemeLandscapeV63(Modifier.matchParentSize().graphicsLayer { alpha = .88f })
        AmbientMotionLayer()

        Column(
            Modifier.fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 18.dp)
        ) {
            Spacer(Modifier.height(14.dp))
            RulesHeader(::leave, scene.value)
            Spacer(Modifier.height(15.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                item("hero") {
                    RulesPerimeterHero(
                        protected = state.apps.count { it.savedCategory != null },
                        total = state.apps.size,
                        pending = state.changedApps.size,
                        locked = state.rulesLocked,
                        reveal = scene.value
                    )
                }
                item("schedule") {
                    RulesScheduleCard(
                        summary = state.scheduleSummary,
                        onClick = openSchedule
                    )
                }
                item("search") {
                    Spacer(Modifier.height(3.dp))
                    RulesSearchAndFilter(
                        query = state.query,
                        categoryFilter = state.categoryFilter,
                        onQueryChanged = viewModel::updateQuery,
                        onFilterChanged = viewModel::updateCategoryFilter
                    )
                }
                if (state.notice != null || state.blockedRemovals.isNotEmpty()) {
                    item("notice") {
                        RulesNotice(
                            state.notice ?: "El sello activo impide retirar aplicaciones protegidas.",
                            danger = state.blockedRemovals.isNotEmpty()
                        )
                    }
                }
                if (state.isLoading) {
                    item("loading") { RulesCatalogScanner() }
                } else if (state.filteredApps.isEmpty()) {
                    item("empty") { RulesEmptyCatalog(state.query.isNotBlank()) }
                } else {
                    item("catalog-title") {
                        RulesCatalogHeading(
                            state.filteredApps.size,
                            state.query.isNotBlank() || state.categoryFilter != null
                        )
                    }
                    items(
                        items = state.filteredApps,
                        key = { it.packageName },
                        contentType = { "rule-instrument" }
                    ) { app ->
                        AppRuleInstrument(
                            app = app,
                            expanded = state.expandedPackage == app.packageName,
                            onToggleExpanded = { viewModel.toggleExpanded(app.packageName) },
                            onCategorySelected = { viewModel.selectCategory(app.packageName, it) }
                        )
                    }
                }
            }

            RulesCommandDock(
                changed = state.changedApps.size,
                canApply = state.canApply,
                status = state.applyStatus,
                discard = viewModel::discardChanges,
                seal = { scope.launch { viewModel.applyChanges() } }
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun RulesScheduleCard(
    summary: ScheduleSummary?,
    onClick: () -> Unit
) {
    val fg = LocalFocusGatePalette.current
    val enabled = summary?.enabled == true
    val active = enabled && summary?.stateIsFresh == true && summary.activeWindowCount > 0
    val tone = when {
        active -> fg.success
        enabled -> fg.warning
        else -> fg.textMuted
    }
    val title = when {
        summary == null -> "Horario semanal"
        !enabled -> "Horario en pausa"
        !summary.stateIsFresh -> "Sincronización pendiente"
        active -> "Ventana abierta"
        else -> "Fuera de franja"
    }
    val detail = when {
        summary == null -> "Configura tus franjas por día."
        !enabled -> "El perímetro depende de los pases hasta que lo actives."
        !summary.stateIsFresh -> "Sincroniza para abrir las franjas. Los pases vigentes conservan su concesión."
        summary.windowCount == 0 -> "Todo el perímetro permanece cerrado."
        active -> {
            val close = formatScheduleTime(summary.nextBoundaryEpochSeconds)
            if (close == null) "Franja abierta." else "La franja actual cierra a las $close."
        }
        else -> {
            val next = formatScheduleTime(summary.nextWindowStartEpochSeconds)
            if (next == null) "Sin próximas franjas." else "La próxima franja abre a las $next."
        }
    }

    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(profileGlassV61(fg, 0.58f))
            .border(1.dp, tone.copy(alpha = 0.34f), RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Canvas(Modifier.size(36.dp)) {
            val sw = 1.8.dp.toPx()
            drawCircle(tone.copy(alpha = 0.14f), size.minDimension * 0.48f)
            drawCircle(tone, size.minDimension * 0.34f, style = Stroke(sw))
            drawLine(
                tone,
                Offset(size.width * 0.50f, size.height * 0.50f),
                Offset(size.width * 0.50f, size.height * 0.27f),
                sw,
                StrokeCap.Round
            )
            drawLine(
                tone,
                Offset(size.width * 0.50f, size.height * 0.50f),
                Offset(size.width * 0.68f, size.height * 0.58f),
                sw,
                StrokeCap.Round
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = "HORARIO SEMANAL",
                color = profileAccentV61(fg),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.8.sp
            )
            Text(
                text = title,
                color = fg.text,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Black
            )
            Text(
                text = detail,
                color = fg.textMuted,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = "ABRIR  ›",
            color = tone,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Black
        )
    }
}

private fun formatScheduleTime(epochSeconds: Long): String? {
    if (epochSeconds <= 0L) return null
    return Instant.ofEpochSecond(epochSeconds)
        .atZone(ZoneId.of(com.cherry.focusgate.core.enforcement.SchedulePolicy.TIME_ZONE))
        .format(DateTimeFormatter.ofPattern("HH:mm"))
}

@Composable
private fun RulesHeader(close: () -> Unit, reveal: Float) {
    val fg = LocalFocusGatePalette.current
    Box(
        Modifier.fillMaxWidth().graphicsLayer {
            alpha = reveal
            translationY = (1f - reveal) * -18f
        },
        contentAlignment = Alignment.Center
    ) {
        IconCircleButton("back", close, Modifier.align(Alignment.CenterStart))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("PERÍMETRO", color = profileAccentV61(fg), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black)
            Text("Reglas de apps", color = fg.text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
            Text("Decide qué atraviesa cada pass", color = fg.textMuted, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
        }
        RulesHeaderGlyph(Modifier.align(Alignment.CenterEnd))
    }
}

@Composable
private fun RulesHeaderGlyph(modifier: Modifier = Modifier) {
    val fg = LocalFocusGatePalette.current
    val pulse = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(1500)
        while (true) {
            pulse.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
            pulse.animateTo(0f, tween(900, easing = FastOutSlowInEasing))
            delay(3800)
        }
    }
    Canvas(modifier.size(48.dp)) {
        val tone = profileAccentV61(fg)
        val sw = 1.7.dp.toPx()
        drawCircle(tone.copy(alpha = .10f + pulse.value * .10f), size.minDimension * (.34f + pulse.value * .05f))
        drawCircle(tone, size.minDimension * .24f, style = Stroke(sw))
        repeat(3) { index ->
            val y = size.height * (.28f + index * .22f)
            drawLine(tone.copy(alpha = .55f + pulse.value * .35f), Offset(size.width * .34f, y), Offset(size.width * (.66f + pulse.value * .06f), y), sw, StrokeCap.Round)
        }
    }
}
