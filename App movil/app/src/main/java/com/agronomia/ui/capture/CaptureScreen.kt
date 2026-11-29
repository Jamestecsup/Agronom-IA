package com.agronomia.ui.capture

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.agronomia.ui.components.AgronomIaTopBar
import com.agronomia.ui.components.EcoLeafIcon
import com.agronomia.ui.components.FullscreenImageDialog
import com.agronomia.ui.theme.AgronomIaTheme
import com.agronomia.ui.theme.ExpressiveCorners
import com.agronomia.ui.theme.LocalAccessibilityState
import com.agronomia.util.Constants
import com.agronomia.util.ImageUtils
import java.io.File

/** Ícono vectorial de Cámara (20dp M3 button icon spec) */
private val CameraActionIcon: ImageVector
    get() {
        if (_cameraActionIcon != null) return _cameraActionIcon!!
        _cameraActionIcon = ImageVector.Builder(
            name = "CameraAction",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(9f, 3f)
                lineTo(7.17f, 5f)
                lineTo(4f, 5f)
                curveTo(2.9f, 5f, 2f, 5.9f, 2f, 7f)
                lineTo(2f, 19f)
                curveTo(2f, 20.1f, 2.9f, 21f, 4f, 21f)
                lineTo(20f, 21f)
                curveTo(21.1f, 21f, 22f, 20.1f, 22f, 19f)
                lineTo(22f, 7f)
                curveTo(22f, 5.9f, 21.1f, 5f, 20f, 5f)
                lineTo(16.83f, 5f)
                lineTo(15f, 3f)
                lineTo(9f, 3f)
                close()
                moveTo(12f, 18f)
                curveTo(9.24f, 18f, 7f, 15.76f, 7f, 13f)
                curveTo(7f, 10.24f, 9.24f, 8f, 12f, 8f)
                curveTo(14.76f, 8f, 17f, 10.24f, 17f, 13f)
                curveTo(17f, 15.76f, 14.76f, 18f, 12f, 18f)
                close()
                moveTo(12f, 10f)
                curveTo(10.34f, 10f, 9f, 11.34f, 9f, 13f)
                curveTo(9f, 14.66f, 10.34f, 16f, 12f, 16f)
                curveTo(13.66f, 16f, 15f, 14.66f, 15f, 13f)
                curveTo(15f, 11.34f, 13.66f, 10f, 12f, 10f)
                close()
            }
        }.build()
        return _cameraActionIcon!!
    }
private var _cameraActionIcon: ImageVector? = null

/** Ícono vectorial de Galería / Fotos (20dp M3 button icon spec) */
private val GalleryActionIcon: ImageVector
    get() {
        if (_galleryActionIcon != null) return _galleryActionIcon!!
        _galleryActionIcon = ImageVector.Builder(
            name = "GalleryAction",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(19f, 3f)
                lineTo(5f, 3f)
                curveTo(3.9f, 3f, 3f, 3.9f, 3f, 5f)
                lineTo(3f, 19f)
                curveTo(3f, 20.1f, 3.9f, 21f, 5f, 21f)
                lineTo(19f, 21f)
                curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f)
                lineTo(21f, 5f)
                curveTo(21f, 3.9f, 20.1f, 3f, 19f, 3f)
                close()
                moveTo(19f, 19f)
                lineTo(5f, 19f)
                lineTo(5f, 5f)
                lineTo(19f, 5f)
                lineTo(19f, 19f)
                close()
                moveTo(13.96f, 12.29f)
                lineTo(11.21f, 15.83f)
                lineTo(9.25f, 13.47f)
                lineTo(6.5f, 17f)
                lineTo(17.5f, 17f)
                lineTo(13.96f, 12.29f)
                close()
            }
        }.build()
        return _galleryActionIcon!!
    }
private var _galleryActionIcon: ImageVector? = null

