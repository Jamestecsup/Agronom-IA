package com.agronomia.ui.calendar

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.agronomia.data.canvas.CanvasAuthState
import com.agronomia.domain.canvas.CanvasCalendarItem
import com.agronomia.domain.canvas.CanvasItemType
import com.agronomia.ui.theme.AgronomIaTheme
import com.agronomia.ui.theme.ExpressiveCorners
import com.agronomia.ui.theme.LocalAccessibilityState
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
internal fun CanvasTasksScreen(
    modifier: Modifier = Modifier,
    onScrolledChange: (Boolean) -> Unit = {},
    viewModel: CalendarViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val highContrast = LocalAccessibilityState.current.highContrast
    val scrollState = rememberScrollState()

    LaunchedEffect(scrollState.canScrollBackward) {
        onScrolledChange(scrollState.canScrollBackward)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Cabecera de sección Canvas LMS
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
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
                    imageVector = Icons.Filled.DateRange,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(24.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Calendario de cursos",
                    style = AgronomIaTheme.emphasizedTypography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (uiState.authState.isConnected) {
                        "Sincronizado con Canvas LMS"
                    } else {
                        "Vincula tu cuenta de Canvas para ver clases y entregas"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (uiState.authState.isConnected) {
                FilledTonalIconButton(
                    onClick = { viewModel.loadEvents() },
                    enabled = !uiState.isLoading,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Sincronizar Canvas"
                        )
                    }
                }
            }
        }

        if (!uiState.authState.isConnected) {
            CanvasConnectForm(
                isConnecting = uiState.isConnecting,
                errorMessage = uiState.connectError,
                highContrast = highContrast,
                onConnect = { domain, token ->
                    viewModel.connectCanvas(domain, token)
                }
            )
        } else {
            CanvasConnectedHeader(
                userName = uiState.authState.userName,
                userEmail = uiState.authState.userEmail,
                highContrast = highContrast,
                onDisconnect = { viewModel.disconnect() }
            )

            uiState.loadError?.let { errorMsg ->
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
                            text = errorMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            DateStripSelector(
                selectedDateIso = uiState.selectedDateIso,
                datesWithEvents = uiState.datesWithEvents,
                highContrast = highContrast,
                onSelectDate = { dateIso -> viewModel.selectDate(dateIso) }
            )

            SelectedDateActivitiesSection(
                dateIso = uiState.selectedDateIso,
                events = uiState.eventsForSelectedDate,
                highContrast = highContrast
            )

            if (uiState.upcomingEvents.isNotEmpty()) {
                UpcomingEventsSection(
                    events = uiState.upcomingEvents,
                    highContrast = highContrast
                )
            }
        }
    }
}

