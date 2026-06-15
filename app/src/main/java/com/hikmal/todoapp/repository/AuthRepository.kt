package com.hikmal.todoapp.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.database.FirebaseDatabase
import com.hikmal.todoapp.model.UserProfile
import com.hikmal.todoapp.utils.Result
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class AuthRepository {


    private val auth = FirebaseAuth.getInstance()

    private val db = FirebaseDatabase.getInstance()
    suspend fun register(name: String, email: String, password: String): Result<FirebaseUser> =
        withContext(Dispatchers.IO) {
            try {
                val result = auth.createUserWithEmailAndPassword(email, password).await()
                val user = result.user ?: return@withContext Result.Error("Registrasi gagal")

                val profile = UserProfile(
                    uid = user.uid,
                    name = name,
                    email = email
                )
                db.getReference("users").child(user.uid).setValue(profile).await()
                Result.Success(user)
            } catch (e: FirebaseAuthException) {
                val errorMessage = when (e.errorCode) {
                    "ERROR_EMAIL_ALREADY_IN_USE" -> "Email sudah terdaftar"
                    "ERROR_WEAK_PASSWORD" -> "Password minimal 6 karakter"
                    "ERROR_INVALID_EMAIL" -> "Format email tidak valid"
                    else -> e.message ?: "Registrasi gagal"
                }
                Result.Error(errorMessage)
            } catch (e: Exception) {
                // Menangani error umum lainnya
                Result.Error(e.message ?: "Terjadi kesalahan")
            }
        }
    suspend fun login(email: String, password: String): Result<FirebaseUser> = withContext(Dispatchers.IO) {
        try {
            val result = auth.signInWithEmailAndPassword(email, password).await()
            Result.Success(result.user!!)
        } catch (e: Exception) {
            Result.Error("Email atau password salah")
        }
    }
    fun logout() {
        auth.signOut()
    }
    fun getCurrentUser(): FirebaseUser? = auth.currentUser
    fun isLoggedIn(): Boolean = auth.currentUser != null
}