private fun createCameraImageUri(context: Context): Uri {
    val imagesDir = File(context.cacheDir, "images").apply { mkdirs() }
    val file = File.createTempFile("capture_", ".jpg", imagesDir)
    return FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CaptureScreen(
    viewModel: CaptureViewModel,
    onNavigateToResult: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val imageUris by viewModel.imageUris.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val organs by viewModel.organs.collectAsState()
    val highContrast = LocalAccessibilityState.current.highContrast
    val scrollState = rememberScrollState()

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var showCameraRationale by remember { mutableStateOf(false) }

    fun addUrisWithFeedback(picked: List<Uri>) {
        if (picked.isEmpty()) return
        val added = viewModel.onImagesAdded(picked)
        if (added < picked.size) {
            val message = if (added == 0) {
                "Límite de ${ImageUtils.MAX_IMAGES} fotos alcanzado. Quita alguna para agregar más."
            } else {
                "Se agregaron $added de ${picked.size} fotos (máximo ${ImageUtils.MAX_IMAGES})."
            }
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(ImageUtils.MAX_IMAGES)
    ) { uris -> addUrisWithFeedback(uris) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (success && uri != null) {
            if (ImageUtils.uriHasContent(context, uri)) {
                if (viewModel.onCameraPhotoTaken(uri) == 0) {
                    Toast.makeText(
                        context,
                        "Límite de ${ImageUtils.MAX_IMAGES} fotos alcanzado. Quita alguna para agregar más.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            } else {
                Toast.makeText(
                    context,
                    "La foto salió vacía en este emulador. Elige de la galería.",
                    Toast.LENGTH_LONG
                ).show()
                galleryLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            val uri = createCameraImageUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            Toast.makeText(
                context,
                "Sin permiso de cámara no se pueden tomar fotos. Puedes usar la Galería.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun launchCamera() {
        if (imageUris.size >= ImageUtils.MAX_IMAGES) {
            Toast.makeText(
                context,
                "Límite de ${ImageUtils.MAX_IMAGES} fotos alcanzado. Quita alguna para agregar más.",
                Toast.LENGTH_LONG
            ).show()
            return
        }
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            val uri = createCameraImageUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            val activity = context as? Activity
            val needsRationale = activity?.let {
                ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.CAMERA)
            } ?: false
            if (needsRationale) {
                showCameraRationale = true
            } else {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }

    fun openGallery() {
        galleryLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    if (showCameraRationale) {
        AlertDialog(
            onDismissRequest = { showCameraRationale = false },
            shape = RoundedCornerShape(ExpressiveCorners.ExtraLarge),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = {
                Text(
                    text = "Permiso de cámara",
                    style = AgronomIaTheme.emphasizedTypography.headlineSmall
                )
            },
            text = {
                Text(
                    text = "Agronom-IA usa la cámara para fotografiar la planta a identificar " +
                        "(ideal: flor, hoja y tallo). Sin este permiso solo podrás elegir imágenes de la galería.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            dismissButton = {
                TextButton(onClick = { showCameraRationale = false }) {
                    Text("Ahora no")
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCameraRationale = false
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                ) {
                    Text("Permitir", style = AgronomIaTheme.emphasizedTypography.labelLarge)
                }
            }
        )
    }

    Scaffold(
        topBar = {
            AgronomIaTopBar(scrolled = scrollState.canScrollBackward)
        },
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            AnimatedVisibility(
                visible = imageUris.isNotEmpty(),
                enter = fadeIn(animationSpec = AgronomIaTheme.motionScheme.fastEffects()),
                exit = fadeOut(animationSpec = AgronomIaTheme.motionScheme.fastEffects())
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        ExtendedFloatingActionButton(
                            onClick = {
                                viewModel.identifyCurrentImage()
                                onNavigateToResult()
                            },
                            shape = RoundedCornerShape(ExpressiveCorners.LargeIncreased),
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.fillMaxWidth(),
                            icon = {
                                if (uiState is IdentificationUiState.Loading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.Search,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            },
                            text = {
                                Text(
                                    text = when {
                                        uiState is IdentificationUiState.Loading -> "Identificando…"
                                        imageUris.size > 1 -> "Identificar (${imageUris.size} fotos)"
                                        else -> "Identificar planta"
                                    },
                                    style = AgronomIaTheme.emphasizedTypography.labelLarge
                                )
                            }
                        )
                    }
                }
            }
        },
        modifier = modifier
    ) { innerPadding ->
        var expandedImage by remember { mutableStateOf<Uri?>(null) }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.Start
        ) {
            val firstUri = imageUris.firstOrNull()
            if (firstUri == null) {
                // Hero vacío M3 Expressive: contenedor ExtraLarge (28dp) con forma orgánica interna
                val heroRadius = ExpressiveCorners.ExtraLarge
                val heroPadding = 20.dp
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(heroRadius),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    border = if (highContrast) {
                        BorderStroke(2.dp, MaterialTheme.colorScheme.outline)
                    } else {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    },
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(heroPadding),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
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
                                            Modifier.border(
                                                2.dp,
                                                MaterialTheme.colorScheme.outline,
                                                badgeShape
                                            )
                                        } else {
                                            Modifier
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = EcoLeafIcon,
                                    contentDescription = null,
                                    modifier = Modifier.size(32.dp),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Conoce tu planta",
                                    style = AgronomIaTheme.emphasizedTypography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Toma o elige fotos nítidas para identificar la especie y recibir su ficha de cuidados.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "Hasta ${ImageUtils.MAX_IMAGES} fotos",
                                "Flor",
                                "Hoja",
                                "Tallo"
                            ).forEachIndexed { index, tag ->
                                Surface(
                                    shape = CircleShape,
                                    color = if (index == 0) {
                                        MaterialTheme.colorScheme.tertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    }
                                ) {
                                    Text(
                                        text = tag,
                                        style = if (index == 0) {
                                            AgronomIaTheme.emphasizedTypography.labelMedium
                                        } else {
                                            MaterialTheme.typography.labelMedium
                                        },
                                        color = if (index == 0) {
                                            MaterialTheme.colorScheme.onTertiaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        },
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        // Jerarquía M3: botón secundario tonal a la izquierda + botón primario lleno a la derecha
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            FilledTonalButton(
                                onClick = ::openGallery,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp)
                            ) {
                                Icon(
                                    imageVector = GalleryActionIcon,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Galería",
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1
                                )
                            }

                            Button(
                                onClick = ::launchCamera,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp)
                            ) {
                                Icon(
                                    imageVector = CameraActionIcon,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Cámara",
                                    style = AgronomIaTheme.emphasizedTypography.labelLarge,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            } else {
                // Vista previa hero cuando ya hay fotos seleccionadas
                val previewOuterRadius = ExpressiveCorners.ExtraLarge
                val previewPadding = 12.dp
                val previewInnerRadius = ExpressiveCorners.nestedRadius(previewOuterRadius, previewPadding)

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(previewOuterRadius),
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
                            .padding(previewPadding),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            AsyncImage(
                                model = firstUri,
                                contentDescription = "Foto principal de la planta (toca para ampliar)",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp)
                                    .clip(RoundedCornerShape(previewInnerRadius))
                                    .clickable { expandedImage = firstUri }
                            )

                            // Píldora con fondo sólido accesible (regla de contraste sobre imagen M3)
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(12.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(
                                    alpha = if (highContrast) 1f else 0.92f
                                )
                            ) {
                                Text(
                                    text = "${imageUris.size} de ${ImageUtils.MAX_IMAGES} fotos · Toca para ampliar",
                                    style = AgronomIaTheme.emphasizedTypography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalButton(
                                onClick = ::openGallery,
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 16.dp)
                            ) {
                                Icon(
                                    imageVector = GalleryActionIcon,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Agregar", maxLines = 1)
                            }

                            OutlinedButton(
                                onClick = ::launchCamera,
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                border = BorderStroke(
                                    width = if (highContrast) 2.dp else 1.dp,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            ) {
                                Icon(
                                    imageVector = CameraActionIcon,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Cámara", maxLines = 1)
                            }
                        }
                    }
                }

                // Encabezado de lista de órganos + acción secundaria "Quitar todas"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Órgano en cada foto",
                            style = AgronomIaTheme.emphasizedTypography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Indicar si es flor, hoja o tallo mejora la precisión.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = viewModel::clearImages) {
                        Text(
                            text = "Quitar todas",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    imageUris.forEachIndexed { index, uri ->
                        PhotoOrganCard(
                            index = index,
                            uri = uri,
                            organ = organs[uri.toString()] ?: "auto",
                            onOrganChange = { viewModel.setOrgan(uri, it) },
                            onRemove = { viewModel.removeImage(uri) }
                        )
                    }
                }
            }

            // Tarjeta breve de consejos fotográficos en estado inicial
            if (firstUri == null) {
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
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Consejos para una mejor detección",
                            style = AgronomIaTheme.emphasizedTypography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "• Enfoca una sola planta con buena luz natural.\n" +
                                "• Si tiene flores o frutos, inclúyelos en la primera foto.\n" +
                                "• Acércate a la hoja sin recortar sus bordes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }

        expandedImage?.let { uri ->
            FullscreenImageDialog(
                image = uri,
                contentDescription = "Foto ampliada",
                onDismiss = { expandedImage = null }
            )
        }
    }
}

/**
 * Tarjeta M3 Expressive de una foto seleccionada:
 * aplica redondez óptica (`nestedRadius(20dp, 12dp) = 8dp`) en la miniatura y chips de órgano.
 */
@Composable
private fun PhotoOrganCard(
    index: Int,
    uri: Uri,
    organ: String,
    onOrganChange: (String) -> Unit,
    onRemove: () -> Unit
) {
    val highContrast = LocalAccessibilityState.current.highContrast
    var expandedImage by remember { mutableStateOf(false) }

    val cardRadius = ExpressiveCorners.LargeIncreased // 20dp
    val cardPadding = 12.dp
    val thumbRadius = ExpressiveCorners.nestedRadius(cardRadius, cardPadding) // 8dp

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
            modifier = Modifier
                .fillMaxWidth()
                .padding(cardPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AsyncImage(
                    model = uri,
                    contentDescription = "Foto ${index + 1} (toca para ampliar)",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(60.dp)
                        .clip(RoundedCornerShape(thumbRadius))
                        .clickable { expandedImage = true }
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Foto ${index + 1}",
                        style = AgronomIaTheme.emphasizedTypography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = Constants.ORGAN_DESCRIPTIONS[organ]
                            ?: Constants.ORGAN_DESCRIPTIONS["auto"].orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(onClick = onRemove) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Quitar foto ${index + 1}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(
                    Constants.ORGAN_OPTIONS,
                    key = { it.first }
                ) { (value, label) ->
                    val isSelected = organ == value
                    FilterChip(
                        selected = isSelected,
                        onClick = { onOrganChange(value) },
                        leadingIcon = if (isSelected) {
                            {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else {
                            null
                        },
                        label = {
                            Text(
                                text = label,
                                style = if (isSelected) {
                                    AgronomIaTheme.emphasizedTypography.labelLarge
                                } else {
                                    MaterialTheme.typography.labelLarge
                                }
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            containerColor = MaterialTheme.colorScheme.surface,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = if (highContrast) {
                                MaterialTheme.colorScheme.outline
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                            selectedBorderColor = if (highContrast) {
                                MaterialTheme.colorScheme.outline
                            } else {
                                Color.Transparent
                            },
                            borderWidth = if (highContrast) 2.dp else 1.dp,
                            selectedBorderWidth = if (highContrast) 2.dp else 0.dp
                        )
                    )
                }
            }
        }
    }

    if (expandedImage) {
        FullscreenImageDialog(
            image = uri,
            contentDescription = "Foto ${index + 1} ampliada",
            onDismiss = { expandedImage = false }
        )
    }
}
