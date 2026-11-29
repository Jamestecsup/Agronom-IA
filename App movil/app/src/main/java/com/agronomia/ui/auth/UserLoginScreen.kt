package com.agronomia.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.agronomia.data.remote.DjangoLoginRequest
import com.agronomia.data.remote.NetworkModule
import com.agronomia.ui.components.EcoLeafIcon
import com.agronomia.ui.theme.AgronomIaTheme
import com.agronomia.ui.theme.ExpressiveCorners
import com.agronomia.ui.theme.LocalAccessibilityState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.HttpException

/**
 * Pantalla de inicio de sesión M3 Expressive:
 * - Cabecera hero con insignia orgánica (`primaryContainer`/`onPrimaryContainer`) y tipografía enfatizada.
 * - Formulario contenido en `surfaceContainerLow` (`28dp` exterior -> `12dp` interior en campos).
 * - Indicador de error con ícono accesible (`errorContainer`/`onErrorContainer`) y tarjeta de acceso demo.
 */
@Composable
fun UserLoginScreen(onAuthenticated: () -> Unit) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val highContrast = LocalAccessibilityState.current.highContrast

    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    fun submitLogin() {
        if (username.isBlank() || password.isBlank() || busy) return
        focusManager.clearFocus()
        busy = true
        error = ""
        scope.launch {
            try {
                val response = withContext(Dispatchers.IO) {
                    NetworkModule.djangoApiService.login(
                        DjangoLoginRequest(username.trim(), password)
                    )
                }
                if (!response.success || response.token.isBlank()) {
                    error = response.error ?: "No se pudo iniciar sesión."
                } else {
                    context.getSharedPreferences("agronom-ia-auth", 0)
                        .edit().putString("token", response.token).apply()
                    NetworkModule.setUserToken(response.token)
                    onAuthenticated()
                }
            } catch (problem: HttpException) {
                error = if (problem.code() == 401) {
                    "El usuario o la contraseña no son correctos."
                } else {
                    "No pudimos iniciar sesión. Inténtalo de nuevo."
                }
            } catch (_: Exception) {
                error = "No pudimos conectar con el servidor. Revisa tu red e inténtalo de nuevo."
            } finally {
                busy = false
            }
        }
    }

    val cardRadius = ExpressiveCorners.ExtraLarge // 28dp
    val cardPadding = 20.dp
    val fieldRadius = ExpressiveCorners.Medium // 12dp

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically)
        ) {
            // Cabecera de marca Hero
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val heroBadgeShape = RoundedCornerShape(
                    topStart = ExpressiveCorners.ExtraLargeIncreased,
                    topEnd = ExpressiveCorners.Medium,
                    bottomEnd = ExpressiveCorners.ExtraLargeIncreased,
                    bottomStart = ExpressiveCorners.LargeIncreased
                )
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(heroBadgeShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .then(
                            if (highContrast) {
                                Modifier.border(
                                    2.dp,
                                    MaterialTheme.colorScheme.outline,
                                    heroBadgeShape
                                )
                            } else {
                                Modifier
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = EcoLeafIcon,
                        contentDescription = "Logo Agronom-IA",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(38.dp)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "TECSUP · Asistente botánico",
                        style = AgronomIaTheme.emphasizedTypography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }

                Text(
                    text = "Agronom-IA",
                    style = AgronomIaTheme.emphasizedTypography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = "Identifica especies, guarda tu jardín y planifica sus cuidados.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            // Tarjeta de formulario de acceso
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(cardRadius),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                border = BorderStroke(
                    width = if (highContrast) 2.dp else 1.dp,
                    color = if (highContrast) {
                        MaterialTheme.colorScheme.outline
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    }
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(cardPadding),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Iniciar sesión",
                        style = AgronomIaTheme.emphasizedTypography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    OutlinedTextField(
                        value = username,
                        onValueChange = {
                            username = it
                            error = ""
                        },
                        label = { Text("Usuario") },
                        singleLine = true,
                        isError = error.isNotBlank(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Next
                        ),
                        shape = RoundedCornerShape(fieldRadius),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            error = ""
                        },
                        label = { Text("Contraseña") },
                        singleLine = true,
                        isError = error.isNotBlank(),
                        visualTransformation = if (showPassword) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { submitLogin() }),
                        trailingIcon = {
                            TextButton(onClick = { showPassword = !showPassword }) {
                                Text(
                                    text = if (showPassword) "Ocultar" else "Ver",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        },
                        shape = RoundedCornerShape(fieldRadius),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (error.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(fieldRadius),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Warning,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = error,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }

                    Button(
                        onClick = ::submitLogin,
                        enabled = !busy && username.isNotBlank() && password.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        if (busy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Verificando…")
                        } else {
                            Text(
                                text = "Entrar a mi cuenta",
                                style = AgronomIaTheme.emphasizedTypography.labelLarge
                            )
                        }
                    }
                }
            }

            // Tarjeta auxiliar de cuenta demo para pruebas locales
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(ExpressiveCorners.LargeIncreased),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                border = if (highContrast) {
                    BorderStroke(2.dp, MaterialTheme.colorScheme.outline)
                } else {
                    null
                }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Acceso de demostración",
                            style = AgronomIaTheme.emphasizedTypography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "agricultor / Campo12345",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    FilledTonalButton(
                        onClick = {
                            username = "agricultor"
                            password = "Campo12345"
                            error = ""
                        },
                        enabled = !busy,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Usar demo",
                            style = AgronomIaTheme.emphasizedTypography.labelMedium
                        )
                    }
                }
            }
        }
    }
}
