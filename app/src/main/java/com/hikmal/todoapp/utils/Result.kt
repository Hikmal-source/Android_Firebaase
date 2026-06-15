package com.hikmal.todoapp.utils

sealed class Result<out T> {
    /**
     * Status Loading - operasi sedang berlangsung
     * Tidak membawa data, hanya indikator loading
     */
    data object Loading : Result<Nothing>()

    /**
     * Status Success - operasi berhasil
     * @param data Data hasil operasi bertipe T
     */
    data class Success<T>(val data: T) : Result<T>()

    /**
     * Status Error - operasi gagal
     * @param message Pesan error yang dapat dibaca manusia
     */
    data class Error(val message: String) : Result<Nothing>()
}