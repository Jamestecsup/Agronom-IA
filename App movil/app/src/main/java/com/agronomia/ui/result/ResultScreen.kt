package com.agronomia.ui.result

import android.net.Uri
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.agronomia.domain.model.MaterialItem
import com.agronomia.domain.model.PlantResult
import com.agronomia.domain.model.PlantSection
import com.agronomia.domain.model.SpeciesCandidate
import com.agronomia.domain.model.WordMeaning
import com.agronomia.ui.capture.CaptureViewModel
import com.agronomia.ui.capture.IdentificationUiState
import com.agronomia.ui.components.AgronomIaTopBar
import com.agronomia.ui.components.EcoLeafIcon
import com.agronomia.ui.components.FullscreenImageDialog
import com.agronomia.ui.theme.AgronomIaTheme
import com.agronomia.ui.theme.ExpressiveCorners
import com.agronomia.ui.theme.LocalAccessibilityState
import com.agronomia.util.Constants
import okhttp3.Headers
import kotlin.math.roundToInt

@Composable
fun ResultScreen(
    viewModel: CaptureViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val imageUris by viewModel.imageUris.collectAsState()
    val imageUri = imageUris.firstOrNull()
    val scrollState = rememberScrollState()

    val takeAnotherPhoto: () -> Unit = {
        viewModel.clearImages()
        onNavigateBack()
    }

    val topTitle = when (uiState) {
        is IdentificationUiState.Loading -> "Identificando"
        is IdentificationUiState.Success -> "Ficha botánica"
        is IdentificationUiState.Disambiguation -> "Seleccionar especie"
        is IdentificationUiState.QualityWarning -> "Revisión de fotos"
        else -> "Resultado"
    }

    Scaffold(
        topBar = {
            AgronomIaTopBar(
                title = topTitle,
                subtitle = "Agronom-IA · TECSUP",
                scrolled = scrollState.canScrollBackward,
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver al escáner",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when (val state = uiState) {
                IdentificationUiState.Idle -> {
                    MessageContent(
                        title = "Sin foto en análisis",
                        message = "Elige una imagen en el escáner y pulsa Identificar planta.",
                        onTakeAnotherPhoto = onNavigateBack,
                        takeAnotherLabel = "Volver al escáner"
                    )
                }

                IdentificationUiState.Loading -> {
                    LoadingAnalysisCard(imageUri = imageUri)
                }

                is IdentificationUiState.Success -> {
                    SuccessContent(
                        plant = state.plant,
                        imageUri = imageUri,
                        onTakeAnotherPhoto = takeAnotherPhoto
                    )
                }

                is IdentificationUiState.QualityWarning -> {
                    QualityContent(
                        issues = state.issues,
                        onTakeAnotherPhoto = takeAnotherPhoto,
                        onContinue = { viewModel.proceedDespiteQuality() },
                        imageUris = imageUris
                    )
                }

                is IdentificationUiState.Disambiguation -> {
                    DisambiguationContent(
                        candidates = state.candidates,
                        onChoose = { viewModel.chooseCandidate(it) },
                        onTakeAnotherPhoto = takeAnotherPhoto,
                        imageUris = imageUris
                    )
                }

                is IdentificationUiState.Unidentified -> {
                    UnidentifiedContent(
                        message = state.message,
                        onTakeAnotherPhoto = takeAnotherPhoto,
                        imageUris = imageUris
                    )
                }

                is IdentificationUiState.Insufficient -> {
                    MessageContent(
                        title = "Información insuficiente",
                        message = buildString {
                            if (state.plantName.isNotBlank()) {
                                append("Planta identificada: ${state.plantName}.\n\n")
                            }
                            append(state.message)
                        },
                        onTakeAnotherPhoto = takeAnotherPhoto
                    )
                }

                is IdentificationUiState.Error -> {
                    MessageContent(
                        title = "No se pudo identificar la planta",
                        message = state.message,
                        onRetry = { viewModel.identifyCurrentImage() },
                        onTakeAnotherPhoto = takeAnotherPhoto,
                        isError = true
                    )
                }
            }
        }
    }
}

