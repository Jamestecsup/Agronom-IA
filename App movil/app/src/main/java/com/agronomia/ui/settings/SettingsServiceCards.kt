package com.agronomia.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.border
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import com.agronomia.data.remote.*
import kotlinx.coroutines.launch
import retrofit2.HttpException
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import com.agronomia.ui.theme.ExpressiveCorners
import com.agronomia.ui.theme.LocalAccessibilityState

@Composable
internal fun SettingsServiceCards(
    modelAnchor: BringIntoViewRequester,
    plantNetAnchor: BringIntoViewRequester,
    privacyAnchor: BringIntoViewRequester
) {
    val api = NetworkModule.userApiService
    val scope = rememberCoroutineScope()
    var providers by remember { mutableStateOf(AiProvidersResponse()) }
    var presets by remember { mutableStateOf(emptyList<AiPresetDto>()) }
    var plantNet by remember { mutableStateOf<PlantNetKeyDto?>(null) }
    var plants by remember { mutableStateOf(emptyList<IdentifiedPlantDto>()) }
    var name by remember { mutableStateOf("") }
    var base by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var key by remember { mutableStateOf("") }
    var contextWindow by remember { mutableStateOf("8192") }
    var maxOutput by remember { mutableStateOf("768") }
    var maxConcurrency by remember { mutableStateOf("2") }
    var editId by remember { mutableStateOf<String?>(null) }
    var plantKey by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var confirm by remember { mutableStateOf<Pair<String, suspend () -> Unit>?>(null) }
    var activateConfirm by remember { mutableStateOf<AiProviderDto?>(null) }
    var showProviderForm by remember { mutableStateOf(false) }
    var showPresets by remember { mutableStateOf(false) }

    fun refresh() = scope.launch {
        busy = true
        try {
            providers = api.aiProviders(); presets = api.aiPresets().presets
            plantNet = api.plantNetKey(); plants = api.identifiedPlants().plants
        } catch (e: Exception) { message = readableError(e, "No se pudieron cargar los ajustes.") }
        finally { busy = false }
    }
    LaunchedEffect(Unit) { refresh() }
    fun run(action: suspend () -> Unit, success: String) {
        scope.launch { busy = true; message = null; try { action(); refresh(); message = success }
            catch (e: Exception) { message = readableError(e, "No se pudo completar la solicitud.") } finally { busy = false } }
    }
    if (confirm != null) AlertDialog(
        onDismissRequest = { confirm = null },
        title = { Text("Confirmar eliminación") },
        text = { Text(confirm!!.first) },
        confirmButton = { TextButton(onClick = { val action = confirm!!.second; confirm = null; run(action, "Datos eliminados.") }) { Text("Eliminar") } },
        dismissButton = { TextButton(onClick = { confirm = null }) { Text("Cancelar") } }
    )
    if (activateConfirm != null) AlertDialog(
        onDismissRequest = { activateConfirm = null },
        title = { Text("Usar proveedor propio") },
        text = { Text("Aceptas que ${activateConfirm!!.name} (${activateConfirm!!.baseUrl}) reciba los datos necesarios para procesar fichas, conversaciones, fotos y horarios según el uso.") },
        confirmButton = { TextButton(onClick = { val item = activateConfirm!!; activateConfirm = null; run({ api.selectAiProvider(AiSelectionRequest(item.id, true)); Unit }, "Proveedor activo.") }) { Text("Acepto y activo") } },
        dismissButton = { TextButton(onClick = { activateConfirm = null }) { Text("Cancelar") } }
    )

    SettingsCard("Modelos de IA", "Los proveedores, claves y pruebas se gestionan en tu cuenta.", Modifier.bringIntoViewRequester(modelAnchor)) {
        if (providers.providers.isEmpty()) Text("No tienes proveedores guardados. Si no eliges uno, se usará el del sistema cuando esté configurado.")
        providers.providers.forEach { item ->
            ElevatedCard(colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), shape = RoundedCornerShape(20.dp)) {
              Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(item.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    AssistChip(onClick = {}, label = { Text(if (providers.activeId == item.id) "Activo" else item.status) }, leadingIcon = { if (providers.activeId == item.id) Icon(Icons.Filled.CheckCircle, null) })
                }
                Text(item.model, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                Text(item.baseUrl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                Text("Clave ••••${item.keySuffix}  ·  ${item.latencyMs?.let { "$it ms" } ?: "Sin prueba"}", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AssistChip(onClick = {}, label = { Text("Visión ${if (item.supportsVision) "sí" else "no"}") })
                    AssistChip(onClick = {}, label = { Text("JSON ${if (item.supportsJsonMode) "sí" else "no"}") })
                    AssistChip(onClick = {}, label = { Text("Ctx. ${item.contextWindow}") })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    TextButton(enabled = !busy, onClick = { run({ api.testAiProvider(item.id); Unit }, "Prueba completada.") }) { Text("Probar") }
                    TextButton(enabled = !busy && item.status == "activo" && providers.activeId != item.id, onClick = { activateConfirm = item }) { Text(if (providers.activeId == item.id) "Activo" else "Activar") }
                    TextButton(enabled = !busy, onClick = { editId = item.id; name = item.name; base = item.baseUrl; model = item.model; key = ""; contextWindow = item.contextWindow.toString(); maxOutput = item.maxOutputTokens.toString() }) { Text("Editar") }
                    TextButton(enabled = !busy, onClick = { confirm = "¿Eliminar ${item.name}?" to { api.deleteAiProvider(item.id).requireSuccess() } }) { Text("Eliminar") }
                }
              }
            }
            HorizontalDivider()
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { showProviderForm = !showProviderForm }) { Text(if (showProviderForm) "Cerrar formulario" else "Añadir proveedor") }
            Box {
                TextButton(onClick = { showPresets = true }) { Text("Presets conocidos  ⌄") }
                DropdownMenu(expanded = showPresets, onDismissRequest = { showPresets = false }) {
                    presets.forEach { preset -> DropdownMenuItem(text = { Text(preset.name) }, onClick = { name = preset.name; base = preset.baseUrl; model = preset.model; editId = null; key = ""; contextWindow = "8192"; maxOutput = "768"; maxConcurrency = "2"; showProviderForm = true; showPresets = false }) }
                }
            }
        }
        if (showProviderForm) {
        OutlinedTextField(name, { name = it }, label = { Text("Nombre") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(base, { base = it }, label = { Text("URL base") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(model, { model = it }, label = { Text("Modelo") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(key, { key = it }, label = { Text(if (editId == null) "Clave del proveedor" else "Nueva clave (opcional)") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(contextWindow, { contextWindow = it.filter(Char::isDigit) }, label = { Text("Ventana de contexto (1024–262144)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(maxOutput, { maxOutput = it.filter(Char::isDigit) }, label = { Text("Tokens de salida (128–8192)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(maxConcurrency, { maxConcurrency = it.filter(Char::isDigit) }, label = { Text("Llamadas simultáneas (1–4)") }, modifier = Modifier.fillMaxWidth())
        Button(enabled = !busy && name.isNotBlank() && base.isNotBlank() && model.isNotBlank()
            && (editId != null || key.length in 8..1024)
            && contextWindow.toIntOrNull()?.let { it in 1024..262144 } == true
            && maxOutput.toIntOrNull()?.let { it in 128..8192 } == true
            && maxConcurrency.toIntOrNull()?.let { it in 1..4 } == true, onClick = {
            val request = AiProviderRequest(name.trim(), base.trim(), model.trim(), key.trim().ifBlank { null }, contextWindow.toIntOrNull() ?: 8192, maxOutput.toIntOrNull() ?: 768, maxConcurrency.toIntOrNull() ?: 2)
            run({ if (editId == null) api.createAiProvider(request) else api.updateAiProvider(editId!!, request); key = ""; editId = null; showProviderForm = false }, "Proveedor guardado. Prueba la conexión antes de activarlo.")
        }) { Text(if (editId == null) "Añadir proveedor" else "Guardar cambios") }
        }
        TextButton(enabled = !busy, onClick = { run({ api.selectAiProvider(AiSelectionRequest()); Unit }, "Se usará el modelo del sistema.") }) { Text("Volver al modelo del sistema") }
    }

    SettingsCard("Pl@ntNet", "Se necesita una clave válida para identificar plantas.", Modifier.bringIntoViewRequester(plantNetAnchor)) {
        val status = plantNet
        Text(if (status == null) "Cargando estado…" else "Fuente: ${when (status.source) { "user" -> "Tu clave"; "system" -> "Clave del sistema"; else -> "Sin clave" }}${if (status.keySuffix.isNotEmpty()) " · sufijo ••••${status.keySuffix}" else ""}")
        OutlinedTextField(plantKey, { plantKey = it }, label = { Text("Clave de Pl@ntNet") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
        Row {
            Button(enabled = !busy && plantKey.trim().length >= 8, onClick = { val secret = plantKey.trim(); run({ api.savePlantNetKey(PlantNetKeyRequest(secret)); plantKey = "" }, "Clave de Pl@ntNet guardada.") }) { Text("Guardar clave") }
            TextButton(enabled = !busy, onClick = { val secret = plantKey.trim(); run({ api.testPlantNetKey(PlantNetKeyRequest(secret)); Unit }, "La clave de Pl@ntNet funciona.") }) { Text("Probar") }
        }
        TextButton(enabled = !busy && status?.userConfigured == true, onClick = { confirm = "¿Quitar tu clave de Pl@ntNet?" to { api.deletePlantNetKey(); Unit } }) { Text("Quitar mi clave") }
    }

    SettingsCard("Datos y privacidad", "Las eliminaciones afectan a los datos de tu cuenta y no se pueden deshacer.", Modifier.bringIntoViewRequester(privacyAnchor)) {
        if (plants.isEmpty()) Text("No hay plantas guardadas.")
        plants.forEach { plant ->
            val plantName = plant.commonName.ifBlank { plant.scientificName }
            ElevatedCard(colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), shape = RoundedCornerShape(18.dp)) {
              Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Settings, null, tint = MaterialTheme.colorScheme.primary)
                    Text(plantName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(enabled = !busy, modifier = Modifier.weight(1f), onClick = { confirm = "Se eliminarán los mensajes y las fotos de progreso del chat de $plantName. La ficha seguirá en tu jardín." to { api.deletePlantChat(plant.id).requireSuccess() } }) { Text("Borrar chat") }
                Button(enabled = !busy, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer), onClick = { confirm = "Se eliminará $plantName por completo: ficha, fotos, chat, tareas de cuidado e historial de identificación." to { api.deletePlant(plant.id).requireSuccess() } }) { Text("Borrar planta") }
                }
              }
            }
        }
        TextButton(enabled = !busy && plants.isNotEmpty(), onClick = { confirm = "Se eliminarán los mensajes y fotos de progreso de todas las conversaciones. Las plantas seguirán en tu jardín." to { api.deleteAllChats(true).requireSuccess() } }) { Text("Borrar todos los chats") }
        TextButton(enabled = !busy && plants.isNotEmpty(), onClick = { confirm = "Se eliminarán todas las plantas con sus fichas, fotos, chats y tareas de cuidado." to { api.deleteAllPlants(true).requireSuccess() } }) { Text("Borrar todas las plantas") }
    }
    if (message != null) Text(message!!, color = MaterialTheme.colorScheme.primary)
    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
}

private fun retrofit2.Response<Unit>.requireSuccess() {
    if (!isSuccessful) error(errorBody()?.string()?.let { runCatching { NetworkModule.json.parseToJsonElement(it).jsonObject["error"]?.jsonPrimitive?.content }.getOrNull() }
        ?: "No se pudo completar la solicitud (HTTP ${code()}).")
}

private fun readableError(error: Exception, fallback: String): String {
    if (error is HttpException) {
        val body = error.response()?.errorBody()?.string()
        val message = body?.let { runCatching { NetworkModule.json.parseToJsonElement(it).jsonObject["error"]?.jsonPrimitive?.content }.getOrNull() }
        if (!message.isNullOrBlank()) return message
    }
    return error.message ?: fallback
}

@Composable
private fun SettingsCard(title: String, subtitle: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val highContrast = LocalAccessibilityState.current.highContrast
    val privacy = title == "Datos y privacidad"
    val icon = when (title) {
        "Modelos de IA" -> Icons.Filled.Settings
        "Pl@ntNet" -> Icons.Filled.Lock
        else -> Icons.Filled.Delete
    }
    ElevatedCard(
        modifier = modifier.fillMaxWidth().border(
            width = if (highContrast) 2.dp else 1.dp,
            color = if (highContrast) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f),
            shape = RoundedCornerShape(ExpressiveCorners.ExtraLarge)
        ),
        shape = RoundedCornerShape(ExpressiveCorners.ExtraLarge),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    modifier = Modifier.size(44.dp),
                    shape = RoundedCornerShape(ExpressiveCorners.Large),
                    color = if (privacy) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = if (privacy) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(title, style = MaterialTheme.typography.titleLarge)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            content()
        }
    }
}
