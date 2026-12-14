package com.agronomia.ui.calendar

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.agronomia.data.remote.CarePlanTaskDto
import com.agronomia.data.remote.WeeklyClassDto
import com.agronomia.ui.components.AgronomIaTopBar
import com.agronomia.ui.components.EcoLeafIcon
import com.agronomia.ui.theme.AgronomIaTheme
import com.agronomia.ui.theme.ExpressiveCorners
import com.agronomia.ui.theme.ExpressiveCorners.nestedRadius
import com.agronomia.ui.theme.LocalAccessibilityState
import java.time.LocalTime

private val weekDays = listOf("", "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo")

@Composable
fun CalendarScreen() {
    var selectedTab by remember { mutableIntStateOf(0) }
    val highContrast = LocalAccessibilityState.current.highContrast
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        AgronomIaTopBar(
            title = "Calendario",
            subtitle = if (selectedTab == 0) "Horario semanal y cuidados" else "Entregas de Canvas LMS"
        )
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            shape = RoundedCornerShape(ExpressiveCorners.ExtraLarge),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = if (highContrast) BorderStroke(2.dp, MaterialTheme.colorScheme.outline) else null
        ) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.primary,
                indicator = { tabPositions ->
                    if (selectedTab in tabPositions.indices) {
                        TabRowDefaults.PrimaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            height = 3.dp,
                            shape = RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)
                        )
                    }
                }
            ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                selectedContentColor = MaterialTheme.colorScheme.primary,
                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                text = {
                    Text(
                        text = "Horario semanal",
                        style = if (selectedTab == 0) {
                            AgronomIaTheme.emphasizedTypography.titleSmall
                        } else {
                            MaterialTheme.typography.titleSmall
                        }
                    )
                }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                selectedContentColor = MaterialTheme.colorScheme.primary,
                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                text = {
                    Text(
                        text = "Tareas Canvas",
                        style = if (selectedTab == 1) {
                            AgronomIaTheme.emphasizedTypography.titleSmall
                        } else {
                            MaterialTheme.typography.titleSmall
                        }
                    )
                }
            )
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (selectedTab == 0) SchedulePlannerScreen()
            else CanvasTasksScreen()
        }
    }
}

