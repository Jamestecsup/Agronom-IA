package com.agronomia.ui.chat

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.agronomia.data.remote.IdentifiedPlantDto
import com.agronomia.data.remote.NetworkModule
import com.agronomia.ui.components.AgronomIaTopBar
import com.agronomia.ui.components.BackendImage
import com.agronomia.ui.components.EcoLeafIcon
import com.agronomia.ui.components.FullscreenImageDialog
import com.agronomia.ui.components.MarkdownText
import com.agronomia.ui.theme.AgronomIaTheme
import com.agronomia.ui.theme.ExpressiveCorners
import com.agronomia.ui.theme.LocalAccessibilityState
import com.agronomia.util.Constants

/**
 * Pantalla de Chat botánico M3 Expressive:
 * - Cabecera unificada con `AgronomIaTopBar` + franja horizontal compacta de selección de planta.
 * - Burbujas asimétricas diferenciadas (`primary`/`onPrimary` usuario vs `surfaceContainerHigh`/`onSurface` IA)
 *   con redondez óptica en adjuntos fotográficos.
 * - Barra inferior contenida en `surfaceContainer` con botón tonal de adjunto y botón lleno de envío.
 */
@Composable
fun ChatScreen(
    viewModel: ChatViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val highContrast = LocalAccessibilityState.current.highContrast
    var draft by remember { mutableStateOf("") }
    var selectedPhoto by remember { mutableStateOf<Uri?>(null) }
    var expandedImageRef by remember { mutableStateOf<String?>(null) }

    val selectedPlant = state.plants.firstOrNull { it.id == state.selectedPlantId }
    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> selectedPhoto = uri }
    val listState = rememberLazyListState()

    LaunchedEffect(state.messages.size, state.busy, state.loadingHistory) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.lastIndex)
        }
    }

    val subtitle = selectedPlant?.let {
        "Planta activa: ${it.commonName.ifBlank { it.scientificName }}"
    } ?: "Asistente botánico · TECSUP"

    Scaffold(
        topBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                AgronomIaTopBar(
                    title = "Asistente botánico",
                    subtitle = subtitle,
                    scrolled = listState.canScrollBackward,
                    actions = {
                        IconButton(onClick = { viewModel.refreshPlants() }) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Actualizar plantas",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                )

                PlantSelectorBar(
                    plants = state.plants,
                    selectedPlantId = state.selectedPlantId,
                    loading = state.loadingPlants && state.plants.isEmpty(),
                    highContrast = highContrast,
                    onSelectPlant = { plantId ->
                        selectedPhoto = null
                        viewModel.selectPlant(plantId)
                    }
                )
            }
        },
        bottomBar = {
            ChatComposerBar(
                draft = draft,
                onDraftChange = { draft = it },
                selectedPhoto = selectedPhoto,
                onRemovePhoto = { selectedPhoto = null },
                onPickPhoto = {
                    imagePicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onSend = {
                    viewModel.send(draft, selectedPhoto)
                    draft = ""
                    selectedPhoto = null
                },
                enabled = selectedPlant != null && !state.loadingHistory && !state.busy,
                canSend = selectedPlant != null && !state.busy && (draft.isNotBlank() || selectedPhoto != null),
                plantSelected = selectedPlant != null,
                highContrast = highContrast
            )
        },
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = modifier
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.loadingHistory) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Abriendo conversación…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else if (state.messages.isEmpty()) {
                item {
                    WelcomeMessageCard(
                        plant = selectedPlant,
                        highContrast = highContrast
                    )
                }
            }

            items(state.messages, key = { it.id }) { message ->
                ChatBubble(
                    message = message,
                    highContrast = highContrast,
                    onExpandImage = { expandedImageRef = it }
                )
            }

            if (state.busy) {
                item {
                    TypingIndicator()
                }
            }

            state.error?.let { problem ->
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(ExpressiveCorners.Medium),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        ),
                        border = if (highContrast) {
                            BorderStroke(2.dp, MaterialTheme.colorScheme.outline)
                        } else {
                            null
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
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
                                text = problem,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }
        }
    }

    expandedImageRef?.let { imageRef ->
        val resolvedModel: Any = if (imageRef.startsWith("content://") || imageRef.startsWith("file://")) {
            Uri.parse(imageRef)
        } else {
            Constants.backendUrl(imageRef)
        }
        FullscreenImageDialog(
            image = resolvedModel,
            contentDescription = "Foto compartida ampliada",
            onDismiss = { expandedImageRef = null },
            authorizationToken = NetworkModule.currentUserToken()
        )
    }
}

