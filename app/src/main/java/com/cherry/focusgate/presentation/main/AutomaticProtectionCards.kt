package com.cherry.focusgate.presentation.main

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.cherry.focusgate.LocalFocusGatePalette
import com.cherry.focusgate.NightModeController
import com.cherry.focusgate.narrative.NarrativeSnapshotReader
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun AutomaticProtectionCards() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val fg = LocalFocusGatePalette.current
    var grayscalePermission by remember { mutableStateOf(NightModeController.canControlGrayscale(context)) }
    var exactAlarmPermission by remember { mutableStateOf(NightModeController.canScheduleExactBoundaries(context)) }
    var usagePermission by remember { mutableStateOf(NarrativeSnapshotReader.hasUsageAccess(context)) }
    var showGrayscaleGuide by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, context) {
        val refreshPermissions = {
            grayscalePermission = NightModeController.canControlGrayscale(context)
            exactAlarmPermission = NightModeController.canScheduleExactBoundaries(context)
            usagePermission = NarrativeSnapshotReader.hasUsageAccess(context)
            NightModeController.refresh(context)
            NightModeController.scheduleNextBoundary(context)
        }
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshPermissions()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AnimatedVisibility(
            visible = !grayscalePermission,
            enter = fadeIn(tween(180)) + expandVertically(tween(240, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(140)) + shrinkVertically(tween(180))
        ) {
            SecurityCellV5(
                icon = "monochrome",
                title = "Escala de grises",
                detail = "Ver guía de activación",
                tone = fg.security,
                modifier = Modifier.fillMaxWidth(),
                onClick = { showGrayscaleGuide = true }
            )
        }

        AnimatedVisibility(
            visible = !exactAlarmPermission,
            enter = fadeIn(tween(180)) + expandVertically(tween(240, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(140)) + shrinkVertically(tween(180))
        ) {
            SecurityCellV5(
                icon = "clock",
                title = "Alarmas exactas",
                detail = "Autorizar cambios puntuales",
                tone = fg.warning,
                modifier = Modifier.fillMaxWidth(),
                onClick = { openExactAlarmSettings(context) }
            )
        }

        AnimatedVisibility(
            visible = !usagePermission,
            enter = fadeIn(tween(180)) + expandVertically(tween(240, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(140)) + shrinkVertically(tween(180))
        ) {
            SecurityCellV5(
                icon = "usage",
                title = "Uso de apps",
                detail = "Conectar medición automática",
                tone = fg.security,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                }
            )
        }
    }

    if (showGrayscaleGuide) {
        GrayscalePermissionGuide(onDismiss = { showGrayscaleGuide = false })
    }
}

private fun openExactAlarmSettings(context: Context) {
    runCatching {
        context.startActivity(
            Intent(
                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                Uri.parse("package:" + context.packageName)
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

@Composable
private fun GrayscalePermissionGuide(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val fg = LocalFocusGatePalette.current
    val scope = rememberCoroutineScope()
    var closing by remember { mutableStateOf(false) }
    var copied by remember { mutableStateOf(false) }
    val command = "adb shell pm grant com.cherry.focusgate android.permission.WRITE_SECURE_SETTINGS"
    val dismissAnimated = {
        if (!closing) {
            closing = true
            scope.launch {
                delay(170)
                onDismiss()
            }
        }
    }

    Dialog(
        onDismissRequest = dismissAnimated,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(fg.shadow.copy(alpha = if (fg.isLight) 0.30f else 0.82f))
                .padding(horizontal = 22.dp, vertical = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            AnimatedVisibility(
                visible = !closing,
                enter = fadeIn(tween(180)) +
                    scaleIn(animationSpec = tween(220, easing = FastOutSlowInEasing), initialScale = 0.95f),
                exit = fadeOut(tween(150)) + scaleOut(animationSpec = tween(160), targetScale = 0.97f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            Brush.linearGradient(listOf(fg.surfaceHigh, fg.surfaceGlass, fg.surface))
                        )
                        .border(
                            1.dp,
                            fg.borderStrong,
                            RoundedCornerShape(28.dp)
                        )
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "ESCALA DE GRISES",
                        color = fg.textSubtle,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    )
                    Text(
                        "Activar permiso especial",
                        color = fg.text,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        "Conecta por USB o usa depuración inalámbrica y ejecuta desde una computadora:",
                        color = fg.textMuted,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        command,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(13.dp))
                            .background(fg.surface.copy(alpha = 0.72f))
                            .border(1.dp, fg.border, RoundedCornerShape(13.dp))
                            .padding(11.dp),
                        color = fg.text,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        lineHeight = 15.sp
                    )
                    GuideAction(
                        label = if (copied) "COPIADO" else "COPIAR COMANDO",
                        tone = fg.security,
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("FocusGate", command))
                            copied = true
                        }
                    )
                    GuideAction(
                        label = "CERRAR",
                        tone = fg.textMuted,
                        onClick = dismissAnimated
                    )
                }
            }
        }
    }
}

@Composable
private fun GuideAction(
    label: String,
    tone: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    val fg = LocalFocusGatePalette.current
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .background(fg.surfaceGlass)
            .border(1.dp, tone.copy(alpha = 0.36f), RoundedCornerShape(15.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = tone,
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.8.sp,
            textAlign = TextAlign.Center
        )
    }
}