@Composable
private fun SchedulePlannerScreen(viewModel: WeeklyScheduleViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsState()
    val highContrast = LocalAccessibilityState.current.highContrast
    val context = LocalContext.current
    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(viewModel::importPdf)
    }
    val pdfSaver = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            runCatching { SchedulePdfExporter.write(context, uri, state.classes, state.careTasks) }
                .onFailure { viewModel.setMessage("No pudimos crear el PDF. Elige otra ubicación e inténtalo de nuevo.") }
                .onSuccess { viewModel.setMessage("Horario exportado como PDF.") }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(ExpressiveCorners.ExtraLarge),
            color = MaterialTheme.colorScheme.secondaryContainer,
            border = if (highContrast) BorderStroke(2.dp, MaterialTheme.colorScheme.outline) else null,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(shape = RoundedCornerShape(ExpressiveCorners.Large), color = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f)) {
                        Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.DateRange, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("PLANIFICACIÓN", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text("Mi semana", style = AgronomIaTheme.emphasizedTypography.titleLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
                        Text("Clases y cuidados en un solo lugar", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.78f))
                    }
                    FilledTonalIconButton(onClick = viewModel::refresh, enabled = !state.isLoading) {
                        if (state.isLoading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Filled.Refresh, contentDescription = "Actualizar horario")
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.16f))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ScheduleMetric("${state.classes.size}", "clases", Modifier.weight(1f))
                    ScheduleMetric("${state.careTasks.size}", "cuidados", Modifier.weight(1f))
                }
            }
        }

        state.error?.let { MessageCard(it, isError = true) }
        state.notice?.let { MessageCard(it, isError = false) }

        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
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
                // Hero card para subir el PDF del horario
                Surface(
                    shape = RoundedCornerShape(ExpressiveCorners.ExtraLarge),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = if (highContrast) BorderStroke(2.dp, MaterialTheme.colorScheme.outline) else null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Sube el PDF oficial de tu horario",
                            style = AgronomIaTheme.emphasizedTypography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Analizaremos el texto y la grilla visual para detectar días y horas. Podrás corregir los bloques antes de guardarlos. El PDF se elimina cuando confirmes el horario.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                            enabled = !state.isUploading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            shape = ExpressiveCorners.Full
                        ) {
                            if (state.isUploading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Icon(Icons.Filled.Add, contentDescription = null)
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (state.isUploading) "Analizando horario…" else "Seleccionar PDF",
                                style = AgronomIaTheme.emphasizedTypography.labelLarge
                            )
                        }
                    }
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                        enabled = !state.isUploading,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = ExpressiveCorners.Full
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (state.isUploading) "Analizando…" else "Cambiar horario",
                            style = AgronomIaTheme.emphasizedTypography.labelLarge
                        )
                    }
                    OutlinedButton(
                        onClick = { pdfSaver.launch("Horario_semanal_AgronomIA.pdf") },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = ExpressiveCorners.Full
                    ) {
                        Icon(Icons.Filled.DateRange, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Exportar PDF",
                            style = AgronomIaTheme.emphasizedTypography.labelLarge
                        )
                    }
                }
                WeeklyClassesSection(classes = state.classes, highContrast = highContrast)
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
private fun ScheduleMetric(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(ExpressiveCorners.Large),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.68f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Text(value, style = AgronomIaTheme.emphasizedTypography.titleLarge, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
    val cardRadius = ExpressiveCorners.LargeIncreased // 20dp
    val fieldShape = RoundedCornerShape(ExpressiveCorners.Medium) // 12dp

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Revisa los bloques detectados",
            style = AgronomIaTheme.emphasizedTypography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Corrige los nombres, días u horas si la IA leyó mal alguna celda.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        classes.forEachIndexed { index, block ->
            Surface(
                shape = RoundedCornerShape(cardRadius),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = if (highContrast) BorderStroke(2.dp, MaterialTheme.colorScheme.outline) else null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Bloque ${index + 1}",
                            style = AgronomIaTheme.emphasizedTypography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onRemove(index) }) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "Quitar bloque",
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = block.courseCode,
                            onValueChange = { value -> onUpdate(index) { it.copy(courseCode = value) } },
                            label = { Text("Código") },
                            singleLine = true,
                            shape = fieldShape,
                            modifier = Modifier.weight(1f)
                        )
                        DaySelector(block.dayOfWeek, Modifier.weight(1.2f)) { value ->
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
                .height(48.dp),
            shape = ExpressiveCorners.Full
        ) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Agregar bloque de clase")
        }
        Button(
            onClick = onConfirm,
            enabled = classes.isNotEmpty() && !saving,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = ExpressiveCorners.Full
        ) {
            if (saving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            } else {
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
            Text("Cancelar importación")
        }
    }
}

