package com.example.lab1

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.lab1.utils.SessionManager

// [Navigation 10] Az egész navigáció: a NavController, az alsó sáv és a NavHost gráf egy helyen. A képernyők
//     nem ismerik egymást, csak eseményeket jeleznek.
@Composable
fun AppNavGraph() {
    // [Navigation 11] A NavController vezérli a back stack-et; a remember miatt túléli az újrakomponálást.
    val navController = rememberNavController()
    val context = LocalContext.current
    val sessionManager = remember { SessionManager.getInstance(context) }

    // Auto-login: ha van mentett token, a Login-t átugorjuk.
    // [Auto Login 11] Itt dől el a kezdő képernyő: van token -> MainGraph (Home), különben Login. Ez az auto-login
    //     (remember me) lényege.
    val startDestination = remember {
        if (sessionManager.isLoggedIn) MainGraph else Login
    }

    // [Navigation 12] Az alsó sáv két eleme: Home és Profile.
    val bottomNavItems = listOf(
        BottomNavItem(route = Home, label = "Home"),
        BottomNavItem(route = Profile, label = "Profile")
    )

    // [Navigation 13] A jelenlegi úti cél figyelése (állapotként), ebből dől el az alsó sáv láthatósága és a
    //     kijelölt elem.
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    // Az alsó sáv csak az elsődleges képernyőkön (Home, Profile) látszik
    // [Navigation 14] Az alsó sáv csak a Home és a Profile képernyőn látszik; az űrlapokon és a Login-on nem.
    val showBottomBar = currentDestination?.hierarchy?.any {
        it.hasRoute(Home::class) || it.hasRoute(Profile::class)
    } == true

    // [Navigation 15] A Scaffold adja az alsó sáv helyét és a tartalom belső margóját (innerPadding).
    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                // [Navigation 16] Az alsó navigációs sáv; minden elem a saját útvonalára visz.
                NavigationBar {
                    bottomNavItems.forEach { item ->
                        val selected = currentDestination?.hierarchy?.any {
                            it.hasRoute(item.route::class)
                        } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                // [Navigation 17] Fülváltás: popUpTo + saveState/restoreState + launchSingleTop. Így minden fül külön
                                //     veremként viselkedik, és a váltás nem hizlalja a back stack-et.
                                navController.navigate(item.route) {
                                    popUpTo<MainGraph> { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Text(text = item.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        // [Navigation 18] A NavHost cseréli a látható képernyőt az aktuális útvonal szerint.
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(innerPadding)
        ) {
            // [Login 1] A Login útvonal: a képernyő három eseményt jelez felfelé (siker, regisztráció, elfelejtett
            //     jelszó), a navigációt a NavGraph végzi. A képernyő nem ismeri a NavController-t.
            composable<Login> {
                LoginScreen(
                    // [Login 28] Belépés után a MainGraph-ra navigálunk, és a Login kikerül a back stack-ből (popUpTo inclusive),
                    //     így a Vissza gomb nem viszi vissza a belépő képernyőre.
                    onLoginSuccess = {
                        navController.navigate(MainGraph) {
                            popUpTo<Login> { inclusive = true }
                        }
                    },
                    onNavigateToRegister = {
                        navController.navigate(Register)
                    },
                    onNavigateToResetPassword = {
                        navController.navigate(ResetPassword)
                    }
                )
            }

            // [Register 1] A Register útvonal; siker esetén a MainGraph-ra lépünk, és a Login is kikerül a back stack-ből.
            composable<Register> {
                RegisterScreen(
                    // [Register 23] A regisztráció utáni navigáció: MainGraph, a Login kikerül a back stack-ből.
                    onRegisterSuccess = {
                        // A signup is session-t ad, ezért rögtön be vagyunk lépve
                        navController.navigate(MainGraph) {
                            popUpTo<Login> { inclusive = true }
                        }
                    }
                )
            }

            // [Reset Password 1] A Reset Password útvonal; a Login képernyő Elfelejtett jelszó gombja nyitja meg.
            composable<ResetPassword> {
                ResetPasswordScreen(
                    onBackToLogin = { navController.popBackStack() }
                )
            }

            // [Navigation 19] A belépés utáni képernyők beágyazott gráfja: Home, Profile, űrlapok, részletek.
            //     Kijelentkezéskor egyben kivehető a back stack-ből.
            navigation<MainGraph>(startDestination = Home) {
                // [Home Screen 1] A Home útvonal: belépés vagy auto-login után ez az első képernyő. Négy eseményt jelez
                //     felfelé.
                composable<Home> {
                    HomeScreen(
                        onAddHabit = {
                            navController.navigate(AddHabit) { launchSingleTop = true }
                        },
                        onCreateSchedule = {
                            navController.navigate(CreateSchedule) { launchSingleTop = true }
                        },
                        // [Home Screen 24] Schedule kártyára koppintás: a ScheduleDetails útvonalra lépünk a schedule azonosítójával.
                        onScheduleClick = { scheduleId ->
                            navController.navigate(ScheduleDetails(scheduleId)) { launchSingleTop = true }
                        },
                        // [Home Screen 25] Home Log out után a Login-ra navigálunk, és az egész MainGraph kikerül a back stack-ből (a
                        //     Vissza gomb ne vigyen vissza).
                        onLogout = {
                            navController.navigate(Login) {
                                popUpTo<MainGraph> { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    )
                }

                // [Profile 1] A Profile útvonal (alsó sáv). Három eseményt jelez: új habit, profil szerkesztés, kijelentkezés.
                composable<Profile> {
                    ProfileScreen(
                        onAddHabit = {
                            navController.navigate(AddHabit) { launchSingleTop = true }
                        },
                        // [Edit Profile 2] Edit Profile gomb a Profile képernyőn: ide navigál.
                        onEditProfile = {
                            navController.navigate(EditProfile) { launchSingleTop = true }
                        },
                        // [Logout 11] Kijelentkezés után a Login-ra navigálunk, a MainGraph kikerül a back stack-ből.
                        onLoggedOut = {
                            navController.navigate(Login) {
                                popUpTo<MainGraph> { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    )
                }

                // [Edit Profile 1] Az EditProfile útvonal; mentés után vissza a Profile-ra, ami újratölt.
                composable<EditProfile> {
                    EditProfileScreen(
                        onBack = { navController.popBackStack() },
                        onSaved = { navController.popBackStack() }
                    )
                }

                // [Add Habit 1] Az AddHabit útvonal (a Home és a Profile is megnyitja). Mentés után a Home újraépül, hogy
                //     betöltse az új habitet.
                composable<AddHabit> {
                    AddHabitScreen(
                        onBack = { navController.popBackStack() },
                        onSaved = {
                            navController.navigate(Home) {
                                // [Add Habit 22] Mentés után: a Home kikerül a back stack-ből és újra létrejön, így újratölti az adatot.
                                // Home újralétrehozása, hogy újratöltse a habiteket a backendről
                                popUpTo<Home> { inclusive = true }
                                launchSingleTop = true
                            }
                        },
                        onNavigateToCreateSchedule = {
                            navController.navigate(CreateSchedule) { launchSingleTop = true }
                        }
                    )
                }

                // [Create Schedule 1] A CreateSchedule útvonal; mentés után a Home újraépül és megmutatja az új schedule-t, ha
                //     a mai napra esik.
                composable<CreateSchedule> {
                    CreateScheduleScreen(
                        onBack = { navController.popBackStack() },
                        onSaved = {
                            navController.navigate(Home) {
                                popUpTo<Home> { inclusive = true }
                                launchSingleTop = true
                            }
                        },
                        // [Create Schedule 43] Add another habit: az AddHabit képernyőre visz.
                        onNavigateToAddHabit = {
                            navController.navigate(AddHabit) { launchSingleTop = true }
                        }
                    )
                }

                // [Schedule Details 1] A ScheduleDetails útvonal: a toRoute() típusbiztosan kiolvassa a scheduleId
                //     argumentumot.
                composable<ScheduleDetails> { backStackEntry ->
                    val route: ScheduleDetails = backStackEntry.toRoute()
                    ScheduleDetailsScreen(
                        scheduleId = route.scheduleId,
                        onBack = { navController.popBackStack() },
                        onEdit = {
                            navController.navigate(EditSchedule(route.scheduleId)) { launchSingleTop = true }
                        },
                        // [Delete Schedule 10] Törlés után a Home újraépül, így eltűnik belőle a törölt schedule.
                        onDeleted = {
                            // Törlés után a Home újratöltődik
                            navController.navigate(Home) {
                                popUpTo<Home> { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    )
                }

                // [Edit Schedule 1] Az EditSchedule útvonal: a scheduleId a toRoute()-tal jön; mentés után vissza a
                //     részletekhez.
                composable<EditSchedule> { backStackEntry ->
                    val route: EditSchedule = backStackEntry.toRoute()
                    EditScheduleScreen(
                        scheduleId = route.scheduleId,
                        onBack = { navController.popBackStack() },
                        // [Edit Schedule 29] Mentés után egy lépést vissza (a részletek képernyőre).
                        // Mentés után vissza a részletekhez, ami újratölti az adatokat
                        onSaved = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}

// [Navigation 20] Az alsó sáv egy eleme: útvonal és felirat.
private data class BottomNavItem(val route: Any, val label: String)
