package com.study.organizer.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.study.organizer.data.AiMode
import com.study.organizer.ui.components.*
import com.study.organizer.viewmodel.StudyViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(vm: StudyViewModel) {
    val state by vm.state.collectAsState()
    val config = LocalConfiguration.current
    val isWide = config.screenWidthDp >= 600

    // Dialog state
    var newSubjectName by remember { mutableStateOf("") }

    if (state.showAddSubjectDialog) {
        AddSubjectDialog(
            value = newSubjectName,
            onValueChange = { newSubjectName = it },
            onConfirm = { vm.addSubject(newSubjectName); newSubjectName = "" },
            onDismiss = { vm.hideAddSubjectDialog(); newSubjectName = "" }
        )
    }
    if (state.showDeleteNoteDialog) {
        ConfirmDeleteDialog(
            title = "Eliminar apunte",
            message = "¿Seguro que quieres eliminar \"${state.selectedNote?.title}\"?",
            onConfirm = { vm.deleteNote() },
            onDismiss = { vm.hideDeleteNoteDialog() }
        )
    }

    if (isWide) {
        // ── Tablet / landscape: sidebar + editor side-by-side ─────────────────
        Row(Modifier.fillMaxSize()) {
            SubjectSidebar(
                vm = vm,
                modifier = Modifier
                    .width(220.dp)
                    .fillMaxHeight()
            )
            HorizontalDivider(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(0.5.dp)
            )
            NoteListPanel(
                vm = vm,
                modifier = Modifier
                    .width(200.dp)
                    .fillMaxHeight()
            )
            HorizontalDivider(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(0.5.dp)
            )
            NoteEditorPanel(
                vm = vm,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    } else {
        // ── Phone: bottom sheet navigation ────────────────────────────────────
        PhoneLayout(vm = vm)
    }
}

// ── Sidebar ───────────────────────────────────────────────────────────────────

@Composable
fun SubjectSidebar(vm: StudyViewModel, modifier: Modifier = Modifier) {
    val state by vm.state.collectAsState()
    Column(
        modifier = modifier
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            "Materias",
            fontSize = 11.sp,
            letterSpacing = 0.06.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
        )
        HorizontalDivider(thickness = 0.5.dp)
        Spacer(Modifier.height(4.dp))
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            items(state.subjects) { subject ->
                SubjectItem(
                    subject = subject,
                    isSelected = state.selectedSubject?.id == subject.id,
                    onClick = { vm.selectSubject(subject) }
                )
            }
        }
        OutlinedButton(
            onClick = { vm.showAddSubjectDialog() },
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(8.dp)
        ) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Nueva materia", fontSize = 13.sp)
        }
    }
}

// ── Note list panel ───────────────────────────────────────────────────────────

