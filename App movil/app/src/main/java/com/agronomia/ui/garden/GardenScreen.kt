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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agronomia.data.remote.ChatProgressImageDto
import com.agronomia.data.remote.IdentifiedPlantDto
import com.agronomia.data.remote.NetworkModule
import com.agronomia.ui.chat.ChatViewModel
import com.agronomia.ui.components.AgronomIaTopBar
import com.agronomia.ui.components.BackendImage
import com.agronomia.ui.components.FullscreenImageDialog
import com.agronomia.ui.theme.LocalAccessibilityState
import com.agronomia.util.Constants

/** Ícono botánico de brote / planta */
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
 * Galería y colección botánica de plantas identificadas con fotos de progreso.
 * Muestra el historial evolutivo de cada especie y permite ingresar a su chat de cuidados.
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

    LaunchedEffect(state.plants) {
        state.plants.forEach { viewModel.loadGallery(it.id) }
    }

    Scaffold(
        topBar = { AgronomIaTopBar() },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = modifier
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Cabecera estilizada de Mi Jardín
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
                        Modifier
                            .fillMaxWidth()
                            .padding(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = if (highContrast) Color(0xFF0E3A1A) else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            } else if (state.plants.isEmpty()) {
                // Estado vacío enriquecido botánicamente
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

/** Cabecera destacada con resumen de la colección botánica */
@Composable
private fun GardenHeader(
    plantCount: Int,
    isLoading: Boolean,
    highContrast: Boolean,
    onRefresh: () -> Unit
) {
    val accentColor = if (highContrast) Color(0xFF0E3A1A) else MaterialTheme.colorScheme.primary
    val iconTint = if (highContrast) Color(0xFF8CE338) else MaterialTheme.colorScheme.primary
    val iconBg = if (highContrast) Color(0xFF0E3A1A) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)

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
                    .clip(CircleShape)
                    .background(iconBg)
                    .then(
                        if (highContrast) Modifier.border(2.dp, Color.Black, CircleShape)
                        else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = SproutIcon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(26.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Mi jardín",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = if (highContrast) FontWeight.ExtraBold else FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = if (plantCount == 1) "1 planta en seguimiento fotográfico"
                           else if (plantCount > 1) "$plantCount plantas en seguimiento fotográfico"
                           else "Progreso y cuidados de tu colección botánica",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        IconButton(
            onClick = onRefresh,
            enabled = !isLoading
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = accentColor
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Actualizar jardín",
                    tint = accentColor
                )
            }
        }
    }
}

/**
 * Estado vacío enriquecido: ilustración botánica, guía informativa y llamado a la acción.
 */
@Composable
private fun GardenEmptyState(
    highContrast: Boolean,
    onScanClick: () -> Unit
) {
    val cardBg = if (highContrast) Color(0xFFFFFFFF) else MaterialTheme.colorScheme.surface
    val borderStroke = if (highContrast) BorderStroke(2.dp, Color.Black)
                       else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = cardBg),
        border = borderStroke
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Emblema botánico central
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(
                        if (highContrast) Color(0xFF0E3A1A)
                        else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    )
                    .then(
                        if (highContrast) Modifier.border(2.dp, Color.Black, CircleShape)
                        else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = SproutIcon,
                    contentDescription = null,
                    tint = if (highContrast) Color(0xFF8CE338) else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(44.dp)
                )
            }

            // Textos descriptivos
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Tu jardín empieza aquí",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = if (highContrast) FontWeight.ExtraBold else FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Identifica tu primera planta con la cámara para crear automáticamente su ficha botánica, recomendaciones de cuidado y galería de evolución.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )
            }

            // Botón principal de acción
            Button(
                onClick = onScanClick,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (highContrast) Color(0xFF0E3A1A) else MaterialTheme.colorScheme.primary,
                    contentColor = if (highContrast) Color(0xFF8CE338) else MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Identificar mi primera planta",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }

            HorizontalDivider(
                color = if (highContrast) Color(0xFF000000) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                thickness = if (highContrast) 1.5.dp else 1.dp
            )

            // Sección educativa: cómo funciona el jardín
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "¿Qué podrás hacer en tu jardín?",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (highContrast) Color(0xFF0E3A1A) else MaterialTheme.colorScheme.primary
                )

                GardenFeatureItem(
                    number = "1",
                    title = "Diagnóstico botánico inmediato",
                    description = "Descubre la especie, nombre científico y requerimientos de luz y agua.",
                    highContrast = highContrast
                )
                GardenFeatureItem(
                    number = "2",
                    title = "Seguimiento fotográfico",
                    description = "Comparte fotos en el chat para registrar el crecimiento y salud de tus plantas.",
                    highContrast = highContrast
                )
                GardenFeatureItem(
                    number = "3",
                    title = "Asistente botánico personalizado",
                    description = "Recibe consejos de poda, abono y solución de plagas según cada espécimen.",
                    highContrast = highContrast
                )
            }
        }
    }
}

/** Ítem descriptivo de características del jardín */
@Composable
private fun GardenFeatureItem(
    number: String,
    title: String,
    description: String,
    highContrast: Boolean
) {
    val stepBg = if (highContrast) Color(0xFFE8F5E9) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    val numberBg = if (highContrast) Color(0xFF0E3A1A) else MaterialTheme.colorScheme.primary
    val numberColor = if (highContrast) Color(0xFF8CE338) else MaterialTheme.colorScheme.onPrimary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(stepBg)
            .then(
                if (highContrast) Modifier.border(1.dp, Color.Black, RoundedCornerShape(12.dp))
                else Modifier
            )
            .padding(10.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(numberBg),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = numberColor
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 16.sp
            )
        }
    }
}

/** Tarjeta visual de planta con galería horizontal y acceso a su conversación */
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
    val cardBg = if (highContrast) Color(0xFFFFFFFF) else MaterialTheme.colorScheme.surface
    val borderStroke = if (highContrast) BorderStroke(2.dp, Color.Black)
                       else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    val accentColor = if (highContrast) Color(0xFF0E3A1A) else MaterialTheme.colorScheme.primary

    OutlinedCard(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = cardBg),
        border = borderStroke,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Fila superior: Identidad de la planta y botón al chat
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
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
                        imageVector = SproutIcon,
                        contentDescription = null,
                        tint = if (highContrast) Color(0xFF8CE338) else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = plant.commonName.ifBlank { plant.scientificName },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (highContrast) FontWeight.ExtraBold else FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = plant.scientificName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = onOpenChat,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (highContrast) Color(0xFF0E3A1A) else MaterialTheme.colorScheme.primary,
                        contentColor = if (highContrast) Color(0xFF8CE338) else MaterialTheme.colorScheme.onPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("Chat", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            // Indicador de fotos de progreso
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "FOTOS DE PROGRESO",
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
                if (images.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (highContrast) Color(0xFFE8F5E9)
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "${images.size} ${if (images.size == 1) "foto" else "fotos"}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Galería o estado vacío de fotos para esta planta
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
                            color = accentColor
                        )
                    }
                }

                images.isEmpty() -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (highContrast) Color(0xFFE8F5E9) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        border = if (highContrast) BorderStroke(1.dp, Color.Black) else null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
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
                                    tint = accentColor
                                )
                            }
                        }
                    }
                }

                else -> {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                                        .clip(RoundedCornerShape(14.dp))
                                        .then(
                                            if (highContrast) Modifier.border(1.5.dp, Color.Black, RoundedCornerShape(14.dp))
                                            else Modifier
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
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (image.caption.isNotBlank()) {
                                    Text(
                                        text = image.caption,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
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
