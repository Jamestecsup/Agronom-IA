package com.agronomia.ui.calendar

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.agronomia.data.remote.CarePlanTaskDto
import com.agronomia.data.remote.WeeklyClassDto
import com.agronomia.ui.components.AgronomIaTopBar
import com.agronomia.ui.components.EcoLeafIcon
import com.agronomia.ui.theme.AgronomIaTheme
import com.agronomia.ui.theme.ExpressiveCorners
import com.agronomia.ui.theme.LocalAccessibilityState
import java.time.LocalTime

private val weekDays = listOf(
    "",
    "Lunes",
    "Martes",
    "Miércoles",
    "Jueves",
    "Viernes",
    "Sábado",
    "Domingo"
)

/**
 * Contenedor principal de Calendario M3 Expressive:
 * coloca `AgronomIaTopBar` en la cima de la ventana y las Primary Tabs inmediatamente debajo
 * (`navigation.md`: "Primary tabs sit at the top of the content pane under an app bar").
 */
@Composable
fun CalendarScreen() {
    val highContrast = LocalAccessibilityState.current.highContrast
    var selectedTab by remember { mutableIntStateOf(0) }
    var scheduleScrolled by remember { mutableStateOf(false) }
    var canvasScrolled by remember { mutableStateOf(false) }
    val isScrolled = if (selectedTab == 0) scheduleScrolled else canvasScrolled

    Scaffold(
        topBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                AgronomIaTopBar(
                    title = "Horario y tareas",
                    subtitle = if (selectedTab == 0) {
                        "Clases y cuidados · TECSUP"
                    } else {
                        "Canvas LMS · TECSUP"
                    },
                    scrolled = isScrolled
                )

                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = if (isScrolled && !highContrast) {
                        MaterialTheme.colorScheme.surfaceContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    contentColor = MaterialTheme.colorScheme.primary,
                    divider = {
                        HorizontalDivider(
                            thickness = if (highContrast) 2.dp else 1.dp,
                            color = if (highContrast) {
                                MaterialTheme.colorScheme.outline
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            }
                        )
                    }
                ) {
                    val tabs = listOf("Horario semanal", "Tareas Canvas")
                    tabs.forEachIndexed { index, label ->
                        val active = selectedTab == index
                        Tab(
                            selected = active,
                            onClick = { selectedTab = index },
                            selectedContentColor = MaterialTheme.colorScheme.primary,
                            unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            text = {
                                Text(
                                    text = label,
                                    style = if (active) {
                                        AgronomIaTheme.emphasizedTypography.titleSmall
                                    } else {
                                        MaterialTheme.typography.titleSmall
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (selectedTab == 0) {
                SchedulePlannerScreen(onScrolledChange = { scheduleScrolled = it })
            } else {
                CanvasTasksScreen(onScrolledChange = { canvasScrolled = it })
            }
        }
    }
}

@Composable
private fun SchedulePlannerScreen(
    onScrolledChange: (Boolean) -> Unit = {},
    viewModel: WeeklyScheduleViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val highContrast = LocalAccessibilityState.current.highContrast
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    LaunchedEffect(scrollState.canScrollBackward) {
        onScrolledChange(scrollState.canScrollBackward)
    }

    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(viewModel::importPdf)
    }
    val pdfSaver = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            runCatching { SchedulePdfExporter.write(context, uri, state.classes, state.careTasks) }
                .onFailure {
                    viewModel.setMessage(
                        "No pudimos crear el PDF. Elige otra ubicación e inténtalo de nuevo."
                    )
                }
                .onSuccess { viewModel.setMessage("Horario exportado como PDF.") }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Cabecera contextual de Horario semanal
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
                    text = "Mi horario semanal",
                    style = AgronomIaTheme.emphasizedTypography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Clases oficiales y plan de cuidados en tus horas libres",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            FilledTonalIconButton(
                onClick = viewModel::refresh,
                enabled = !state.isLoading,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Actualizar horario"
                    )
                }
            }
        }

        state.error?.let { MessageCard(message = it, isError = true, highContrast = highContrast) }
        state.notice?.let { MessageCard(message = it, isError = false, highContrast = highContrast) }

        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 36.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            if (state.editingClasses != null) {
                ScheduleReviewSection(
                    classes = state.editingClasses.orEmpty(),
                    saving = state.isSaving,
                    highContrast = highContrast,
                    onUpdate = viewModel::updateEditingClass,
                    onRemove = viewModel::removeEditingClass,
                    onAdd = viewModel::addEditingClass,
                    onCancel = viewModel::cancelImport,
                    onConfirm = viewModel::confirmSchedule
                )
            } else if (state.classes.isEmpty()) {
                // Hero de carga de PDF M3 Expressive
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
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Sube el PDF oficial de tu horario",
                            style = AgronomIaTheme.emphasizedTypography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Analizaremos el texto y la grilla visual con IA para detectar días, horas y cursos. Podrás revisar y corregir los bloques antes de confirmar.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Surface(
                            shape = RoundedCornerShape(ExpressiveCorners.Medium),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Privacidad: el archivo PDF se elimina al confirmar tu horario.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }

                        Button(
                            onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                            enabled = !state.isUploading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            if (state.isUploading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (state.isUploading) "Analizando horario…" else "Seleccionar PDF",
                                style = AgronomIaTheme.emphasizedTypography.labelLarge
                            )
                        }
                    }
                }
            } else {
                // Acciones rápidas: Tonal + Outlined (jerarquía M3 sin competir con el contenido)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilledTonalButton(
                        onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                        enabled = !state.isUploading,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (state.isUploading) "Analizando…" else "Cambiar PDF",
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = { pdfSaver.launch("Horario_semanal_AgronomIA.pdf") },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        border = BorderStroke(
                            width = if (highContrast) 2.dp else 1.dp,
                            color = MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DateRange,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "Exportar PDF", maxLines = 1)
                    }
                }

                WeeklyClassesSection(
                    classes = state.classes,
                    highContrast = highContrast
                )

                CarePlanSection(
                    savedTasks = state.careTasks,
                    draftTasks = state.draftCareTasks,
                    classes = state.classes,
                    isGenerating = state.isGenerating,
                    isSaving = state.isSaving,
                    highContrast = highContrast,
                    onGenerate = viewModel::generateCarePlan,
                    onUpdateDraft = viewModel::updateDraftTask,
                    onRemoveDraft = viewModel::removeDraftTask,
                    onConfirm = viewModel::confirmCarePlan,
                    onReschedule = viewModel::reschedule,
                    onDelete = viewModel::deleteCareTask
                )
            }
        }
    }
}

