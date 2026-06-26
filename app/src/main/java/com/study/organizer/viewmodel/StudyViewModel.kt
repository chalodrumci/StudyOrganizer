package com.study.organizer.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import com.study.organizer.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class UiState(
    val subjects: List<Subject> = emptyList(),
    val selectedSubject: Subject? = null,
    val notes: List<Note> = emptyList(),
    val selectedNote: Note? = null,
    // editor fields
    val editTitle: String = "",
    val editBody: String = "",
    // AI
    val aiMode: AiMode? = null,
    val aiResult: String = "",
    val aiLoading: Boolean = false,
    val aiError: String? = null,
    // dialogs
    val showAddSubjectDialog: Boolean = false,
    val showDeleteNoteDialog: Boolean = false,
)

class StudyViewModel(app: Application) : AndroidViewModel(app) {

    private val db = Room.databaseBuilder(app, AppDatabase::class.java, "study_db")
        .fallbackToDestructiveMigration()
        .build()

    private val subjectDao = db.subjectDao()
    private val noteDao = db.noteDao()

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private val subjectColors = listOf(
        "#7F77DD", "#1D9E75", "#D85A30", "#378ADD", "#BA7517", "#D4537E"
    )
    private var colorIndex = 0

    init {
        viewModelScope.launch {
            subjectDao.getAllFlow().collect { subjects ->
                _state.update { it.copy(subjects = subjects) }
                // seed demo data on first launch
                if (subjects.isEmpty()) seedDemoData()
            }
        }
    }

    // ── Subject actions ───────────────────────────────────────────────────────

    fun selectSubject(subject: Subject) {
        _state.update { it.copy(selectedSubject = subject, selectedNote = null, editTitle = "", editBody = "", aiResult = "", aiMode = null) }
        viewModelScope.launch {
            noteDao.getForSubjectFlow(subject.id).collect { notes ->
                _state.update { it.copy(notes = notes) }
                // Auto-select first note
                if (_state.value.selectedNote == null && notes.isNotEmpty()) {
                    selectNote(notes.first())
                }
            }
        }
    }

    fun showAddSubjectDialog() = _state.update { it.copy(showAddSubjectDialog = true) }
    fun hideAddSubjectDialog() = _state.update { it.copy(showAddSubjectDialog = false) }

    fun addSubject(name: String) {
        if (name.isBlank()) return
        val color = subjectColors[colorIndex % subjectColors.size]
        colorIndex++
        viewModelScope.launch {
            val id = subjectDao.insert(Subject(name = name.trim(), colorHex = color))
            val inserted = Subject(id = id, name = name.trim(), colorHex = color)
            selectSubject(inserted)
        }
        hideAddSubjectDialog()
    }

    fun deleteSubject(subject: Subject) {
        viewModelScope.launch {
            subjectDao.delete(subject)
            _state.update { it.copy(selectedSubject = null, selectedNote = null, notes = emptyList()) }
        }
    }

    // ── Note actions ──────────────────────────────────────────────────────────

    fun selectNote(note: Note) {
        _state.update { it.copy(selectedNote = note, editTitle = note.title, editBody = note.body, aiResult = "", aiMode = null) }
    }

    fun onTitleChange(v: String) = _state.update { it.copy(editTitle = v) }
    fun onBodyChange(v: String) = _state.update { it.copy(editBody = v) }

    fun saveNote() {
        val st = _state.value
        val subject = st.selectedSubject ?: return
        viewModelScope.launch {
            val existing = st.selectedNote
            if (existing != null) {
                noteDao.update(existing.copy(title = st.editTitle, body = st.editBody, updatedAt = System.currentTimeMillis()))
            } else {
                noteDao.insert(Note(subjectId = subject.id, title = st.editTitle, body = st.editBody))
            }
        }
    }

    fun newNote() {
        _state.update { it.copy(selectedNote = null, editTitle = "", editBody = "", aiResult = "", aiMode = null) }
    }

    fun showDeleteNoteDialog() = _state.update { it.copy(showDeleteNoteDialog = true) }
    fun hideDeleteNoteDialog() = _state.update { it.copy(showDeleteNoteDialog = false) }

    fun deleteNote() {
        val note = _state.value.selectedNote ?: return
        viewModelScope.launch {
            noteDao.delete(note)
            _state.update { it.copy(selectedNote = null, editTitle = "", editBody = "", showDeleteNoteDialog = false) }
        }
    }

    // ── AI ────────────────────────────────────────────────────────────────────

    fun runAI(mode: AiMode) {
        val body = _state.value.editBody.trim()
        if (body.isEmpty()) return
        _state.update { it.copy(aiLoading = true, aiMode = mode, aiResult = "", aiError = null) }
        viewModelScope.launch {
            val result = AnthropicClient.complete(buildPrompt(mode, body))
            result.fold(
                onSuccess = { text -> _state.update { it.copy(aiLoading = false, aiResult = text) } },
                onFailure = { e -> _state.update { it.copy(aiLoading = false, aiError = e.message) } }
            )
        }
    }

    fun clearAiResult() = _state.update { it.copy(aiResult = "", aiMode = null, aiError = null) }

    // ── Seed ──────────────────────────────────────────────────────────────────

    private suspend fun seedDemoData() {
        val s1 = subjectDao.insert(Subject(name = "Álgebra Lineal", colorHex = "#7F77DD"))
        val s2 = subjectDao.insert(Subject(name = "Estructuras de Datos", colorHex = "#1D9E75"))
        val s3 = subjectDao.insert(Subject(name = "Android Dev", colorHex = "#D85A30"))
        noteDao.insert(Note(subjectId = s1, title = "Espacios vectoriales",
            body = "Un espacio vectorial es un conjunto V con dos operaciones: suma de vectores y multiplicación por escalares, que satisfacen 8 axiomas fundamentales. Ejemplos: R², R³, polinomios de grado ≤ n."))
        noteDao.insert(Note(subjectId = s1, title = "Independencia lineal",
            body = "Un conjunto de vectores {v1,...,vk} es linealmente independiente si la única solución de c1·v1 + ... + ck·vk = 0 es c1 = ... = ck = 0."))
        noteDao.insert(Note(subjectId = s2, title = "Big-O Notation",
            body = "La notación Big-O describe el comportamiento asintótico de un algoritmo. O(1) es tiempo constante, O(log n) logarítmico, O(n) lineal, O(n²) cuadrático."))
        noteDao.insert(Note(subjectId = s3, title = "Jetpack Compose",
            body = "Compose es el toolkit moderno de Android para UI declarativa. Los @Composable son funciones que describen la UI en función del estado. State hoisting sube el estado al padre para mejor testabilidad."))
    }
}
