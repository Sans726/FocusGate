package com.cherry.focusgate.presentation.login
import com.cherry.focusgate.*

import com.cherry.focusgate.core.data.AuthResult
import com.cherry.focusgate.presentation.login.LoginViewModel
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.lifecycle.ViewModelProvider
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.ui.unit.sp
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.foundation.layout.offset
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.ui.text.TextStyle


private fun loginAccentV60(fg: FocusGatePalette): Color {
   return when (fg.id) {
       FocusGateThemeId.NIGHTCORE -> fg.gate
       FocusGateThemeId.NORD_DARK -> fg.info
       FocusGateThemeId.NORD_LIGHT -> fg.gate
       FocusGateThemeId.EVERFOREST -> fg.accent
       FocusGateThemeId.SAKURA_WASHI -> fg.profile
   }
}

private fun loginSurfaceV60(
   fg: FocusGatePalette,
   alpha: Float
): Color {
   return if (fg.isLight) {
       fg.surfaceHigh.copy(alpha = (alpha * 0.86f).coerceIn(0.18f, 0.92f))
   } else {
       fg.surface.copy(alpha = alpha.coerceIn(0.18f, 0.96f))
   }
}

private fun loginGlassV60(
   fg: FocusGatePalette,
   alpha: Float
): Color {
   return if (fg.isLight) {
       fg.surface.copy(alpha = (alpha * 0.72f).coerceIn(0.10f, 0.78f))
   } else {
       fg.surfaceGlass.copy(alpha = alpha.coerceIn(0.10f, 0.82f))
   }
}


@Composable
private fun LoginAnimatedTextSwapV66(
    text: String,
    color: Color,
    style: TextStyle,
    fontWeight: FontWeight,
    modifier: Modifier = Modifier,
    label: String
) {
    AnimatedContent(
        targetState = text,
        transitionSpec = {
            (
                fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                    slideInVertically(tween(320, easing = FastOutSlowInEasing)) { it / 4 }
            ).togetherWith(
                fadeOut(tween(180, easing = FastOutSlowInEasing)) +
                    slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { -it / 4 }
            )
        },
        label = label,
        modifier = modifier
    ) { value ->
        Text(
            text = value,
            color = color,
            style = style,
            fontWeight = fontWeight
        )
    }
}

