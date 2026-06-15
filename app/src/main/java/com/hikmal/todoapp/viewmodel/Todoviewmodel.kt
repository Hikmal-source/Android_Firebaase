package com.hikmal.todoapp.viewmodel


import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hikmal.todoapp.model.Todo
import com.hikmal.todoapp.repository.TodoRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/**
 * TodoViewModel - mengelola state dan operasi untuk Todo
 */
class TodoViewModel : ViewModel() {

    private val repo = TodoRepository()


    val todos: StateFlow<List<Todo>> = repo.getTodos()
        .catch { emit(emptyList()) } // Menangani error dengan emit list kosong
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    private val _opState = MutableStateFlow<String?>(null)

    // StateFlow readonly untuk diekspos ke UI
    val opState: StateFlow<String?> = _opState.asStateFlow()

    fun createTodo(title: String, priority: String) {
        // Validasi: judul tidak boleh kosong
        if (title.isBlank()) {
            _opState.value = "Judul todo tidak boleh kosong"
            return
        }

        if (title.length > 200) {
            _opState.value = "Judul terlalu panjang (maksimal 200 karakter)"
            return
        }

        // Jika valid, panggil repository
        repo.createTodo(title, priority)
    }

    /**
     * Mengubah status selesai todo
     * * @param todoId ID todo yang akan diubah
     * @param done Status saat ini
     */
    fun toggleDone(todoId: String, done: Boolean) = repo.toggleDone(todoId, done)

    /**
     * Mengubah judul todo
     * * @param todoId ID todo yang akan diubah
     * @param title Judul baru
     */
    fun updateTitle(todoId: String, title: String) = repo.updateTitle(todoId, title)

    /**
     * Menghapus todo
     * * @param todoId ID todo yang akan dihapus
     */
    fun deleteTodo(todoId: String) = repo.deleteTodo(todoId)

    /**
     * Menghapus pesan operasi state
     * Dipanggil setelah pesan ditampilkan ke user
     */
    fun clearOpState() {
        _opState.value = null
    }
}