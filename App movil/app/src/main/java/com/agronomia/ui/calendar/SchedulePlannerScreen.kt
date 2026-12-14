package com.agronomia.ui.calendar

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.agronomia.data.remote.CarePlanTaskDto
import com.agronomia.data.remote.IdentifiedPlantDto
import com.agronomia.data.remote.WeeklyClassDto
import com.agronomia.ui.components.AgronomIaTopBar
import com.agronomia.ui.components.EcoLeafIcon
import com.agronomia.ui.theme.AgronomIaTheme
import com.agronomia.ui.theme.ExpressiveCorners
import com.agronomia.ui.theme.LocalAccessibilityState
import java.time.LocalTime
import java.time.LocalDate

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
            subtitle = when (selectedTab) {
                0 -> "Clases por día y hora"
                1 -> "Riego personalizado por planta"
                else -> "Entregas de Canvas LMS"
            }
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
                        text = "Horario",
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
                        text = "Cuidados",
                        style = if (selectedTab == 1) {
                            AgronomIaTheme.emphasizedTypography.titleSmall
                        } else {
                            MaterialTheme.typography.titleSmall
                        }
                    )
                }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                selectedContentColor = MaterialTheme.colorScheme.primary,
                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                text = {
                    Text(
                        text = "Canvas",
                        style = if (selectedTab == 2) AgronomIaTheme.emphasizedTypography.titleSmall else MaterialTheme.typography.titleSmall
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
            when (selectedTab) {
                0 -> SchedulePlannerScreen()
                1 -> CarePlanScreen()
                else -> CanvasTasksScreen()
            }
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
                            .height(52.dp),
                        shape = ExpressiveCorners.Full,
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (state.isUploading) "Analizando…" else "Cambiar horario",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = { pdfSaver.launch("Horario_semanal_AgronomIA.pdf") },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        shape = ExpressiveCorners.Full,
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Filled.DateRange, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Exportar PDF",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                WeeklyClassesSection(classes = state.classes, highContrast = highContrast)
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
private fun WeeklyClassesSection(classes: List<WeeklyClassDto>, highContrast: Boolean) {
    val today = remember { LocalDate.now().dayOfWeek.value }
    var selectedDay by remember { mutableIntStateOf(today) }
    val blocks = classes.filter { it.dayOfWeek == selectedDay }.sortedBy { it.startTime }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Agenda por horas", style = AgronomIaTheme.emphasizedTypography.titleMedium, modifier = Modifier.weight(1f))
            Text("${classes.size} clases", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (1..7).forEach { day ->
                FilterChip(
                    selected = selectedDay == day,
                    onClick = { selectedDay = day },
                    label = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(weekDays[day].take(3))
                            if (day == today) Text("HOY", style = MaterialTheme.typography.labelSmall)
                        }
                    },
                    border = if (highContrast) BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline) else null
                )
            }
        }
        if (blocks.isEmpty()) {
            Surface(shape = RoundedCornerShape(ExpressiveCorners.Large), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Filled.DateRange, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("${weekDays.getOrElse(selectedDay) { "Este día" }}: sin clases programadas.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                }
            }
        } else {
            blocks.forEach { block ->
                Surface(
                    shape = RoundedCornerShape(ExpressiveCorners.ExtraLarge),
                    color = if (selectedDay == today) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = if (highContrast) BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(ExpressiveCorners.Large), color = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f)) {
                            Text("${block.startTime}\n${block.endTime}", style = AgronomIaTheme.emphasizedTypography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp))
                        }
                        Column(Modifier.weight(1f)) {
                            Text(block.courseName, style = AgronomIaTheme.emphasizedTypography.bodyMedium, color = if (selectedDay == today) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface)
                            val meta = listOf(block.courseCode, block.section).filter(String::isNotBlank).joinToString(" · ")
                            if (meta.isNotBlank()) Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
@Composable
private fun CarePlanScreen(viewModel: WeeklyScheduleViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsState()
    val highContrast = LocalAccessibilityState.current.highContrast
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(ExpressiveCorners.ExtraLarge),
            color = MaterialTheme.colorScheme.tertiaryContainer,
            border = if (highContrast) BorderStroke(2.dp, MaterialTheme.colorScheme.outline) else null,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("RIEGO PERSONALIZADO", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text("Plan de cuidados", style = AgronomIaTheme.emphasizedTypography.headlineSmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
                Text("Cada planta tiene su propio ritmo. Revisa los cruces antes de guardar los horarios.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.82f))
            }
        }
        state.error?.let { MessageCard(it, isError = true) }
        state.notice?.let { MessageCard(it, isError = false) }
        if (state.isLoading) {
            Box(Modifier.fillMaxWidth().padding(36.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            CarePlanSection(
                savedTasks = state.careTasks,
                draftTasks = state.draftCareTasks,
                classes = state.classes,
                plants = state.plants,
                selectedPlantId = state.selectedCarePlantId,
                isGenerating = state.isGenerating,
                isSaving = state.isSaving,
                highContrast = highContrast,
                onPlantSelect = viewModel::selectCarePlant,
                onEditSaved = viewModel::editCarePlan,
                onGenerate = viewModel::generateCarePlan,
                onUpdateDraft = viewModel::updateDraftTask,
                onRemoveDraft = viewModel::removeDraftTask,
                onConfirm = viewModel::confirmCarePlan,
                onDelete = viewModel::deleteCareTask
            )
        }
    }
}

@Composable
private fun CarePlanSection(
    savedTasks: List<CarePlanTaskDto>,
    draftTasks: List<CarePlanTaskDto>?,
    classes: List<WeeklyClassDto>,
    plants: List<IdentifiedPlantDto>,
    selectedPlantId: String?,
    isGenerating: Boolean,
    isSaving: Boolean,
    highContrast: Boolean,
    onPlantSelect: (String) -> Unit,
    onEditSaved: (String) -> Unit,
    onGenerate: () -> Unit,
    onUpdateDraft: (Int, (CarePlanTaskDto) -> CarePlanTaskDto) -> Unit,
    onRemoveDraft: (Int) -> Unit,
    onConfirm: () -> Unit,
    onDelete: (String) -> Unit
) {
    var plantMenuExpanded by remember { mutableStateOf(false) }
    val selectedPlant = plants.firstOrNull { it.id == selectedPlantId }
    val otherPlantsSaved = savedTasks.filter { it.plantId != selectedPlantId }
    val draftCollisions = mutableListOf<Pair<CarePlanTaskDto, CarePlanTaskDto>>()
    val savedCollisions = mutableListOf<Pair<CarePlanTaskDto, CarePlanTaskDto>>()
    savedTasks.forEachIndexed { index, task ->
        savedTasks.drop(index + 1).filter { careTasksOverlap(task, it) }.forEach { savedCollisions += task to it }
    }
    draftTasks?.forEachIndexed { index, task ->
        otherPlantsSaved.filter { careTasksOverlap(task, it) }.forEach { draftCollisions += task to it }
        draftTasks.drop(index + 1).filter { careTasksOverlap(task, it) }.forEach { draftCollisions += task to it }
    }
    val classConflicts = draftTasks.orEmpty().filter { hasConflict(it, classes) }
    val validDraft = draftTasks?.all { task ->
        task.title.isNotBlank() && task.durationMinutes in 5..180 &&
            runCatching { LocalTime.parse(task.startTime) }.isSuccess
    } == true

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Horarios guardados", style = AgronomIaTheme.emphasizedTypography.titleMedium)
        if (savedTasks.isEmpty()) {
            Surface(shape = RoundedCornerShape(ExpressiveCorners.Large), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                Text("Todavía no hay riegos programados. Elige una planta para crear su plan semanal.", Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            savedTasks.groupBy { it.plantId }.values.forEach { plantTasks ->
                val plant = plants.firstOrNull { it.id == plantTasks.first().plantId }
                val plantName = plantTasks.first().plantName
                val savedPlantConflicts = savedCollisions.filter { pair -> pair.first.plantId == plantTasks.first().plantId || pair.second.plantId == plantTasks.first().plantId }
                Surface(shape = RoundedCornerShape(ExpressiveCorners.ExtraLarge), color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = if (highContrast) BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(plantName, style = AgronomIaTheme.emphasizedTypography.titleSmall)
                                plant?.scientificName?.takeIf { it.isNotBlank() }?.let {
                                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text("${plantTasks.size} ${if (plantTasks.size == 1) "cuidado semanal" else "cuidados semanales"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(enabled = !isSaving && plant != null, onClick = { plant?.let { onEditSaved(it.id) } }) { Text("Editar") }
                        }
                        plantTasks.sortedWith(compareBy<CarePlanTaskDto> { it.dayOfWeek }.thenBy { it.startTime }).forEach { task ->
                            Surface(shape = RoundedCornerShape(ExpressiveCorners.Large), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                                Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Surface(shape = RoundedCornerShape(ExpressiveCorners.Medium), color = MaterialTheme.colorScheme.secondaryContainer) {
                                        Column(Modifier.padding(horizontal = 9.dp, vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(weekDays.getOrElse(task.dayOfWeek) { "Día" }.take(3).uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                                            Text(task.startTime, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
                                        }
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text(task.title, style = MaterialTheme.typography.labelLarge)
                                        Text("${task.durationMinutes} min", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { onDelete(task.id) }) { Icon(Icons.Filled.Delete, contentDescription = "Quitar cuidado de $plantName", tint = MaterialTheme.colorScheme.error) }
                                }
                            }
                        }
                        if (savedPlantConflicts.isNotEmpty()) CareConflictNotice(savedPlantConflicts, "Hay horarios de riego que coinciden entre plantas.")
                        if (plantTasks.any { hasConflict(it, classes) }) {
                            Surface(shape = RoundedCornerShape(ExpressiveCorners.Large), color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
                                Text("Este plan coincide con una o más clases. Edítalo para ajustar sus horas.", Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }

        Text("Crear o ajustar un plan", style = AgronomIaTheme.emphasizedTypography.titleMedium)
        if (plants.isEmpty()) {
            MessageCard("Primero identifica una planta para crear su plan de cuidados.", isError = false)
        } else {
            Box {
                OutlinedButton(onClick = { plantMenuExpanded = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(ExpressiveCorners.Large)) {
                    Icon(EcoLeafIcon, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        selectedPlant?.let { plant ->
                            plant.commonName.ifBlank { plant.scientificName } +
                                plant.scientificName.takeIf { it.isNotBlank() && plant.commonName.isNotBlank() }?.let { " · $it" }.orEmpty()
                        } ?: "Selecciona una planta",
                        modifier = Modifier.weight(1f), textAlign = TextAlign.Start, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Text("⌄", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                }
                DropdownMenu(expanded = plantMenuExpanded, onDismissRequest = { plantMenuExpanded = false }) {
                    plants.forEach { plant ->
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(plant.commonName.ifBlank { plant.scientificName })
                                    if (plant.scientificName.isNotBlank() && plant.commonName.isNotBlank()) {
                                        Text(plant.scientificName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            },
                            onClick = { onPlantSelect(plant.id); plantMenuExpanded = false }
                        )
                    }
                }
            }
            Button(onClick = onGenerate, enabled = selectedPlant != null && !isGenerating && !isSaving, modifier = Modifier.fillMaxWidth().height(50.dp), shape = ExpressiveCorners.Full) {
                if (isGenerating) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                else Text(if (selectedPlantId != null && savedTasks.any { it.plantId == selectedPlantId }) "Generar nueva propuesta para esta planta" else "Generar plan para esta planta")
            }
        }

        if (draftTasks != null) {
            Text("Propuesta de ${selectedPlant?.let { it.commonName.ifBlank { it.scientificName } } ?: "la planta"}", style = AgronomIaTheme.emphasizedTypography.titleSmall)
            if (draftTasks.isEmpty()) Text("No hay acciones seguras que proponer. Puedes guardar el plan vacío para quitar los horarios anteriores de esta planta.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (draftCollisions.isNotEmpty()) CareConflictNotice(draftCollisions, "Estos riegos se cruzan. Cambia el día o la hora antes de guardar.")
            if (classConflicts.isNotEmpty()) {
                Surface(shape = RoundedCornerShape(ExpressiveCorners.Large), color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
                    Text("Algunos cuidados coinciden con tus clases. Ajusta sus horarios para poder guardar.", Modifier.padding(14.dp), color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodyMedium)
                }
            }
            draftTasks.forEachIndexed { index, task ->
                val peerNames = draftCollisions.filter { it.first == task || it.second == task }.map { if (it.first == task) it.second.plantName else it.first.plantName }.distinct()
                val occupiedTasks = otherPlantsSaved + draftTasks.filterIndexed { otherIndex, _ -> otherIndex != index }
                val recommendations = if (hasConflict(task, classes) || peerNames.isNotEmpty()) {
                    careRecommendations(task, classes, occupiedTasks)
                } else emptyList()
                CareTaskEditor(
                    task, classes, highContrast,
                    onUpdate = { onUpdateDraft(index, it) },
                    onDelete = { onRemoveDraft(index) },
                    plantConflictNames = peerNames,
                    recommendations = recommendations,
                    onChooseRecommendation = { slot -> onUpdateDraft(index) { it.copy(dayOfWeek = slot.day, startTime = slot.time) } }
                )
            }
            Button(
                onClick = onConfirm,
                enabled = selectedPlantId != null && !isSaving && validDraft && draftCollisions.isEmpty() && classConflicts.isEmpty(),
                modifier = Modifier.fillMaxWidth().height(52.dp), shape = ExpressiveCorners.Full
            ) {
                if (isSaving) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                else Text(if (draftTasks.isEmpty()) "Guardar plan vacío" else "Guardar plan de esta planta")
            }
        }
    }
}

@Composable
private fun CareConflictNotice(conflicts: List<Pair<CarePlanTaskDto, CarePlanTaskDto>>, title: String) {
    Surface(shape = RoundedCornerShape(ExpressiveCorners.ExtraLarge), color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                Text(title, style = AgronomIaTheme.emphasizedTypography.labelLarge, color = MaterialTheme.colorScheme.onErrorContainer)
            }
            conflicts.distinct().forEach { (first, second) ->
                Text("${weekDays.getOrElse(first.dayOfWeek) { "Día" }} ${first.startTime}: ${first.plantName} y ${second.plantName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
            }
        }
    }
}

private fun careTasksOverlap(first: CarePlanTaskDto, second: CarePlanTaskDto): Boolean {
    if (first.dayOfWeek != second.dayOfWeek) return false
    return runCatching {
        val firstStart = LocalTime.parse(first.startTime).toSecondOfDay() / 60
        val secondStart = LocalTime.parse(second.startTime).toSecondOfDay() / 60
        firstStart < secondStart + second.durationMinutes && secondStart < firstStart + first.durationMinutes
    }.getOrDefault(false)
}

private data class CareTimeRecommendation(val day: Int, val time: String)

private fun careRecommendations(
    task: CarePlanTaskDto,
    classes: List<WeeklyClassDto>,
    occupiedTasks: List<CarePlanTaskDto>
): List<CareTimeRecommendation> {
    val currentMinute = runCatching { LocalTime.parse(task.startTime).toSecondOfDay() / 60 }.getOrDefault(7 * 60)
    val slotsPerDay = 56 // 07:00–20:45, in 15-minute steps
    val currentDaySlot = ((currentMinute - 7 * 60) / 15).coerceIn(0, slotsPerDay - 1)
    val startSlot = (task.dayOfWeek - 1) * slotsPerDay + currentDaySlot
    val result = mutableListOf<CareTimeRecommendation>()
    for (offset in 1..(slotsPerDay * 7)) {
        val absoluteSlot = (startSlot + offset) % (slotsPerDay * 7)
        val day = absoluteSlot / slotsPerDay + 1
        val minute = 7 * 60 + (absoluteSlot % slotsPerDay) * 15
        if (minute + task.durationMinutes > 21 * 60) continue
        val time = LocalTime.of(minute / 60, minute % 60)
        if (hasConflict(day, time.toString(), task.durationMinutes, classes)) continue
        val conflictsWithCare = occupiedTasks.any { other ->
            other.dayOfWeek == day && runCatching {
                val otherStart = LocalTime.parse(other.startTime).toSecondOfDay() / 60
                minute < otherStart + other.durationMinutes && minute + task.durationMinutes > otherStart
            }.getOrDefault(false)
        }
        if (!conflictsWithCare) result += CareTimeRecommendation(day, time.toString())
        if (result.size == 2) return result
    }
    return result
}

@Composable
private fun CareTaskEditor(
    task: CarePlanTaskDto,
    classes: List<WeeklyClassDto>,
    highContrast: Boolean,
    onUpdate: ((CarePlanTaskDto) -> CarePlanTaskDto) -> Unit,
    onDelete: () -> Unit,
    plantConflictNames: List<String> = emptyList(),
    recommendations: List<CareTimeRecommendation> = emptyList(),
    onChooseRecommendation: (CareTimeRecommendation) -> Unit = {}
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
            val classConflict = hasConflict(task.dayOfWeek, task.startTime, task.durationMinutes, classes)
            if (classConflict) {
                Text(
                    text = "Este cuidado se cruza con una clase. Cambia el día o la hora para guardar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            if (plantConflictNames.isNotEmpty()) {
                Surface(shape = RoundedCornerShape(ExpressiveCorners.Medium), color = MaterialTheme.colorScheme.errorContainer) {
                    Text(
                        text = "Se cruza con el riego de ${plantConflictNames.joinToString()}.",
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
            if (classConflict || plantConflictNames.isNotEmpty()) {
                Text(
                    if (recommendations.size == 2) {
                        "Elige una de estas dos horas libres según tu horario de Tecsup${if (plantConflictNames.isNotEmpty()) " y los otros riegos" else ""}:"
                    } else {
                        "Alternativas libres según tu horario de Tecsup${if (plantConflictNames.isNotEmpty()) " y los otros riegos" else ""}:"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (recommendations.isEmpty()) {
                    Text("No encontramos alternativas libres esta semana. Prueba otro día u hora.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        recommendations.forEachIndexed { index, slot ->
                            FilterChip(
                                selected = false,
                                onClick = { onChooseRecommendation(slot) },
                                label = { Text("${weekDays.getOrElse(slot.day) { "Día" }.take(3)} · ${slot.time}") },
                                leadingIcon = { Text("${index + 1}", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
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