@Composable
internal fun LoginDockV37(
    modifier: Modifier = Modifier,
    username: String,
    password: String,
    twoFactorCode: String,
    twoFactorError: String?,
    busy: Boolean,
    error: String?,
    showPassword: Boolean,
    activeField: LoginField?,
    realInputReady: Boolean,
    usernameFocusRequester: FocusRequester,
    passwordFocusRequester: FocusRequester,
    twoFactorFocusRequester: FocusRequester,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTwoFactorChange: (String) -> Unit,
    onTwoFactorPaste: (String?) -> Unit,
    onPasswordVisibleChange: (Boolean) -> Unit,
    onFakeFieldClick: (LoginField) -> Unit,
    onNextField: () -> Unit,
    onSubmit: () -> Unit,
    onTwoFactorSubmit: () -> Unit
) {
   val fg = LocalFocusGatePalette.current

    val focusMode = activeField != null
    val dockWidthPadding = 22.dp
    val effectiveError = if (activeField == LoginField.TOTP) twoFactorError else error

    val glowAlpha by animateFloatAsState(
        targetValue = if (focusMode) 0.76f else 0.38f,
        animationSpec = tween(900, easing = FastOutSlowInEasing),
        label = "dock-glow"
    )

    Card(
        colors = CardDefaults.cardColors(containerColor = loginSurfaceV60(fg, 0.93f)),
        shape = RoundedCornerShape(32.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        loginAccentV60(fg).copy(alpha = glowAlpha),
                        fg.borderStrong.copy(alpha = 0.09f),
                        fg.border.copy(alpha = 0.12f)
                    )
                ),
                shape = RoundedCornerShape(32.dp)
            )
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) {}
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 22.dp)
        ) {
            AnimatedVisibility(
                visible = !focusMode,
                enter = fadeIn(tween(820)) + expandVertically(tween(820)),
                exit = fadeOut(tween(620)) + shrinkVertically(tween(620))
            ) {
                Column {
                    DockBreathLineV37()

                    Spacer(Modifier.height(12.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RecLightV37()
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Secure dock",
                            color = loginAccentV60(fg),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Black
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = "FocusGate",
                        color = fg.text,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Black
                    )

                    Spacer(Modifier.height(7.dp))

                    Text(
                        text = "Acceso privado a tu cabina de control.",
                        color = fg.textMuted,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(18.dp))
                }
            }

            AnimatedVisibility(
                visible = focusMode,
                enter = fadeIn(tween(900)) + expandVertically(tween(900)),
                exit = fadeOut(tween(540)) + shrinkVertically(tween(540))
            ) {
                Column {
                    FocusModeRailV37()

                    Spacer(Modifier.height(14.dp))

                    LoginAnimatedTextSwapV66(
                        text = when (activeField) {
                            LoginField.USERNAME -> "Identidad"
                            LoginField.PASSWORD -> "Clave de acceso"
                            LoginField.TOTP -> "Verificación 2FA"
                            null -> ""
                        },
                        color = fg.text,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Black,
                        label = "login-focus-title-v66"
                    )

                    Spacer(Modifier.height(6.dp))

                    LoginAnimatedTextSwapV66(
                        text = when (activeField) {
                            LoginField.TOTP -> "Código de tu app autenticadora."
                            else -> "Canal seguro activo."
                        },
                        color = loginAccentV60(fg),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        label = "login-focus-subtitle-v66"
                    )

                    Spacer(Modifier.height(18.dp))
                }
            }

            if (!focusMode) {
                FakeLoginFieldV37(
                    label = "Usuario",
                    value = username.ifBlank { "operador" },
                    muted = username.isBlank(),
                    onClick = { onFakeFieldClick(LoginField.USERNAME) }
                )

                Spacer(Modifier.height(12.dp))

                FakeLoginFieldV37(
                    label = "Password / PIN",
                    value = if (password.isBlank()) "••••••••" else "•".repeat(password.length.coerceAtMost(10)),
                    muted = password.isBlank(),
                    onClick = { onFakeFieldClick(LoginField.PASSWORD) }
                )
            } else {
                if (realInputReady) {
                    when (activeField) {
                        LoginField.USERNAME -> RealLoginInputFieldV37(
                            value = username,
                            onValueChange = onUsernameChange,
                            label = "Usuario",
                            placeholder = "operador",
                            focusRequester = usernameFocusRequester,
                            visualTransformation = VisualTransformation.None,
                            keyboardOptions = KeyboardOptions(
                                imeAction = ImeAction.Next,
                                autoCorrectEnabled = false
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { onNextField() }
                            )
                        )

                        LoginField.PASSWORD -> RealLoginInputFieldV37(
                            value = password,
                            onValueChange = onPasswordChange,
                            label = "Password / PIN",
                            placeholder = "••••••••",
                            focusRequester = passwordFocusRequester,
                            visualTransformation = if (showPassword) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            trailingIcon = {
                                LoginPasswordEyeV37(
                                    visible = showPassword,
                                    onToggle = { onPasswordVisibleChange(!showPassword) }
                                )
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done,
                                autoCorrectEnabled = false
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { onSubmit() }
                            )
                        )

                        LoginField.TOTP -> RealLoginInputFieldV37(
                            value = twoFactorCode,
                            onValueChange = onTwoFactorChange,
                            label = "Código 2FA",
                            placeholder = "000000",
                            focusRequester = twoFactorFocusRequester,
                            visualTransformation = VisualTransformation.None,
                            trailingIcon = {
                                TotpPasteInlineButtonV65(
                                    enabled = !busy,
                                    onPaste = onTwoFactorPaste
                                )
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.NumberPassword,
                                imeAction = ImeAction.Done,
                                autoCorrectEnabled = false
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { onTwoFactorSubmit() }
                            )
                        )

                    }
                } else {
                    FakeFocusPlaceholderV37(
                        label = when (activeField) {
                            LoginField.USERNAME -> "Usuario"
                            LoginField.PASSWORD -> "Password / PIN"
                            LoginField.TOTP -> "Código 2FA"
                        },
                        placeholder = when (activeField) {
                            LoginField.USERNAME -> "operador"
                            LoginField.PASSWORD -> "••••••••"
                            LoginField.TOTP -> "000000"
                        }
                    )
                }
            }
            if (!effectiveError.isNullOrBlank()) {
                Spacer(Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(fg.danger.copy(alpha = 0.13f))
                        .border(1.dp, fg.danger.copy(alpha = 0.33f), RoundedCornerShape(18.dp))
                        .padding(horizontal = 14.dp, vertical = 11.dp)
                ) {
                    Text(
                        text = effectiveError,
                        color = fg.danger,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            AnimatedVisibility(
                visible = !focusMode,
                enter = fadeIn(tween(820)) + expandVertically(tween(820)),
                exit = fadeOut(tween(620)) + shrinkVertically(tween(620))
            ) {
                Column {
                    Spacer(Modifier.height(18.dp))
                    LoginActionButtonV37(
                        busy = busy,
                        onClick = onSubmit
                    )
                }
            }
        }
    }
}

@Composable
private fun FakeLoginFieldV37(
    label: String,
    value: String,
    muted: Boolean,
    onClick: () -> Unit
) {
   val fg = LocalFocusGatePalette.current
   val interaction=remember{MutableInteractionSource()};val held by interaction.collectIsPressedAsState()

    val infinite = rememberInfiniteTransition(label = "fake-field-$label")
    val glow by infinite.animateFloat(
        initialValue = 0.18f,
        targetValue = 0.32f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "fake-field-glow"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .graphicsLayer{scaleX=if(held)1.025f else 1f;scaleY=if(held)1.025f else 1f}
            .clip(RoundedCornerShape(22.dp))
            .background(loginGlassV60(fg, 0.13f))
            .border(
                1.dp,
                loginAccentV60(fg).copy(alpha = glow),
                RoundedCornerShape(22.dp)
            )
            .clickable(interactionSource=interaction,indication=null) { onClick() }
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Column {
            Text(
                text = label,
                color = loginAccentV60(fg),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Black
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = value,
                color = if (muted) fg.textSubtle.copy(alpha = 0.66f) else fg.text,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold
            )
        }
        Canvas(Modifier.align(Alignment.CenterEnd).size(28.dp).graphicsLayer{scaleX=if(held)1.18f else 1f;scaleY=scaleX}){
            val tone=loginAccentV60(fg);val sw=1.5.dp.toPx();drawArc(tone.copy(alpha=if(held).90f else .42f),-70f,220f,false,style=Stroke(sw,cap=StrokeCap.Round));drawCircle(tone.copy(alpha=if(held).30f else .12f),size.minDimension*(if(held).27f else .18f));drawCircle(tone,2.dp.toPx(),Offset(size.width*(if(held).52f else .72f),size.height*.30f))
        }
    }
}

@Composable
private fun FakeFocusPlaceholderV37(
    label: String,
    placeholder: String
) {
   val fg = LocalFocusGatePalette.current

    val infinite = rememberInfiniteTransition(label = "fake-focus-placeholder")
    val glow by infinite.animateFloat(
        initialValue = 0.62f,
        targetValue = 0.88f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "fake-focus-glow"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(66.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(loginGlassV60(fg, 0.16f))
            .border(
                1.dp,
                loginAccentV60(fg).copy(alpha = glow),
                RoundedCornerShape(22.dp)
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            loginAccentV60(fg).copy(alpha = 0.80f),
                            Color.Transparent
                        )
                    )
                )
        )

        LoginAnimatedTextSwapV66(
            text = label,
            color = loginAccentV60(fg),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Black,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 16.dp, top = 9.dp),
            label = "login-input-label-v66-$label"
        )

        Text(
            text = placeholder,
            color = fg.textSubtle.copy(alpha = 0.55f),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, bottom = 18.dp)
        )
    }
}

