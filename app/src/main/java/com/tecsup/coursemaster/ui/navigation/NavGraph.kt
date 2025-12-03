package com.tecsup.coursemaster.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.tecsup.coursemaster.ui.auth.AuthViewModel
import com.tecsup.coursemaster.ui.auth.LoginScreen
import com.tecsup.coursemaster.ui.auth.RegisterScreen
import com.tecsup.coursemaster.ui.courses.CourseFormScreen
import com.tecsup.coursemaster.ui.courses.CourseListScreen
import com.tecsup.coursemaster.ui.courses.CourseViewModel

@Composable
fun NavGraph(
    navController: NavHostController,
    startDestination: String
) {
    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        // Pantalla de Login
        composable(Screen.Login.route) {
            val viewModel: AuthViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsState()

            // Navegar al home si está autenticado
            LaunchedEffect(uiState.isAuthenticated) {
                if (uiState.isAuthenticated) {
                    navController.navigate(Screen.CourseList.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                }
            }

            LoginScreen(
                uiState = uiState,
                onEmailChange = viewModel::onEmailChange,
                onPasswordChange = viewModel::onPasswordChange,
                onLoginClick = viewModel::login,
                onRegisterClick = {
                    viewModel.clearFields()
                    navController.navigate(Screen.Register.route)
                }
            )
        }

        // Pantalla de Registro
        composable(Screen.Register.route) {
            val viewModel: AuthViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsState()

            // Navegar al home si está autenticado
            LaunchedEffect(uiState.isAuthenticated) {
                if (uiState.isAuthenticated) {
                    navController.navigate(Screen.CourseList.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                }
            }

            RegisterScreen(
                uiState = uiState,
                onEmailChange = viewModel::onEmailChange,
                onPasswordChange = viewModel::onPasswordChange,
                onConfirmPasswordChange = viewModel::onConfirmPasswordChange,
                onRegisterClick = viewModel::register,
                onBackClick = {
                    viewModel.clearFields()
                    navController.popBackStack()
                }
            )
        }

        // Pantalla de Lista de Cursos
        composable(Screen.CourseList.route) {
            val courseViewModel: CourseViewModel = hiltViewModel()
            val authViewModel: AuthViewModel = hiltViewModel()
            val listUiState by courseViewModel.listUiState.collectAsState()
            val courseToDelete by courseViewModel.showDeleteDialog.collectAsState()

            CourseListScreen(
                uiState = listUiState,
                courseToDelete = courseToDelete,
                onAddClick = {
                    courseViewModel.initNewCourse()
                    navController.navigate(Screen.CourseForm.route)
                },
                onEditClick = { course ->
                    courseViewModel.initEditCourse(course)
                    navController.navigate(Screen.CourseForm.route)
                },
                onDeleteClick = courseViewModel::showDeleteConfirmation,
                onConfirmDelete = courseViewModel::deleteCourse,
                onDismissDelete = courseViewModel::hideDeleteConfirmation,
                onLogout = {
                    authViewModel.logout()
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.CourseList.route) { inclusive = true }
                    }
                }
            )
        }

        // Pantalla de Formulario de Curso (Crear/Editar)
        composable(Screen.CourseForm.route) {
            val courseViewModel: CourseViewModel = hiltViewModel()
            val formUiState by courseViewModel.formUiState.collectAsState()

            CourseFormScreen(
                uiState = formUiState,
                onNombreChange = courseViewModel::onNombreChange,
                onCategoriaChange = courseViewModel::onCategoriaChange,
                onDuracionChange = courseViewModel::onDuracionChange,
                onEstadoChange = courseViewModel::onEstadoChange,
                onSaveClick = courseViewModel::saveCourse,
                onBackClick = {
                    courseViewModel.resetFormSuccess()
                    navController.popBackStack()
                }
            )
        }
    }
}