@Composable
private fun PlantSelectorBar(
    plants: List<IdentifiedPlantDto>,
    selectedPlantId: String?,
    loading: Boolean,
    highContrast: Boolean,
    onSelectPlant: (String) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            when {
                loading -> {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Cargando tus plantas…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                plants.isEmpty() -> {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(ExpressiveCorners.Medium),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Text(
                            text = "Identifica una planta en el Escáner para habilitar su chat personalizado.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }

                else -> {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(plants, key = { it.id }) { plant ->
                            PlantChatChoice(
                                plant = plant,
                                selected = plant.id == selectedPlantId,
                                highContrast = highContrast,
                                onClick = { onSelectPlant(plant.id) }
                            )
                        }
                    }
                }
            }

            HorizontalDivider(
                thickness = if (highContrast) 2.dp else 1.dp,
                color = if (highContrast) {
                    MaterialTheme.colorScheme.outline
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                }
            )
        }
    }
}

@Composable
private fun PlantChatChoice(
    plant: IdentifiedPlantDto,
    selected: Boolean,
    highContrast: Boolean,
    onClick: () -> Unit
) {
    val outerRadius = ExpressiveCorners.LargeIncreased // 20dp
    val innerPadding = 8.dp
    val thumbRadius = ExpressiveCorners.nestedRadius(outerRadius, innerPadding) // 12dp

    Card(
        onClick = onClick,
        modifier = Modifier.widthIn(min = 168.dp, max = 224.dp),
        shape = RoundedCornerShape(outerRadius),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        border = BorderStroke(
            width = if (selected || highContrast) 2.dp else 1.dp,
            color = when {
                highContrast -> MaterialTheme.colorScheme.outline
                selected -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.padding(innerPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (plant.imageUrl.isNotBlank()) {
                BackendImage(
                    imageRef = plant.imageUrl,
                    contentDescription = "Foto de ${plant.commonName.ifBlank { plant.scientificName }}",
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(thumbRadius)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(thumbRadius))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = EcoLeafIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f, fill = false)) {
                Text(
                    text = plant.commonName.ifBlank { plant.scientificName },
                    style = if (selected) {
                        AgronomIaTheme.emphasizedTypography.titleSmall
                    } else {
                        MaterialTheme.typography.titleSmall
                    },
                    color = if (selected) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (plant.scientificName.isNotBlank()) {
                    Text(
                        text = plant.scientificName,
                        style = MaterialTheme.typography.labelSmall,
                        fontStyle = FontStyle.Italic,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeMessageCard(
    plant: IdentifiedPlantDto?,
    highContrast: Boolean
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
        shape = RoundedCornerShape(ExpressiveCorners.ExtraLarge),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(
            width = if (highContrast) 2.dp else 1.dp,
            color = if (highContrast) {
                MaterialTheme.colorScheme.outline
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val badgeShape = RoundedCornerShape(
                topStart = ExpressiveCorners.ExtraLarge,
                topEnd = ExpressiveCorners.Small,
                bottomEnd = ExpressiveCorners.ExtraLarge,
                bottomStart = ExpressiveCorners.Medium
            )
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(badgeShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .then(
                        if (highContrast) {
                            Modifier.border(2.dp, MaterialTheme.colorScheme.outline, badgeShape)
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = EcoLeafIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(28.dp)
                )
            }

            Text(
                text = if (plant == null) {
                    "Tu espacio botánico"
                } else {
                    "¿Cómo va ${plant.commonName.ifBlank { plant.scientificName }}?"
                },
                style = AgronomIaTheme.emphasizedTypography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (plant == null) {
                    "Selecciona una de tus plantas arriba o identifica una nueva desde el Escáner."
                } else {
                    "Pregunta sobre riego, hojas amarillas, plagas o adjunta una foto para guardar su evolución en Mi Jardín."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessageUi,
    highContrast: Boolean,
    onExpandImage: (String) -> Unit
) {
    val outerRadius = ExpressiveCorners.LargeIncreased // 20dp
    val tailRadius = ExpressiveCorners.ExtraSmall // 4dp
    val bubblePadding = 12.dp
    val nestedImageRadius = ExpressiveCorners.nestedRadius(outerRadius, bubblePadding).coerceAtLeast(8.dp)

    val bubbleShape = RoundedCornerShape(
        topStart = if (message.isUser) outerRadius else tailRadius,
        topEnd = outerRadius,
        bottomStart = outerRadius,
        bottomEnd = if (message.isUser) tailRadius else outerRadius
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        if (!message.isUser) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = EcoLeafIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
        }

        Surface(
            modifier = Modifier.widthIn(max = 312.dp),
            shape = bubbleShape,
            color = if (message.isUser) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
            border = if (highContrast) {
                BorderStroke(2.dp, MaterialTheme.colorScheme.outline)
            } else {
                null
            }
        ) {
            Column(
                modifier = Modifier.padding(bubblePadding),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                message.imageRef?.let { ref ->
                    BackendImage(
                        imageRef = ref,
                        contentDescription = "Foto compartida en la conversación (toca para ampliar)",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(184.dp)
                            .clip(RoundedCornerShape(nestedImageRadius))
                            .clickable { onExpandImage(ref) },
                        contentScale = ContentScale.Crop
                    )
                }

                if (message.text.isNotBlank()) {
                    if (message.isUser) {
                        Text(
                            text = message.text,
                            color = MaterialTheme.colorScheme.onPrimary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        MarkdownText(
                            text = message.text,
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TypingIndicator() {
    val pulse = rememberInfiniteTransition(label = "TypingPulse")
    val alpha by pulse.animateFloat(
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "TypingAlpha"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = EcoLeafIcon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(16.dp)
            )
        }

        Surface(
            shape = RoundedCornerShape(
                topStart = ExpressiveCorners.ExtraSmall,
                topEnd = ExpressiveCorners.LargeIncreased,
                bottomStart = ExpressiveCorners.LargeIncreased,
                bottomEnd = ExpressiveCorners.LargeIncreased
            ),
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Text(
                text = "Agronom-IA está respondiendo…",
                modifier = Modifier
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .alpha(alpha),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ChatComposerBar(
    draft: String,
    onDraftChange: (String) -> Unit,
    selectedPhoto: Uri?,
    onRemovePhoto: () -> Unit,
    onPickPhoto: () -> Unit,
    onSend: () -> Unit,
    enabled: Boolean,
    canSend: Boolean,
    plantSelected: Boolean,
    highContrast: Boolean
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = if (highContrast) 2.dp else 1.dp,
                color = if (highContrast) {
                    MaterialTheme.colorScheme.outline
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                }
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimatedVisibility(
                    visible = selectedPhoto != null,
                    enter = fadeIn(animationSpec = AgronomIaTheme.motionScheme.fastEffects()),
                    exit = fadeOut(animationSpec = AgronomIaTheme.motionScheme.fastEffects())
                ) {
                    selectedPhoto?.let { uri ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(ExpressiveCorners.Medium),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(8.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                BackendImage(
                                    imageRef = uri.toString(),
                                    contentDescription = "Foto de progreso seleccionada",
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(ExpressiveCorners.ExtraSmall)),
                                    contentScale = ContentScale.Crop
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Foto de progreso adjunta",
                                        style = AgronomIaTheme.emphasizedTypography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Se guardará también en Mi Jardín",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = onRemovePhoto) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Quitar foto adjunta",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalIconButton(
                        enabled = enabled,
                        onClick = onPickPhoto,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Adjuntar foto de progreso"
                        )
                    }

                    OutlinedTextField(
                        value = draft,
                        onValueChange = onDraftChange,
                        modifier = Modifier.weight(1f),
                        placeholder = {
                            Text(
                                text = if (!plantSelected) {
                                    "Selecciona una planta arriba…"
                                } else {
                                    "Pregunta o registra su progreso…"
                                },
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        enabled = enabled,
                        maxLines = 4,
                        shape = RoundedCornerShape(ExpressiveCorners.ExtraLarge),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = if (highContrast) {
                                MaterialTheme.colorScheme.outline
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        )
                    )

                    FilledIconButton(
                        enabled = canSend,
                        onClick = onSend,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Enviar mensaje"
                        )
                    }
                }
            }
        }
    }
}