@Composable
private fun CanvasConnectForm(
    isConnecting: Boolean,
    errorMessage: String?,
    highContrast: Boolean,
    onConnect: (String, String) -> Unit
) {
    var domain by remember { mutableStateOf(CanvasAuthState.DEFAULT_CANVAS_DOMAIN) }
    var token by remember { mutableStateOf("") }
    var showToken by remember { mutableStateOf(false) }
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current

    val outerRadius = ExpressiveCorners.ExtraLarge // 28dp
    val outerPadding = 16.dp
    val nestedRadius = ExpressiveCorners.nestedRadius(outerRadius, outerPadding) // 12dp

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
            modifier = Modifier.padding(outerPadding),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Vincular Canvas de Tecsup",
                style = AgronomIaTheme.emphasizedTypography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(nestedRadius),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = if (highContrast) {
                    BorderStroke(2.dp, MaterialTheme.colorScheme.outline)
                } else {
                    null
                }
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "¿Cómo obtener tu token en Canvas?",
                        style = AgronomIaTheme.emphasizedTypography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "1. Entra a tu Canvas (tecsup.instructure.com) desde el navegador.\n" +
                            "2. Ve a Cuenta > Configuraciones.\n" +
                            "3. Baja hasta 'Tokens de acceso aprobados' y pulsa '+ Nuevo token de acceso'.\n" +
                            "4. Escribe un nombre (ej. 'Agronom-IA') y copia el código generado.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = domain,
                onValueChange = { domain = it },
                label = { Text("URL de Canvas") },
                placeholder = { Text("https://tecsup.instructure.com") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(nestedRadius)
            )

            OutlinedTextField(
                value = token,
                onValueChange = { token = it },
                label = { Text("Token de acceso de Canvas") },
                placeholder = { Text("Pega tu token aquí (ej. 20967~...)") },
                singleLine = true,
                visualTransformation = if (showToken) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    TextButton(onClick = { showToken = !showToken }) {
                        Text(
                            text = if (showToken) "Ocultar" else "Ver",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(nestedRadius)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = {
                        val clip = clipboardManager.getText()?.text
                        if (!clip.isNullOrBlank()) {
                            token = clip.trim()
                        }
                    }
                ) {
                    Text(
                        text = "Pegar desde portapapeles",
                        style = AgronomIaTheme.emphasizedTypography.labelMedium
                    )
                }
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage,
                    style = AgronomIaTheme.emphasizedTypography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = { onConnect(domain, token) },
                enabled = !isConnecting && token.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                if (isConnecting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Verificando token…")
                } else {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Vincular y sincronizar",
                        style = AgronomIaTheme.emphasizedTypography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun CanvasConnectedHeader(
    userName: String,
    userEmail: String,
    highContrast: Boolean,
    onDisconnect: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(ExpressiveCorners.LargeIncreased),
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                    Text(
                        text = "Conectado a Canvas Tecsup",
                        style = AgronomIaTheme.emphasizedTypography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = userName.ifBlank { "Estudiante Tecsup" },
                    style = AgronomIaTheme.emphasizedTypography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (userEmail.isNotBlank()) {
                    Text(
                        text = userEmail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            TextButton(onClick = onDisconnect) {
                Text(
                    text = "Desvincular",
                    style = AgronomIaTheme.emphasizedTypography.labelMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun DateStripSelector(
    selectedDateIso: String,
    datesWithEvents: Set<String>,
    highContrast: Boolean,
    onSelectDate: (String) -> Unit
) {
    val today = remember { LocalDate.now() }
    val days = remember {
        (-7..28).map { offset -> today.plusDays(offset.toLong()) }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Seleccionar día",
                style = AgronomIaTheme.emphasizedTypography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Puntos indican entregas",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(days, key = { it.toString() }) { date ->
                val dateIso = date.toString()
                val isSelected = dateIso == selectedDateIso
                val hasEvents = datesWithEvents.contains(dateIso)
                val isToday = date == today

                val dayOfWeek = date.dayOfWeek
                    .getDisplayName(TextStyle.SHORT, Locale("es", "PE"))
                    .replaceFirstChar { it.uppercase() }
                    .take(3)
                val dayOfMonth = date.dayOfMonth.toString()

                val containerBg = when {
                    isSelected -> MaterialTheme.colorScheme.primary
                    isToday -> MaterialTheme.colorScheme.secondaryContainer
                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                }
                val contentColor = when {
                    isSelected -> MaterialTheme.colorScheme.onPrimary
                    isToday -> MaterialTheme.colorScheme.onSecondaryContainer
                    else -> MaterialTheme.colorScheme.onSurface
                }

                Card(
                    onClick = { onSelectDate(dateIso) },
                    modifier = Modifier.width(60.dp),
                    shape = RoundedCornerShape(ExpressiveCorners.Large),
                    colors = CardDefaults.cardColors(containerColor = containerBg),
                    border = when {
                        highContrast -> BorderStroke(2.dp, MaterialTheme.colorScheme.outline)
                        isSelected -> null
                        isToday -> BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
                        else -> BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                    }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = dayOfWeek,
                            style = MaterialTheme.typography.labelSmall,
                            color = contentColor.copy(alpha = 0.85f)
                        )
                        Text(
                            text = dayOfMonth,
                            style = if (isSelected) {
                                AgronomIaTheme.emphasizedTypography.titleMedium
                            } else {
                                MaterialTheme.typography.titleMedium
                            },
                            color = contentColor
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        if (hasEvents) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        }
                                    )
                            )
                        } else {
                            Spacer(modifier = Modifier.size(6.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectedDateActivitiesSection(
    dateIso: String,
    events: List<CanvasCalendarItem>,
    highContrast: Boolean
) {
    val formattedHeader = remember(dateIso) {
        try {
            val parsed = LocalDate.parse(dateIso)
            val formatter = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", Locale("es", "PE"))
            parsed.format(formatter).replaceFirstChar { it.uppercase() }
        } catch (_: Exception) {
            dateIso
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formattedHeader,
                style = AgronomIaTheme.emphasizedTypography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(
                    text = if (events.size == 1) "1 actividad" else "${events.size} actividades",
                    style = AgronomIaTheme.emphasizedTypography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        if (events.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(ExpressiveCorners.LargeIncreased),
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
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = "Sin actividades programadas",
                        style = AgronomIaTheme.emphasizedTypography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "No hay entregas ni evaluaciones en Canvas para este día.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                events.forEach { item ->
                    CanvasEventCard(item = item, highContrast = highContrast)
                }
            }
        }
    }
}

@Composable
private fun UpcomingEventsSection(
    events: List<CanvasCalendarItem>,
    highContrast: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Notifications,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "Próximas entregas",
                style = AgronomIaTheme.emphasizedTypography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            events.forEach { item ->
                CanvasEventCard(item = item, highContrast = highContrast)
            }
        }
    }
}

@Composable
private fun CanvasEventCard(
    item: CanvasCalendarItem,
    highContrast: Boolean
) {
    val uriHandler = LocalUriHandler.current
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    val badgeColor = when {
        highContrast -> MaterialTheme.colorScheme.primary
        item.type == CanvasItemType.ASSIGNMENT -> if (isDark) Color(0xFF8CC4FF) else Color(0xFF0B57A4)
        item.type == CanvasItemType.QUIZ -> if (isDark) Color(0xFFFFB590) else Color(0xFFA83E00)
        else -> MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(ExpressiveCorners.LargeIncreased),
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
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(ExpressiveCorners.Small),
                    color = if (highContrast) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        badgeColor.copy(alpha = 0.14f)
                    }
                ) {
                    Text(
                        text = item.type.label,
                        style = AgronomIaTheme.emphasizedTypography.labelSmall,
                        color = if (highContrast) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            badgeColor
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                if (item.points != null) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = item.points,
                            style = AgronomIaTheme.emphasizedTypography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Text(
                text = item.title,
                style = AgronomIaTheme.emphasizedTypography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = item.courseName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            HorizontalDivider(
                thickness = if (highContrast) 2.dp else 1.dp,
                color = if (highContrast) {
                    MaterialTheme.colorScheme.outline
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Vence:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = item.fullFormattedDate,
                        style = AgronomIaTheme.emphasizedTypography.labelMedium,
                        color = if (item.isPast) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }

                if (!item.htmlUrl.isNullOrBlank()) {
                    Text(
                        text = "Abrir en Canvas ↗",
                        style = AgronomIaTheme.emphasizedTypography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable {
                            try {
                                uriHandler.openUri(item.htmlUrl)
                            } catch (_: Exception) {
                            }
                        }
                    )
                }
            }
        }
    }
}
