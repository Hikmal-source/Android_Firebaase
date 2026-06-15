package com.hikmal.todoapp.navigation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.hikmal.todoapp.ui.LoginScreen
import com.hikmal.todoapp.ui.RegisterScreen
import com.hikmal.todoapp.ui.TodoListScreen
import com.hikmal.todoapp.viewmodel.AuthViewModel
import com.hikmal.todoapp.viewmodel.TodoViewModel

/**
 * Objek yang berisi konstanta route untuk navigasi
 */
object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val TODOS = "todos"
}

/**
 * Komponen utama navigasi aplikasi
 * Mengatur perpindahan antar layar berdasarkan route
 */
@Composable
fun AppNavigation(contentPadding: PaddingValues = PaddingValues(0.dp)) {
    // Mengambil controller navigasi
    val navController = rememberNavController()

    // Membuat instance ViewModel
    val authViewModel: AuthViewModel = viewModel()
    val todoViewModel: TodoViewModel = viewModel()

    // Menentukan halaman awal berdasarkan status login
    val startDestination = if (authViewModel.isLoggedIn) Routes.TODOS else Routes.LOGIN

    // NavHost sebagai wadah navigasi
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = Modifier.padding(contentPadding)
    ) {
        // Route untuk layar login
        composable(Routes.LOGIN) {
            LoginScreen(
                viewModel = authViewModel,
                onLoginSuccess = {
                    // Navigasi ke todo dan hapus history login dari stack
                    navController.navigate(Routes.TODOS) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                },
                // PERBAIKAN: Mengubah nama parameter dari onRegisterClick menjadi onNavigateToRegister
                onNavigateToRegister = {
                    navController.navigate(Routes.REGISTER)
                }
            )
        }

        // Route untuk layar registrasi
        composable(Routes.REGISTER) {
            RegisterScreen(
                viewModel = authViewModel,
                onRegisterSuccess = {
                    // Navigasi ke todo dan hapus semua history
                    navController.navigate(Routes.TODOS) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onBackClick = {
                    navController.popBackStack()
                }
            )
        }

        // Route untuk layar daftar todo
        composable(Routes.TODOS) {
            TodoListScreen(
                todoViewModel = todoViewModel,
                authViewModel = authViewModel,
                onLogout = {
                    // Navigasi ke login dan hapus semua history
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
    }
}