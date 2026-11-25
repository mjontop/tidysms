package com.linearsms.ui.navigation

import android.net.Uri

sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object Conversation : Screen("conversation/{threadId}/{address}") {
        fun createRoute(threadId: Long, address: String): String {
            val safeAddress = Uri.encode(address.ifBlank { "unknown" })
            return "conversation/$threadId/$safeAddress"
        }
    }
    data object FilterRules : Screen("filter_rules")
    data object Archive : Screen("archive")
    data object NewMessage : Screen("new_message")
    data object Settings : Screen("settings")
}