@Composable
private fun RealLoginInputFieldV37(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: (@Composable (() -> Unit))? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
   val fg = LocalFocusGatePalette.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(66.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(loginGlassV60(fg, 0.16f))
            .border(
                1.dp,
                loginAccentV60(fg).copy(alpha = 0.87f),
                RoundedCornerShape(22.dp)
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            loginAccentV60(fg).copy(alpha = 0.73f),
                            Color.Transparent
                        )
                    )
                )
        )

        LoginAnimatedTextSwapV66(
            text = label,
            color = loginAccentV60(fg),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Black,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 16.dp, top = 9.dp),
            label = "login-input-label-v66-$label"
        )

        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    text = placeholder,
                    color = fg.textSubtle.copy(alpha = 0.55f),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            singleLine = true,
            visualTransformation = visualTransformation,
            trailingIcon = trailingIcon,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = FontWeight.Bold,
                color = fg.text
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .align(Alignment.BottomStart)
                .padding(start = 0.dp, end = 0.dp)
                .focusRequester(focusRequester),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = fg.text,
                unfocusedTextColor = fg.text,
                disabledTextColor = fg.textSubtle,
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                disabledContainerColor = Color.Transparent,
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                disabledBorderColor = Color.Transparent,
                cursorColor = loginAccentV60(fg),
                focusedLabelColor = Color.Transparent,
                unfocusedLabelColor = Color.Transparent
            )
        )
    }
}