@Composable
private fun WeeklyClassesSection(
    classes: List<WeeklyClassDto>,
    highContrast: Boolean
) {
    val cardCorner = ExpressiveCorners.Large // 16dp
    val timeCorner = nestedRadius(cardCorner, 6.dp) // 10dp

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Clases oficiales",
            style = AgronomIaTheme.emphasizedTypography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        for (day in 1..7) {
            val blocks = classes.filter { it.dayOfWeek == day }.sortedBy { it.startTime }
            if (blocks.isEmpty()) continue
            Surface(
                shape = ExpressiveCorners.Full,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = weekDays[day],
                    style = AgronomIaTheme.emphasizedTypography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
            blocks.forEach { block ->
                Surface(
                    shape = RoundedCornerShape(cardCorner),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = if (highContrast) BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline) else null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(timeCorner),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "${block.startTime}\n${block.endTime}",
                                style = AgronomIaTheme.emphasizedTypography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = block.courseName,
                                style = AgronomIaTheme.emphasizedTypography.bodyMedium,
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
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = EcoLeafIcon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "Plan de cuidados",
                style = AgronomIaTheme.emphasizedTypography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Text(
            text = "La IA usa la ficha de tus plantas y busca momentos sin clases. Las entregas de Canvas se mantienen aparte.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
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
                enabled = draftTasks.isNotEmpty() && draftTasks.none {
                    hasConflict(it.dayOfWeek, it.startTime, it.durationMinutes, classes)
                } && !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = ExpressiveCorners.Full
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
                Text(
                    text = "Aún no hay un plan confirmado.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            savedTasks.groupBy { it.dayOfWeek }.toSortedMap().forEach { (day, tasks) ->
                Surface(
                    shape = ExpressiveCorners.Full,
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = weekDays.getOrElse(day) { "Día" },
                        style = AgronomIaTheme.emphasizedTypography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
                tasks.forEach { task ->
                    Surface(
                        shape = RoundedCornerShape(ExpressiveCorners.Large),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = if (highContrast) BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline) else null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${task.startTime} · ${task.plantName}",
                                        style = AgronomIaTheme.emphasizedTypography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = task.title,
                                        style = AgronomIaTheme.emphasizedTypography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                TextButton(onClick = { onDelete(task.id) }) {
                                    Text("Quitar", color = MaterialTheme.colorScheme.error)
                                }
                            }
                            if (task.instructions.isNotBlank()) {
                                Text(
                                    text = task.instructions,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (hasConflict(task, classes)) {
                                Surface(
                                    shape = RoundedCornerShape(ExpressiveCorners.Medium),
                                    color = MaterialTheme.colorScheme.errorContainer
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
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
                                            Text("Reprogramar")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        FilledTonalButton(
            onClick = onGenerate,
            enabled = !isGenerating && !isSaving,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = ExpressiveCorners.Full
        ) {
            if (isGenerating) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            } else {
                Text(
                    text = if (savedTasks.isEmpty()) {
                        "Generar propuesta con IA"
                    } else {
                        "Regenerar propuesta con IA"
                    },
                    style = AgronomIaTheme.emphasizedTypography.labelLarge
                )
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
    val fieldShape = RoundedCornerShape(ExpressiveCorners.Medium)
    Surface(
        shape = RoundedCornerShape(ExpressiveCorners.LargeIncreased),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = if (highContrast) BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline) else null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = task.plantName,
                    style = AgronomIaTheme.emphasizedTypography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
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
                DaySelector(task.dayOfWeek, Modifier.weight(1.2f)) { day ->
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
                        onUpdate { it.copy(durationMinutes = value.filter(Char::isDigit).toIntOrNull() ?: 0) }
                    },
                    label = { Text("Min") },
                    shape = fieldShape,
                    modifier = Modifier.weight(0.7f),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
            if (hasConflict(task.dayOfWeek, task.startTime, task.durationMinutes, classes)) {
                Text(
                    text = "Este cuidado se cruza con una clase. Cambia el día o la hora para guardar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun DaySelector(dayOfWeek: Int, modifier: Modifier = Modifier, onSelected: (Int) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(ExpressiveCorners.Medium)
        ) {
            Text(weekDays.getOrElse(dayOfWeek) { "Día" })
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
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
private fun MessageCard(message: String, isError: Boolean) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(ExpressiveCorners.Large),
        color = if (isError) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        }
    ) {
        Text(
            text = message,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            style = MaterialTheme.typography.bodySmall,
            color = if (isError) {
                MaterialTheme.colorScheme.onErrorContainer
            } else {
                MaterialTheme.colorScheme.onSecondaryContainer
            }
        )
    }
}

private fun hasConflict(task: CarePlanTaskDto, classes: List<WeeklyClassDto>) =
    hasConflict(task.dayOfWeek, task.startTime, task.durationMinutes, classes)

private fun hasConflict(day: Int, time: String, duration: Int, classes: List<WeeklyClassDto>): Boolean {
    return try {
        val start = LocalTime.parse(time).toSecondOfDay() / 60
        val end = start + duration
        classes.any { block ->
            if (block.dayOfWeek != day) false else {
                val classStart = LocalTime.parse(block.startTime).toSecondOfDay() / 60
                val classEnd = LocalTime.parse(block.endTime).toSecondOfDay() / 60
                start < classEnd && end > classStart
            }
        }
    } catch (_: Exception) { false }
}
