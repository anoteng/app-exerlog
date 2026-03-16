package eu.exerlog.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import eu.exerlog.app.ui.screen.auth.ForgotPasswordScreen
import eu.exerlog.app.ui.screen.auth.LoginScreen
import eu.exerlog.app.ui.screen.auth.RegisterScreen
import eu.exerlog.app.ui.screen.exercise.ExerciseDetailScreen
import eu.exerlog.app.ui.screen.exercise.ExerciseListScreen
import eu.exerlog.app.ui.screen.friends.FriendsScreen
import eu.exerlog.app.ui.screen.profile.ProfileScreen
import eu.exerlog.app.ui.screen.programme.ProgrammeDetailScreen
import eu.exerlog.app.ui.screen.programme.ProgrammeEditorScreen
import eu.exerlog.app.ui.screen.programme.ProgrammeListScreen
import eu.exerlog.app.ui.screen.workout.ActiveWorkoutScreen
import eu.exerlog.app.ui.screen.workout.WorkoutDetailScreen
import eu.exerlog.app.ui.screen.workout.WorkoutListScreen
import eu.exerlog.app.ui.viewmodel.AuthViewModel

// ─── Route definitions ───────────────────────────────────────────────────────

sealed class Screen(val route: String) {
    // Auth
    object Login : Screen("auth/login")
    object Register : Screen("auth/register")
    object ForgotPassword : Screen("auth/forgot-password")

    // Main tabs
    object Workouts : Screen("main/workouts")
    object WorkoutDetail : Screen("main/workouts/{id}") {
        fun createRoute(id: String) = "main/workouts/$id"
    }
    object ActiveWorkout : Screen("main/workouts/{id}/active") {
        fun createRoute(id: String) = "main/workouts/$id/active"
    }
    object Programmes : Screen("main/programmes")
    object ProgrammeDetail : Screen("main/programmes/{id}") {
        fun createRoute(id: String) = "main/programmes/$id"
    }
    object ProgrammeEditor : Screen("main/programmes/editor?id={id}") {
        fun createRoute(id: String? = null) =
            if (id != null) "main/programmes/editor?id=$id" else "main/programmes/editor"
    }
    object Exercises : Screen("main/exercises")
    object ExerciseDetail : Screen("main/exercises/{id}") {
        fun createRoute(id: String) = "main/exercises/$id"
    }
    object Friends : Screen("main/friends")
    object Profile : Screen("main/profile")
}

// ─── Bottom nav items ─────────────────────────────────────────────────────────

data class BottomNavItem(
    val label: String,
    val icon: ImageVector,
    val route: String
)

val bottomNavItems = listOf(
    BottomNavItem("Workouts", Icons.Default.FitnessCenter, Screen.Workouts.route),
    BottomNavItem("Programmes", Icons.Default.List, Screen.Programmes.route),
    BottomNavItem("Exercises", Icons.Default.FitnessCenter, Screen.Exercises.route),
    BottomNavItem("Friends", Icons.Default.Group, Screen.Friends.route)
)

// ─── Root nav graph ───────────────────────────────────────────────────────────

@Composable
fun ExerLogNavGraph() {
    val rootNavController = rememberNavController()
    val authViewModel: AuthViewModel = hiltViewModel()
    val isLoggedIn by authViewModel.isLoggedIn.collectAsStateWithLifecycle(initialValue = false)

    val startDestination = if (isLoggedIn) "main" else "auth"

    NavHost(navController = rootNavController, startDestination = startDestination) {
        // Auth graph
        composable("auth") {
            AuthGraph(
                onLoginSuccess = {
                    rootNavController.navigate("main") {
                        popUpTo("auth") { inclusive = true }
                    }
                }
            )
        }

        // Main graph (with bottom nav)
        composable("main") {
            MainGraph(
                onLogout = {
                    rootNavController.navigate("auth") {
                        popUpTo("main") { inclusive = true }
                    }
                }
            )
        }
    }
}

// ─── Auth sub-graph ───────────────────────────────────────────────────────────

