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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.agronomia.data.remote.ChatProgressImageDto
import com.agronomia.data.remote.IdentifiedPlantDto
import com.agronomia.data.remote.NetworkModule
import com.agronomia.ui.chat.ChatViewModel
import com.agronomia.ui.components.AgronomIaTopBar
import com.agronomia.ui.components.BackendImage
import com.agronomia.ui.components.FullscreenImageDialog
import com.agronomia.ui.theme.AgronomIaTheme
import com.agronomia.ui.theme.ExpressiveCorners
import com.agronomia.ui.theme.LocalAccessibilityState
import com.agronomia.util.Constants

/** Ícono botánico de brote / planta (conservado de `main`) */
private val SproutIcon: ImageVector
    get() {
        if (_sproutIcon != null) return _sproutIcon!!
        _sproutIcon = ImageVector.Builder(
            name = "Sprout",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 22f)
                lineTo(12f, 13f)
                curveTo(12f, 9.5f, 14.5f, 6.5f, 21f, 5.5f)
                curveTo(21f, 12f, 17f, 14.5f, 14f, 15f)
                lineTo(14f, 22f)
                close()
                moveTo(12f, 13.5f)
                curveTo(12f, 9.5f, 9.5f, 6.5f, 3f, 5.5f)
                curveTo(3f, 12f, 7f, 14.5f, 10f, 15f)
                lineTo(10f, 22f)
                lineTo(12f, 22f)
                close()
            }
        }.build()
        return _sproutIcon!!
    }
private var _sproutIcon: ImageVector? = null

/**
 * Galería y colección botánica M3 Expressive:
 * conserva íntegramente las funciones de `main` (`onNavigateToScan`, guía de 3 pasos en estado vacío,
 * contador de plantas y galería de evolución por planta) aplicando jerarquía de superficies y redondez óptica.
 */
