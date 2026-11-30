package com.agronomia.ui.chat

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.agronomia.data.remote.IdentifiedPlantDto
import com.agronomia.ui.components.AgronomIaTopBar
import com.agronomia.ui.components.BackendImage
import com.agronomia.ui.components.EcoLeafIcon
import com.agronomia.ui.components.MarkdownText
import com.agronomia.ui.theme.AgronomIaTheme
import com.agronomia.ui.theme.ExpressiveCorners
import com.agronomia.ui.theme.ExpressiveCorners.nestedRadius
import com.agronomia.ui.theme.LocalAccessibilityState

/** Conversaciones persistentes organizadas por planta, con fotos para documentar su progreso. */
@Composable
fun ChatScreen(
    viewModel: ChatViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val highContrast = LocalAccessibilityState.current.highContrast
    var draft by remember { mutableStateOf("") }
    var selectedPhoto by remember { mutableStateOf<Uri?>(null) }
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        AgronomIaTopBar(
            title = "Espacio botánico",
            subtitle = selectedPlant?.let {
                "Conversación · ${it.commonName.ifBlank { it.scientificName }}"
            } ?: "Elige una planta para continuar"
        )

        // Franja compacta de selección de plantas (M3 Expressive surfaceContainerLow)
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "MIS PLANTAS",
                    modifier = Modifier.padding(horizontal = 16.dp),
                    style = AgronomIaTheme.emphasizedTypography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                when {
                    state.loadingPlants && state.plants.isEmpty() -> Text(
                        text = "Cargando tus plantas…",
                        modifier = Modifier.padding(horizontal = 16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    state.plants.isEmpty() -> Text(
                        text = "Identifica una planta en el Escáner para iniciar su conversación.",
                        modifier = Modifier.padding(horizontal = 16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    else -> LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.plants, key = { it.id }) { plant ->
                            PlantChatChoice(
                                plant = plant,
                                selected = plant.id == state.selectedPlantId,
                                highContrast = highContrast,
                                onClick = {
                                    selectedPhoto = null
                                    viewModel.selectPlant(plant.id)
                                }
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        // Hilo de conversación
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.loadingHistory) {
                item {
                    Text(
                        text = "Abriendo conversación…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (state.messages.isEmpty()) {
                item { WelcomeMessage(selectedPlant, highContrast = highContrast) }
            }
            items(state.messages, key = { it.id }) { message ->
                ChatBubble(message = message, highContrast = highContrast)
            }
            if (state.busy) {
                item { TypingIndicator() }
            }
            state.error?.let { problem ->
                item {
                    Surface(
                        shape = RoundedCornerShape(ExpressiveCorners.Large),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = problem,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }

        // Dock inferior de composición (M3 Expressive surfaceContainer)
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = if (highContrast) BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline) else null
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                selectedPhoto?.let { uri ->
                    Surface(
                        shape = RoundedCornerShape(ExpressiveCorners.Large),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp)
                        ) {
                            BackendImage(
                                imageRef = uri.toString(),
                                contentDescription = "Foto de progreso seleccionada",
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(nestedRadius(ExpressiveCorners.Large, 8.dp)))
                            )
                            Text(
                                text = "Foto lista para compartir",
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 12.dp),
                                style = AgronomIaTheme.emphasizedTypography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            IconButton(onClick = { selectedPhoto = null }) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Quitar foto",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalIconButton(
                        enabled = selectedPlant != null && !state.busy,
                        onClick = {
                            imagePicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.size(48.dp),
                        shape = CircleShape,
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
                        onValueChange = { draft = it },
                        modifier = Modifier.weight(1f),
                        placeholder = {
                            Text(
                                if (selectedPlant == null) "Elige una planta…"
                                else "Pregunta o comparte su progreso…"
                            )
                        },
                        enabled = selectedPlant != null && !state.loadingHistory && !state.busy,
                        maxLines = 4,
                        shape = RoundedCornerShape(ExpressiveCorners.ExtraLarge),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    )

                    FilledIconButton(
                        enabled = selectedPlant != null && !state.busy && (draft.isNotBlank() || selectedPhoto != null),
                        onClick = {
                            viewModel.send(draft, selectedPhoto)
                            draft = ""
                            selectedPhoto = null
                        },
                        modifier = Modifier.size(48.dp),
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Enviar"
                        )
                    }
                }
            }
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
    val outerCorner = ExpressiveCorners.LargeIncreased // 20dp
    val innerCorner = nestedRadius(outerCorner, 8.dp) // 12dp optical roundness
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        animationSpec = AgronomIaTheme.motionScheme.fastEffects(),
        label = "PlantChoiceBg"
    )
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(outerCorner),
        color = containerColor,
        border = when {
            selected -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
            highContrast -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
            else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        },
        modifier = Modifier.width(196.dp)
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (plant.imageUrl.isNotBlank()) {
                BackendImage(
                    imageRef = plant.imageUrl,
                    contentDescription = "Foto de ${plant.commonName.ifBlank { plant.scientificName }}",
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(innerCorner))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(innerCorner))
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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = plant.commonName.ifBlank { plant.scientificName },
                    style = AgronomIaTheme.emphasizedTypography.titleSmall,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = plant.scientificName,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) {
                        contentColor.copy(alpha = 0.8f)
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

@Composable
private fun WelcomeMessage(
    plant: IdentifiedPlantDto?,
    highContrast: Boolean
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 20.dp),
        shape = RoundedCornerShape(ExpressiveCorners.ExtraLarge),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = if (highContrast) BorderStroke(2.dp, MaterialTheme.colorScheme.outline) else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier.size(56.dp),
                shape = RoundedCornerShape(
                    topStart = ExpressiveCorners.LargeIncreased,
                    topEnd = ExpressiveCorners.Small,
                    bottomEnd = ExpressiveCorners.LargeIncreased,
                    bottomStart = ExpressiveCorners.LargeIncreased
                ),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = EcoLeafIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Text(
                text = if (plant == null) {
                    "Tu jardín empieza aquí"
                } else {
                    "¿Cómo va ${plant.commonName.ifBlank { plant.scientificName }}?"
                },
                style = AgronomIaTheme.emphasizedTypography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (plant == null) {
                    "Selecciona una planta identificada arriba o usa el Escáner para agregar una nueva."
                } else {
                    "Pregunta sobre riego, luz, plagas o adjunta una foto para registrar su progreso."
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
    highContrast: Boolean
) {
    val outerRadius = ExpressiveCorners.LargeIncreased // 20dp
    val tailRadius = ExpressiveCorners.ExtraSmall // 4dp
    val bubbleShape = RoundedCornerShape(
        topStart = outerRadius,
        topEnd = outerRadius,
        bottomStart = if (message.isUser) outerRadius else tailRadius,
        bottomEnd = if (message.isUser) tailRadius else outerRadius
    )
    val bubbleColor = if (message.isUser) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val textColor = if (message.isUser) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 320.dp),
            shape = bubbleShape,
            color = bubbleColor,
            border = if (highContrast) BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline) else null
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                message.imageRef?.let { ref ->
                    BackendImage(
                        imageRef = ref,
                        contentDescription = "Foto compartida en la conversación",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clip(RoundedCornerShape(nestedRadius(outerRadius, 8.dp)))
                    )
                }
                if (message.text.isNotBlank()) {
                    if (message.isUser) {
                        Text(
                            text = message.text,
                            color = textColor,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        MarkdownText(
                            text = message.text,
                            color = textColor,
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
    val transition = rememberInfiniteTransition(label = "TypingPulse")
    val dot1Alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
        label = "Dot1"
    )
    val dot2Alpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
        label = "Dot2"
    )

    Surface(
        shape = RoundedCornerShape(
            topStart = ExpressiveCorners.LargeIncreased,
            topEnd = ExpressiveCorners.LargeIncreased,
            bottomStart = ExpressiveCorners.ExtraSmall,
            bottomEnd = ExpressiveCorners.LargeIncreased
        ),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    Modifier
                        .size(6.dp)
                        .alpha(dot1Alpha)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
                Box(
                    Modifier
                        .size(6.dp)
                        .alpha(dot2Alpha)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
                Box(
                    Modifier
                        .size(6.dp)
                        .alpha(dot1Alpha)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
            Text(
                text = "Agronom-IA está pensando…",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