/**
 * Estado de espera larga (> 5s): contenedor expresivo con vista previa, ícono orgánico animado
 * e indicador de progreso lineal redondeado (`feedback.md`: espera larga -> Progress indicator).
 */
@Composable
private fun LoadingAnalysisCard(imageUri: Uri?) {
    val highContrast = LocalAccessibilityState.current.highContrast
    val pulseTransition = rememberInfiniteTransition(label = "LeafPulse")
    val badgeScale by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "BadgeScale"
    )

    val cardRadius = ExpressiveCorners.ExtraLarge // 28dp
    val cardPadding = 20.dp
    val photoRadius = ExpressiveCorners.nestedRadius(cardRadius, cardPadding) // 8dp -> use 12dp if 16dp pad

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(cardRadius),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = if (highContrast) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.outline)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(cardPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (imageUri != null) {
                AsyncImage(
                    model = imageUri,
                    contentDescription = "Foto en análisis",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                        .clip(RoundedCornerShape(photoRadius.coerceAtLeast(12.dp)))
                )
            }

            val badgeShape = RoundedCornerShape(
                topStart = ExpressiveCorners.ExtraLarge,
                topEnd = ExpressiveCorners.Small,
                bottomEnd = ExpressiveCorners.ExtraLarge,
                bottomStart = ExpressiveCorners.Medium
            )
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .scale(if (highContrast) 1f else badgeScale)
                    .clip(badgeShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = EcoLeafIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(32.dp)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Analizando tu planta",
                    style = AgronomIaTheme.emphasizedTypography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Consultando Pl@ntNet y preparando tu ficha de cuidados personalizada con IA…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.secondaryContainer,
                strokeCap = StrokeCap.Round
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SuccessContent(
    plant: PlantResult,
    imageUri: Uri?,
    onTakeAnotherPhoto: () -> Unit
) {
    val highContrast = LocalAccessibilityState.current.highContrast
    var expandedImage by remember { mutableStateOf<Any?>(null) }
    var selectedTerm by remember { mutableStateOf<WordMeaning?>(null) }

    val heroOuterRadius = ExpressiveCorners.ExtraLarge // 28dp
    val heroPadding = 16.dp
    val heroInnerRadius = ExpressiveCorners.nestedRadius(heroOuterRadius, heroPadding) // 12dp

    // Tarjeta Hero de la especie identificada
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(heroOuterRadius),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = if (highContrast) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.outline)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(heroPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (imageUri != null) {
                AsyncImage(
                    model = imageUri,
                    contentDescription = "Foto de la planta identificada (toca para ampliar)",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(228.dp)
                        .clip(RoundedCornerShape(heroInnerRadius))
                        .clickable { expandedImage = imageUri }
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = plant.commonName.ifBlank {
                        plant.scientificName.ifBlank { "Planta identificada" }
                    },
                    style = AgronomIaTheme.emphasizedTypography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (plant.scientificName.isNotBlank()) {
                    Text(
                        text = plant.scientificName,
                        style = MaterialTheme.typography.titleMedium,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "Confianza ${(plant.confidence * 100).roundToInt()} %",
                        style = AgronomIaTheme.emphasizedTypography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                if (plant.family.isNotBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = "Familia ${plant.family}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Información orientativa generada por IA. Toca las palabras subrayadas para ver su glosario.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    plant.sections.forEach { section ->
        SectionCard(
            section = section,
            onTermClick = { selectedTerm = it }
        )
    }

    GeneralTipsCard()

    selectedTerm?.let { term ->
        GlossaryTermDialog(term = term, onDismiss = { selectedTerm = null })
    }

    expandedImage?.let { image ->
        FullscreenImageDialog(
            image = image,
            contentDescription = "Foto ampliada",
            onDismiss = { expandedImage = null }
        )
    }

    OutlinedButton(
        onClick = onTakeAnotherPhoto,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        border = BorderStroke(
            width = if (highContrast) 2.dp else 1.dp,
            color = MaterialTheme.colorScheme.outline
        )
    ) {
        Text(
            text = "Identificar otra planta",
            style = AgronomIaTheme.emphasizedTypography.labelLarge
        )
    }

    Spacer(modifier = Modifier.height(8.dp))
}

private data class CategoryVisual(
    val lightAccent: Color,
    val darkAccent: Color,
    val badgeSymbol: String
)

private val CATEGORY_VISUALS: Map<String, CategoryVisual> = mapOf(
    "description" to CategoryVisual(Color(0xFF365E3D), Color(0xFFA5D6AC), "Ficha"),
    "light" to CategoryVisual(Color(0xFF8A5100), Color(0xFFFFBA4B), "Luz"),
    "watering" to CategoryVisual(Color(0xFF0B57A4), Color(0xFF8CC4FF), "Agua"),
    "soil" to CategoryVisual(Color(0xFF5D4037), Color(0xFFDDB6A6), "Suelo"),
    "climate" to CategoryVisual(Color(0xFF006874), Color(0xFF7AD4E0), "Clima"),
    "flowering" to CategoryVisual(Color(0xFFA0114B), Color(0xFFFFACC7), "Flor"),
    "uses" to CategoryVisual(Color(0xFFA83E00), Color(0xFFFFB590), "Usos"),
    "care" to CategoryVisual(Color(0xFF206A2E), Color(0xFF8CD895), "Cuidado")
)

@Composable
private fun resolveCategoryAccent(key: String): Pair<Color, String> {
    val highContrast = LocalAccessibilityState.current.highContrast
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val visual = CATEGORY_VISUALS[key] ?: CategoryVisual(
        lightAccent = Color(0xFF365E3D),
        darkAccent = Color(0xFFA5D6AC),
        badgeSymbol = "Guía"
    )
    val color = when {
        highContrast -> MaterialTheme.colorScheme.primary
        isDark -> visual.darkAccent
        else -> visual.lightAccent
    }
    return color to visual.badgeSymbol
}

@Composable
private fun GlossaryTermDialog(
    term: WordMeaning,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(ExpressiveCorners.ExtraLarge),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = term.word,
                style = AgronomIaTheme.emphasizedTypography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Text(
                text = term.meaning,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Entendido",
                    style = AgronomIaTheme.emphasizedTypography.labelLarge
                )
            }
        }
    )
}

@Composable
private fun QualityContent(
    issues: List<String>,
    onTakeAnotherPhoto: () -> Unit,
    onContinue: () -> Unit,
    imageUris: List<Uri>
) {
    val highContrast = LocalAccessibilityState.current.highContrast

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
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(ExpressiveCorners.Medium))
                        .background(MaterialTheme.colorScheme.tertiaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Revisa tus fotos",
                        style = AgronomIaTheme.emphasizedTypography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Mejorar estos puntos aumentará la precisión:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                issues.forEach { issue ->
                    Text(
                        text = "• $issue",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            UploadedPhotosStrip(imageUris)

            // Jerarquía M3: alternativa a la izquierda/abajo, acción principal llena
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onTakeAnotherPhoto,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    border = BorderStroke(
                        width = if (highContrast) 2.dp else 1.dp,
                        color = MaterialTheme.colorScheme.outline
                    )
                ) {
                    Text("Otra foto", maxLines = 1)
                }
                Button(
                    onClick = onContinue,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Text(
                        text = "Continuar",
                        style = AgronomIaTheme.emphasizedTypography.labelLarge,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun UploadedPhotosStrip(imageUris: List<Uri>) {
    if (imageUris.isEmpty()) return
    var expandedImage by remember { mutableStateOf<Uri?>(null) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Tus fotos (toca para ampliar)",
            style = AgronomIaTheme.emphasizedTypography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(imageUris, key = { it.toString() }) { uri ->
                AsyncImage(
                    model = uri,
                    contentDescription = "Tu foto (toca para ampliar)",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(92.dp)
                        .clip(RoundedCornerShape(ExpressiveCorners.Medium))
                        .clickable { expandedImage = uri }
                )
            }
        }
    }

    expandedImage?.let { uri ->
        FullscreenImageDialog(
            image = uri,
            contentDescription = "Tu foto ampliada",
            onDismiss = { expandedImage = null }
        )
    }
}

@Suppress("DEPRECATION")
@Composable
private fun GuideCard(forDisambiguation: Boolean = true) {
    val highContrast = LocalAccessibilityState.current.highContrast
    var selectedTerm by remember { mutableStateOf<WordMeaning?>(null) }

    val guideText = remember(forDisambiguation) {
        if (forDisambiguation) {
            Constants.DISAMBIGUATION_GUIDE_TEXT
        } else {
            "No se reconoció ninguna planta. Para identificarla mejor, toma estas fotos:\n\n" +
                Constants.DISAMBIGUATION_GUIDE_TEXT.substringAfter("\n\n")
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(ExpressiveCorners.LargeIncreased),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = if (highContrast) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.outline)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        }
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Cómo tomar una mejor foto",
                style = AgronomIaTheme.emphasizedTypography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            val primaryColor = MaterialTheme.colorScheme.primary
            val guideStyle = SpanStyle(
                color = primaryColor,
                background = if (highContrast) Color(0xFFFFEA00) else Color.Transparent,
                fontWeight = FontWeight.Bold,
                textDecoration = TextDecoration.Underline
            )
            val annotated = remember(guideText, primaryColor, highContrast) {
                buildAnnotatedText(
                    guideText,
                    Constants.DISAMBIGUATION_GUIDE_TERMS,
                    guideStyle
                )
            }
            val terms = Constants.DISAMBIGUATION_GUIDE_TERMS
            ClickableText(
                text = annotated,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface
                ),
                onClick = { offset ->
                    annotated.getStringAnnotations("term", offset, offset)
                        .firstOrNull()?.let { annotation ->
                            terms.find { it.word == annotation.item }
                                ?.let { selectedTerm = it }
                        }
                }
            )
        }
    }

    selectedTerm?.let { term ->
        GlossaryTermDialog(term = term, onDismiss = { selectedTerm = null })
    }
}

@Composable
private fun UnidentifiedContent(
    message: String,
    onTakeAnotherPhoto: () -> Unit,
    imageUris: List<Uri>
) {
    val highContrast = LocalAccessibilityState.current.highContrast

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
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "No se pudo identificar",
                style = AgronomIaTheme.emphasizedTypography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            UploadedPhotosStrip(imageUris)
        }
    }

    GuideCard(forDisambiguation = false)

    Button(
        onClick = onTakeAnotherPhoto,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
    ) {
        Text(
            text = "Tomar otra foto",
            style = AgronomIaTheme.emphasizedTypography.labelLarge
        )
    }
}

@Composable
private fun DisambiguationContent(
    candidates: List<SpeciesCandidate>,
    onChoose: (SpeciesCandidate) -> Unit,
    onTakeAnotherPhoto: () -> Unit,
    imageUris: List<Uri>
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "¿Cuál es tu planta?",
            style = AgronomIaTheme.emphasizedTypography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Encontramos especies muy parecidas. Compara las fotos de referencia y elige la tuya:",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    UploadedPhotosStrip(imageUris)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        candidates.forEach { candidate ->
            CandidateCard(
                candidate = candidate,
                onChoose = { onChoose(candidate) }
            )
        }
    }

    GuideCard(forDisambiguation = true)

    OutlinedButton(
        onClick = onTakeAnotherPhoto,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
    ) {
        Text("Tomar mejores fotos")
    }
}

