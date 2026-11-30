package com.cherry.focusgate.presentation.security

import com.cherry.focusgate.platform.security.copySensitiveText

import com.cherry.focusgate.*
import com.cherry.focusgate.core.storage.AuthStore
import com.cherry.focusgate.core.data.AccountSession
import com.cherry.focusgate.core.data.AccountIdentity
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.lifecycle.ViewModelProvider
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import com.cherry.focusgate.presentation.profile.AmbientMotionLayer
import com.cherry.focusgate.presentation.profile.ProfileHeroThemeLandscapeV63
import com.cherry.focusgate.presentation.profile.ProfileReveal
import com.cherry.focusgate.presentation.profile.profileAccentV61
import com.cherry.focusgate.presentation.profile.profileSurfaceV61

@Composable
fun AccountSecurityScreen(
    viewModel: AccountSecurityViewModel,
    close: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val remoteState by viewModel.state.collectAsState()
    val fg = LocalFocusGatePalette.current
    BackHandler(onBack = close)
    var screenReveal by remember { mutableStateOf(false) }
    var securityPanel by remember { mutableStateOf("Llaves") }
    var vaultEvent by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(vaultEvent) {
        if (vaultEvent != null) {
            delay(1_900)
            vaultEvent = null
        }
    }

    val cachedUser = remember { ProfileCacheStore.cachedUser(context) }
    val profile = cachedUser?.optJSONObject("profile")

    val username = cachedUser?.optString("username")?.takeIf { it.isNotBlank() }
        ?: AuthStore.username()
        ?: "usuario"

    val role = cachedUser?.optString("role")?.takeIf { it.isNotBlank() } ?: AuthStore.role()
    val displayName = profile?.optString("display_name")?.takeIf { it.isNotBlank() }
        ?: cachedUser?.optString("display_name")?.takeIf { it.isNotBlank() }
        ?: AuthStore.displayName()

    val email = cachedUser?.optString("email")?.takeIf { it.isNotBlank() } ?: "No configurado"

    val sessions = remoteState.sessions
    val sessionsError = remoteState.sessionsError
    val loadingSessions = remoteState.loadingSessions
    var busyAction by remember { mutableStateOf<String?>(null) }
    var pendingSessionRevoke by remember { mutableStateOf<AccountSession?>(null) }
    var confirmLogout by remember { mutableStateOf(false) }

    var accountUsername by remember { mutableStateOf(username) }
    var accountRole by remember { mutableStateOf(role) }
    var accountDisplayName by remember { mutableStateOf(displayName) }
    var accountEmail by remember {
        mutableStateOf(email.takeIf { it != "No configurado" } ?: "")
    }
    var accountEmailVerified by remember {
        mutableStateOf(cachedUser?.optBoolean("email_verified", false) == true && accountEmail.isNotBlank())
    }
    val loadingAccount = remoteState.loadingAccount

    var showEmailDialog by remember { mutableStateOf(false) }
    var draftEmail by remember { mutableStateOf("") }
    var emailPassword by remember { mutableStateOf("") }
    var emailCode by remember { mutableStateOf("") }
    var pendingEmail by remember { mutableStateOf<String?>(null) }
    var devEmailCode by remember { mutableStateOf<String?>(null) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var showEmailPassword by remember { mutableStateOf(false) }

    var showUsernameDialog by remember { mutableStateOf(false) }
    var draftUsername by remember { mutableStateOf("") }
    var usernamePassword by remember { mutableStateOf("") }
    var usernameError by remember { mutableStateOf<String?>(null) }
    var showUsernamePassword by remember { mutableStateOf(false) }


    var showPasswordDialog by remember { mutableStateOf(false) }
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var showCurrentPassword by remember { mutableStateOf(false) }
    var showNewPassword by remember { mutableStateOf(false) }

    val twoFactorEnabled = remoteState.twoFactorEnabled
    val twoFactorPending = remoteState.twoFactorPending
    val loadingTwoFactor = remoteState.loadingTwoFactor
    var showTwoFactorSetupDialog by remember { mutableStateOf(false) }
    var showTwoFactorDisableDialog by remember { mutableStateOf(false) }
    var twoFactorPassword by remember { mutableStateOf("") }
    var twoFactorCode by remember { mutableStateOf("") }
    var twoFactorSecret by remember { mutableStateOf<String?>(null) }
    var twoFactorUri by remember { mutableStateOf<String?>(null) }
    var twoFactorError by remember { mutableStateOf<String?>(null) }
    var showTwoFactorPassword by remember { mutableStateOf(false) }

    fun refreshSessions() {
        scope.launch {
            viewModel.refreshSessions()
        }
    }

    fun refreshTwoFactorStatus() {
        scope.launch {
            viewModel.refreshTwoFactorStatus()
        }
    }

    fun resetTwoFactorSetupFields() {
        twoFactorPassword = ""
        twoFactorCode = ""
        twoFactorSecret = null
        twoFactorUri = null
        twoFactorError = null
        showTwoFactorPassword = false
    }

    fun beginTwoFactorSetup() {
        if (busyAction == "2fa") return

        if (twoFactorPassword.isBlank()) {
            twoFactorError = "Ingresa tu password actual."
            return
        }

        scope.launch {
            busyAction = "2fa"
            twoFactorError = null

            val result = viewModel.beginTwoFactorSetup(twoFactorPassword)

            busyAction = null

            if (result.ok && !result.secret.isNullOrBlank()) {
                twoFactorSecret = result.secret
                twoFactorUri = result.otpauthUri
                twoFactorCode = ""
                twoFactorError = null
            } else {
                twoFactorError = result.error ?: "No se pudo iniciar 2FA."
            }
        }
    }

    fun confirmTwoFactorSetup() {
        if (busyAction == "2fa") return

        val cleanCode = twoFactorCode.filter { it.isDigit() }.take(6)
        if (cleanCode.length != 6) {
            twoFactorError = "Ingresa el código de 6 dígitos."
            return
        }

        scope.launch {
            busyAction = "2fa"
            twoFactorError = null

            val result = viewModel.confirmTwoFactorSetup(cleanCode)

            busyAction = null

            if (result.ok) {
                vaultEvent = "Segundo factor sellado"
                Toast.makeText(context, "2FA activado.", Toast.LENGTH_SHORT).show()
                showTwoFactorSetupDialog = false
                resetTwoFactorSetupFields()
                refreshTwoFactorStatus()
            } else {
                twoFactorError = result.error ?: "No se pudo confirmar 2FA."
            }
        }
    }

    fun disableTwoFactor() {
        if (busyAction == "2fa-disable") return

        val cleanCode = twoFactorCode.filter { it.isDigit() }.take(6)

        if (twoFactorPassword.isBlank() || cleanCode.length != 6) {
            twoFactorError = "Ingresa password actual y código 2FA."
            return
        }

        scope.launch {
            busyAction = "2fa-disable"
            twoFactorError = null

            val result = viewModel.disableTwoFactor(
                    password = twoFactorPassword,
                    code = cleanCode
                )

            busyAction = null

            if (result.ok) {
                vaultEvent = "Segundo factor retirado"
                Toast.makeText(context, "2FA desactivado.", Toast.LENGTH_SHORT).show()
                showTwoFactorDisableDialog = false
                resetTwoFactorSetupFields()
                refreshTwoFactorStatus()
            } else {
                twoFactorError = result.error ?: "No se pudo desactivar 2FA."
            }
        }
    }

    fun logoutCurrentDevice() {
        scope.launch {
            busyAction = "logout-current"

            val result = viewModel.logoutCurrentDevice()

            busyAction = null

            if (result.ok) {
                vaultEvent = "Conexión remota revocada"
                Toast.makeText(context, "Sesión cerrada.", Toast.LENGTH_SHORT).show()
                val intent = Intent(context, LoginActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                }
                context.startActivity(intent)
                close()
            } else {
                Toast.makeText(
                    context,
                    result.error ?: "No se pudo cerrar sesión.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    fun revokeSession(session: AccountSession) {
        if (session.current) {
            Toast.makeText(context, "Esta es la sesión actual.", Toast.LENGTH_SHORT).show()
            return
        }

        scope.launch {
            busyAction = session.id

            val result = viewModel.revokeSession(session.id)

            busyAction = null

            if (result.ok) {
                vaultEvent = "Correo verificado"
                Toast.makeText(context, "Sesión remota cerrada.", Toast.LENGTH_SHORT).show()
                refreshSessions()
            } else {
                Toast.makeText(
                    context,
                    result.error ?: "No se pudo cerrar esa sesión.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    fun applyAccountIdentity(identity: AccountIdentity?) {
        if (identity == null) return
        accountUsername = identity.username ?: accountUsername
        accountRole = identity.role ?: accountRole
        accountDisplayName = identity.displayName ?: accountDisplayName
        accountEmail = identity.email ?: ""
        accountEmailVerified = identity.emailVerified && accountEmail.isNotBlank()
    }

    fun refreshAccount() {
        scope.launch {
            viewModel.refreshAccount()
        }
    }

    fun resetEmailDialog() {
        draftEmail = ""
        emailPassword = ""
        emailCode = ""
        pendingEmail = null
        devEmailCode = null
        emailError = null
        showEmailPassword = false
    }

    fun beginEmailVerification() {
        if (busyAction == "email") return

        if (draftEmail.isBlank() || emailPassword.isBlank()) {
            emailError = "Ingresa email y password actual."
            return
        }

        scope.launch {
            busyAction = "email"
            emailError = null

            val result = viewModel.beginEmailVerification(
                    email = draftEmail.trim(),
                    password = emailPassword
                )

            busyAction = null

            if (result.ok) {
                vaultEvent = "Credencial actualizada"
                pendingEmail = result.pendingEmail ?: draftEmail.trim()
                devEmailCode = result.devVerificationCode
                emailCode = ""
                Toast.makeText(context, "Código de verificación generado.", Toast.LENGTH_SHORT).show()
            } else {
                emailError = result.error ?: "No se pudo iniciar verificación."
            }
        }
    }

    fun confirmEmailVerification() {
        if (busyAction == "email-confirm") return

        val cleanCode = emailCode.filter { it.isDigit() }.take(6)
        if (cleanCode.length != 6) {
            emailError = "Ingresa el código de 6 dígitos."
            return
        }

        scope.launch {
            busyAction = "email-confirm"
            emailError = null

            val result = viewModel.confirmEmailVerification(cleanCode)

            busyAction = null

            if (result.ok) {
                Toast.makeText(context, "Email verificado.", Toast.LENGTH_SHORT).show()
                showEmailDialog = false
                applyAccountIdentity(result.identity)
                resetEmailDialog()
                refreshAccount()
            } else {
                emailError = result.error ?: "No se pudo verificar el email."
            }
        }
    }

    fun resetUsernameDialog() {
        draftUsername = ""
        usernamePassword = ""
        usernameError = null
        showUsernamePassword = false
    }

    fun changeAccountUsername() {
        if (busyAction == "username") return

        if (draftUsername.isBlank() || usernamePassword.isBlank()) {
            usernameError = "Ingresa nuevo username y password actual."
            return
        }

        scope.launch {
            busyAction = "username"
            usernameError = null

            val result = viewModel.changeUsername(draftUsername.trim(), usernamePassword)

            busyAction = null

            if (result.ok) {
                Toast.makeText(context, "Username actualizado.", Toast.LENGTH_SHORT).show()
                showUsernameDialog = false
                applyAccountIdentity(result.identity)
                resetUsernameDialog()
                refreshAccount()
            } else {
                usernameError = result.error ?: "No se pudo cambiar el username."
            }
        }
    }

    LaunchedEffect(Unit) {
        refreshAccount()
        refreshSessions()
        refreshTwoFactorStatus()
        delay(90)
        screenReveal = true
    }

    LaunchedEffect(remoteState.identity) {
        applyAccountIdentity(remoteState.identity)
    }

    val bg = Brush.radialGradient(colors = listOf(fg.bg2, fg.bg1, fg.bg0))

    pendingSessionRevoke?.let { pending ->
        SecurityConfirmDialog(
            emblem="shield",
            title="¿Cortar esta conexión?",
            message="La sesión ${pending.id.take(8)} perderá acceso inmediatamente.",
            confirm="Revocar sesión",
            danger=true,
            busy=busyAction==pending.id,
            dismiss={ if(busyAction!=pending.id) pendingSessionRevoke=null },
            accept={ revokeSession(pending); pendingSessionRevoke=null }
        )
    }
    if(confirmLogout) SecurityConfirmDialog(
        emblem="logout",
        title="¿Liberar este dispositivo?",
        message="La sesión actual será revocada y necesitarás identificarte nuevamente.",
        confirm="Cerrar sesión",
        danger=true,
        busy=busyAction=="logout-current",
        dismiss={ if(busyAction!="logout-current")confirmLogout=false },
        accept={ confirmLogout=false;logoutCurrentDevice() }
    )

    if (showTwoFactorSetupDialog) {
        SecurityDialog(
            emblem = "shield",
            onDismissRequest = {
                if (busyAction != "2fa") {
                    showTwoFactorSetupDialog = false
                    resetTwoFactorSetupFields()
                }
            },
            containerColor = profileSurfaceV61(fg, .98f),
            titleContentColor = fg.text,
            textContentColor = fg.text,
            title = {
                Text(
                    text = "Activar 2FA",
                    fontWeight = FontWeight.Black
                )
            },
            text = {
                Column {
                    if (twoFactorSecret.isNullOrBlank()) {
                        Text(
                            text = "Confirma que eres tú",
                            color = fg.text,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black
                        )

                        Spacer(Modifier.height(6.dp))

                        Text(
                            text = "Mete tu password actual para generar el secreto TOTP. No se cambia tu password.",
                            color = fg.textMuted,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(Modifier.height(16.dp))

                        SecurityTextField(
                            modifier = Modifier.fillMaxWidth(),
                            value = twoFactorPassword,
                            onValueChange = {
                                twoFactorPassword = it.take(128)
                                twoFactorError = null
                            },
                            label = {
                                Text(
                                    "Password actual",
                                    color = profileAccentV61(fg),
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            placeholder = {
                                Text(
                                    "Mete tu password aquí",
                                    color = fg.textSubtle
                                )
                            },
                            singleLine = true,
                            textStyle = androidx.compose.material3.LocalTextStyle.current.copy(
                                color = fg.text,
                                fontWeight = FontWeight.Bold
                            ),
                            visualTransformation = if (showTwoFactorPassword) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            trailingIcon = {
                            PasswordVisibilityIcon(
                                visible = showTwoFactorPassword,
                                onToggle = { showTwoFactorPassword = !showTwoFactorPassword }
                            )
                        },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done,
                                autoCorrectEnabled = false
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { beginTwoFactorSetup() }
                            )
                        )
                    } else {
                        Text(
                            text = "Guarda el secreto",
                            color = fg.text,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black
                        )

                        Spacer(Modifier.height(6.dp))

                        Text(
                            text = "Añádelo en Aegis, Bitwarden, 2FAuth o tu app autenticadora. Luego mete el código de 6 dígitos.",
                            color = fg.textMuted,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(Modifier.height(14.dp))

                        Text(
                            text = "Secret manual",
                            color = profileAccentV61(fg),
                            fontWeight = FontWeight.Black
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(profileSurfaceV61(fg, .82f))
                                .border(1.dp, profileAccentV61(fg).copy(alpha=.27f), RoundedCornerShape(16.dp))
                                .padding(horizontal = 13.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = twoFactorSecret ?: "",
                                color = fg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Black
                            )
                        }

                        Spacer(Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SecurityTextButton(
                                modifier = Modifier.weight(1f),
                                symbol = "copy",
                                onClick = {
                                    copySensitiveText(context, "FocusGate 2FA secret", twoFactorSecret ?: "")
                                    Toast.makeText(context, "Secret copiado.", Toast.LENGTH_SHORT).show()
                                }
                            ) {
                                Text("Copiar secret", color = profileAccentV61(fg), fontWeight = FontWeight.Black)
                            }

                            SecurityTextButton(
                                modifier = Modifier.weight(1f),
                                symbol = "key",
                                onClick = {
                                    val uri = twoFactorUri ?: ""
                                    if (uri.isBlank()) return@SecurityTextButton
                                    runCatching {
                                        context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(uri)))
                                    }.onFailure {
                                        Toast.makeText(context, "No encontré app autenticadora para abrirlo.", Toast.LENGTH_LONG).show()
                                    }
                                }
                            ) {
                                Text("Abrir app", color = profileAccentV61(fg), fontWeight = FontWeight.Black)
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        Text(
                            text = "URI otpauth",
                            color = profileAccentV61(fg),
                            fontWeight = FontWeight.Black
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(profileSurfaceV61(fg, .72f))
                                .border(1.dp, fg.border.copy(alpha=.14f), RoundedCornerShape(16.dp))
                                .padding(horizontal = 13.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = twoFactorUri ?: "—",
                                color = fg.textMuted,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Spacer(Modifier.height(8.dp))

                        SecurityTextButton(
                            modifier = Modifier.fillMaxWidth(),
                            symbol = "copy",
                            onClick = {
                                copySensitiveText(context, "FocusGate otpauth URI", twoFactorUri ?: "")
                                Toast.makeText(context, "URI otpauth copiado.", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Text("Copiar URI otpauth", color = fg.textMuted, fontWeight = FontWeight.Bold)
                        }

                        Spacer(Modifier.height(16.dp))

                        SecurityTextField(
                            modifier = Modifier.fillMaxWidth(),
                            value = twoFactorCode,
                            onValueChange = {
                                twoFactorCode = it.filter { ch -> ch.isDigit() }.take(6)
                                twoFactorError = null
                            },
                            label = {
                                Text(
                                    "Código 2FA",
                                    color = profileAccentV61(fg),
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            placeholder = {
                                Text(
                                    "000000",
                                    color = fg.textSubtle
                                )
                            },
                            singleLine = true,
                            textStyle = androidx.compose.material3.LocalTextStyle.current.copy(
                                color = fg.text,
                                fontWeight = FontWeight.Black
                            ),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.NumberPassword,
                                imeAction = ImeAction.Done,
                                autoCorrectEnabled = false
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { confirmTwoFactorSetup() }
                            )
                        )
                    }

                    if (!twoFactorError.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = twoFactorError ?: "",
                            color = fg.danger,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            },
            confirmButton = {
                SecurityTextButton(
                    enabled = busyAction != "2fa",
                    symbol = "shield",
                    onClick = {
                        if (twoFactorSecret.isNullOrBlank()) {
                            beginTwoFactorSetup()
                        } else {
                            confirmTwoFactorSetup()
                        }
                    }
                ) {
                    Text(
                        text = when {
                            busyAction == "2fa" -> "Procesando..."
                            twoFactorSecret.isNullOrBlank() -> "Generar secreto"
                            else -> "Activar"
                        },
                        color = profileAccentV61(fg),
                        fontWeight = FontWeight.Black
                    )
                }
            },
            dismissButton = {
                SecurityTextButton(
                    closeDialog = true,
                    enabled = busyAction != "2fa",
                    onClick = {
                        showTwoFactorSetupDialog = false
                        resetTwoFactorSetupFields()
                    }
                ) {
                    Text("Cancelar", color = fg.textMuted, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showTwoFactorDisableDialog) {
        SecurityDialog(
            emblem = "shield",
            onDismissRequest = {
                if (busyAction != "2fa-disable") {
                    showTwoFactorDisableDialog = false
                    resetTwoFactorSetupFields()
                }
            },
            containerColor = profileSurfaceV61(fg, .98f),
            titleContentColor = fg.text,
            textContentColor = fg.text,
            title = {
                Text(
                    text = "Desactivar 2FA",
                    fontWeight = FontWeight.Black
                )
            },
            text = {
                Column {
                    Text(
                        text = "Para desactivar 2FA necesitas tu password actual y un código válido.",
                        color = fg.text,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(Modifier.height(14.dp))

                    SecurityTextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = twoFactorPassword,
                        onValueChange = {
                            twoFactorPassword = it.take(128)
                            twoFactorError = null
                        },
                        label = {
                            Text(
                                "Password actual",
                                color = profileAccentV61(fg),
                                fontWeight = FontWeight.Bold
                            )
                        },
                        placeholder = {
                            Text(
                                "Mete tu password aquí",
                                color = fg.textSubtle
                            )
                        },
                        singleLine = true,
                        textStyle = androidx.compose.material3.LocalTextStyle.current.copy(
                            color = fg.text,
                            fontWeight = FontWeight.Bold
                        ),
                        visualTransformation = if (showTwoFactorPassword) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            PasswordVisibilityIcon(
                                visible = showTwoFactorPassword,
                                onToggle = { showTwoFactorPassword = !showTwoFactorPassword }
                            )
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Next,
                            autoCorrectEnabled = false
                        )
                    )

                    Spacer(Modifier.height(10.dp))

                    SecurityTextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = twoFactorCode,
                        onValueChange = {
                            twoFactorCode = it.filter { ch -> ch.isDigit() }.take(6)
                            twoFactorError = null
                        },
                        label = {
                            Text(
                                "Código 2FA",
                                color = profileAccentV61(fg),
                                fontWeight = FontWeight.Bold
                            )
                        },
                        placeholder = {
                            Text(
                                "000000",
                                color = fg.textSubtle
                            )
                        },
                        singleLine = true,
                        textStyle = androidx.compose.material3.LocalTextStyle.current.copy(
                            color = fg.text,
                            fontWeight = FontWeight.Black
                        ),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.NumberPassword,
                            imeAction = ImeAction.Done,
                            autoCorrectEnabled = false
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { disableTwoFactor() }
                        )
                    )

                    if (!twoFactorError.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = twoFactorError ?: "",
                            color = fg.danger,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            },
            confirmButton = {
                SecurityTextButton(
                    enabled = busyAction != "2fa-disable",
                    symbol = "shield",
                    onClick = { disableTwoFactor() }
                ) {
                    Text(
                        text = if (busyAction == "2fa-disable") "Procesando..." else "Desactivar",
                        color = fg.danger,
                        fontWeight = FontWeight.Black
                    )
                }
            },
            dismissButton = {
                SecurityTextButton(
                    closeDialog = true,
                    enabled = busyAction != "2fa-disable",
                    onClick = {
                        showTwoFactorDisableDialog = false
                        resetTwoFactorSetupFields()
                    }
                ) {
                    Text("Cancelar", color = fg.textMuted, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showEmailDialog) {
        SecurityDialog(
            emblem = "mail",
            onDismissRequest = {
                if (busyAction != "email" && busyAction != "email-confirm") {
                    showEmailDialog = false
                    resetEmailDialog()
                }
            },
            containerColor = profileSurfaceV61(fg, .98f),
            titleContentColor = fg.text,
            textContentColor = fg.text,
            title = {
                Text(
                    text = if (pendingEmail.isNullOrBlank()) "Verificar email" else "Confirmar email",
                    fontWeight = FontWeight.Black
                )
            },
            text = {
                Column {
                    if (pendingEmail.isNullOrBlank()) {
                        Text(
                            text = "Agrega un correo y confirma con tu password actual.",
                            color = fg.textMuted,
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(Modifier.height(14.dp))

                        SecurityTextField(
                            modifier = Modifier.fillMaxWidth(),
                            value = draftEmail,
                            onValueChange = {
                                draftEmail = it.take(254)
                                emailError = null
                            },
                            label = { Text("Email") },
                            placeholder = { Text("nombre@example.com") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next,
                                autoCorrectEnabled = false
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = fg.text,
                                unfocusedTextColor = fg.text,
                                cursorColor = profileAccentV61(fg),
                                focusedBorderColor = profileAccentV61(fg),
                                unfocusedBorderColor = fg.borderStrong,
                                focusedLabelColor = profileAccentV61(fg),
                                unfocusedLabelColor = fg.textMuted
                            ),
                            enabled = busyAction != "email"
                        )

                        Spacer(Modifier.height(10.dp))

                        SecurityTextField(
                            modifier = Modifier.fillMaxWidth(),
                            value = emailPassword,
                            onValueChange = {
                                emailPassword = it.take(128)
                                emailError = null
                            },
                            label = { Text("Password actual") },
                            placeholder = { Text("Mete tu password aquí") },
                            singleLine = true,
                            visualTransformation = if (showEmailPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                PasswordVisibilityIcon(
                                    visible = showEmailPassword,
                                    onToggle = { showEmailPassword = !showEmailPassword }
                                )
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done,
                                autoCorrectEnabled = false
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { beginEmailVerification() }
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = fg.text,
                                unfocusedTextColor = fg.text,
                                cursorColor = profileAccentV61(fg),
                                focusedBorderColor = profileAccentV61(fg),
                                unfocusedBorderColor = fg.borderStrong,
                                focusedLabelColor = profileAccentV61(fg),
                                unfocusedLabelColor = fg.textMuted
                            ),
                            enabled = busyAction != "email"
                        )
                    } else {
                        Text(
                            text = "Código generado para ${pendingEmail ?: draftEmail}.",
                            color = fg.textMuted,
                            fontWeight = FontWeight.SemiBold
                        )

                        if (!devEmailCode.isNullOrBlank()) {
                            Spacer(Modifier.height(10.dp))

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(profileSurfaceV61(fg, .82f))
                                    .border(1.dp, profileAccentV61(fg).copy(alpha=.27f), RoundedCornerShape(16.dp))
                                    .padding(horizontal = 13.dp, vertical = 12.dp)
                            ) {
                                Column {
                                    Text(
                                        text = "Código lab temporal",
                                        color = profileAccentV61(fg),
                                        fontWeight = FontWeight.Black
                                    )
                                    Text(
                                        text = devEmailCode ?: "",
                                        color = fg.text,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }

                            SecurityTextButton(
                                modifier = Modifier.fillMaxWidth(),
                                symbol = "copy",
                                onClick = {
                                    copySensitiveText(context, "FocusGate email code", devEmailCode ?: "")
                                    Toast.makeText(context, "Código copiado.", Toast.LENGTH_SHORT).show()
                                }
                            ) {
                                Text("Copiar código", color = profileAccentV61(fg), fontWeight = FontWeight.Black)
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        SecurityTextField(
                            modifier = Modifier.fillMaxWidth(),
                            value = emailCode,
                            onValueChange = {
                                emailCode = it.filter { ch -> ch.isDigit() }.take(6)
                                emailError = null
                            },
                            label = { Text("Código de verificación") },
                            placeholder = { Text("000000") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.NumberPassword,
                                imeAction = ImeAction.Done,
                                autoCorrectEnabled = false
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { confirmEmailVerification() }
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = fg.text,
                                unfocusedTextColor = fg.text,
                                cursorColor = profileAccentV61(fg),
                                focusedBorderColor = profileAccentV61(fg),
                                unfocusedBorderColor = fg.borderStrong,
                                focusedLabelColor = profileAccentV61(fg),
                                unfocusedLabelColor = fg.textMuted
                            ),
                            enabled = busyAction != "email-confirm"
                        )
                    }

                    if (!emailError.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = emailError ?: "",
                            color = fg.danger,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            },
            confirmButton = {
                SecurityTextButton(
                    enabled = busyAction != "email" && busyAction != "email-confirm",
                    symbol = "mail",
                    onClick = {
                        if (pendingEmail.isNullOrBlank()) beginEmailVerification() else confirmEmailVerification()
                    }
                ) {
                    Text(
                        text = when {
                            busyAction == "email" || busyAction == "email-confirm" -> "Procesando..."
                            pendingEmail.isNullOrBlank() -> "Generar código"
                            else -> "Verificar"
                        },
                        color = profileAccentV61(fg),
                        fontWeight = FontWeight.Black
                    )
                }
            },
            dismissButton = {
                SecurityTextButton(
                    closeDialog = true,
                    enabled = busyAction != "email" && busyAction != "email-confirm",
                    onClick = {
                        showEmailDialog = false
                        resetEmailDialog()
                    }
                ) {
                    Text("Cancelar", color = fg.textMuted, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showUsernameDialog) {
        SecurityDialog(
            emblem = "edit",
            onDismissRequest = {
                if (busyAction != "username") {
                    showUsernameDialog = false
                    resetUsernameDialog()
                }
            },
            containerColor = profileSurfaceV61(fg, .98f),
            titleContentColor = fg.text,
            textContentColor = fg.text,
            title = {
                Text(
                    text = "Cambiar username",
                    fontWeight = FontWeight.Black
                )
            },
            text = {
                Column {
                    Text(
                        text = "Puedes usar mayúsculas, espacios y símbolos bonitos. Evita /, \\ y saltos de línea.",
                        color = fg.textMuted,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(Modifier.height(14.dp))

                    SecurityTextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = draftUsername,
                        onValueChange = {
                            draftUsername = it
                                .replace(Regex("\\s+"), " ")
                                .filter { ch ->
                                    ch.code >= 32 && ch.code != 127 && ch != '/' && ch != '\\'
                                }
                                .take(40)
                            usernameError = null
                        },
                        label = { Text("Nuevo username") },
                        placeholder = { Text(accountUsername) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            imeAction = ImeAction.Next,
                            autoCorrectEnabled = false
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = fg.text,
                            unfocusedTextColor = fg.text,
                            cursorColor = profileAccentV61(fg),
                            focusedBorderColor = profileAccentV61(fg),
                            unfocusedBorderColor = fg.borderStrong,
                            focusedLabelColor = profileAccentV61(fg),
                            unfocusedLabelColor = fg.textMuted
                        ),
                        enabled = busyAction != "username"
                    )

                    Spacer(Modifier.height(10.dp))

                    SecurityTextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = usernamePassword,
                        onValueChange = {
                            usernamePassword = it.take(128)
                            usernameError = null
                        },
                        label = { Text("Password actual") },
                        placeholder = { Text("Mete tu password aquí") },
                        singleLine = true,
                        visualTransformation = if (showUsernamePassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            PasswordVisibilityIcon(
                                visible = showUsernamePassword,
                                onToggle = { showUsernamePassword = !showUsernamePassword }
                            )
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done,
                            autoCorrectEnabled = false
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { changeAccountUsername() }
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = fg.text,
                            unfocusedTextColor = fg.text,
                            cursorColor = profileAccentV61(fg),
                            focusedBorderColor = profileAccentV61(fg),
                            unfocusedBorderColor = fg.borderStrong,
                            focusedLabelColor = profileAccentV61(fg),
                            unfocusedLabelColor = fg.textMuted
                        ),
                        enabled = busyAction != "username"
                    )

                    if (!usernameError.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = usernameError ?: "",
                            color = fg.danger,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            },
            confirmButton = {
                SecurityTextButton(
                    enabled = busyAction != "username",
                    symbol = "identity",
                    onClick = { changeAccountUsername() }
                ) {
                    Text(
                        text = if (busyAction == "username") "Guardando..." else "Guardar",
                        color = profileAccentV61(fg),
                        fontWeight = FontWeight.Black
                    )
                }
            },
            dismissButton = {
                SecurityTextButton(
                    closeDialog = true,
                    enabled = busyAction != "username",
                    onClick = {
                        showUsernameDialog = false
                        resetUsernameDialog()
                    }
                ) {
                    Text("Cancelar", color = fg.textMuted, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showPasswordDialog) {
        SecurityDialog(
            emblem = "lock",
            onDismissRequest = {
                if (busyAction != "password") {
                    showPasswordDialog = false
                    passwordError = null
                }
            },
            containerColor = profileSurfaceV61(fg, .98f),
            titleContentColor = fg.text,
            textContentColor = fg.text,
            title = {
                Text(
                    text = "Cambiar password",
                    fontWeight = FontWeight.Black
                )
            },
            text = {
                Column {
                    Text(
                        text = "Esta acción revocará las demás sesiones activas.",
                        color = fg.textMuted,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(14.dp))

                    SecurityTextField(
                        value = currentPassword,
                        onValueChange = { currentPassword = it },
                        label = { Text("Password actual") },
                        singleLine = true,
                        visualTransformation = if (showCurrentPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Next,
                            autoCorrectEnabled = false
                        ),
                        trailingIcon = {
                            PasswordVisibilityIcon(
                                visible = showCurrentPassword,
                                onToggle = { showCurrentPassword = !showCurrentPassword }
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = fg.text,
                            unfocusedTextColor = fg.text,
                            disabledTextColor = fg.textSubtle,
                            focusedContainerColor = fg.border.copy(alpha=.20f),
                            unfocusedContainerColor = fg.border.copy(alpha=.13f),
                            disabledContainerColor = fg.border.copy(alpha=.13f),
                            cursorColor = profileAccentV61(fg),
                            focusedBorderColor = profileAccentV61(fg),
                            unfocusedBorderColor = fg.borderStrong,
                            focusedLabelColor = profileAccentV61(fg),
                            unfocusedLabelColor = fg.textMuted,
                            disabledLabelColor = fg.textSubtle
                        ),
                        enabled = busyAction != "password"
                    )

                    Spacer(Modifier.height(10.dp))

                    SecurityTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it },
                        label = { Text("Nuevo password") },
                        singleLine = true,
                        visualTransformation = if (showNewPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Next,
                            autoCorrectEnabled = false
                        ),
                        trailingIcon = {
                            PasswordVisibilityIcon(
                                visible = showNewPassword,
                                onToggle = { showNewPassword = !showNewPassword }
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = fg.text,
                            unfocusedTextColor = fg.text,
                            disabledTextColor = fg.textSubtle,
                            focusedContainerColor = fg.border.copy(alpha=.20f),
                            unfocusedContainerColor = fg.border.copy(alpha=.13f),
                            disabledContainerColor = fg.border.copy(alpha=.13f),
                            cursorColor = profileAccentV61(fg),
                            focusedBorderColor = profileAccentV61(fg),
                            unfocusedBorderColor = fg.borderStrong,
                            focusedLabelColor = profileAccentV61(fg),
                            unfocusedLabelColor = fg.textMuted,
                            disabledLabelColor = fg.textSubtle
                        ),
                        enabled = busyAction != "password"
                    )

                    Spacer(Modifier.height(10.dp))

                    SecurityTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        label = { Text("Confirmar nuevo password") },
                        singleLine = true,
                        visualTransformation = if (showNewPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done,
                            autoCorrectEnabled = false
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = fg.text,
                            unfocusedTextColor = fg.text,
                            disabledTextColor = fg.textSubtle,
                            focusedContainerColor = fg.border.copy(alpha=.20f),
                            unfocusedContainerColor = fg.border.copy(alpha=.13f),
                            disabledContainerColor = fg.border.copy(alpha=.13f),
                            cursorColor = profileAccentV61(fg),
                            focusedBorderColor = profileAccentV61(fg),
                            unfocusedBorderColor = fg.borderStrong,
                            focusedLabelColor = profileAccentV61(fg),
                            unfocusedLabelColor = fg.textMuted,
                            disabledLabelColor = fg.textSubtle
                        ),
                        enabled = busyAction != "password"
                    )

                    if (!passwordError.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = passwordError ?: "",
                            color = fg.danger,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            },
            confirmButton = {
                SecurityTextButton(
                    enabled = busyAction != "password",
                    symbol = "key",
                    onClick = {
                        passwordError = when {
                            currentPassword.isBlank() -> "Escribe tu password actual."
                            newPassword.length < 8 -> "El nuevo password debe tener mínimo 8 caracteres."
                            newPassword != confirmPassword -> "La confirmación no coincide."
                            currentPassword == newPassword -> "El nuevo password debe ser diferente."
                            else -> null
                        }

                        if (passwordError != null) return@SecurityTextButton

                        scope.launch {
                            busyAction = "password"

                            val result = viewModel.changePassword(currentPassword, newPassword)

                            busyAction = null

                            if (result.ok) {
                                Toast.makeText(context, "Password actualizado.", Toast.LENGTH_SHORT).show()
                                vaultEvent = "Nuevo sello de acceso confirmado"
                                showPasswordDialog = false
                                currentPassword = ""
                                newPassword = ""
                                confirmPassword = ""
                                passwordError = null
                                showCurrentPassword = false
                                showNewPassword = false
                                refreshSessions()
                            } else {
                                passwordError = result.error ?: "No se pudo cambiar el password."
                            }
                        }
                    }
                ) {
                    if (busyAction == "password") {
                        SecurityOrbitMark(Modifier.size(18.dp), profileAccentV61(fg))
                    } else {
                        Text("Guardar", color = profileAccentV61(fg), fontWeight = FontWeight.Black)
                    }
                }
            },
            dismissButton = {
                SecurityTextButton(
                    closeDialog = true,
                    enabled = busyAction != "password",
                    onClick = {
                        showPasswordDialog = false
                        passwordError = null
                        showCurrentPassword = false
                        showNewPassword = false
                    }
                ) {
                    Text("Cancelar", color = fg.textMuted)
                }
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
    ) {
        AmbientMotionLayer()
        ProfileHeroThemeLandscapeV63(Modifier.fillMaxSize().graphicsLayer { alpha = .42f })
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 22.dp)
        ) {
            ProfileReveal(visible = screenReveal, variant = "hero") {
                SecurityObservatoryHeader(close = close)
            }

            Spacer(Modifier.height(20.dp))

            ProfileReveal(visible = screenReveal, delayMs = 150, variant = "settle") {
                SecurityIdentityCore(
                    displayName = accountDisplayName,
                    username = accountUsername,
                    role = accountRole,
                    emailVerified = accountEmailVerified,
                    twoFactorEnabled = twoFactorEnabled,
                    sessions = sessions.size,
                    loading = loadingAccount || loadingTwoFactor || loadingSessions,
                    event = vaultEvent
                )
            }

            Spacer(Modifier.height(18.dp))

            ProfileReveal(visible=screenReveal,delayMs=390,variant="content") {
                SecurityOrbitSelector(selected=securityPanel,onSelect={ securityPanel=it })
            }

            Spacer(Modifier.height(16.dp))

            ProfileReveal(visible=screenReveal,delayMs=480,variant="content") {
                AnimatedContent(
                    targetState=securityPanel,
                    transitionSpec={
                        (fadeIn(tween(360))+slideInHorizontally(tween(520,easing=FastOutSlowInEasing)){it/9}) togetherWith
                            (fadeOut(tween(260))+slideOutHorizontally(tween(420,easing=FastOutSlowInEasing)){-it/12})
                    },label="security-observatory-panel"
                ) { panel ->
                    Box(Modifier.fillMaxWidth().heightIn(min=390.dp),contentAlignment=Alignment.TopCenter) {
                        when(panel) {
                            "Llaves" -> SecurityKeyConstellation(
                                email=accountEmail,emailVerified=accountEmailVerified,twoFactorEnabled=twoFactorEnabled,
                                loading=loadingAccount||loadingTwoFactor,
                                openEmail={resetEmailDialog();draftEmail=accountEmail;showEmailDialog=true},
                                openUsername={resetUsernameDialog();draftUsername=accountUsername;showUsernameDialog=true},
                                openPassword={showPasswordDialog=true},
                                openTwoFactor={resetTwoFactorSetupFields();if(twoFactorEnabled)showTwoFactorDisableDialog=true else showTwoFactorSetupDialog=true}
                            )
                            "Sesiones" -> SecuritySignalRadar(sessions,loadingSessions,sessionsError,{refreshSessions()},{pendingSessionRevoke=it})
                            else -> SecurityAirlock(busyAction=="logout-current"){confirmLogout=true}
                        }
                    }
                }
            }

            Spacer(Modifier.height(28.dp))
        }
    }
}
