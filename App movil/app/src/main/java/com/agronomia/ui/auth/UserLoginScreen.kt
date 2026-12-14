package com.agronomia.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agronomia.data.remote.UserApiLoginRequest
import com.agronomia.data.remote.UserApiRegisterRequest
import com.agronomia.data.remote.NetworkModule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.HttpException

private val AuthBackground = Color(0xFFF2F7F0)
private val AuthForest = Color(0xFF1F4935)
private val AuthLeaf = Color(0xFF34724D)
private val AuthMuted = Color(0xFF65766A)
private val AuthBorder = Color(0xFFDCE7DC)
private val AuthField = Color(0xFFF9FBF8)

@Composable
fun UserLoginScreen(onAuthenticated: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isRegister by remember { mutableStateOf(false) }
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmVisible by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    fun submit() {
        if (busy) return
        val cleanUsername = username.trim()
        val registering = isRegister
        error = when {
            cleanUsername.isBlank() -> "Escribe tu nombre de usuario."
            password.isBlank() -> "Escribe tu contraseña."
            registering && password.length < 8 -> "Usa una contraseña de al menos 8 caracteres."
            registering && password != confirmPassword -> "Las contraseñas no coinciden."
            else -> ""
        }
        if (error.isNotBlank()) return

        busy = true
        scope.launch {
            var accountCreated = false
            try {
                if (registering) {
                    val created = withContext(Dispatchers.IO) {
                        NetworkModule.userApiService.register(
                            UserApiRegisterRequest(
                                username = cleanUsername,
                                password = password,
                                email = email.trim().ifBlank { null }
                            )
                        )
                    }
                    if (!created.success) {
                        error = created.error ?: "No pudimos crear tu cuenta."
                        busy = false
                        return@launch
                    }
                    accountCreated = true
                }

                val response = withContext(Dispatchers.IO) {
                    NetworkModule.userApiService.login(
                        UserApiLoginRequest(cleanUsername, password)
                    )
                }
                if (!response.success || response.token.isBlank()) {
                    if (accountCreated) {
                        isRegister = false
                        error = "Cuenta creada. Inicia sesión con tu nueva contraseña."
                    } else {
                        error = response.error ?: "No se pudo iniciar sesión."
                    }
                } else {
                    context.getSharedPreferences("agronom-ia-auth", 0)
                        .edit().putString("token", response.token).putString("username", response.username).apply()
                    NetworkModule.setUserToken(response.token)
                    onAuthenticated()
                }
            } catch (problem: HttpException) {
                if (accountCreated) {
                    isRegister = false
                    error = "Tu cuenta se creó. Inicia sesión para continuar."
                } else {
                    error = when (problem.code()) {
                        400 -> if (registering) "Revisa los datos y la contraseña (mínimo 8 caracteres)." else "Revisa los datos e inténtalo de nuevo."
                        401 -> "El usuario o la contraseña no coinciden."
                        409 -> "Ese usuario ya existe. Prueba iniciar sesión o elige otro nombre."
                        429 -> "Hubo muchos intentos. Espera un momento y vuelve a probar."
                        else -> "No pudimos conectar con el servicio. Inténtalo de nuevo."
                    }
                }
            } catch (_: Exception) {
                if (accountCreated) {
                    isRegister = false
                    error = "Tu cuenta se creó. Inicia sesión para continuar."
                } else {
                    error = "No pudimos conectar. Revisa tu conexión e inténtalo de nuevo."
                }
            } finally {
                busy = false
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AuthBackground)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 38.dp, end = 24.dp)
                .size(150.dp)
                .clip(CircleShape)
                .background(Color(0xFFDDEBDD).copy(alpha = 0.65f))
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 18.dp, bottom = 60.dp)
                .size(108.dp)
                .clip(CircleShape)
                .background(Color(0xFFE4EFE1).copy(alpha = 0.8f))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
                horizontalAlignment = Alignment.Start
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Brush.linearGradient(listOf(AuthLeaf, AuthForest))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("🌱", fontSize = 29.sp)
                    }
                    Column(modifier = Modifier.padding(start = 13.dp)) {
                        Text(
                            "Agronom-IA",
                            color = AuthForest,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "ASISTENTE BOTÁNICO",
                            color = AuthMuted,
                            fontSize = 10.sp,
                            letterSpacing = 1.6.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))
                Text(
                    if (isRegister) "Tu jardín empieza aquí." else "Cultiva con confianza.",
                    color = AuthForest,
                    fontSize = 27.sp,
                    lineHeight = 33.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    if (isRegister) "Crea tu cuenta y guarda el progreso de tu jardín." else "Identifica, aprende y cuida tus plantas con ayuda botánica inteligente.",
                    color = AuthMuted,
                    fontSize = 15.sp,
                    lineHeight = 20.sp
                )

                Spacer(Modifier.height(18.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                    color = Color.White,
                    border = androidx.compose.foundation.BorderStroke(1.dp, AuthBorder),
                    shadowElevation = 8.dp
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFFF0F5EF))
                                .padding(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AuthModeButton(
                                label = "Iniciar sesión",
                                selected = !isRegister,
                                onClick = {
                                    isRegister = false
                                    error = ""
                                },
                                modifier = Modifier.weight(1f)
                            )
                            AuthModeButton(
                                label = "Crear cuenta",
                                selected = isRegister,
                                onClick = {
                                    isRegister = true
                                    error = ""
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(Modifier.height(20.dp))
                        Text(
                            if (isRegister) "Un nuevo comienzo verde" else "Qué gusto verte de nuevo",
                            color = AuthForest,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (isRegister) "Completa tus datos para empezar." else "Ingresa a tu espacio de cultivo.",
                            color = AuthMuted,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(Modifier.height(18.dp))

                        AuthTextField(
                            value = username,
                            onValueChange = { username = it; error = "" },
                            label = "Usuario",
                            icon = Icons.Filled.Person,
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Next
                        )
                        if (isRegister) {
                            Spacer(Modifier.height(10.dp))
                            AuthTextField(
                                value = email,
                                onValueChange = { email = it; error = "" },
                                label = "Correo (opcional)",
                                icon = Icons.Filled.Email,
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        AuthPasswordField(
                            value = password,
                            onValueChange = { password = it; error = "" },
                            label = "Contraseña",
                            visible = passwordVisible,
                            onToggleVisibility = { passwordVisible = !passwordVisible },
                            imeAction = if (isRegister) ImeAction.Next else ImeAction.Done
                        )
                        if (isRegister) {
                            Spacer(Modifier.height(10.dp))
                            AuthPasswordField(
                                value = confirmPassword,
                                onValueChange = { confirmPassword = it; error = "" },
                                label = "Confirma tu contraseña",
                                visible = confirmVisible,
                                onToggleVisibility = { confirmVisible = !confirmVisible },
                                imeAction = ImeAction.Done
                            )
                        }

                        if (error.isNotBlank()) {
                            Spacer(Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFFFF0ED),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF0C6BC))
                            ) {
                                Text(
                                    error,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                    color = Color(0xFF8B3428),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }

                        Spacer(Modifier.height(18.dp))
                        Button(
                            onClick = ::submit,
                            enabled = !busy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AuthForest,
                                contentColor = Color.White,
                                disabledContainerColor = AuthLeaf.copy(alpha = 0.65f),
                                disabledContentColor = Color.White
                            )
                        ) {
                            if (busy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(
                                    if (isRegister) "Crear mi cuenta" else "Entrar a mi jardín",
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.width(8.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Text(
                            if (isRegister) "Al crear una cuenta podrás guardar tus plantas e identificaciones." else "Tus plantas e identificaciones estarán listas cuando vuelvas.",
                            modifier = Modifier.fillMaxWidth(),
                            color = AuthMuted,
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    "Cultiva con curiosidad · cuida con confianza",
                    modifier = Modifier.fillMaxWidth(),
                    color = AuthMuted,
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun AuthModeButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .clickable(onClick = onClick),
        color = if (selected) AuthForest else Color.Transparent,
        shape = RoundedCornerShape(11.dp)
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            color = if (selected) Color.White else AuthForest,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun AuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    icon: ImageVector,
    keyboardType: KeyboardType,
    imeAction: ImeAction
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        leadingIcon = { Icon(icon, contentDescription = null, tint = AuthLeaf) },
        singleLine = true,
        shape = RoundedCornerShape(15.dp),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        colors = authFieldColors()
    )
}

@Composable
private fun AuthPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    visible: Boolean,
    onToggleVisibility: () -> Unit,
    imeAction: ImeAction
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null, tint = AuthLeaf) },
        trailingIcon = {
            TextButton(onClick = onToggleVisibility) {
                Text(if (visible) "Ocultar" else "Ver", color = AuthLeaf)
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(15.dp),
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = imeAction),
        colors = authFieldColors()
    )
}

@Composable
private fun authFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = AuthLeaf,
    unfocusedBorderColor = AuthBorder,
    focusedLabelColor = AuthLeaf,
    unfocusedLabelColor = AuthMuted,
    cursorColor = AuthLeaf,
    focusedContainerColor = AuthField,
    unfocusedContainerColor = AuthField
)
