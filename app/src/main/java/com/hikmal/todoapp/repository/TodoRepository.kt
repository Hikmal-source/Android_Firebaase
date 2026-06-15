package com.hikmal.todoapp.repository


import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import com.hikmal.todoapp.model.Todo
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * TodoRepository - mengelola semua operasi CRUD untuk Todo
 * * Fitur:
 * 1. Baca data real-time via callbackFlow (Kotlin Flow)
 * 2. Operasi Create, Update, Delete
 * 3. Isolasi data otomatis berdasarkan user yang login
 * 4. Server timestamp untuk field updatedAt
 */
class TodoRepository {

    // Referensi ke Firebase Database
    private val db = FirebaseDatabase.getInstance()

    // Referensi ke Firebase Auth untuk mendapatkan user yang sedang login
    private val auth = FirebaseAuth.getInstance()

    /**
     * Helper function untuk mendapatkan referensi ke todo milik user yang sedang login
     * * INI ADALAH KUNCI ISOLASI DATA:
     * Pola path: "todos/{currentUserUid}"
     * * Contoh: jika user UID = "abc123", maka path menjadi "todos/abc123"
     * Security Rules nanti akan memverifikasi bahwa UID di path sama dengan auth.uid
     * * @return DatabaseReference ke daftar todo user
     * @throws IllegalStateException jika tidak ada user yang login
     */
    private fun userTodosRef(): DatabaseReference {
        // Mendapatkan UID user yang sedang login
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User tidak login - tidak dapat mengakses database")

        // Membangun path: todos/{uid}
        return db.getReference("todos").child(uid)
    }

    /**
     * Membuat todo baru
     * * @param title Judul tugas
     * @param priority Tingkat prioritas: "low", "medium", "high"
     * * Cara kerja:
     * 1. push() menghasilkan kunci unik (seperti "-NxAbc123")
     * 2. Objek Todo dibuat dengan nilai default
     * 3. setValue() menyimpan ke database di path "todos/{uid}/{pushKey}"
     */
    fun createTodo(title: String, priority: String = "medium") {
        // Menghasilkan kunci unik untuk todo ini
        // push() membuat kunci berbasis timestamp yang terurut secara kronologis
        val ref = userTodosRef().push()

        // Membuat objek Todo
        // id diisi dengan kunci push untuk referensi yang mudah
        val todo = Todo(
            id = ref.key ?: "",         // Menggunakan kunci push sebagai ID
            title = title.trim(),       // Menghapus spasi di awal dan akhir
            priority = priority         // Mengatur tingkat prioritas
        )

        // Menyimpan ke Firebase - Security Rules akan memvalidasi operasi tulis ini
        ref.setValue(todo)
    }

    /**
     * Mengubah status selesai todo (toggle)
     * * @param todoId ID todo yang akan diubah
     * @param currentDone Status saat ini (true jika sudah selesai)
     */
    fun toggleDone(todoId: String, currentDone: Boolean) {
        // Mendapatkan referensi ke todo tertentu
        userTodosRef().child(todoId).apply {
            // Mengubah field done menjadi kebalikan dari status saat ini
            child("done").setValue(!currentDone)

            // Mengupdate timestamp dengan nilai dari server
            // ServerValue.TIMESTAMP memastikan waktu yang akurat (timezone server)
            child("updatedAt").setValue(ServerValue.TIMESTAMP)
        }
    }

    /**
     * Mengubah judul todo
     * * @param todoId ID todo yang akan diubah
     * @param newTitle Judul baru
     */
    fun updateTitle(todoId: String, newTitle: String) {
        // Membuat map untuk update multiple fields sekaligus
        // Lebih efisien daripada memanggil setValue() dua kali
        val updates = mapOf(
            "title" to newTitle.trim(),
            "updatedAt" to ServerValue.TIMESTAMP
        )

        // Melakukan update multiple fields
        userTodosRef().child(todoId).updateChildren(updates)
    }

    /**
     * Menghapus todo
     * * @param todoId ID todo yang akan dihapus
     */
    fun deleteTodo(todoId: String) {
        // Menghapus node todo dari database
        userTodosRef().child(todoId).removeValue()
    }

    /**
     * Mendapatkan daftar todo secara real-time sebagai Flow
     * * callbackFlow mengkonversi callback-based API Firebase menjadi Kotlin Flow yang bisa di-collect di UI
     * * Keuntungan Flow dibandingkan listener biasa:
     * - Otomatis membatalkan listener saat tidak digunakan
     * - Terintegrasi dengan lifecycle ViewModel
     * - Mendapatkan update otomatis saat data berubah
     * * @return Flow<List<Todo>> - Aliran data todo yang selalu update
     */
    fun getTodos(): Flow<List<Todo>> = callbackFlow {
        // Mendapatkan referensi ke daftar todo user
        val ref = userTodosRef()

        // Menambahkan ValueEventListener untuk mendengarkan perubahan data
        val listener = ref.addValueEventListener(object : ValueEventListener {
            /**
             * Dipanggil ketika data berubah atau saat pertama kali listener dipasang
             * @param snapshot DataSnapshot berisi data terbaru dari database
             */
            override fun onDataChange(snapshot: DataSnapshot) {
                // Mengkonversi DataSnapshot menjadi List<Todo>
                val todos = snapshot.children
                    .mapNotNull { child ->
                        // Konversi DataSnapshot ke data class Todo
                        // copy() digunakan untuk mengisi id dari key snapshot
                        child.getValue(Todo::class.java)
                            ?.copy(id = child.key ?: "")
                    }
                    .sortedByDescending { it.createdAt } // Urutkan dari yang terbaru

                // Mengirim data ke Flow consumer (UI)
                trySend(todos)
            }

            /**
             * Dipanggil jika terjadi error atau akses ditolak Security Rules
             * @param error DatabaseError berisi informasi error
             */
            override fun onCancelled(error: DatabaseError) {
                // Menutup Flow dengan exception
                close(error.toException())
            }
        })

        /**
         * PENTING: awaitClose memastikan listener dihapus saat Flow tidak lagi digunakan
         * Tanpa ini, listener akan terus aktif mengakibatkan memory leak!
         * * awaitClose akan dipanggil ketika:
         * - Coroutine dibatalkan (misal: ViewModel dihapus)
         * - Flow ditutup secara manual
         * - Terjadi exception yang tidak tertangani
         */
        awaitClose {
            // Menghapus listener untuk mencegah memory leak
            ref.removeEventListener(listener)
        }
    }
}