package com.example.splashcontrollv001.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.splashcontrollv001.auth.AuthViewModel
import com.example.splashcontrollv001.screens.*

@Composable
fun NavGraph() {
    val navController = rememberNavController()
    val authViewModel: AuthViewModel = viewModel()
    var homeSelectedTab by rememberSaveable { mutableIntStateOf(0) }
    var homeShowGroups by rememberSaveable { mutableStateOf(false) }

    AppUpdateAutoChecker()

    NavHost(navController = navController, startDestination = Routes.SPLASH) {

        composable(Routes.SPLASH) {
            SplashScreen(
                onFinished = {
                    val dest = if (authViewModel.currentUser != null) Routes.HOME else Routes.LOGIN
                    navController.navigate(dest) {
                        popUpTo(Routes.SPLASH) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.LOGIN) {
            LoginScreen(
                viewModel = authViewModel,
                onNavigateToRegister = { navController.navigate(Routes.REGISTER) },
                onNavigateToHome = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                },
                onNavigateToEmailVerification = { email, code ->
                    navController.navigate(Routes.emailVerification(email, code))
                },
                onNavigateToMfaVerify = { email ->
                    navController.navigate(Routes.mfaVerify(email))
                },
                onNavigateToForgotPassword = { navController.navigate(Routes.FORGOT_PASSWORD) }
            )
        }

        composable(Routes.REGISTER) {
            RegisterScreen(
                viewModel = authViewModel,
                onNavigateToEmailVerification = { email, code ->
                    navController.navigate(Routes.emailVerification(email, code)) {
                        popUpTo(Routes.REGISTER) { inclusive = true }
                    }
                },
                onNavigateToLogin = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.EMAIL_VERIFICATION,
            arguments = listOf(
                navArgument("email") { type = NavType.StringType },
                navArgument("code") { type = NavType.StringType }
            )
        ) { back ->
            val email = back.arguments?.getString("email") ?: ""
            val code = back.arguments?.getString("code") ?: ""
            EmailVerificationScreen(
                email = email,
                previewCode = code,
                viewModel = authViewModel,
                onNavigateToLogin = {
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.FORGOT_PASSWORD) {
            ForgotPasswordScreen(
                viewModel = authViewModel,
                onNavigateToLogin = {
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.MFA_VERIFY,
            arguments = listOf(navArgument("email") { type = NavType.StringType })
        ) {
            MfaVerifyScreen(
                viewModel = authViewModel,
                onNavigateToHome = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.MFA_SETUP) {
            MfaSetupScreen(
                viewModel = authViewModel,
                onBack = { navController.popBackStack() },
                onDone = { navController.popBackStack() }
            )
        }

        composable(Routes.CHANGE_PASSWORD) {
            ChangePasswordScreen(
                viewModel = authViewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.CREATE_ATHLETE) {
            CreateAthleteScreen(
                viewModel = authViewModel,
                onBack = { navController.popBackStack() },
                onSuccess = { navController.popBackStack() }
            )
        }

        composable(Routes.CREATE_GROUP) {
            CreateGroupScreen(
                viewModel = authViewModel,
                onBack = { navController.popBackStack() },
                onSuccess = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.ATHLETE_DETAILS,
            arguments = listOf(navArgument("athleteId") { type = NavType.StringType })
        ) { back ->
            AthleteDetailsScreen(
                athleteId = back.arguments?.getString("athleteId").orEmpty(),
                onRecords = { navController.navigate(Routes.athleteRecords(back.arguments?.getString("athleteId").orEmpty())) },
                viewModel = authViewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            Routes.ATHLETE_RECORDS,
            arguments = listOf(
                navArgument("athleteId") { type = NavType.StringType },
                navArgument("style") { type = NavType.StringType; defaultValue = "" },
                navArgument("meters") { type = NavType.IntType; defaultValue = 0 }
            )
        ) { back ->
            AthleteRecordsScreen(
                athleteId = back.arguments?.getString("athleteId").orEmpty(),
                viewModel = authViewModel,
                recordStyle = back.arguments?.getString("style").orEmpty(),
                recordMeters = back.arguments?.getInt("meters") ?: 0,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.TEAM_SHARE) { TeamShareScreen(onBack = { navController.popBackStack() }) }

        composable(Routes.PROFILE) {
            ProfileScreen(
                viewModel = authViewModel,
                onBack = { navController.popBackStack() },
                onNavigateToChangePassword = { navController.navigate(Routes.CHANGE_PASSWORD) },
                onNavigateToMfaSetup = { navController.navigate(Routes.MFA_SETUP) }
            )
        }

        composable(Routes.HOME) {
            HomeScreen(
                viewModel = authViewModel,
                selectedTab = homeSelectedTab,
                onTabSelected = { homeSelectedTab = it },
                showGroups = homeShowGroups,
                onShowGroupsChange = { homeShowGroups = it },
                onNavigateToChangePassword = { navController.navigate(Routes.CHANGE_PASSWORD) },
                onNavigateToMfaSetup = { navController.navigate(Routes.MFA_SETUP) },
                onNavigateToCreateAthlete = { navController.navigate(Routes.CREATE_ATHLETE) },
                onNavigateToTeamShare = { navController.navigate(Routes.TEAM_SHARE) },
                onNavigateToCreateGroup = { navController.navigate(Routes.CREATE_GROUP) },
                onNavigateToAthleteRecords = { athleteId -> navController.navigate(Routes.athleteRecords(athleteId)) },
                onNavigateToAthleteDetails = { athleteId -> navController.navigate(Routes.athleteDetails(athleteId)) },
                onNavigateToAthleteRecord = { athleteId, style, meters -> navController.navigate(Routes.athleteRecord(athleteId, style, meters)) },
                onNavigateToProfile = { navController.navigate(Routes.PROFILE) },
                onLogout = {
                    authViewModel.logout()
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
    }
}