@Composable
internal fun LoginHeroQuietCctvV37() {
   val fg = LocalFocusGatePalette.current

    val infinite = rememberInfiniteTransition(label = "quiet-hero")
    val pulse by infinite.animateFloat(
        initialValue = 0.985f,
        targetValue = 1.025f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hero-pulse"
    )

    val scan by infinite.animateFloat(
        initialValue = 0.16f,
        targetValue = 0.84f,
        animationSpec = infiniteRepeatable(
            animation = tween(2900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "hero-scan"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(34.dp))
            .background(loginGlassV60(fg, 0.28f))
            .border(1.dp, loginAccentV60(fg).copy(alpha = 0.13f), RoundedCornerShape(34.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val frost = loginAccentV60(fg)

            drawLine(
                color = frost.copy(alpha = 0.22f),
                start = Offset(w * 0.10f, h * scan),
                end = Offset(w * 0.90f, h * scan),
                strokeWidth = 2.2f,
                cap = StrokeCap.Round
            )

            drawCircle(
                color = frost.copy(alpha = 0.045f),
                radius = w * 0.34f,
                center = Offset(w * 0.50f, h * 0.50f),
                style = Stroke(width = 1.2f)
            )
        }

        CctvMinimalLineArtV37()

        FocusGateBrandMark(
            size = 78.dp,
            modifier = Modifier.graphicsLayer {
                scaleX = pulse
                scaleY = pulse
            }
        )
    }
}

@Composable
private fun CctvMinimalLineArtV37() {
   val fg = LocalFocusGatePalette.current

    Canvas(
        modifier = Modifier
            .fillMaxWidth(0.82f)
            .height(96.dp)
    ) {
        val w = size.width
        val h = size.height
        val line = loginAccentV60(fg)
        val stroke = Stroke(width = 2.8f, cap = StrokeCap.Round)

        drawLine(
            color = line.copy(alpha = 0.42f),
            start = Offset(w * 0.46f, h * 0.12f),
            end = Offset(w * 0.32f, h * 0.25f),
            strokeWidth = 5.8f,
            cap = StrokeCap.Round
        )

        drawRoundRect(
            color = line.copy(alpha = 0.09f),
            topLeft = Offset(w * 0.26f, h * 0.28f),
            size = Size(w * 0.48f, h * 0.36f),
            cornerRadius = CornerRadius(24f, 24f)
        )

        drawRoundRect(
            color = line.copy(alpha = 0.50f),
            topLeft = Offset(w * 0.26f, h * 0.28f),
            size = Size(w * 0.48f, h * 0.36f),
            cornerRadius = CornerRadius(24f, 24f),
            style = stroke
        )

        drawRoundRect(
            color = line.copy(alpha = 0.34f),
            topLeft = Offset(w * 0.66f, h * 0.35f),
            size = Size(w * 0.10f, h * 0.22f),
            cornerRadius = CornerRadius(14f, 14f),
            style = stroke
        )
    }
}

@Composable
private fun LoginShieldGlyphV60(
   tint: Color,
   modifier: Modifier = Modifier
) {
   Canvas(modifier = modifier) {
       val w = size.width
       val h = size.height
       val stroke = w * 0.075f

       drawRoundRect(
           color = tint.copy(alpha = 0.96f),
           topLeft = Offset(w * 0.23f, h * 0.40f),
           size = Size(w * 0.54f, h * 0.43f),
           cornerRadius = CornerRadius(w * 0.11f, w * 0.11f)
       )

       drawLine(
           color = tint,
           start = Offset(w * 0.34f, h * 0.42f),
           end = Offset(w * 0.34f, h * 0.31f),
           strokeWidth = stroke,
           cap = StrokeCap.Round
       )

       drawLine(
           color = tint,
           start = Offset(w * 0.66f, h * 0.42f),
           end = Offset(w * 0.66f, h * 0.31f),
           strokeWidth = stroke,
           cap = StrokeCap.Round
       )

       drawArc(
           color = tint,
           startAngle = 180f,
           sweepAngle = 180f,
           useCenter = false,
           topLeft = Offset(w * 0.34f, h * 0.16f),
           size = Size(w * 0.32f, h * 0.32f),
           style = androidx.compose.ui.graphics.drawscope.Stroke(
               width = stroke,
               cap = StrokeCap.Round
           )
       )

       drawCircle(
           color = Color.White.copy(alpha = 0.42f),
           radius = w * 0.055f,
           center = Offset(w * 0.50f, h * 0.58f)
       )

       drawLine(
           color = Color.White.copy(alpha = 0.42f),
           start = Offset(w * 0.50f, h * 0.62f),
           end = Offset(w * 0.50f, h * 0.72f),
           strokeWidth = stroke * 0.55f,
           cap = StrokeCap.Round
       )
   }
}

private fun extractTotpFromClipboardV65(context: Context): String? {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        ?: return null

    val clip = clipboard.primaryClip ?: return null
    if (clip.itemCount <= 0) return null

    val raw = buildString {
        for (i in 0 until clip.itemCount) {
            append(clip.getItemAt(i).coerceToText(context)?.toString().orEmpty())
            append(" ")
        }
    }.trim()

    if (raw.isBlank()) return null

    val exact = Regex("""(?<!\d)\d{6}(?!\d)""").find(raw)?.value
    if (!exact.isNullOrBlank()) return exact

    val compact = raw.filter { it.isDigit() }
    return if (compact.length >= 6) compact.take(6) else null
}

@Composable
private fun TotpPasteGlyphV65(
    tone: Color,
    confirmed: Boolean = false,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "totp-paste-shine-v66")
    val shine by infinite.animateFloat(
        initialValue = -0.65f,
        targetValue = 1.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "totp-paste-shine-pos-v66"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.072f

        if (confirmed) {
            drawLine(
                color = tone,
                start = Offset(w * 0.22f, h * 0.55f),
                end = Offset(w * 0.43f, h * 0.73f),
                strokeWidth = stroke * 1.15f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = tone,
                start = Offset(w * 0.43f, h * 0.73f),
                end = Offset(w * 0.80f, h * 0.30f),
                strokeWidth = stroke * 1.15f,
                cap = StrokeCap.Round
            )

            drawLine(
                color = Color.White.copy(alpha = 0.36f),
                start = Offset(w * 0.69f, h * 0.18f),
                end = Offset(w * 0.54f, h * 0.55f),
                strokeWidth = stroke * 0.72f,
                cap = StrokeCap.Round
            )
            return@Canvas
        }

        // Icono paste estándar: clipboard sobrio + hoja.
        drawRoundRect(
            color = tone.copy(alpha = 0.90f),
            topLeft = Offset(w * 0.26f, h * 0.20f),
            size = Size(w * 0.48f, h * 0.62f),
            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
            style = Stroke(width = stroke)
        )

        drawRoundRect(
            color = tone.copy(alpha = 0.94f),
            topLeft = Offset(w * 0.38f, h * 0.11f),
            size = Size(w * 0.24f, h * 0.17f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
            style = Stroke(width = stroke)
        )

        drawLine(
            color = tone.copy(alpha = 0.55f),
            start = Offset(w * 0.36f, h * 0.45f),
            end = Offset(w * 0.64f, h * 0.45f),
            strokeWidth = stroke * 0.72f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tone.copy(alpha = 0.55f),
            start = Offset(w * 0.36f, h * 0.57f),
            end = Offset(w * 0.58f, h * 0.57f),
            strokeWidth = stroke * 0.72f,
            cap = StrokeCap.Round
        )

        // Relumbre diagonal.
        clipRect(
            left = w * 0.20f,
            top = h * 0.08f,
            right = w * 0.80f,
            bottom = h * 0.86f
        ) {
            val x = w * shine
            drawLine(
                color = Color.White.copy(alpha = 0.42f),
                start = Offset(x, h * 0.10f),
                end = Offset(x - w * 0.34f, h * 0.90f),
                strokeWidth = stroke * 0.80f,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun TotpPasteInlineButtonV65(
    enabled: Boolean,
    onPaste: (String?) -> Unit
) {
    val context = LocalContext.current
    val fg = LocalFocusGatePalette.current
    val tone = loginAccentV60(fg)
    val scope = rememberCoroutineScope()
    val interaction=remember{MutableInteractionSource()}
    val held by interaction.collectIsPressedAsState()

    var pressed by remember { mutableStateOf(false) }
    var confirmed by remember { mutableStateOf(false) }

    val pressScale by animateFloatAsState(
        targetValue = when {
            confirmed -> 1.07f
            pressed -> 0.86f
            held -> 1.10f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "totp-paste-inline-press-v66"
    )

    LaunchedEffect(pressed) {
        if (pressed) {
            delay(120L)
            pressed = false
        }
    }

    Box(
        modifier = Modifier
            .padding(end = 4.dp)
            .offset(y = (-3).dp)
            .size(42.dp)
            .scale(pressScale)
            .clickable(
                enabled = enabled,
                indication = null,
                interactionSource = interaction
            ) {
                val pasted = extractTotpFromClipboardV65(context)

                if (pasted.isNullOrBlank()) {
                    pressed = true
                    onPaste(null)
                } else {
                    scope.launch {
                        pressed = true
                        confirmed = true
                        delay(210L)
                        onPaste(pasted)
                        delay(80L)
                        confirmed = false
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        TotpPasteGlyphV65(
            tone = if (enabled) tone else tone.copy(alpha = 0.38f),
            confirmed = confirmed,
            modifier = Modifier.size(25.dp)
        )
    }
}


@Composable
private fun LoginActionButtonV37(
   busy: Boolean,
   onClick: () -> Unit
) {
   val fg = LocalFocusGatePalette.current
   val tone = loginAccentV60(fg)
   var pressed by remember { mutableStateOf(false) }
   var fireClick by remember { mutableStateOf(false) }

   val infinite = rememberInfiniteTransition(label = "login-action-v60")

   val glow by infinite.animateFloat(
       initialValue = 0.18f,
       targetValue = 0.56f,
       animationSpec = infiniteRepeatable(
           animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
           repeatMode = RepeatMode.Reverse
       ),
       label = "login-action-glow-v60"
   )

   val sweep by infinite.animateFloat(
       initialValue = -1f,
       targetValue = 1f,
       animationSpec = infiniteRepeatable(
           animation = tween(durationMillis = 2550, easing = LinearEasing),
           repeatMode = RepeatMode.Restart
       ),
       label = "login-action-sweep-v60"
   )

   val pressScale by animateFloatAsState(
       targetValue = if (pressed) 0.975f else 1f,
       animationSpec = spring(
           dampingRatio = Spring.DampingRatioMediumBouncy,
           stiffness = Spring.StiffnessMedium
       ),
       label = "login-action-press-v60"
   )

   val iconScale by animateFloatAsState(
       targetValue = if (pressed || busy) 1.14f else 1f,
       animationSpec = spring(
           dampingRatio = Spring.DampingRatioMediumBouncy,
           stiffness = Spring.StiffnessMediumLow
       ),
       label = "login-action-icon-pop-v60"
   )

   val shape = RoundedCornerShape(24.dp)
   val label = if (busy) "Abriendo canal seguro…" else "Entrar a FocusGate"
   val contentColor = if (fg.isLight) fg.text else Color.White

   Box(
       modifier = Modifier
           .fillMaxWidth()
           .height(58.dp)
           .graphicsLayer {
               scaleX = pressScale
               scaleY = pressScale
               alpha = if (busy) 0.72f else 1f
           }
           .clip(shape)
           .background(
               Brush.linearGradient(
                   listOf(
                       tone.copy(alpha = if (fg.isLight) 0.92f else 0.82f),
                       fg.info.copy(alpha = if (fg.isLight) 0.74f else 0.58f),
                       tone.copy(alpha = if (fg.isLight) 0.88f else 0.76f)
                   )
               )
           )
           .border(
               width = 1.dp,
               brush = Brush.linearGradient(
                   listOf(
                       Color.White.copy(alpha = if (fg.isLight) 0.46f else 0.18f),
                       tone.copy(alpha = 0.38f + glow * 0.40f),
                       fg.border.copy(alpha = 0.55f)
                   )
               ),
               shape = shape
           )
           .clickable(enabled = !busy) {
               pressed = true
               fireClick = true
           }
   ) {
       Canvas(modifier = Modifier.matchParentSize()) {
           val sx = size.width * (0.10f + 0.76f * ((sweep + 1f) / 2f))

           drawCircle(
               color = Color.White.copy(alpha = if (fg.isLight) 0.13f else 0.075f),
               radius = size.width * 0.30f,
               center = Offset(size.width * 0.04f, 0f)
           )

           drawLine(
               color = Color.White.copy(alpha = if (fg.isLight) 0.28f else 0.17f),
               start = Offset(sx, 0f),
               end = Offset(sx - size.width * 0.18f, size.height),
               strokeWidth = 3.0f,
               cap = StrokeCap.Round
           )
       }

       Row(
           modifier = Modifier
               .fillMaxSize()
               .padding(horizontal = 15.dp),
           verticalAlignment = Alignment.CenterVertically
       ) {
           Box(
               modifier = Modifier
                   .size(39.dp)
                   .graphicsLayer {
                       scaleX = iconScale
                       scaleY = iconScale
                   }
                   .clip(RoundedCornerShape(15.dp))
                   .background(
                       if (fg.isLight) {
                           Color.White.copy(alpha = 0.34f)
                       } else {
                           fg.bg0.copy(alpha = 0.24f)
                       }
                   )
                   .border(
                       1.dp,
                       Color.White.copy(alpha = if (fg.isLight) 0.42f else 0.16f),
                       RoundedCornerShape(15.dp)
                   ),
               contentAlignment = Alignment.Center
           ) {
               LoginShieldGlyphV60(
                   tint = contentColor,
                   modifier = Modifier.size(24.dp)
               )
           }

           Spacer(Modifier.width(14.dp))

           AnimatedContent(
               targetState = label,
               label = "login-action-label-v60",
               modifier = Modifier.weight(1f)
           ) { value ->
               Text(
                   text = value,
                   color = contentColor,
                   style = MaterialTheme.typography.labelLarge,
                   fontWeight = FontWeight.Black,
                   letterSpacing = 0.25.sp,
                   maxLines = 1
               )
           }
       }
   }

   LaunchedEffect(fireClick) {
       if (fireClick) {
           delay(115)
           onClick()
           pressed = false
           fireClick = false
       }
   }
}



@Composable
private fun LoginPasswordEyeV37(
    visible: Boolean,
    onToggle: () -> Unit
) {
   val fg = LocalFocusGatePalette.current
   val interaction=remember{MutableInteractionSource()};val held by interaction.collectIsPressedAsState();val scope=rememberCoroutineScope();val blink=remember{Animatable(0f)}

    Box(
        modifier = Modifier
            .size(42.dp)
            .absoluteOffset(y = (-5).dp)
            .graphicsLayer{scaleX=if(held).88f else 1f;scaleY=scaleX}
            .clip(CircleShape)
            .clickable(interactionSource=interaction,indication=null){scope.launch{blink.snapTo(0f);blink.animateTo(1f,tween(260,easing=FastOutSlowInEasing));blink.animateTo(0f,tween(220))};scope.launch{delay(290);onToggle()}},
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(24.dp).graphicsLayer{scaleY=1f-blink.value*.62f;rotationZ=if(visible)-blink.value*4f else blink.value*4f}) {
            val w = size.width
            val h = size.height
            val frost = loginAccentV60(fg)
            val muted = fg.textMuted
            val strokeWidth = w * 0.075f

            if (visible) {
                drawLine(frost, Offset(w * 0.10f, h * 0.50f), Offset(w * 0.26f, h * 0.34f), strokeWidth = strokeWidth, cap = StrokeCap.Round)
                drawLine(frost, Offset(w * 0.26f, h * 0.34f), Offset(w * 0.50f, h * 0.27f), strokeWidth = strokeWidth, cap = StrokeCap.Round)
                drawLine(frost, Offset(w * 0.50f, h * 0.27f), Offset(w * 0.74f, h * 0.34f), strokeWidth = strokeWidth, cap = StrokeCap.Round)
                drawLine(frost, Offset(w * 0.74f, h * 0.34f), Offset(w * 0.90f, h * 0.50f), strokeWidth = strokeWidth, cap = StrokeCap.Round)

                drawLine(frost, Offset(w * 0.10f, h * 0.50f), Offset(w * 0.26f, h * 0.66f), strokeWidth = strokeWidth, cap = StrokeCap.Round)
                drawLine(frost, Offset(w * 0.26f, h * 0.66f), Offset(w * 0.50f, h * 0.73f), strokeWidth = strokeWidth, cap = StrokeCap.Round)
                drawLine(frost, Offset(w * 0.50f, h * 0.73f), Offset(w * 0.74f, h * 0.66f), strokeWidth = strokeWidth, cap = StrokeCap.Round)
                drawLine(frost, Offset(w * 0.74f, h * 0.66f), Offset(w * 0.90f, h * 0.50f), strokeWidth = strokeWidth, cap = StrokeCap.Round)

                drawCircle(
                    color = frost,
                    radius = w * 0.105f,
                    center = Offset(w * 0.50f, h * 0.50f)
                )
            } else {
                drawLine(muted, Offset(w * 0.16f, h * 0.56f), Offset(w * 0.32f, h * 0.66f), strokeWidth = strokeWidth, cap = StrokeCap.Round)
                drawLine(muted, Offset(w * 0.32f, h * 0.66f), Offset(w * 0.50f, h * 0.70f), strokeWidth = strokeWidth, cap = StrokeCap.Round)
                drawLine(muted, Offset(w * 0.50f, h * 0.70f), Offset(w * 0.68f, h * 0.66f), strokeWidth = strokeWidth, cap = StrokeCap.Round)
                drawLine(muted, Offset(w * 0.68f, h * 0.66f), Offset(w * 0.84f, h * 0.56f), strokeWidth = strokeWidth, cap = StrokeCap.Round)

                drawLine(muted, Offset(w * 0.32f, h * 0.66f), Offset(w * 0.26f, h * 0.78f), strokeWidth = strokeWidth * 0.78f, cap = StrokeCap.Round)
                drawLine(muted, Offset(w * 0.50f, h * 0.70f), Offset(w * 0.50f, h * 0.84f), strokeWidth = strokeWidth * 0.78f, cap = StrokeCap.Round)
                drawLine(muted, Offset(w * 0.68f, h * 0.66f), Offset(w * 0.74f, h * 0.78f), strokeWidth = strokeWidth * 0.78f, cap = StrokeCap.Round)
            }
        }
    }
}

@Composable
private fun RecLightV37() {
   val fg = LocalFocusGatePalette.current

    val infinite = rememberInfiniteTransition(label = "rec-v37")
    val alpha by infinite.animateFloat(
        initialValue = 0.36f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(1450, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rec-alpha"
    )

    Box(
        modifier = Modifier
            .size(9.dp)
            .clip(CircleShape)
            .background(fg.danger.copy(alpha = alpha))
    )
}

@Composable
private fun DockBreathLineV37() {
   val fg = LocalFocusGatePalette.current

    val infinite = rememberInfiniteTransition(label = "dock-breath-line")
    val alpha by infinite.animateFloat(
        initialValue = 0.18f,
        targetValue = 0.42f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dock-breath-alpha"
    )

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp)
    ) {
        val w = size.width
        val h = size.height
        val frost = loginAccentV60(fg)

        drawLine(
            color = frost.copy(alpha = alpha),
            start = Offset(w * 0.18f, h * 0.5f),
            end = Offset(w * 0.82f, h * 0.5f),
            strokeWidth = 1.4f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun FocusModeRailV37() {
   val fg = LocalFocusGatePalette.current

    val infinite = rememberInfiniteTransition(label = "focus-rail")
    val sweep by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "focus-rail-sweep"
    )

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(18.dp)
    ) {
        val w = size.width
        val h = size.height
        val frost = loginAccentV60(fg)
        val x = w * sweep

        drawLine(
            color = frost.copy(alpha = 0.12f),
            start = Offset(w * 0.08f, h * 0.5f),
            end = Offset(w * 0.92f, h * 0.5f),
            strokeWidth = 1.1f,
            cap = StrokeCap.Round
        )

        drawLine(
            color = frost.copy(alpha = 0.38f),
            start = Offset((x - w * 0.14f).coerceAtLeast(w * 0.08f), h * 0.5f),
            end = Offset((x + w * 0.14f).coerceAtMost(w * 0.92f), h * 0.5f),
            strokeWidth = 2.0f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
internal fun LoginLowerSignalV37() {
   val fg = LocalFocusGatePalette.current

    val infinite = rememberInfiniteTransition(label = "lower-signal")
    val sweep by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "lower-sweep"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth(0.78f)
                .height(26.dp)
        ) {
            val w = size.width
            val h = size.height
            val frost = loginAccentV60(fg)

            drawLine(
                color = frost.copy(alpha = 0.12f),
                start = Offset(0f, h * 0.50f),
                end = Offset(w, h * 0.50f),
                strokeWidth = 1.2f,
                cap = StrokeCap.Round
            )

            val x = w * sweep
            drawLine(
                color = frost.copy(alpha = 0.34f),
                start = Offset((x - w * 0.16f).coerceAtLeast(0f), h * 0.50f),
                end = Offset((x + w * 0.16f).coerceAtMost(w), h * 0.50f),
                strokeWidth = 2.2f,
                cap = StrokeCap.Round
            )

            drawCircle(
                color = frost.copy(alpha = 0.22f),
                radius = 3.5f,
                center = Offset(w * 0.50f, h * 0.50f)
            )
        }

        Text(
            text = "private access channel",
            color = fg.borderStrong,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
internal fun LoginTinyStatusDotV37(
    text: String
) {
   val fg = LocalFocusGatePalette.current

    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(4.dp)
                .clip(CircleShape)
                .background(loginAccentV60(fg).copy(alpha = 0.27f))
        )

        Spacer(Modifier.width(6.dp))

        Text(
            text = text,
            color = fg.textSubtle.copy(alpha = 0.55f),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
internal fun LoginAmbientGridV37(
    modifier: Modifier = Modifier
) {
   val fg = LocalFocusGatePalette.current

    Canvas(modifier = modifier.fillMaxSize()) {
        val frost = loginAccentV60(fg)
        val w = size.width
        val h = size.height

        for (i in 0..5) {
            val y = h * (0.10f + i * 0.14f)
            drawLine(
                color = frost.copy(alpha = 0.020f),
                start = Offset(w * 0.06f, y),
                end = Offset(w * 0.94f, y),
                strokeWidth = 1.0f
            )
        }

        for (i in 0..4) {
            val x = w * (0.10f + i * 0.18f)
            drawLine(
                color = frost.copy(alpha = 0.014f),
                start = Offset(x, h * 0.05f),
                end = Offset(x, h * 0.95f),
                strokeWidth = 1.0f
            )
        }

        drawCircle(
            color = frost.copy(alpha = 0.035f),
            radius = w * 0.50f,
            center = Offset(w * 0.50f, h * 0.24f),
            style = Stroke(width = 1.3f)
        )
    }
}