@Suppress("DEPRECATION")
@Composable
private fun CandidateCard(
    candidate: SpeciesCandidate,
    onChoose: () -> Unit
) {
    val highContrast = LocalAccessibilityState.current.highContrast
    val displayName = candidate.commonNames.firstOrNull().orEmpty()
        .ifBlank { candidate.scientificName }
    val extraNames = candidate.commonNames.drop(1).take(2)
    var expandedImage by remember { mutableStateOf(false) }
    var selectedTerm by remember { mutableStateOf<WordMeaning?>(null) }

    val cardRadius = ExpressiveCorners.LargeIncreased // 20dp
    val cardPadding = 16.dp
    val thumbRadius = ExpressiveCorners.Medium // 12dp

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
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(cardPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (candidate.imageUrl.isNotBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(candidate.imageUrl)
                            .headers(
                                Headers.Builder()
                                    .add("User-Agent", Constants.WIKIMEDIA_USER_AGENT)
                                    .build()
                            )
                            .build(),
                        contentDescription = "Foto de referencia: $displayName (toca para ampliar)",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(96.dp)
                            .clip(RoundedCornerShape(thumbRadius))
                            .clickable { expandedImage = true }
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = displayName,
                        style = AgronomIaTheme.emphasizedTypography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (extraNames.isNotEmpty()) {
                        Text(
                            text = "También: ${extraNames.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (candidate.scientificName.isNotBlank()) {
                        Text(
                            text = buildString {
                                append(candidate.scientificName)
                                if (candidate.authorship.isNotBlank()) {
                                    append(" ").append(candidate.authorship)
                                }
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontStyle = FontStyle.Italic,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (candidate.family.isNotBlank()) {
                        Text(
                            text = "Familia: ${candidate.family}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            if (candidate.hint.isNotBlank()) {
                val primaryColor = MaterialTheme.colorScheme.primary
                val hintStyle = SpanStyle(
                    color = primaryColor,
                    background = if (highContrast) Color(0xFFFFEA00) else Color.Transparent,
                    fontWeight = FontWeight.Bold,
                    textDecoration = TextDecoration.Underline
                )
                val annotatedHint = remember(candidate.hint, candidate.hintTerms, primaryColor, highContrast) {
                    buildAnnotatedText(candidate.hint, candidate.hintTerms, hintStyle)
                }
                ClickableText(
                    text = annotatedHint,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    onClick = { offset ->
                        annotatedHint.getStringAnnotations("term", offset, offset)
                            .firstOrNull()?.let { annotation ->
                                candidate.hintTerms.find { it.word == annotation.item }
                                    ?.let { selectedTerm = it }
                            }
                    }
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Similitud visual",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${(candidate.confidence * 100).roundToInt()} %",
                        style = AgronomIaTheme.emphasizedTypography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                LinearProgressIndicator(
                    progress = { candidate.confidence.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.secondaryContainer,
                    strokeCap = StrokeCap.Round
                )
            }

            Button(
                onClick = onChoose,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                Text(
                    text = "Elegir esta planta",
                    style = AgronomIaTheme.emphasizedTypography.labelLarge
                )
            }
        }
    }

    if (expandedImage && candidate.imageUrl.isNotBlank()) {
        FullscreenImageDialog(
            image = candidate.imageUrl,
            contentDescription = "Foto de referencia ampliada: $displayName",
            onDismiss = { expandedImage = false },
            userAgent = Constants.WIKIMEDIA_USER_AGENT
        )
    }

    selectedTerm?.let { term ->
        GlossaryTermDialog(term = term, onDismiss = { selectedTerm = null })
    }
}

@Composable
private fun GeneralTipsCard() {
    val highContrast = LocalAccessibilityState.current.highContrast
    val tips = listOf(
        "Riega cuando el sustrato esté seco al tacto y evita encharcar la maceta.",
        "Dale luz natural abundante y protégela de corrientes de aire fuertes.",
        "Revisa hojas y tallos cada semana: retira lo seco y actúa pronto ante plagas."
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(ExpressiveCorners.LargeIncreased),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(
                alpha = if (highContrast) 1f else 0.55f
            )
        ),
        border = if (highContrast) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.outline)
        } else {
            null
        }
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = EcoLeafIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Consejos generales",
                    style = AgronomIaTheme.emphasizedTypography.titleMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            tips.forEach { tip ->
                Text(
                    text = "• $tip",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }
}

@Suppress("DEPRECATION")
@Composable
private fun SectionCard(
    section: PlantSection,
    onTermClick: (WordMeaning) -> Unit
) {
    if (section.body.isBlank()) return
    val highContrast = LocalAccessibilityState.current.highContrast
    val (accent, badgeSymbol) = resolveCategoryAccent(section.key)

    val outerRadius = ExpressiveCorners.LargeIncreased // 20dp
    val outerPadding = 16.dp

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
                accent.copy(alpha = 0.32f)
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(outerPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(ExpressiveCorners.Small),
                    color = if (highContrast) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        accent.copy(alpha = 0.14f)
                    }
                ) {
                    Text(
                        text = badgeSymbol,
                        style = AgronomIaTheme.emphasizedTypography.labelSmall,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Text(
                    text = section.title.ifBlank { section.key },
                    style = AgronomIaTheme.emphasizedTypography.titleMedium,
                    color = accent,
                    modifier = Modifier.weight(1f)
                )
            }

            val highlightStyle = SpanStyle(
                color = accent,
                background = if (highContrast) Color(0xFFFFEA00) else Color.Transparent,
                fontWeight = FontWeight.Bold,
                textDecoration = TextDecoration.Underline
            )
            val annotated = remember(section.body, section.terms, accent, highContrast) {
                buildAnnotatedText(section.body, section.terms, highlightStyle)
            }
            ClickableText(
                text = annotated,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface
                ),
                onClick = { offset ->
                    annotated.getStringAnnotations("term", offset, offset)
                        .firstOrNull()?.let { annotation ->
                            section.terms.find { it.word == annotation.item }
                                ?.let(onTermClick)
                        }
                }
            )

            if (section.materials.isNotEmpty()) {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                )
                Text(
                    text = "Materiales y alternativas",
                    style = AgronomIaTheme.emphasizedTypography.titleSmall,
                    color = accent
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    section.materials.forEach { item ->
                        MaterialChip(item = item, accent = accent)
                    }
                }
            }
        }
    }
}

@Composable
private fun MaterialChip(item: MaterialItem, accent: Color) {
    val highContrast = LocalAccessibilityState.current.highContrast
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(ExpressiveCorners.Medium),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = if (highContrast) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.outline)
        } else {
            BorderStroke(1.dp, accent.copy(alpha = 0.22f))
        }
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = item.name,
                style = AgronomIaTheme.emphasizedTypography.bodyMedium,
                color = accent
            )
            if (item.detail.isNotBlank()) {
                Text(
                    text = item.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun buildAnnotatedText(
    body: String,
    terms: List<WordMeaning>,
    highlight: SpanStyle
): AnnotatedString {
    val builder = AnnotatedString.Builder()
    builder.append(body)
    if (terms.isEmpty()) return builder.toAnnotatedString()

    val lowerBody = body.lowercase()
    val used = mutableListOf<IntRange>()
    terms.sortedByDescending { it.word.length }.forEach { term ->
        val word = term.word.trim()
        if (word.length < 3) return@forEach
        val lowerWord = word.lowercase()
        var from = 0
        while (true) {
            val found = lowerBody.indexOf(lowerWord, from)
            if (found < 0) break
            val end = found + word.length
            val beforeOk = found == 0 || !lowerBody[found - 1].isLetterOrDigit()
            val afterOk = end >= lowerBody.length || !lowerBody[end].isLetterOrDigit()
            val overlaps = used.any { it.first < end && found < it.last }
            if (beforeOk && afterOk && !overlaps) {
                builder.addStyle(highlight, found, end)
                builder.addStringAnnotation("term", word, found, end)
                used.add(found until end)
            }
            from = end
        }
    }
    return builder.toAnnotatedString()
}

@Composable
private fun MessageContent(
    title: String,
    message: String,
    onTakeAnotherPhoto: () -> Unit,
    onRetry: (() -> Unit)? = null,
    takeAnotherLabel: String = "Tomar otra foto",
    isError: Boolean = false
) {
    val highContrast = LocalAccessibilityState.current.highContrast
    val badgeBg = if (isError) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val badgeFg = if (isError) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(ExpressiveCorners.Large))
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isError) Icons.Filled.Warning else Icons.Filled.Info,
                    contentDescription = null,
                    tint = badgeFg,
                    modifier = Modifier.size(28.dp)
                )
            }

            Text(
                text = title,
                style = AgronomIaTheme.emphasizedTypography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            if (onRetry != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onTakeAnotherPhoto,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        border = BorderStroke(
                            width = if (highContrast) 2.dp else 1.dp,
                            color = MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Text(takeAnotherLabel, maxLines = 1)
                    }

                    Button(
                        onClick = onRetry,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Text(
                            text = "Reintentar",
                            style = AgronomIaTheme.emphasizedTypography.labelLarge,
                            maxLines = 1
                        )
                    }
                }
            } else {
                Button(
                    onClick = onTakeAnotherPhoto,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(
                        text = takeAnotherLabel,
                        style = AgronomIaTheme.emphasizedTypography.labelLarge
                    )
                }
            }
        }
    }
}
