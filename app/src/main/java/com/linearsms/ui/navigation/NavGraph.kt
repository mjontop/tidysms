package com.linearsms.ui.navigation

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.linearsms.ui.archive.ArchiveScreen
import com.linearsms.ui.broadcast.BroadcastScreen
import com.linearsms.ui.broadcast.BroadcastViewModel
import com.linearsms.ui.compose.NewMessageScreen
import com.linearsms.ui.conversation.ConversationScreen
import com.linearsms.ui.conversation.ConversationViewModel
import com.linearsms.ui.filter.FilterRulesScreen
import com.linearsms.ui.home.HomeScreen
import com.linearsms.ui.settings.SettingsScreen

@Composable
fun LinearSmsNavGraph(
    navController: NavHostController,
    isDefaultSmsApp: Boolean,
    onRequestDefaultSms: () -> Unit,
    startDestination: String = Screen.Home.route
) {
    val context = LocalContext.current
    val application = context.applicationContext as Application

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Screen.Home.route) {
            HomeScreen(
                isDefaultSmsApp = isDefaultSmsApp,
                onRequestDefaultSms = onRequestDefaultSms,
                onNavigateToConversation = { threadId, address ->
                    navController.navigate(Screen.Conversation.createRoute(threadId, address))
                },
                onNavigateToArchive = {
                    navController.navigate(Screen.Archive.route)
                },
                onNavigateToSettings = {
                    navController.navigate(Screen.Settings.route)
                },
                onNavigateToNewMessage = {
                    navController.navigate(Screen.NewMessage.route)
                },
                onNavigateToFilterRules = {
                    navController.navigate(Screen.FilterRules.route)
                }
            )
        }

        composable(
            route = Screen.Conversation.route,
            arguments = listOf(
                navArgument("threadId") { type = NavType.LongType },
                navArgument("address") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val threadId = backStackEntry.arguments?.getLong("threadId") ?: 0L
            val rawAddress = backStackEntry.arguments?.getString("address") ?: ""
            val address = Uri.decode(rawAddress)

            val conversationViewModel: ConversationViewModel = viewModel(
                key = "Conversation_${threadId}_$address",
                factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                        return ConversationViewModel(application, threadId, address) as T
                    }
                }
            )

            ConversationScreen(
                threadId = threadId,
                address = address,
                onBackClick = { navController.popBackStack() },
                viewModel = conversationViewModel
            )
        }

        composable(Screen.FilterRules.route) {
            FilterRulesScreen(
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(Screen.Archive.route) {
            ArchiveScreen(
                onBackClick = { navController.popBackStack() },
                onNavigateToConversation = { threadId, address ->
                    navController.navigate(Screen.Conversation.createRoute(threadId, address))
                }
            )
        }

        composable(Screen.Settings.route) {
            SettingsScreen(
                isDefaultSmsApp = isDefaultSmsApp,
                onRequestDefaultSms = onRequestDefaultSms,
                onNavigateToFilterRules = {
                    navController.navigate(Screen.FilterRules.route)
                },
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(Screen.NewMessage.route) {
            NewMessageScreen(
                onBackClick = { navController.popBackStack() },
                onNavigateToConversation = { threadId, address ->
                    navController.navigate(Screen.Conversation.createRoute(threadId, address)) {
                        popUpTo(Screen.Home.route)
                    }
                },
                onNavigateToBroadcast = { recipients ->
                    navController.navigate(Screen.Broadcast.createRoute(recipients))
                }
            )
        }

        composable(
            route = Screen.Broadcast.route,
            arguments = listOf(
                navArgument("recipients") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val rawRecipients = backStackEntry.arguments?.getString("recipients") ?: ""
            val decoded = Uri.decode(rawRecipients)
            val recipientsList = decoded.split(",").map { it.trim() }.filter { it.isNotEmpty() && it != "none" }

            val broadcastViewModel: BroadcastViewModel = viewModel(
                key = "Broadcast_$decoded",
                factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                        return BroadcastViewModel(application, recipientsList) as T
                    }
                }
            )

            BroadcastScreen(
                onBackClick = { navController.popBackStack() },
                onBroadcastSent = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                },
                viewModel = broadcastViewModel
            )
        }
    }
}