@Composable
fun NoteListPanel(vm: StudyViewModel, modifier: Modifier = Modifier) {
    val state by vm.state.collectAsState()
    Column(
        modifier = modifier.padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = state.selectedSubject?.name ?: "Apuntes",
                fontSize = 11.sp,
                letterSpacing = 0.06.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (state.selectedSubject != null) {
                IconButton(onClick = { vm.newNote() }, modifier = Modifier.size(28.dp)) {
                    Icon(
                        Icons.Outlined.Add,
                        contentDescription = "Nuevo apunte",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        HorizontalDivider(thickness = 0.5.dp)
        if (state.selectedSubject == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "Selecciona una materia",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items(state.notes) { note ->
                    NoteItem(
                        note = note,
                        isSelected = state.selectedNote?.id == note.id,
                        onClick = { vm.selectNote(note) }
                    )
                }
                if (state.notes.isEmpty()) {
                    item {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(top = 24.dp), contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Sin apuntes aún",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

// ── Note editor panel ─────────────────────────────────────────────────────────

@Composable
fun NoteEditorPanel(vm: StudyViewModel, modifier: Modifier = Modifier) {
    val state by vm.state.collectAsState()
    val scroll = rememberScrollState()
    val canEdit = state.selectedSubject != null

    if (!canEdit) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Outlined.Book,
                    contentDescription = null,
                    modifier = Modifier.size(40.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Selecciona una materia para comenzar",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 14.sp
                )
            }
        }
        return
    }

    Column(
        modifier = modifier
            .padding(20.dp)
            .verticalScroll(scroll),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ── Title row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextField(
                value = state.editTitle,
                onValueChange = { vm.onTitleChange(it) },
                placeholder = {
                    Text(
                        "Título del apunte...",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium
                    )
                },
                colors = TextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                    focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent
                ),
                textStyle = LocalTextStyle.current.copy(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium
                ),
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (state.selectedNote != null) {
                    IconButton(onClick = { vm.showDeleteNoteDialog() }) {
                        Icon(
                            Icons.Outlined.Delete,
                            contentDescription = "Eliminar",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
                FilledTonalButton(onClick = { vm.saveNote() }) {
                    Icon(
                        Icons.Outlined.Save,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Guardar", fontSize = 13.sp)
                }
            }
        }

        HorizontalDivider(thickness = 0.5.dp)

        // ── Body
        TextField(
            value = state.editBody,
            onValueChange = { vm.onBodyChange(it) },
            placeholder = { Text("Escribe tus apuntes aquí...", fontSize = 14.sp) },
            colors = TextFieldDefaults.colors(
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 160.dp),
            textStyle = LocalTextStyle.current.copy(fontSize = 14.sp, lineHeight = 22.sp)
        )

        HorizontalDivider(thickness = 0.5.dp)

        // ── AI buttons
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            AiChipButton(
                icon = Icons.Outlined.AutoAwesome,
                label = "Resumen",
                enabled = state.editBody.isNotBlank() && !state.aiLoading,
                onClick = { vm.runAI(AiMode.SUMMARY) }
            )
            AiChipButton(
                icon = Icons.Outlined.Quiz,
                label = "Preguntas",
                enabled = state.editBody.isNotBlank() && !state.aiLoading,
                onClick = { vm.runAI(AiMode.QUESTIONS) }
            )
            AiChipButton(
                icon = Icons.Outlined.Lightbulb,
                label = "Conceptos",
                enabled = state.editBody.isNotBlank() && !state.aiLoading,
                onClick = { vm.runAI(AiMode.CONCEPTS) }
            )
        }

        // ── AI result
        if (state.aiMode != null || state.aiLoading) {
            AiResultCard(
                mode = state.aiMode ?: AiMode.SUMMARY,
                content = state.aiResult,
                isLoading = state.aiLoading,
                error = state.aiError,
                onDismiss = { vm.clearAiResult() }
            )
        }
    }
}

// ── Phone layout ──────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhoneLayout(vm: StudyViewModel) {
    val state by vm.state.collectAsState()
    var tab by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("StudyOrganizer", fontWeight = FontWeight.Medium) },
                actions = {
                    if (tab == 1 && state.selectedSubject != null) {
                        IconButton(onClick = { vm.newNote() }) {
                            Icon(Icons.Outlined.Add, contentDescription = "Nuevo apunte")
                        }
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    icon = { Icon(Icons.Outlined.LibraryBooks, contentDescription = null) },
                    label = { Text("Materias") }
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    icon = { Icon(Icons.Outlined.Notes, contentDescription = null) },
                    label = { Text("Apuntes") }
                )
                NavigationBarItem(
                    selected = tab == 2,
                    onClick = { tab = 2 },
                    icon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                    label = { Text("Editor") }
                )
            }
        }
    ) { padding ->
        Box(
            Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            when (tab) {
                0 -> Column(
                    Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        "Materias",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 0.06.sp
                    )
                    HorizontalDivider(thickness = 0.5.dp)
                    Spacer(Modifier.height(4.dp))
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(state.subjects) { subject ->
                            SubjectItem(
                                subject = subject,
                                isSelected = state.selectedSubject?.id == subject.id,
                                onClick = { vm.selectSubject(subject); tab = 1 }
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { vm.showAddSubjectDialog() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Nueva materia")
                    }
                }

                1 -> Column(
                    Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        state.selectedSubject?.name ?: "Selecciona una materia",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 0.06.sp
                    )
                    HorizontalDivider(thickness = 0.5.dp)
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        items(state.notes) { note ->
                            NoteItem(note, state.selectedNote?.id == note.id) {
                                vm.selectNote(note); tab = 2
                            }
                        }
                    }
                }

                2 -> NoteEditorPanel(vm = vm, modifier = Modifier.fillMaxSize())
            }
        }
    }
}