@Composable
fun GardenScreen(
    viewModel: ChatViewModel,
    onOpenChat: (String) -> Unit,
    onNavigateToScan: () -> Unit = {},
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
            AgronomIaTopBar(scrolled = listState.canScrollBackward)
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                GardenHeader(
                    plantCount = state.plants.size,
                    isLoading = state.loadingPlants,
                    highContrast = highContrast,
                    onRefresh = { viewModel.refreshPlants() }
                )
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
                    GardenEmptyState(
                        highContrast = highContrast,
                        onScanClick = onNavigateToScan
                    )
                }
            } else {
                items(state.plants, key = { "garden_${it.id}" }) { plant ->
                    GardenPlantCard(
                        plant = plant,
                        images = state.progressImagesByPlant[plant.id].orEmpty(),
                        loading = plant.id in state.loadingGalleryPlantIds,
                        highContrast = highContrast,
                        onRetry = { viewModel.loadGallery(plant.id, force = true) },
                        onOpenChat = { onOpenChat(plant.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun GardenHeader(
    plantCount: Int,
    isLoading: Boolean,
    highContrast: Boolean,
    onRefresh: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(ExpressiveCorners.Medium))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .then(
                        if (highContrast) {
                            Modifier.border(
                                2.dp,
                                MaterialTheme.colorScheme.outline,
                                RoundedCornerShape(ExpressiveCorners.Medium)
                            )
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = SproutIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(24.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Mi jardín",
                    style = AgronomIaTheme.emphasizedTypography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = when {
                        plantCount == 1 -> "1 planta en seguimiento fotográfico"
                        plantCount > 1 -> "$plantCount plantas en seguimiento fotográfico"
                        else -> "Progreso y cuidados de tu colección botánica"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        FilledTonalIconButton(
            onClick = onRefresh,
            enabled = !isLoading,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            )
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Actualizar jardín"
                )
            }
        }
    }
}

@Composable
private fun GardenEmptyState(
    highContrast: Boolean,
    onScanClick: () -> Unit
) {
    val outerRadius = ExpressiveCorners.ExtraLarge // 28dp
    val outerPadding = 20.dp
    val nestedRadius = ExpressiveCorners.Medium // 12dp

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(outerRadius),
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
                .padding(outerPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val badgeShape = RoundedCornerShape(
                topStart = ExpressiveCorners.ExtraLargeIncreased,
                topEnd = ExpressiveCorners.Small,
                bottomEnd = ExpressiveCorners.ExtraLargeIncreased,
                bottomStart = ExpressiveCorners.Large
            )
            Box(
                modifier = Modifier
                    .size(76.dp)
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
                    imageVector = SproutIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(38.dp)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Tu jardín empieza aquí",
                    style = AgronomIaTheme.emphasizedTypography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Identifica tu primera planta con la cámara para crear automáticamente su ficha botánica, recomendaciones de cuidado y galería de evolución.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            Button(
                onClick = onScanClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Identificar mi primera planta",
                    style = AgronomIaTheme.emphasizedTypography.labelLarge
                )
            }

            HorizontalDivider(
                color = if (highContrast) {
                    MaterialTheme.colorScheme.outline
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                },
                thickness = if (highContrast) 2.dp else 1.dp
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "¿Qué podrás hacer en tu jardín?",
                    style = AgronomIaTheme.emphasizedTypography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )

                GardenFeatureItem(
                    number = "1",
                    title = "Diagnóstico botánico inmediato",
                    description = "Descubre la especie, nombre científico y requerimientos de luz y agua.",
                    nestedRadius = nestedRadius,
                    highContrast = highContrast
                )
                GardenFeatureItem(
                    number = "2",
                    title = "Seguimiento fotográfico",
                    description = "Comparte fotos en el chat para registrar el crecimiento y salud de tus plantas.",
                    nestedRadius = nestedRadius,
                    highContrast = highContrast
                )
                GardenFeatureItem(
                    number = "3",
                    title = "Asistente botánico personalizado",
                    description = "Recibe consejos de poda, abono y solución de plagas según cada espécimen.",
                    nestedRadius = nestedRadius,
                    highContrast = highContrast
                )
            }
        }
    }
}

@Composable
private fun GardenFeatureItem(
    number: String,
    title: String,
    description: String,
    nestedRadius: androidx.compose.ui.unit.Dp,
    highContrast: Boolean
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(nestedRadius),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = if (highContrast) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
        } else {
            null
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = number,
                    style = AgronomIaTheme.emphasizedTypography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = AgronomIaTheme.emphasizedTypography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun GardenPlantCard(
    plant: IdentifiedPlantDto,
    images: List<ChatProgressImageDto>,
    loading: Boolean,
    highContrast: Boolean,
    onRetry: () -> Unit,
    onOpenChat: () -> Unit
) {
    var expandedImage by remember { mutableStateOf<String?>(null) }
    val cardRadius = ExpressiveCorners.ExtraLarge // 28dp
    val cardPadding = 16.dp
    val nestedRadius = ExpressiveCorners.nestedRadius(cardRadius, cardPadding) // 12dp

    Card(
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
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(cardPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(nestedRadius))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .then(
                            if (highContrast) {
                                Modifier.border(
                                    1.5.dp,
                                    MaterialTheme.colorScheme.outline,
                                    RoundedCornerShape(nestedRadius)
                                )
                            } else {
                                Modifier
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = SproutIcon,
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
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Chat",
                        style = AgronomIaTheme.emphasizedTypography.labelLarge
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            HorizontalDivider(
                thickness = if (highContrast) 1.5.dp else 1.dp,
                color = if (highContrast) {
                    MaterialTheme.colorScheme.outline
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                }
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
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = "${images.size} ${if (images.size == 1) "foto" else "fotos"}",
                            style = AgronomIaTheme.emphasizedTypography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            when {
                loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp),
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
                        shape = RoundedCornerShape(nestedRadius),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = if (highContrast) {
                            BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
                        } else {
                            null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Aún no hay fotos compartidas. Envía una en el chat para ver su evolución.",
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            IconButton(onClick = onRetry) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "Actualizar galería",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                else -> {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(images, key = { it.id }) { image ->
                            Column(
                                modifier = Modifier.width(136.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(116.dp)
                                        .clip(RoundedCornerShape(nestedRadius))
                                        .then(
                                            if (highContrast) {
                                                Modifier.border(
                                                    1.5.dp,
                                                    MaterialTheme.colorScheme.outline,
                                                    RoundedCornerShape(nestedRadius)
                                                )
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .clickable { expandedImage = image.imageUrl }
                                ) {
                                    BackendImage(
                                        imageRef = image.imageUrl,
                                        contentDescription = "Foto de progreso de ${plant.commonName}",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                }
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
