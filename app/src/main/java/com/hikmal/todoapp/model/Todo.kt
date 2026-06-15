package com.hikmal.todoapp.model


data class Todo(
    // ID unik untuk tugas ini - berasal dari kunci .push() Firebase
    val id: String = "",

    // Judul tugas - wajib diisi, tidak boleh kosong
    val title: String = "",

    // Status penyelesaian - true = sudah selesai, false = belum selesai
    val done: Boolean = false,

    // Tingkat prioritas - "low" (rendah), "medium" (sedang), atau "high" (tinggi)
    val priority: String = "medium",

    // Timestamp (dalam milidetik) saat tugas dibuat
    // Digunakan untuk mengurutkan tugas (yang baru dibuat di atas)
    val createdAt: Long = System.currentTimeMillis(),

    // Timestamp (dalam milidetik) saat tugas terakhir diubah
    val updatedAt: Long = System.currentTimeMillis()
)