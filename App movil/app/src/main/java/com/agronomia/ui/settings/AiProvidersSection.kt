package com.agronomia.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.agronomia.data.remote.AiPresetDto
import com.agronomia.data.remote.AiProviderDto

/**
 * Sección completa de gestión de Modelos / Agentes de IA propios para el agricultor.
 * Funciona idénticamente a la versión web de usuario:
 * - Selección entre el modelo del sistema y proveedores propios.
 * - Prueba de capacidades y latencia de conexión (probe).
 * - Activación con diálogo de consentimiento legal explícito.
 * - Formulario para añadir y editar proveedores con presets (Nemotron, OpenAI, etc.).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiProvidersSettingsSection(
    highContrast: Boolean,
    viewModel: AiSettingsViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()

    val cardBg = if (highContrast) Color(0xFFFFFFFF) else MaterialTheme.colorScheme.surface
    val borderStroke = if (highContrast) BorderStroke(2.dp, Color.Black)
                       else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    val accentColor = if (highContrast) Color(0xFF0E3A1A) else MaterialTheme.colorScheme.primary

    // Estado del formulario
    var formName by remember { mutableStateOf("") }
    var formBaseUrl by remember { mutableStateOf("") }
    var formModel by remember { mutableStateOf("") }
    var formApiKey by remember { mutableStateOf("") }
    var formContextWindow by remember { mutableStateOf("8192") }
    var formMaxOutputTokens by remember { mutableStateOf("768") }
    var formMaxConcurrency by remember { mutableStateOf("1") }
    var showApiKey by remember { mutableStateOf(false) }
    var showAdvanced by remember { mutableStateOf(false) }
    var selectedPresetIndex by remember { mutableIntStateOf(-1) }
    var presetDropdownExpanded by remember { mutableStateOf(false) }

    // Sincronizar formulario cuando se edita un proveedor
    LaunchedEffect(state.editingProvider) {
        val editing = state.editingProvider
        if (editing != null) {
            formName = editing.name
            formBaseUrl = editing.baseUrl
            formModel = editing.model
            formApiKey = ""
            formContextWindow = editing.contextWindow?.toString() ?: "8192"
            formMaxOutputTokens = editing.maxOutputTokens?.toString() ?: "768"
            formMaxConcurrency = editing.maxConcurrency?.toString() ?: "1"
            selectedPresetIndex = -1
        }
    }

    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = cardBg),
        border = borderStroke
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Cabecera de la sección de IA
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            if (highContrast) Color(0xFF0E3A1A)
                            else MaterialTheme.colorScheme.primaryContainer
                        )
                        .then(
                            if (highContrast) Modifier.border(1.5.dp, Color.Black, CircleShape)
                            else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = null,
                        tint = if (highContrast) Color(0xFF8CE338) else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Modelos de IA del agricultor",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (highContrast) FontWeight.ExtraBold else FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Configura agentes propios compatibles con OpenAI (OpenRouter, Nemotron, GPT) para tus consultas botánicas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Alerta de notificación / éxito
            if (!state.notice.isNullOrBlank()) {
                Surface(
                    color = if (highContrast) Color(0xFFE8F5E9) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(10.dp),
                    border = if (highContrast) BorderStroke(1.dp, Color.Black) else null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = state.notice ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (highContrast) Color(0xFF0E3A1A) else MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { viewModel.clearNotice() },
                            modifier = Modifier.size(20.dp)
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Cerrar", modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }

            // Alerta de error
            if (!state.error.isNullOrBlank()) {
                Surface(
                    color = if (highContrast) Color(0xFFFFEBEE) else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(10.dp),
                    border = if (highContrast) BorderStroke(1.dp, Color.Black) else null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = state.error ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (highContrast) Color(0xFF9B0000) else MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { viewModel.clearError() },
                            modifier = Modifier.size(20.dp)
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Cerrar", modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }

            // 1. Estado del Modelo del Sistema / Modelo Activo
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (highContrast) Color(0xFFE8F5E9) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = if (highContrast) BorderStroke(1.dp, Color.Black) else null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (state.activeId == null) "Modelo del sistema activo"
                                   else "Usando proveedor propio",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (highContrast) Color(0xFF0E3A1A) else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (state.activeId == null) "Las consultas se procesan con el modelo central de Agronom-IA."
                                   else "Una IA externa procesa las consultas de tu cuenta.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (state.activeId != null) {
                        OutlinedButton(
                            onClick = { viewModel.useSystemModel() },
                            enabled = !state.isBusy,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (highContrast) Color.Black else MaterialTheme.colorScheme.outline),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("Usar sistema", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 2. Lista de proveedores registrados
            if (state.isLoading) {
                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                }
            } else if (state.providers.isEmpty()) {
                Text(
                    text = "Aún no tienes proveedores propios registrados. Puedes añadir uno abajo para usar tu propia API key.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = "Tus proveedores registrados",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    state.providers.forEach { provider ->
                        val isActive = state.activeId == provider.id
                        ProviderItemCard(
                            provider = provider,
                            isActive = isActive,
                            isBusy = state.isBusy,
                            highContrast = highContrast,
                            onProbe = { viewModel.testProvider(provider.id) },
                            onActivate = { viewModel.requestActivation(provider) },
                            onEdit = { viewModel.startEdit(provider) },
                            onDelete = { viewModel.requestDelete(provider) }
                        )
                    }
                }
            }

            HorizontalDivider(
                color = if (highContrast) Color.Black else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                thickness = if (highContrast) 1.5.dp else 1.dp
            )

            // 3. Formulario para Añadir / Editar Proveedor
            val isEditing = state.editingProvider != null
            Text(
                text = if (isEditing) "Editar proveedor" else "Añadir proveedor",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Selector de Presets conocidos (Nemotron, OpenAI)
            if (!isEditing && state.presets.isNotEmpty()) {
                ExposedDropdownMenuBox(
                    expanded = presetDropdownExpanded,
                    onExpandedChange = { presetDropdownExpanded = !presetDropdownExpanded }
                ) {
                    OutlinedTextField(
                        value = if (selectedPresetIndex >= 0 && selectedPresetIndex < state.presets.size)
                                    state.presets[selectedPresetIndex].name
                                else "Configuración propia",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Rellenar con un modelo conocido") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = presetDropdownExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = presetDropdownExpanded,
                        onDismissRequest = { presetDropdownExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Configuración propia") },
                            onClick = {
                                selectedPresetIndex = -1
                                presetDropdownExpanded = false
                            }
                        )
                        state.presets.forEachIndexed { index, preset ->
                            DropdownMenuItem(
                                text = { Text(preset.name) },
                                onClick = {
                                    selectedPresetIndex = index
                                    formName = preset.name
                                    formBaseUrl = preset.baseUrl
                                    formModel = preset.model
                                    presetDropdownExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            // Campos del formulario
            OutlinedTextField(
                value = formName,
                onValueChange = { if (it.length <= 80) formName = it },
                label = { Text("Nombre del proveedor *") },
                placeholder = { Text("ej. Mi Agente Nemotron") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = formBaseUrl,
                onValueChange = { if (it.length <= 500) formBaseUrl = it },
                label = { Text("URL base *") },
                placeholder = { Text("https://openrouter.ai/api/v1") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = formModel,
                onValueChange = { if (it.length <= 160) formModel = it },
                label = { Text("Identificador del modelo *") },
                placeholder = { Text("nvidia/nemotron-3.5-lightning:free") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = formApiKey,
                onValueChange = { if (it.length <= 1024) formApiKey = it },
                label = { Text(if (isEditing) "Nueva clave (opcional)" else "Clave del proveedor (API Key) *") },
                placeholder = { Text(if (isEditing) "Dejar en blanco para conservar la actual" else "sk-...") },
                singleLine = true,
                visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    TextButton(onClick = { showApiKey = !showApiKey }) {
                        Text(if (showApiKey) "Ocultar" else "Ver", fontSize = 12.sp)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            // Acordeón de configuración avanzada de límites
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showAdvanced = !showAdvanced }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Límites de contexto y concurrencia",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = accentColor
                )
                Icon(
                    imageVector = if (showAdvanced) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = accentColor
                )
            }

            AnimatedVisibility(visible = showAdvanced) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = formContextWindow,
                        onValueChange = { formContextWindow = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Ventana de contexto (1024 - 262144)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = formMaxOutputTokens,
                        onValueChange = { formMaxOutputTokens = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Tokens de salida (128 - 8192)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = formMaxConcurrency,
                        onValueChange = { formMaxConcurrency = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Llamadas simultáneas (1 - 4)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            // Botones de acción del formulario
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        viewModel.saveProvider(
                            name = formName,
                            baseUrl = formBaseUrl,
                            model = formModel,
                            apiKey = formApiKey,
                            contextWindow = formContextWindow.toIntOrNull(),
                            maxOutputTokens = formMaxOutputTokens.toIntOrNull(),
                            maxConcurrency = formMaxConcurrency.toIntOrNull()
                        )
                        if (!isEditing) {
                            formName = ""
                            formBaseUrl = ""
                            formModel = ""
                            formApiKey = ""
                            selectedPresetIndex = -1
                        }
                    },
                    enabled = !state.isBusy && formName.isNotBlank() && formBaseUrl.isNotBlank() && formModel.isNotBlank() &&
                              (isEditing || formApiKey.length >= 8),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (highContrast) Color(0xFF0E3A1A) else MaterialTheme.colorScheme.primary,
                        contentColor = if (highContrast) Color(0xFF8CE338) else MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    if (state.isBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(if (isEditing) "Guardar cambios" else "Añadir proveedor", fontWeight = FontWeight.Bold)
                }

                if (isEditing) {
                    OutlinedButton(
                        onClick = {
                            viewModel.cancelEdit()
                            formName = ""
                            formBaseUrl = ""
                            formModel = ""
                            formApiKey = ""
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancelar")
                    }
                }
            }
        }
    }

    // Diálogos de confirmación
    when (val dialog = state.confirmDialog) {
        is AiConfirmDialog.Activate -> {
            AlertDialog(
                onDismissRequest = { viewModel.dismissDialog() },
                title = { Text("Activar proveedor") },
                text = {
                    Text("Aceptas que ${dialog.provider.name} (${dialog.provider.baseUrl}) reciba los datos necesarios para procesar fichas, conversaciones, fotos y horarios según el uso.")
                },
                confirmButton = {
                    Button(
                        onClick = { viewModel.confirmActivation(dialog.provider) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (highContrast) Color(0xFF0E3A1A) else MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Text("Acepto y activo", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissDialog() }) {
                        Text("Cancelar")
                    }
                }
            )
        }
        is AiConfirmDialog.Remove -> {
            AlertDialog(
                onDismissRequest = { viewModel.dismissDialog() },
                title = { Text("Confirmar eliminación") },
                text = {
                    Text("Se eliminarán el perfil '${dialog.provider.name}' y su credencial guardada.")
                },
                confirmButton = {
                    Button(
                        onClick = { viewModel.confirmDelete(dialog.provider) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text("Eliminar", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissDialog() }) {
                        Text("Cancelar")
                    }
                }
            )
        }
        null -> {}
    }
}

/** Tarjeta individual para un proveedor registrado con sus acciones */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProviderItemCard(
    provider: AiProviderDto,
    isActive: Boolean,
    isBusy: Boolean,
    highContrast: Boolean,
    onProbe: () -> Unit,
    onActivate: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (highContrast) Color(0xFFFFFFFF) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(
            width = if (highContrast) 2.dp else 1.dp,
            color = if (highContrast) Color.Black else if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Nombre y badge de activo
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = provider.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (isActive) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (highContrast) Color(0xFF0E3A1A) else Color(0xFF2E7D32))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Activo",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (highContrast) Color(0xFF8CE338) else Color.White
                            )
                        }
                    }
                }
            }

            // Modelo y sufijo de clave
            Text(
                text = "${provider.model} · clave terminada en ${provider.keySuffix}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Línea de estado y capacidades
            val statusText = when (provider.status) {
                "activo" -> "Prueba: ${provider.latencyMs ?: "-"} ms · visión ${if (provider.supportsVision) "sí" else "no"} · JSON ${if (provider.supportsJsonMode) "sí" else "no"}"
                "fallido" -> "La conexión falló"
                else -> "Pendiente de prueba"
            }
            val statusColor = when (provider.status) {
                "activo" -> if (highContrast) Color(0xFF0E3A1A) else Color(0xFF2E7D32)
                "fallido" -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }

            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = statusColor
            )

            // Botones de acción en fila
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onProbe,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("Probar conexión", fontSize = 11.sp)
                }

                OutlinedButton(
                    onClick = onActivate,
                    enabled = !isBusy && provider.status == "activo" && !isActive,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("Activar", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onEdit,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("Editar", fontSize = 11.sp)
                }

                OutlinedButton(
                    onClick = onDelete,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("Eliminar", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
