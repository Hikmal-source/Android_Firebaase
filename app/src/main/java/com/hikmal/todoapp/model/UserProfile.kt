package com.hikmal.todoapp.model

data class UserProfile(
    // User ID - sama dengan UID dari FirebaseAuth
    // Digunakan untuk menghubungkan profil dengan akun autentikasi
    val uid: String = "",

    // Nama lengkap pengguna
    val name: String = "",

    // Alamat email pengguna
    val email: String = ""
)