package com.cherry.focusgate

import com.cherry.focusgate.core.formatting.humanOpening
import com.cherry.focusgate.core.formatting.humanRemaining
import com.cherry.focusgate.core.model.RemoteFocusState
import com.cherry.focusgate.presentation.main.MainGateViewModel
import com.cherry.focusgate.presentation.main.FocusGateBrandEntryOverlay
import com.cherry.focusgate.presentation.main.FocusGateHome
import com.cherry.focusgate.presentation.main.gatePollDelayMs
import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.animation.DecelerateInterpolator
import android.view.View
import android.animation.ObjectAnimator
import android.animation.AnimatorSet
import android.animation.AnimatorListenerAdapter
import android.animation.Animator
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import android.provider.Settings
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModelProvider
import androidx.core.content.ContextCompat
import androidx.core.app.NotificationManagerCompat
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricPrompt
import androidx.biometric.BiometricManager
import android.widget.Toast
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedVisibility
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.animateContentSize
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.LocalFocusManager
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import com.cherry.focusgate.narrative.NarrativeTelemetryStore

class MainActivity : FragmentActivity() {
    private var continueNuAfterNotificationPermission = false
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val continueNu = continueNuAfterNotificationPermission
        continueNuAfterNotificationPermission = false
        if (granted && continueNu) {
            openNuWithAuthorizedAccessibilityPause()
        } else if (!granted) {
            Toast.makeText(
                this,
                "Activa las alertas de rearme desde Security para usar Modo Nu.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun requestNotificationPostingPermission(continueWithNu: Boolean) {
        if (FocusGateNotifications.canNotify(this)) {
            if (continueWithNu) openNuWithAuthorizedAccessibilityPause()
            return
        }
        if (Build.VERSION.SDK_INT < 33) return

        continueNuAfterNotificationPermission = continueWithNu
        val canAskInApp = !NotificationPermissionFlowStore.wasRequested(this) ||
            shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)
        if (canAskInApp) {
            NotificationPermissionFlowStore.markRequested(this)
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }

        NotificationPermissionFlowStore.openSettingsCorridor(this)
        startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        )
    }

    private fun openNuWithAuthorizedAccessibilityPause() {
        if (!NuModeAccess.ENABLED) return
        if (BankingModeStore.remainingOpenings(this) == 0) {
            Toast.makeText(this, "Ya usaste las 3 aperturas de Modo Nu de hoy.", Toast.LENGTH_LONG).show()
            return
        }
        val nuIntent = packageManager.getLaunchIntentForPackage(NU_PACKAGE)
        if (nuIntent == null) {
            Toast.makeText(this, "Nu no está instalada en este dispositivo.", Toast.LENGTH_LONG).show()
            return
        }

        if (!FocusGateNotifications.canNotify(this)) {
            requestNotificationPostingPermission(continueWithNu = true)
            return
        }

        val allowedAuthenticators =
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        if (BiometricManager.from(this).canAuthenticate(allowedAuthenticators) !=
            BiometricManager.BIOMETRIC_SUCCESS
        ) {
            Toast.makeText(
                this,
                "Configura huella, rostro o bloqueo de pantalla para autorizar la pausa.",
                Toast.LENGTH_LONG
            ).show()
            startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
            return
        }

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Autorizar modo Nu")
            .setSubtitle("FocusGate pausará Accessibility mientras entras al banco.")
            .setDescription(
                "Tienes 10 minutos para volver a FocusGate y rearmar el escudo. " +
                    "Después, la Figura resentirá la caída. Máximo 3 aperturas al día."
            )
            .setAllowedAuthenticators(allowedAuthenticators)
            .build()

        BiometricPrompt(
            this,
            ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    if (!BankingModeStore.markAuthorizedPause(this@MainActivity)) {
                        Toast.makeText(this@MainActivity, "No se pudo autorizar otra apertura de Modo Nu.", Toast.LENGTH_LONG).show()
                        return
                    }
                    if (!FocusGateAccessibilityService.requestAuthorizedPause()) {
                        BankingModeStore.cancelFailedPause(this@MainActivity)
                        FocusGateNotifications.cancelNuRearmRequired(this@MainActivity)
                        Toast.makeText(
                            this@MainActivity,
                            "El escudo no respondió. No se abrió Nu para evitar una pausa incierta.",
                            Toast.LENGTH_LONG
                        ).show()
                        return
                    }

                    FocusGateNotifications.notifyNuRearmRequired(this@MainActivity)
                    launchNuAfterConfirmedPause(nuIntent)
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    Toast.makeText(this@MainActivity, "Modo Nu cancelado.", Toast.LENGTH_SHORT).show()
                }
            }
        ).authenticate(promptInfo)
    }

    private fun launchNuAfterConfirmedPause(intent: Intent, attempt: Int = 0) {
        if (!isFocusGateAccessibilityEnabled(this)) {
            startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        }

        if (attempt >= BANKING_PAUSE_MAX_CHECKS) {
            BankingModeStore.cancelFailedPause(this)
            FocusGateNotifications.cancelNuRearmRequired(this)
            Toast.makeText(
                this,
                "Accessibility no alcanzó a pausarse. Nu no se abrió.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        Handler(Looper.getMainLooper()).postDelayed(
            { launchNuAfterConfirmedPause(intent, attempt + 1) },
            BANKING_PAUSE_CHECK_MS
        )
    }

    private fun openAppRulesSecurely() {
       val allowedAuthenticators =
           BiometricManager.Authenticators.BIOMETRIC_WEAK or
               BiometricManager.Authenticators.DEVICE_CREDENTIAL

       val biometricManager = BiometricManager.from(this)
       val canAuthenticate = biometricManager.canAuthenticate(allowedAuthenticators)

       if (canAuthenticate != BiometricManager.BIOMETRIC_SUCCESS) {
           Toast.makeText(
               this,
               "Configura bloqueo de pantalla, huella o rostro para proteger reglas.",
               Toast.LENGTH_LONG
           ).show()
           startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
           return
       }

       val promptInfo = BiometricPrompt.PromptInfo.Builder()
           .setTitle("Desbloquear reglas")
           .setSubtitle("Confirma que eres tú para editar apps protegidas.")
           .setDescription("FocusGate protege esta zona para evitar cambios impulsivos.")
           .setAllowedAuthenticators(allowedAuthenticators)
           .build()

       val prompt = BiometricPrompt(
           this,
           ContextCompat.getMainExecutor(this),
           object : BiometricPrompt.AuthenticationCallback() {
               override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                   super.onAuthenticationSucceeded(result)
                   startActivity(Intent(this@MainActivity, AppRulesActivity::class.java))
                   overridePendingTransition(R.anim.avatar_studio_enter, R.anim.profile_studio_return)
               }

               override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                   super.onAuthenticationError(errorCode, errString)
                   Toast.makeText(
                       this@MainActivity,
                       "Reglas protegidas.",
                       Toast.LENGTH_SHORT
                   ).show()
               }

               override fun onAuthenticationFailed() {
                   super.onAuthenticationFailed()
                   Toast.makeText(
                       this@MainActivity,
                       "No se pudo verificar.",
                       Toast.LENGTH_SHORT
                   ).show()
               }
           }
       )

       prompt.authenticate(promptInfo)
   }





    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        splashScreen.setOnExitAnimationListener { splashScreenView ->
            val splashRoot = splashScreenView.view

            // En algunos Android/Samsung, splashScreenView.iconView puede venir null
            // y el getter truena antes de devolver nada. Por eso animamos solo el root.
            val rootScaleX = ObjectAnimator.ofFloat(
                splashRoot,
                View.SCALE_X,
                1.00f,
                1.025f
            ).apply {
                duration = 420L
                interpolator = DecelerateInterpolator(1.8f)
            }

            val rootScaleY = ObjectAnimator.ofFloat(
                splashRoot,
                View.SCALE_Y,
                1.00f,
                1.025f
            ).apply {
                duration = 420L
                interpolator = DecelerateInterpolator(1.8f)
            }

            val rootLift = ObjectAnimator.ofFloat(
                splashRoot,
                View.TRANSLATION_Y,
                0f,
                -28f
            ).apply {
                startDelay = 90L
                duration = 420L
                interpolator = DecelerateInterpolator(2.0f)
            }

            val rootFade = ObjectAnimator.ofFloat(
                splashRoot,
                View.ALPHA,
                1.00f,
                0.00f
            ).apply {
                startDelay = 120L
                duration = 380L
                interpolator = DecelerateInterpolator(1.8f)
            }

            AnimatorSet().apply {
                playTogether(
                    rootScaleX,
                    rootScaleY,
                    rootLift,
                    rootFade
                )

                addListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: Animator) {
                        splashScreenView.remove()
                    }
                })

                start()
            }
        }

        if (!focusGateContainer.authRepository.hasSession()) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        val gateViewModel = ViewModelProvider(
            this,
            MainGateViewModel.factory(focusGateContainer.gateRepository)
        )[MainGateViewModel::class.java]

        FocusGateNotifications.ensureChannel(this)

        setFocusGateContent {
            var brandIntroVisible by remember { mutableStateOf(false) }
            var accessibilityArmed by remember {
                mutableStateOf(isFocusGateAccessibilityEnabled(this@MainActivity))
            }
            var notificationShieldArmed by remember {
                mutableStateOf(isFocusGateNotificationListenerEnabled(this@MainActivity))
            }
            var notificationPostingAllowed by remember {
                mutableStateOf(FocusGateNotifications.canNotify(this@MainActivity))
            }
            var bankingRearmRequired by remember {
                mutableStateOf(BankingModeStore.requiresRearm(this@MainActivity))
            }

            DisposableEffect(Unit) {
                val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                    if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                        val returningFromNotificationSettings =
                            NotificationPermissionFlowStore.isSettingsCorridorOpen(this@MainActivity)
                        accessibilityArmed = isFocusGateAccessibilityEnabled(this@MainActivity)
                        notificationShieldArmed = isFocusGateNotificationListenerEnabled(this@MainActivity)
                        notificationPostingAllowed = FocusGateNotifications.canNotify(this@MainActivity)
                        NotificationPermissionFlowStore.closeSettingsCorridor(this@MainActivity)
                        if (returningFromNotificationSettings) {
                            val continueNu = continueNuAfterNotificationPermission && notificationPostingAllowed
                            continueNuAfterNotificationPermission = false
                            if (continueNu) {
                                Handler(Looper.getMainLooper()).post {
                                    openNuWithAuthorizedAccessibilityPause()
                                }
                            }
                        }
                        val bankingPause = BankingPauseReconciler.reconcile(
                            context = this@MainActivity,
                            accessibilityArmed = accessibilityArmed
                        )
                        bankingRearmRequired = bankingPause.rearmRequired
                        NarrativeTelemetryStore.recordShieldState(
                            context = this@MainActivity,
                            armed = accessibilityArmed,
                            authorizedPause = bankingPause.authorizedPause
                        )
                        if (bankingPause.shouldRecordPenalty) {
                            Toast.makeText(
                                this@MainActivity,
                                "La pausa de Nu superó 10 minutos. La caída del escudo afectó a la Figura.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }

                lifecycle.addObserver(observer)

                onDispose {
                    lifecycle.removeObserver(observer)
                }
            }

            LaunchedEffect(bankingRearmRequired, accessibilityArmed) {
                if (bankingRearmRequired && !accessibilityArmed) {
                    val pendingPause = resolveBankingPause(
                        state = BankingModeStore.readState(this@MainActivity),
                        accessibilityArmed = false,
                        nowMillis = System.currentTimeMillis()
                    )
                    if (pendingPause.remainingGraceMillis > 0L) {
                        delay(pendingPause.remainingGraceMillis)
                    }

                    accessibilityArmed = isFocusGateAccessibilityEnabled(this@MainActivity)
                    val bankingPause = BankingPauseReconciler.reconcile(
                        context = this@MainActivity,
                        accessibilityArmed = accessibilityArmed
                    )
                    bankingRearmRequired = bankingPause.rearmRequired
                    NarrativeTelemetryStore.recordShieldState(
                        context = this@MainActivity,
                        armed = accessibilityArmed,
                        authorizedPause = bankingPause.authorizedPause
                    )
                    if (bankingPause.shouldRecordPenalty) {
                        Toast.makeText(
                            this@MainActivity,
                            "La pausa de Nu superó 10 minutos. La caída del escudo afectó a la Figura.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }

            LaunchedEffect(Unit) {
                brandIntroVisible = false
            }

            Box(modifier = Modifier.fillMaxSize()) {
                FocusGateHome(
                    viewModel = gateViewModel,
                    openProfile = {
                    startActivity(Intent(this@MainActivity, ProfileActivity::class.java))
                },
                openStatus = {
                    startActivity(Intent(this@MainActivity, StatusActivity::class.java))
                    overridePendingTransition(R.anim.status_scene_enter, R.anim.status_scene_hold)
                },
                accessibilityArmed = accessibilityArmed,
                notificationShieldArmed = notificationShieldArmed,
                notificationPostingAllowed = notificationPostingAllowed,
                bankingRearmRequired = bankingRearmRequired,
                openAccessibilitySettings = {
                    if (!accessibilityArmed) {
                        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    } else {
                        Toast.makeText(
                            this@MainActivity,
                            "FocusGate ya está armado. Esta puerta solo sirve para activar Accessibility, no para apagarlo.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                },
                openAppRules = {
                    openAppRulesSecurely()
                },
                openNotificationShieldSettings = {
                    startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                },
                requestNotificationPostingPermission = {
                    requestNotificationPostingPermission(continueWithNu = false)
                },
                openBankingMode = {
                    openNuWithAuthorizedAccessibilityPause()
                },
                    saveState = { state ->
                        ProfileCacheStore.saveRemoteState(this@MainActivity, state)
                        FocusGateNotifications.notifyState(this@MainActivity, state)
                        FocusGateNotifications.notifyQuietReleased(this@MainActivity, state)
                    }
                )

                FocusGateBrandEntryOverlay(
                    visible = brandIntroVisible
                )
            }
        }
    }
}

private const val NU_PACKAGE = "com.nu.production"
private const val BANKING_PAUSE_CHECK_MS = 150L
private const val BANKING_PAUSE_MAX_CHECKS = 20


private fun isFocusGateAccessibilityEnabled(context: android.content.Context): Boolean {
    val expected = android.content.ComponentName(
        context,
        FocusGateAccessibilityService::class.java
    ).flattenToString()

    val enabled = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
    ) ?: return false

    return enabled
        .split(':')
        .any { it.equals(expected, ignoreCase = true) }
}

private fun isFocusGateNotificationListenerEnabled(context: android.content.Context): Boolean =
    NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