@Composable
private fun ScheduleReviewSection(
    classes: List<WeeklyClassDto>,
    saving: Boolean,
    highContrast: Boolean,
    onUpdate: (Int, (WeeklyClassDto) -> WeeklyClassDto) -> Unit,
    onRemove: (Int) -> Unit,
    onAdd: () -> Unit,
    onCancel: () -> Unit,
    onConfirm: () -> Unit
) {
    val fieldShape = RoundedCornerShape(ExpressiveCorners.Small)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Revisa los bloques detectados",
                style = AgronomIaTheme.emphasizedTypography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Corrige nombres, días u horas antes de guardar tu horario definitivo.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        classes.forEachIndexed { index, block ->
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "Bloque ${index + 1}",
                                style = AgronomIaTheme.emphasizedTypography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        IconButton(onClick = { onRemove(index) }) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "Quitar bloque ${index + 1}",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    OutlinedTextField(
                        value = block.courseName,
                        onValueChange = { value -> onUpdate(index) { it.copy(courseName = value) } },
                        label = { Text("Curso") },
                        singleLine = true,
                        shape = fieldShape,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = block.courseCode,
                            onValueChange = { value -> onUpdate(index) { it.copy(courseCode = value) } },
                            label = { Text("Código") },
                            singleLine = true,
                            shape = fieldShape,
                            modifier = Modifier.weight(1f)
                        )
                        DaySelector(
                            dayOfWeek = block.dayOfWeek,
                            highContrast = highContrast,
                            modifier = Modifier.weight(1.2f)
                        ) { value ->
                            onUpdate(index) { it.copy(dayOfWeek = value) }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = block.startTime,
                            onValueChange = { value -> onUpdate(index) { it.copy(startTime = value) } },
                            label = { Text("Inicio HH:mm") },
                            singleLine = true,
                            shape = fieldShape,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = block.endTime,
                            onValueChange = { value -> onUpdate(index) { it.copy(endTime = value) } },
                            label = { Text("Fin HH:mm") },
                            singleLine = true,
                            shape = fieldShape,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (block.section.isNotBlank()) {
                        OutlinedTextField(
                            value = block.section,
                            onValueChange = { value -> onUpdate(index) { it.copy(section = value) } },
                            label = { Text("Sección") },
                            singleLine = true,
                            shape = fieldShape,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        OutlinedButton(
            onClick = onAdd,
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Agregar bloque de clase")
        }

        Button(
            onClick = onConfirm,
            enabled = classes.isNotEmpty() && !saving,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            if (saving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Confirmar horario y eliminar PDF",
                    style = AgronomIaTheme.emphasizedTypography.labelLarge
                )
            }
        }

        TextButton(
            onClick = onCancel,
            enabled = !saving,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Cancelar importación",
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun WeeklyClassesSection(
    classes: List<WeeklyClassDto>,
    highContrast: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Clases oficiales",
            style = AgronomIaTheme.emphasizedTypography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        for (day in 1..7) {
            val blocks = classes.filter { it.dayOfWeek == day }.sortedBy { it.startTime }
            if (blocks.isEmpty()) continue

            Text(
                text = weekDays[day],
                style = AgronomIaTheme.emphasizedTypography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )

            blocks.forEach { block ->
                val outerRadius = ExpressiveCorners.Large // 16dp
                Card(
                    shape = RoundedCornerShape(outerRadius),
                    modifier = Modifier.fillMaxWidth(),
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(ExpressiveCorners.Small),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "${block.startTime}\n${block.endTime}",
                                style = AgronomIaTheme.emphasizedTypography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = block.courseName,
                                style = AgronomIaTheme.emphasizedTypography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val meta = listOf(block.courseCode, block.section)
                                .filter(String::isNotBlank)
                                .joinToString(" · ")
                            if (meta.isNotBlank()) {
                                Text(
                                    text = meta,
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

@Composable
private fun CarePlanSection(
    savedTasks: List<CarePlanTaskDto>,
    draftTasks: List<CarePlanTaskDto>?,
    classes: List<WeeklyClassDto>,
    isGenerating: Boolean,
    isSaving: Boolean,
    highContrast: Boolean,
    onGenerate: () -> Unit,
    onUpdateDraft: (Int, (CarePlanTaskDto) -> CarePlanTaskDto) -> Unit,
    onRemoveDraft: (Int) -> Unit,
    onConfirm: () -> Unit,
    onReschedule: (CarePlanTaskDto) -> Unit,
    onDelete: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HorizontalDivider(
            thickness = if (highContrast) 2.dp else 1.dp,
            color = if (highContrast) {
                MaterialTheme.colorScheme.outline
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            }
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(ExpressiveCorners.Small))
                    .background(MaterialTheme.colorScheme.tertiaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = EcoLeafIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Plan de cuidados botánicos",
                    style = AgronomIaTheme.emphasizedTypography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "La IA ubica riegos y revisiones en tus horas libres fuera de clases.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (draftTasks != null) {
            if (draftTasks.isEmpty()) {
                Text(
                    text = "No hay acciones sugeridas para revisar.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            draftTasks.forEachIndexed { index, task ->
                CareTaskEditor(
                    task = task,
                    classes = classes,
                    highContrast = highContrast,
                    onUpdate = { onUpdateDraft(index, it) },
                    onDelete = { onRemoveDraft(index) }
                )
            }
            Button(
                onClick = onConfirm,
                enabled = draftTasks.isNotEmpty() &&
                    draftTasks.none { hasConflict(it.dayOfWeek, it.startTime, it.durationMinutes, classes) } &&
                    !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(
                        text = "Confirmar plan de cuidados",
                        style = AgronomIaTheme.emphasizedTypography.labelLarge
                    )
                }
            }
        } else {
            if (savedTasks.isEmpty()) {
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
                    Text(
                        text = "Aún no tienes un plan confirmado. Pulsa el botón inferior para generar una propuesta según tus plantas en Mi Jardín.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            savedTasks.groupBy { it.dayOfWeek }.toSortedMap().forEach { (day, tasks) ->
                Text(
                    text = weekDays.getOrElse(day) { "Día" },
                    style = AgronomIaTheme.emphasizedTypography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary
                )

                tasks.forEach { task ->
                    Card(
                        shape = RoundedCornerShape(ExpressiveCorners.LargeIncreased),
                        modifier = Modifier.fillMaxWidth(),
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
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.tertiaryContainer
                                ) {
                                    Text(
                                        text = "${task.startTime} · ${task.plantName}",
                                        style = AgronomIaTheme.emphasizedTypography.labelMedium,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                TextButton(onClick = { onDelete(task.id) }) {
                                    Text(
                                        text = "Quitar",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }

                            Text(
                                text = task.title,
                                style = AgronomIaTheme.emphasizedTypography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            if (task.instructions.isNotBlank()) {
                                Text(
                                    text = task.instructions,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (hasConflict(task, classes)) {
                                Surface(
                                    shape = RoundedCornerShape(ExpressiveCorners.Small),
                                    color = MaterialTheme.colorScheme.errorContainer
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Warning,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Cruce con una clase",
                                            style = AgronomIaTheme.emphasizedTypography.labelMedium,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(onClick = { onReschedule(task) }) {
                                            Text(
                                                text = "Reprogramar",
                                                style = AgronomIaTheme.emphasizedTypography.labelMedium,
                                                color = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (savedTasks.isEmpty() && draftTasks == null) {
            Button(
                onClick = onGenerate,
                enabled = !isGenerating && !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                if (isGenerating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Generando propuesta…")
                } else {
                    Icon(EcoLeafIcon, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Generar propuesta con IA",
                        style = AgronomIaTheme.emphasizedTypography.labelLarge
                    )
                }
            }
        } else {
            FilledTonalButton(
                onClick = onGenerate,
                enabled = !isGenerating && !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                if (isGenerating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Regenerando propuesta…")
                } else {
                    Text(
                        text = "Regenerar propuesta con IA",
                        style = AgronomIaTheme.emphasizedTypography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun CareTaskEditor(
    task: CarePlanTaskDto,
    classes: List<WeeklyClassDto>,
    highContrast: Boolean,
    onUpdate: ((CarePlanTaskDto) -> CarePlanTaskDto) -> Unit,
    onDelete: () -> Unit
) {
    val fieldShape = RoundedCornerShape(ExpressiveCorners.Small)

    Card(
        shape = RoundedCornerShape(ExpressiveCorners.LargeIncreased),
        modifier = Modifier.fillMaxWidth(),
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
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Text(
                        text = task.plantName,
                        style = AgronomIaTheme.emphasizedTypography.labelMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Quitar cuidado",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            OutlinedTextField(
                value = task.title,
                onValueChange = { value -> onUpdate { it.copy(title = value) } },
                label = { Text("Acción") },
                shape = fieldShape,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = task.instructions,
                onValueChange = { value -> onUpdate { it.copy(instructions = value) } },
                label = { Text("Indicaciones") },
                shape = fieldShape,
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DaySelector(
                    dayOfWeek = task.dayOfWeek,
                    highContrast = highContrast,
                    modifier = Modifier.weight(1.2f)
                ) { day ->
                    onUpdate { it.copy(dayOfWeek = day) }
                }
                OutlinedTextField(
                    value = task.startTime,
                    onValueChange = { value -> onUpdate { it.copy(startTime = value) } },
                    label = { Text("Hora HH:mm") },
                    shape = fieldShape,
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = task.durationMinutes.toString(),
                    onValueChange = { value ->
                        onUpdate {
                            it.copy(durationMinutes = value.filter(Char::isDigit).toIntOrNull() ?: 0)
                        }
                    },
                    label = { Text("Min") },
                    shape = fieldShape,
                    modifier = Modifier.weight(0.7f),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }

            if (hasConflict(task.dayOfWeek, task.startTime, task.durationMinutes, classes)) {
                Surface(
                    shape = RoundedCornerShape(ExpressiveCorners.Small),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = "Este cuidado se cruza con una clase. Cambia el día o la hora para guardar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DaySelector(
    dayOfWeek: Int,
    highContrast: Boolean,
    modifier: Modifier = Modifier,
    onSelected: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(ExpressiveCorners.Small),
            border = BorderStroke(
                width = if (highContrast) 2.dp else 1.dp,
                color = MaterialTheme.colorScheme.outline
            )
        ) {
            Text(
                text = weekDays.getOrElse(dayOfWeek) { "Día" },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            (1..7).forEach { day ->
                DropdownMenuItem(
                    text = { Text(weekDays[day]) },
                    onClick = {
                        onSelected(day)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun MessageCard(
    message: String,
    isError: Boolean,
    highContrast: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(ExpressiveCorners.Medium),
        colors = CardDefaults.cardColors(
            containerColor = if (isError) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                MaterialTheme.colorScheme.secondaryContainer
            }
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
                imageVector = if (isError) Icons.Filled.Warning else Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = if (isError) {
                    MaterialTheme.colorScheme.onErrorContainer
                } else {
                    MaterialTheme.colorScheme.onSecondaryContainer
                },
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = if (isError) {
                    MaterialTheme.colorScheme.onErrorContainer
                } else {
                    MaterialTheme.colorScheme.onSecondaryContainer
                }
            )
        }
    }
}

private fun hasConflict(task: CarePlanTaskDto, classes: List<WeeklyClassDto>) =
    hasConflict(task.dayOfWeek, task.startTime, task.durationMinutes, classes)

private fun hasConflict(
    day: Int,
    time: String,
    duration: Int,
    classes: List<WeeklyClassDto>
): Boolean {
    return try {
        val start = LocalTime.parse(time).toSecondOfDay() / 60
        val end = start + duration
        classes.any { block ->
            if (block.dayOfWeek != day) {
                false
            } else {
                val classStart = LocalTime.parse(block.startTime).toSecondOfDay() / 60
                val classEnd = LocalTime.parse(block.endTime).toSecondOfDay() / 60
                start < classEnd && end > classStart
            }
        }
    } catch (_: Exception) {
        false
    }
}
