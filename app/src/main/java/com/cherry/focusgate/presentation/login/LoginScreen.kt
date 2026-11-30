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
import com.cherry.focusgate.presentation.theme.SakuraWashiField

internal enum class LoginField {
    USERNAME,
    PASSWORD,
    TOTP
}

private fun loginBackgroundBrushV60(fg: FocusGatePalette): Brush {
   return when (fg.id) {
       FocusGateThemeId.NIGHTCORE -> Brush.radialGradient(
           listOf(
               fg.bg2,
               fg.bg1,
               fg.bg0
           )
       )

       FocusGateThemeId.NORD_DARK -> Brush.radialGradient(
           listOf(
               fg.bg2,
               fg.bg1,
               fg.bg0
           )
       )

       FocusGateThemeId.NORD_LIGHT -> Brush.radialGradient(
           listOf(
               fg.surfaceHigh,
               fg.bg1,
               fg.bg0
           )
       )

       FocusGateThemeId.EVERFOREST -> Brush.radialGradient(listOf(fg.bg2, fg.bg1, fg.bg0))

       FocusGateThemeId.SAKURA_WASHI -> Brush.linearGradient(
           listOf(fg.bg1, fg.surface, fg.bg0, fg.bg2)
       )
   }
}

@Composable
fun LoginScreen(viewModel: LoginViewModel) {
   val fg = LocalFocusGatePalette.current

    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val formState by viewModel.formState.collectAsState()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val usernameFocusRequester = remember { FocusRequester() }
    val passwordFocusRequester = remember { FocusRequester() }
    val twoFactorFocusRequester = remember { FocusRequester() }

    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showPassword by remember { mutableStateOf(false) }
    var twoFactorRequired by remember { mutableStateOf(false) }
    var twoFactorError by remember { mutableStateOf<String?>(null) }

    // activeField significa: modo visual de escritura.
    // realInputReady significa: ahora sí montamos el TextField real y abrimos teclado.
    var activeField by remember { mutableStateOf<LoginField?>(null) }
    var realInputReady by remember { mutableStateOf(false) }
    var stagingKeyboard by remember { mutableStateOf(false) }
    var directPasswordFocus by remember { mutableStateOf(false) }

    val imeOpen = false
    val focusMode = activeField != null
    val dockWidthPadding = 22.dp

    fun exitFocusMode() {
        keyboardController?.hide()
        focusManager.clearFocus()
        realInputReady = false
        stagingKeyboard = false
        activeField = null
    }

    BackHandler(enabled = focusMode) {
        exitFocusMode()
    }

    BackHandler(enabled = !focusMode) {
        keyboardController?.hide()
        focusManager.clearFocus()
    }

    val ambientAlpha by animateFloatAsState(
        targetValue = if (focusMode) 0.08f else 1f,
        animationSpec = tween(980, easing = FastOutSlowInEasing),
        label = "ambient-alpha"
    )

    val heroAlpha by animateFloatAsState(
        targetValue = if (focusMode) 0f else 1f,
        animationSpec = tween(900, easing = FastOutSlowInEasing),
        label = "hero-alpha"
    )

    val dockOffsetY by animateDpAsState(
        targetValue = if (focusMode) 112.dp else 212.dp,
        animationSpec = tween(980, easing = FastOutSlowInEasing),
        label = "dock-offset-y"
    )

    val dockScale by animateFloatAsState(
        targetValue = if (focusMode) 1.002f else 1f,
        animationSpec = tween(860, easing = FastOutSlowInEasing),
        label = "dock-scale"
    )

    val dimAlpha by animateFloatAsState(
        targetValue = if (focusMode) 0.64f else 0f,
        animationSpec = tween(980, easing = FastOutSlowInEasing),
        label = "focus-dim"
    )

    LaunchedEffect(activeField) {
        val field = activeField

        realInputReady = false

        if (field == LoginField.PASSWORD && directPasswordFocus) {
            directPasswordFocus = false
            realInputReady = true
            delay(40L)
            passwordFocusRequester.requestFocus()
            delay(40L)
            keyboardController?.show()
            stagingKeyboard = false
            return@LaunchedEffect
        }

        if (field == null) {
            stagingKeyboard = false
            keyboardController?.hide()
            focusManager.clearFocus()
            return@LaunchedEffect
        }

        stagingKeyboard = true
        keyboardController?.hide()
        focusManager.clearFocus()
        // Aquí está la magia: primero dejamos respirar la animación.
        delay(720L)

        realInputReady = true

        // Esperamos un frame/instante para que el TextField real exista.
        delay(120L)

        when (field) {
            LoginField.USERNAME -> usernameFocusRequester.requestFocus()
            LoginField.PASSWORD -> passwordFocusRequester.requestFocus()
            LoginField.TOTP -> twoFactorFocusRequester.requestFocus()
        }

        delay(120L)

        keyboardController?.show()
        stagingKeyboard = false
    }

    fun openMain() {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        context.startActivity(intent)
        (context as? Activity)?.finish()
    }

    suspend fun waitLoginRitual(startedAt: Long, minimumMs: Long) {
        val remaining = minimumMs - (System.currentTimeMillis() - startedAt)
        if (remaining > 0L) {
            delay(remaining)
        }
    }

    suspend fun finishLoginWithRitual(
        fromTwoFactor: Boolean,
        startedAt: Long
    ) {
        if (fromTwoFactor) {
            keyboardController?.hide()
            focusManager.clearFocus()
            realInputReady = false
            stagingKeyboard = false
            activeField = null
            busy = true

            // Reutiliza la misma sensación del login normal:
            // dock normal + botón "Abriendo canal seguro…"
            delay(920L)
        } else {
            waitLoginRitual(startedAt, 880L)
        }

        twoFactorRequired = false
        viewModel.clearTwoFactorCode()
        twoFactorError = null
        error = null
        viewModel.clearCredentials()

        openMain()
    }

    suspend fun handleLoginResult(
        result: AuthResult,
        fromTwoFactor: Boolean,
        startedAt: Long
    ) {
        if (result.ok) {
            finishLoginWithRitual(
                fromTwoFactor = fromTwoFactor,
                startedAt = startedAt
            )
            return
        }

        if (result.twoFactorRequired) {
            waitLoginRitual(
                startedAt = startedAt,
                minimumMs = if (fromTwoFactor) 430L else 980L
            )

            val wasPrompting = fromTwoFactor ||
                activeField == LoginField.TOTP ||
                formState.twoFactorCode.isNotBlank()

            twoFactorRequired = true
            twoFactorError = if (wasPrompting) {
                result.error ?: "Código 2FA inválido."
            } else {
                null
            }
            error = null

            if (!fromTwoFactor) {
                viewModel.clearTwoFactorCode()
                keyboardController?.hide()
                focusManager.clearFocus()
                realInputReady = false
                stagingKeyboard = false
            }

            activeField = LoginField.TOTP
            busy = false
            return
        }

        waitLoginRitual(
            startedAt = startedAt,
            minimumMs = if (fromTwoFactor) 430L else 620L
        )

        if (fromTwoFactor) {
            twoFactorError = result.error ?: "Código 2FA inválido."
            activeField = LoginField.TOTP
        } else {
            error = result.error ?: "No se pudo iniciar sesión."
        }

        busy = false
    }

    fun submitLogin() {
        if (busy) return

        if (formState.username.isBlank() || formState.password.isBlank()) {
            error = "Pon usuario y password/PIN."
            exitFocusMode()
            return
        }

        exitFocusMode()

        scope.launch {
            val startedAt = System.currentTimeMillis()

            busy = true
            error = null
            twoFactorError = null

            val result = viewModel.authenticate()

            handleLoginResult(
                result = result,
                fromTwoFactor = false,
                startedAt = startedAt
            )
        }
    }

    fun submitTwoFactorCode(codeOverride: String? = null) {
        if (busy) return

        val cleanCode = LoginViewModel.normalizeTwoFactorCode(
            codeOverride ?: formState.twoFactorCode
        )
        if (cleanCode.length != 6) {
            twoFactorError = "Ingresa el código 2FA de 6 dígitos."
            return
        }

        viewModel.updateTwoFactorCode(cleanCode)

        scope.launch {
            val startedAt = System.currentTimeMillis()

            busy = true
            twoFactorError = null

            val result = viewModel.authenticate(cleanCode)

            handleLoginResult(
                result = result,
                fromTwoFactor = true,
                startedAt = startedAt
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                loginBackgroundBrushV60(fg)
            )
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) {
                exitFocusMode()
            }
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize()
        ) {
            val fixedScreenHeight = maxHeight

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(fixedScreenHeight)
            ) {
            if (fg.id == FocusGateThemeId.SAKURA_WASHI) {
                SakuraWashiField(
                    palette = fg,
                    modifier = Modifier.fillMaxSize().graphicsLayer { alpha = ambientAlpha },
                    intensity = .82f
                )
            } else {
                LoginAmbientGridV37(
                    modifier = Modifier.graphicsLayer { alpha = ambientAlpha }
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(fg.shadow.copy(alpha = dimAlpha))
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .statusBarsPadding()
                    .padding(horizontal = dockWidthPadding)
                    .absoluteOffset(y = 32.dp)
                    .graphicsLayer {
                        alpha = heroAlpha
                    },
                contentAlignment = Alignment.Center
            ) {
                LoginHeroQuietCctvV37()
            }

            LoginDockV37(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = dockWidthPadding)
                    .absoluteOffset(y = dockOffsetY)
                    .graphicsLayer {
                        scaleX = dockScale
                        scaleY = dockScale
                    },
                username = formState.username,
                password = formState.password,
                twoFactorCode = formState.twoFactorCode,
                twoFactorError = twoFactorError,
                busy = busy,
                error = error,
                showPassword = showPassword,
                activeField = activeField,
                realInputReady = realInputReady,
                usernameFocusRequester = usernameFocusRequester,
                passwordFocusRequester = passwordFocusRequester,
                twoFactorFocusRequester = twoFactorFocusRequester,
                onUsernameChange = {
                    viewModel.updateUsername(it)
                    error = null
                    twoFactorRequired = false
                    viewModel.clearTwoFactorCode()
                    twoFactorError = null
                },
                onPasswordChange = {
                    viewModel.updatePassword(it)
                    error = null
                    twoFactorRequired = false
                    viewModel.clearTwoFactorCode()
                    twoFactorError = null
                },
                onTwoFactorChange = {
                    viewModel.updateTwoFactorCode(it)
                    twoFactorError = null
                },
                onTwoFactorPaste = { pasted ->
                    if (pasted.isNullOrBlank()) {
                        twoFactorError = "No encontré un código 2FA válido en el portapapeles."
                    } else {
                        viewModel.updateTwoFactorCode(pasted)
                        twoFactorError = null
                        submitTwoFactorCode(pasted)
                    }
                },
                onPasswordVisibleChange = {
                    showPassword = it
                },
                onFakeFieldClick = { field ->
                    if (!busy) {
                        activeField = field
                    }
                },
                onNextField = {
                    directPasswordFocus = true
                    activeField = LoginField.PASSWORD
                },
                onSubmit = {
                    if (twoFactorRequired && activeField == LoginField.TOTP) {
                        submitTwoFactorCode()
                    } else {
                        submitLogin()
                    }
                },
                onTwoFactorSubmit = {
                    submitTwoFactorCode()
                }
            )

            AnimatedVisibility(
                visible = !focusMode,
                enter = fadeIn(tween(820)),
                exit = fadeOut(tween(620)),
                modifier = Modifier
                    .fillMaxWidth()
                    .absoluteOffset(y = 620.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    LoginLowerSignalV37()

                    Spacer(Modifier.height(18.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 54.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        LoginTinyStatusDotV37("LOCAL")
                        LoginTinyStatusDotV37("PRIVATE")
                        LoginTinyStatusDotV37("GUARD")
                    }
                }
            }
            }
        }
    }
}