@Composable
fun AuthGraph(onLoginSuccess: () -> Unit) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Screen.Login.route) {
        composable(Screen.Login.route) {
            LoginScreen(
                onLoginSuccess = onLoginSuccess,
                onNavigateToRegister = { navController.navigate(Screen.Register.route) },
                onNavigateToForgotPassword = { navController.navigate(Screen.ForgotPassword.route) }
            )
        }
        composable(Screen.Register.route) {
            RegisterScreen(
                onRegisterSuccess = onLoginSuccess,
                onNavigateToLogin = { navController.popBackStack() }
            )
        }
        composable(Screen.ForgotPassword.route) {
            ForgotPasswordScreen(
                onBack = { navController.popBackStack() }
            )
        }
    }
}

// ─── Main sub-graph with bottom nav ──────────────────────────────────────────

@Composable
fun MainGraph(onLogout: () -> Unit) {
    val navController = rememberNavController()

    Scaffold(
        bottomBar = {
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentDestination = navBackStackEntry?.destination
            // Hide bottom bar on active workout and detail screens
            val routesWithoutBottomBar = setOf(
                Screen.ActiveWorkout.route,
                Screen.WorkoutDetail.route,
                Screen.ProgrammeEditor.route
            )
            val currentRoute = currentDestination?.route
            val showBottomBar = routesWithoutBottomBar.none { it == currentRoute }
            if (showBottomBar) {
                NavigationBar {
                    bottomNavItems.forEach { item ->
                        NavigationBarItem(
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label) },
                            selected = currentDestination?.hierarchy?.any { it.route == item.route } == true,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Workouts.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            // Workouts
            composable(Screen.Workouts.route) {
                WorkoutListScreen(
                    onWorkoutClick = { id ->
                        navController.navigate(Screen.WorkoutDetail.createRoute(id))
                    },
                    onStartActiveWorkout = { id ->
                        navController.navigate(Screen.ActiveWorkout.createRoute(id))
                    }
                )
            }
            composable(
                route = Screen.WorkoutDetail.route,
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { backStackEntry ->
                val id = backStackEntry.arguments?.getString("id") ?: return@composable
                WorkoutDetailScreen(workoutId = id, onBack = { navController.popBackStack() })
            }
            composable(
                route = Screen.ActiveWorkout.route,
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { backStackEntry ->
                val id = backStackEntry.arguments?.getString("id") ?: return@composable
                ActiveWorkoutScreen(
                    workoutId = id,
                    onFinish = { navController.popBackStack() },
                    onBack = { navController.popBackStack() }
                )
            }

            // Programmes
            composable(Screen.Programmes.route) {
                ProgrammeListScreen(
                    onProgrammeClick = { id ->
                        navController.navigate(Screen.ProgrammeDetail.createRoute(id))
                    },
                    onCreateProgramme = {
                        navController.navigate(Screen.ProgrammeEditor.createRoute())
                    }
                )
            }
            composable(
                route = Screen.ProgrammeDetail.route,
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { backStackEntry ->
                val id = backStackEntry.arguments?.getString("id") ?: return@composable
                ProgrammeDetailScreen(
                    programmeId = id,
                    onBack = { navController.popBackStack() },
                    onEdit = { navController.navigate(Screen.ProgrammeEditor.createRoute(id)) },
                    onStartWorkout = { workoutId ->
                        navController.navigate(Screen.ActiveWorkout.createRoute(workoutId))
                    }
                )
            }
            composable(
                route = Screen.ProgrammeEditor.route,
                arguments = listOf(
                    navArgument("id") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { backStackEntry ->
                val id = backStackEntry.arguments?.getString("id")
                ProgrammeEditorScreen(
                    programmeId = id,
                    onSaved = { navController.popBackStack() },
                    onBack = { navController.popBackStack() }
                )
            }

            // Exercises
            composable(Screen.Exercises.route) {
                ExerciseListScreen(
                    onExerciseClick = { id ->
                        navController.navigate(Screen.ExerciseDetail.createRoute(id))
                    }
                )
            }
            composable(
                route = Screen.ExerciseDetail.route,
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { backStackEntry ->
                val id = backStackEntry.arguments?.getString("id") ?: return@composable
                ExerciseDetailScreen(exerciseId = id, onBack = { navController.popBackStack() })
            }

            // Friends
            composable(Screen.Friends.route) {
                FriendsScreen()
            }

            // Profile
            composable(Screen.Profile.route) {
                ProfileScreen(onLogout = onLogout)
            }
        }
    }
}
