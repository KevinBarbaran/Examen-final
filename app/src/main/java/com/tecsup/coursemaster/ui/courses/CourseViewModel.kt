package com.tecsup.coursemaster.ui.courses

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tecsup.coursemaster.model.Course
import com.tecsup.coursemaster.repository.AuthRepository
import com.tecsup.coursemaster.repository.CourseRepository
import com.tecsup.coursemaster.repository.FirestoreResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Estado de la UI para la lista de cursos.
 */
data class CourseListUiState(
    val isLoading: Boolean = false,
    val courses: List<Course> = emptyList(),
    val errorMessage: String? = null
)

/**
 * Estado de la UI para el formulario de curso.
 */
data class CourseFormUiState(
    val isLoading: Boolean = false,
    val isSuccess: Boolean = false,
    val errorMessage: String? = null,
    val course: Course = Course(),
    val isEditMode: Boolean = false,
    val nombreError: String? = null,
    val duracionError: String? = null
)

/**
 * ViewModel para manejar la lógica de cursos.
 * Implementa operaciones CRUD conectando la UI con el Repository.
 */
@HiltViewModel
class CourseViewModel @Inject constructor(
    private val courseRepository: CourseRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    // Estado para la lista de cursos
    private val _listUiState = MutableStateFlow(CourseListUiState())
    val listUiState: StateFlow<CourseListUiState> = _listUiState.asStateFlow()

    // Estado para el formulario de curso
    private val _formUiState = MutableStateFlow(CourseFormUiState())
    val formUiState: StateFlow<CourseFormUiState> = _formUiState.asStateFlow()

    // Estado para el diálogo de eliminación
    private val _showDeleteDialog = MutableStateFlow<Course?>(null)
    val showDeleteDialog: StateFlow<Course?> = _showDeleteDialog.asStateFlow()

    init {
        loadCourses()
    }

    /**
     * Carga los cursos del usuario actual en tiempo real.
     */
    fun loadCourses() {
        val userId = authRepository.currentUser?.uid ?: return

        viewModelScope.launch {
            courseRepository.getCoursesRealtime(userId).collect { result ->
                when (result) {
                    is FirestoreResult.Loading -> {
                        _listUiState.value = _listUiState.value.copy(isLoading = true)
                    }
                    is FirestoreResult.Success -> {
                        _listUiState.value = CourseListUiState(
                            isLoading = false,
                            courses = result.data
                        )
                    }
                    is FirestoreResult.Error -> {
                        _listUiState.value = CourseListUiState(
                            isLoading = false,
                            errorMessage = result.message
                        )
                    }
                }
            }
        }
    }

    // ==================== Funciones del formulario ====================

    /**
     * Inicializa el formulario para crear un nuevo curso.
     */
    fun initNewCourse() {
        _formUiState.value = CourseFormUiState(
            course = Course(),
            isEditMode = false
        )
    }

    /**
     * Inicializa el formulario para editar un curso existente.
     */
    fun initEditCourse(course: Course) {
        _formUiState.value = CourseFormUiState(
            course = course,
            isEditMode = true
        )
    }

    /**
     * Actualiza el nombre del curso.
     */
    fun onNombreChange(nombre: String) {
        _formUiState.value = _formUiState.value.copy(
            course = _formUiState.value.course.copy(nombre = nombre),
            nombreError = null
        )
    }

    /**
     * Actualiza la categoría del curso.
     */
    fun onCategoriaChange(categoria: String) {
        _formUiState.value = _formUiState.value.copy(
            course = _formUiState.value.course.copy(categoria = categoria)
        )
    }

    /**
     * Actualiza la duración del curso.
     */
    fun onDuracionChange(duracion: String) {
        val duracionInt = duracion.toIntOrNull() ?: 0
        _formUiState.value = _formUiState.value.copy(
            course = _formUiState.value.course.copy(duracion = duracionInt),
            duracionError = null
        )
    }

    /**
     * Actualiza el estado del curso.
     */
    fun onEstadoChange(estado: String) {
        _formUiState.value = _formUiState.value.copy(
            course = _formUiState.value.course.copy(estado = estado)
        )
    }

    /**
     * Valida el formulario antes de guardar.
     */
    private fun validateForm(): Boolean {
        var isValid = true
        val course = _formUiState.value.course

        if (course.nombre.isBlank()) {
            _formUiState.value = _formUiState.value.copy(nombreError = "El nombre es requerido")
            isValid = false
        }

        if (course.duracion <= 0) {
            _formUiState.value = _formUiState.value.copy(duracionError = "La duración debe ser mayor a 0")
            isValid = false
        }

        return isValid
    }

    /**
     * Guarda el curso (crear o actualizar según el modo).
     */
    fun saveCourse() {
        if (!validateForm()) return

        val userId = authRepository.currentUser?.uid ?: return
        val course = _formUiState.value.course.copy(userId = userId)

        viewModelScope.launch {
            _formUiState.value = _formUiState.value.copy(isLoading = true, errorMessage = null)

            val result = if (_formUiState.value.isEditMode) {
                courseRepository.updateCourse(course)
            } else {
                courseRepository.createCourse(course)
            }

            when (result) {
                is FirestoreResult.Success -> {
                    _formUiState.value = _formUiState.value.copy(
                        isLoading = false,
                        isSuccess = true
                    )
                }
                is FirestoreResult.Error -> {
                    _formUiState.value = _formUiState.value.copy(
                        isLoading = false,
                        errorMessage = result.message
                    )
                }
                is FirestoreResult.Loading -> {
                    _formUiState.value = _formUiState.value.copy(isLoading = true)
                }
            }
        }
    }

    // ==================== Funciones de eliminación ====================

    /**
     * Muestra el diálogo de confirmación para eliminar.
     */
    fun showDeleteConfirmation(course: Course) {
        _showDeleteDialog.value = course
    }

    /**
     * Oculta el diálogo de confirmación.
     */
    fun hideDeleteConfirmation() {
        _showDeleteDialog.value = null
    }

    /**
     * Elimina el curso seleccionado.
     */
    fun deleteCourse(course: Course) {
        viewModelScope.launch {
            _listUiState.value = _listUiState.value.copy(isLoading = true)

            when (val result = courseRepository.deleteCourse(course.id)) {
                is FirestoreResult.Success -> {
                    hideDeleteConfirmation()
                    // La lista se actualiza automáticamente por el listener
                }
                is FirestoreResult.Error -> {
                    _listUiState.value = _listUiState.value.copy(
                        isLoading = false,
                        errorMessage = result.message
                    )
                }
                is FirestoreResult.Loading -> {}
            }
        }
    }

    /**
     * Limpia el mensaje de error de la lista.
     */
    fun clearListError() {
        _listUiState.value = _listUiState.value.copy(errorMessage = null)
    }

    /**
     * Limpia el mensaje de error del formulario.
     */
    fun clearFormError() {
        _formUiState.value = _formUiState.value.copy(errorMessage = null)
    }

    /**
     * Resetea el estado de éxito del formulario.
     */
    fun resetFormSuccess() {
        _formUiState.value = _formUiState.value.copy(isSuccess = false)
    }
}