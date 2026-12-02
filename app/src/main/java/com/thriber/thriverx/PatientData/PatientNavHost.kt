package com.thriber.thriverx.PatientData


import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.thriber.thriverx.FirebaseClass.FirebaseDao


sealed class PatientRoute(val route: String) {
    data object Patients : PatientRoute("patients")
    data object AddPatient : PatientRoute("add_patient")
}

/**
 * Drop-in replacement for the old PatientList(onTakePictureClick = ...) call.
 *
 * @param onTakePictureClick same lambda you passed to PatientList before (opens the next screen
 *                           for the tapped patient id).
 * @param onLoggedOut        called after sign-out; the Activity should start SplashScreen and finish.
 */
@Composable
fun PatientNavHost(
    onTakePictureClick: (patientId: String) -> Unit,
    onLoggedOut: () -> Unit,
    navController: NavHostController = rememberNavController()
) {
    val appContext = LocalContext.current.applicationContext
    // Stateless, so it is fine that this is recreated if the Activity is recreated; the ViewModels
    // below survive rotation and keep the instance they were built with.
    val repository = remember {
        PatientRepository(AppDatabase.getInstance(appContext), FirebaseDao())
    }

    NavHost(navController = navController, startDestination = PatientRoute.Patients.route) {

        composable(PatientRoute.Patients.route) {
            val vm: PatientListViewModel = viewModel(
                factory = viewModelFactory { initializer { PatientListViewModel(repository) } }
            )
            PatientListScreen(
                viewModel = vm,
                onAddPatient = {
                    navController.navigate(PatientRoute.AddPatient.route) { launchSingleTop = true }
                },
                onPatientClick = onTakePictureClick,
                onLoggedOut = onLoggedOut
            )
        }

        composable(PatientRoute.AddPatient.route) {
            val vm: AddPatientViewModel = viewModel(
                factory = viewModelFactory { initializer { AddPatientViewModel(repository) } }
            )
            AddPatientScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() },
                onSaved = { navController.popBackStack() }
            )
        }
    }
}