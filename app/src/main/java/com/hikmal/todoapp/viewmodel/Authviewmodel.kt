package com.hikmal.todoapp.viewmodel


import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseUser
import com.hikmal.todoapp.repository.AuthRepository
import com.hikmal.todoapp.utils.Result
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * AuthViewModel - mengelola state terkait autentikasi
 * * ViewModel menyimpan data yang tetap ada saat configuration change (seperti rotasi layar) dan terikat
 * dengan lifecycle.
 */
class AuthViewModel : ViewModel() {

    // Instance repository untuk operasi autentikasi
    private val repo = AuthRepository()

    /**
     * Sealed class untuk merepresentasikan state UI autentikasi
     */
    sealed class AuthState {
        data object Idle : AuthState()                                 // Tidak ada operasi berlangsung
        data object Loading : AuthState()                              // Sedang memproses login/registrasi
        data class Success(val user: FirebaseUser) : AuthState()       // Berhasil
        data class Error(val message: String) : AuthState()            // Gagal dengan pesan
    }

    // MutableStateFlow untuk menyimpan state (bisa diubah)
    private val _state = MutableStateFlow<AuthState>(AuthState.Idle)

    // StateFlow readonly untuk diekspos ke UI (tidak bisa diubah dari luar)
    val state: StateFlow<AuthState> = _state.asStateFlow()

    /**
     * Mendapatkan user yang sedang login
     * @return FirebaseUser? - null jika tidak ada user login
     */
    val currentUser get() = repo.getCurrentUser()

    /**
     * Mengecek apakah ada user yang login
     * @return true jika ada user login, false jika tidak
     */
    val isLoggedIn get() = repo.isLoggedIn()

    /**
     * Mendaftarkan user baru
     * * @param name Nama lengkap
     * @param email Alamat email
     * @param password Password
     */
    fun register(name: String, email: String, password: String) {
        // Meluncurkan coroutine dalam scope ViewModel
        // viewModelScope otomatis membatalkan coroutine saat ViewModel dihapus
        viewModelScope.launch {
            // Set state menjadi Loading
            _state.value = AuthState.Loading

            // Memanggil fungsi register di repository (suspend function)
            _state.value = when (val result = repo.register(name, email, password)) {
                is Result.Success -> AuthState.Success(result.data)
                is Result.Error -> AuthState.Error(result.message)
                else -> AuthState.Error("Terjadi kesalahan")
            }
        }
    }

    /**
     * Login user
     * * @param email Alamat email
     * @param password Password
     */
    fun login(email: String, password: String) {
        viewModelScope.launch {
            _state.value = AuthState.Loading

            _state.value = when (val result = repo.login(email, password)) {
                is Result.Success -> AuthState.Success(result.data)
                is Result.Error -> AuthState.Error(result.message)
                else -> AuthState.Error("Terjadi kesalahan")
            }
        }
    }

    /**
     * Logout user
     * Mereset state ke Idle setelah logout
     */
    fun logout() {
        repo.logout()
        _state.value = AuthState.Idle
    }

    /**
     * Mereset state ke Idle
     * Digunakan setelah menampilkan pesan error/sukses
     */
    fun resetState() {
        _state.value = AuthState.Idle
    }
}