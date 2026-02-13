package com.example.pixqandroid.ui.nav

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.pixqandroid.data.AppPrefs
import com.example.pixqandroid.model.PixQSettings
import com.example.pixqandroid.ui.auth.LoginScreen
import com.example.pixqandroid.ui.auth.SignUpScreen
import com.example.pixqandroid.ui.chat.ChatScreen
import com.example.pixqandroid.ui.home.FriendRequestsScreen
import com.example.pixqandroid.ui.home.HomeScreen
import com.example.pixqandroid.ui.landing.LandingScreen
import com.example.pixqandroid.ui.lock.LockScreen
import com.example.pixqandroid.ui.postcomposer.DashComposerScreen
import com.example.pixqandroid.ui.postcomposer.PostComposerScreen
import com.example.pixqandroid.ui.settings.SettingsScreen
import com.google.firebase.auth.FirebaseAuth

@Composable
fun AppNav(
    onThemeChanged: (Boolean) -> Unit = {}
) {
    val nav = rememberNavController()
    val context = LocalContext.current
    val appLockEnabled = remember { AppPrefs.isAppLockEnabled(context) }
    val isSignedIn = remember { FirebaseAuth.getInstance().currentUser != null }
    val onboardingDone = remember { AppPrefs.isOnboardingDone(context) }

    NavHost(
        navController = nav,
        startDestination = if (appLockEnabled) Routes.AppLock else Routes.Landing
    ) {
        composable(Routes.AppLock) {
            LockScreen(
                onUnlocked = {
                    nav.navigate(Routes.Landing) {
                        popUpTo(Routes.AppLock) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.Landing) {
            LandingScreen(
                onFinished = {
                    val dest = when {
                        isSignedIn && onboardingDone -> Routes.Home
                        isSignedIn -> Routes.Home
                        onboardingDone -> Routes.Login
                        else -> Routes.SignUp
                    }
                    nav.navigate(dest) {
                        popUpTo(Routes.Landing) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.Login) {
            LoginScreen(
                onLoginSuccess = {
                    nav.navigate(Routes.Home) {
                        popUpTo(Routes.Login) { inclusive = true }
                    }
                },
                onGoToSignUp = {
                    nav.navigate(Routes.SignUp) {
                        popUpTo(Routes.Login) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.SignUp) {
            SignUpScreen(
                onComplete = {
                    nav.navigate(Routes.Home) {
                        popUpTo(Routes.SignUp) { inclusive = true }
                    }
                },
                onGoToLogin = {
                    nav.navigate(Routes.Login) {
                        popUpTo(Routes.SignUp) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.Home) {
            HomeScreen(
                onOpenChat = { convo ->
                    nav.navigate(
                        Routes.chat(
                            conversationId = convo.id,
                            friendName = convo.friendName,
                            friendUid = convo.friendUid,
                            firebaseId = convo.firebaseId
                        )
                    )
                },
                onOpenSettings = { nav.navigate(Routes.Settings) },
                onCreatePost = { nav.navigate(Routes.PostComposer) },
                onOpenFriendRequests = { nav.navigate(Routes.FriendRequests) },
                onNewDash = { nav.navigate(Routes.NewDash) }
            )
        }

        composable(Routes.FriendRequests) {
            FriendRequestsScreen(
                onBack = { nav.popBackStack() },
                onOpenChat = { convo ->
                    nav.navigate(
                        Routes.chat(
                            conversationId = convo.id,
                            friendName = convo.friendName,
                            friendUid = convo.friendUid,
                            firebaseId = convo.firebaseId
                        )
                    )
                }
            )
        }

        composable(
            route = Routes.Chat,
            arguments = listOf(
                navArgument("conversationId") { type = NavType.StringType },
                navArgument("friendName") { type = NavType.StringType; defaultValue = "" },
                navArgument("friendUid") { type = NavType.StringType; defaultValue = "" },
                navArgument("firebaseId") { type = NavType.StringType; defaultValue = "" }
            )
        ) { backStackEntry ->
            val convoId =
                backStackEntry.arguments?.getString("conversationId")?.toIntOrNull() ?: 0
            val friendName = backStackEntry.arguments?.getString("friendName") ?: ""
            val friendUid = backStackEntry.arguments?.getString("friendUid") ?: ""
            val firebaseId = backStackEntry.arguments?.getString("firebaseId") ?: ""

            ChatScreen(
                conversationId = convoId,
                navFriendName = friendName,
                navFriendUid = friendUid,
                navFirebaseId = firebaseId,
                onBack = { nav.popBackStack() },
                onOpenSettings = {
                    PixQSettings.dashboardScopeChatId = convoId
                    nav.navigate(Routes.Settings)
                },
                onOpenDashComposer = { fbConvoId ->
                    nav.navigate(Routes.dashComposer(fbConvoId))
                }
            )
        }

        composable(Routes.PostComposer) {
            PostComposerScreen(
                onBack = { nav.popBackStack() }
            )
        }

        composable(Routes.NewDash) {
            DashComposerScreen(
                convoId = "",
                onBack = { nav.popBackStack() }
            )
        }

        composable(
            route = Routes.DashComposer,
            arguments = listOf(
                navArgument("convoId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val convoId = backStackEntry.arguments?.getString("convoId") ?: ""
            DashComposerScreen(
                convoId = convoId,
                onBack = { nav.popBackStack() }
            )
        }

        composable(Routes.Settings) {
            SettingsScreen(
                onBack = { nav.popBackStack() },
                onThemeChanged = onThemeChanged,
                onSignOut = {
                    FirebaseAuth.getInstance().signOut()
                    AppPrefs.setOnboardingDone(context, false)
                    nav.navigate(Routes.Login) {
                        popUpTo(Routes.Home) { inclusive = true }
                    }
                }
            )
        }
    }
}
