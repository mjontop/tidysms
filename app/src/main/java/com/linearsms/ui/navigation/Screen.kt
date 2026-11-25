package com.linearsms.ui.navigation

sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object Conversation : Screen("conversation/{threadId}/{address}") {
        fun createRoute(threadId: Long, address: String) = "conversation/$threadId/$address"
    }
    data object FilterRules : Screen("filter_rules")
    data object Archive : Screen("archive")
    data object NewMessage : Screen("new_message")
    data object Settings : Screen("settings")
}
