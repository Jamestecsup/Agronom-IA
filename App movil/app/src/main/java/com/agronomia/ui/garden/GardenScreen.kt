package com.agronomia.ui.garden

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.agronomia.data.remote.ChatProgressImageDto
import com.agronomia.data.remote.IdentifiedPlantDto
import com.agronomia.data.remote.NetworkModule
import com.agronomia.ui.chat.ChatViewModel
import com.agronomia.ui.components.AgronomIaTopBar
import com.agronomia.ui.components.BackendImage
import com.agronomia.ui.components.EcoLeafIcon
import com.agronomia.ui.components.FullscreenImageDialog
import com.agronomia.ui.theme.AgronomIaTheme
import com.agronomia.ui.theme.ExpressiveCorners
import com.agronomia.ui.theme.LocalAccessibilityState
import com.agronomia.util.Constants

/**
 * Pantalla Mi Jardín con jerarquía de superficies M3 Expressive (`surfaceContainerLow` sobre `surface`)
 * y carrusel horizontal de fotos de progreso con redondez óptica.
 */
@Composable
fun GardenScreen(
    viewModel: ChatViewModel,
    onOpenChat: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val highContrast = LocalAccessibilityState.current.highContrast
    val listState = rememberLazyListState()

    LaunchedEffect(state.plants) {
        state.plants.forEach { viewModel.loadGallery(it.id) }
    }

    Scaffold(
        topBar = {
            AgronomIaTopBar(
                scrolled = listState.canScrollBackward,
                actions = {
                    IconButton(onClick = { viewModel.refreshPlants() }) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Actualizar jardín",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = modifier
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Mi jardín",
                            style = AgronomIaTheme.emphasizedTypography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Seguimiento visual y conversaciones de cada planta identificada.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (state.plants.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(12.dp))
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            val label = if (state.plants.size == 1) {
                                "1 planta"
                            } else {
                                "${state.plants.size} plantas"
                            }
                            Text(
                                text = label,
                                style = AgronomIaTheme.emphasizedTypography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            if (state.loadingPlants && state.plants.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
            } else if (state.plants.isEmpty()) {
                item {
                    GardenEmptyStateCard(highContrast = highContrast)
                }
            } else {
                items(state.plants, key = { "garden_${it.id}" }) { plant ->
                    GardenPlantCard(
                        plant = plant,
                        images = state.progressImagesByPlant[plant.id].orEmpty(),
                        loading = plant.id in state.loadingGalleryPlantIds,
                        onRetry = { viewModel.loadGallery(plant.id, force = true) },
                        onOpenChat = { onOpenChat(plant.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun GardenEmptyStateCard(highContrast: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(ExpressiveCorners.ExtraLarge),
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
                    .size(64.dp)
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
                    modifier = Modifier.size(32.dp)
                )
            }

            Text(
                text = "Todavía no tienes plantas",
                style = AgronomIaTheme.emphasizedTypography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Cuando identifiques una especie desde el escáner, aparecerá aquí con su historial y fotos de evolución.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun GardenPlantCard(
    plant: IdentifiedPlantDto,
    images: List<ChatProgressImageDto>,
    loading: Boolean,
    onRetry: () -> Unit,
    onOpenChat: () -> Unit
) {
    val highContrast = LocalAccessibilityState.current.highContrast
    var expandedImage by remember { mutableStateOf<String?>(null) }

    val cardRadius = ExpressiveCorners.ExtraLarge // 28dp
    val cardPadding = 16.dp
    val nestedPhotoRadius = ExpressiveCorners.nestedRadius(cardRadius, cardPadding) // 12dp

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(nestedPhotoRadius))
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

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = plant.commonName.ifBlank { plant.scientificName },
                        style = AgronomIaTheme.emphasizedTypography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (plant.scientificName.isNotBlank()) {
                        Text(
                            text = plant.scientificName,
                            style = MaterialTheme.typography.bodySmall,
                            fontStyle = FontStyle.Italic,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                FilledTonalButton(
                    onClick = onOpenChat,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Ver chat",
                        style = AgronomIaTheme.emphasizedTypography.labelLarge
                    )
                }
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Fotos de progreso",
                    style = AgronomIaTheme.emphasizedTypography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
                if (images.isNotEmpty()) {
                    Text(
                        text = if (images.size == 1) "1 registro" else "${images.size} registros",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            when {
                loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(88.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                images.isEmpty() -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(nestedPhotoRadius),
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Aún no hay fotos de seguimiento compartidas en su chat.",
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            IconButton(onClick = onRetry) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "Actualizar galería",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                else -> {
                    // Carrusel horizontal no contenido (`containment.md`: 8dp entre ítems)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(images, key = { it.id }) { image ->
                            Column(
                                modifier = Modifier.width(140.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                BackendImage(
                                    imageRef = image.imageUrl,
                                    contentDescription = "Foto de progreso de ${plant.commonName}",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(116.dp)
                                        .clip(RoundedCornerShape(nestedPhotoRadius))
                                        .clickable { expandedImage = image.imageUrl },
                                    contentScale = ContentScale.Crop
                                )
                                Text(
                                    text = image.createdAt.take(10),
                                    style = AgronomIaTheme.emphasizedTypography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (image.caption.isNotBlank()) {
                                    Text(
                                        text = image.caption,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    expandedImage?.let { image ->
        FullscreenImageDialog(
            Constants.backendUrl(image),
            "Foto de progreso",
            onDismiss = { expandedImage = null },
            authorizationToken = NetworkModule.currentUserToken()
        )
    }
}
