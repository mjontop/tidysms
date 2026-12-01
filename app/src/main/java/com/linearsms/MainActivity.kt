package com.linearsms

import android.Manifest
import android.app.Activity
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.provider.Telephony
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.rememberNavController
import com.linearsms.data.preferences.AppPreferences
import com.linearsms.data.repository.SmsRepository
import com.linearsms.ui.components.RestrictedSettingsHelpDialog
import com.linearsms.ui.navigation.LinearSmsNavGraph
import com.linearsms.ui.navigation.Screen
import com.linearsms.ui.theme.LinearSmsTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var isDefaultSmsApp by mutableStateOf(false)
    private var showRestrictedSettingsDialog by mutableStateOf(false)
    private var awaitingUserDefaultSmsPrompt by mutableStateOf(false)
    private var pendingIntentEvent by mutableStateOf<Intent?>(null)
    private val repository by lazy { SmsRepository(applicationContext) }
    private val appPreferences by lazy { AppPreferences.getInstance(applicationContext) }

    // Activity result launcher for Default SMS App Role
    private val roleRequestLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val becameDefault = checkIsDefaultSmsApp()
        isDefaultSmsApp = becameDefault
        if (becameDefault) {
            showRestrictedSettingsDialog = false
            requestOptionalNonSmsPermissions()
            triggerBackgroundSync()
        } else if (
            awaitingUserDefaultSmsPrompt &&
            result.resultCode != Activity.RESULT_OK &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        ) {
            showRestrictedSettingsDialog = true
        }
        awaitingUserDefaultSmsPrompt = false
    }

    // Permission launcher for non-SMS runtime permissions (and rare OEM fallback)
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions[Manifest.permission.READ_SMS] == true || hasReadSmsPermission()) {
            triggerBackgroundSync()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        isDefaultSmsApp = checkIsDefaultSmsApp()
        if (isDefaultSmsApp) {
            requestOptionalNonSmsPermissions()
            if (hasReadSmsPermission()) {
                triggerBackgroundSync()
            }
        } else if (!appPreferences.hasPromptedDefaultSmsOnLaunch()) {
            appPreferences.setPromptedDefaultSmsOnLaunch(true)
            promptDefaultSmsApp(isUserInitiated = false)
        }

        val startDestination = determineStartDestinationFromIntent(intent)

        setContent {
            val fontSize by appPreferences.fontSize.collectAsState()
            val themeMode by appPreferences.themeMode.collectAsState()

            LinearSmsTheme(
                fontSize = fontSize,
                themeMode = themeMode
            ) {
                val navController = rememberNavController()

                androidx.compose.runtime.LaunchedEffect(pendingIntentEvent) {
                    val incoming = pendingIntentEvent ?: return@LaunchedEffect
                    val threadId = incoming.getLongExtra("threadId", -1L)
                    if (threadId != -1L) {
                        var address = incoming.getStringExtra("address") ?: ""
                        if (address.isBlank() || address.equals("unknown", ignoreCase = true)) {
                            address = kotlinx.coroutines.withContext(Dispatchers.IO) {
                                repository.getAddressForThread(threadId)
                            } ?: ""
                        }
                        navController.navigate(Screen.Conversation.createRoute(threadId, address)) {
                            popUpTo(Screen.Home.route) { inclusive = false }
                            launchSingleTop = true
                        }
                    } else if (incoming.action == Intent.ACTION_SEND || incoming.action == Intent.ACTION_SENDTO) {
                        val uri: Uri? = incoming.data
                        val schemeSpecific = uri?.schemeSpecificPart
                        if (!schemeSpecific.isNullOrBlank()) {
                            val threadIdForRecipient = (schemeSpecific.hashCode().toLong() and 0x7FFFFFFF_FFFFFFFFL).let { if (it <= 0L) 1L else it }
                            navController.navigate(Screen.Conversation.createRoute(threadIdForRecipient, schemeSpecific)) {
                                popUpTo(Screen.Home.route) { inclusive = false }
                                launchSingleTop = true
                            }
                        } else {
                            navController.navigate(Screen.NewMessage.route) {
                                popUpTo(Screen.Home.route) { inclusive = false }
                                launchSingleTop = true
                            }
                        }
                    }
                    pendingIntentEvent = null
                }

                LinearSmsNavGraph(
                    navController = navController,
                    isDefaultSmsApp = isDefaultSmsApp,
                    onRequestDefaultSms = { promptDefaultSmsApp(isUserInitiated = true) },
                    startDestination = startDestination
                )

                if (showRestrictedSettingsDialog && !isDefaultSmsApp) {
                    RestrictedSettingsHelpDialog(
                        onOpenAppInfo = { openAppInfoSettings() },
                        onRetryDefaultSms = {
                            showRestrictedSettingsDialog = false
                            promptDefaultSmsApp(isUserInitiated = true)
                        },
                        onDismiss = { showRestrictedSettingsDialog = false }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val wasDefault = isDefaultSmsApp
        isDefaultSmsApp = checkIsDefaultSmsApp()
        if (isDefaultSmsApp && !wasDefault) {
            showRestrictedSettingsDialog = false
            requestOptionalNonSmsPermissions()
        }
        if (hasReadSmsPermission()) {
            triggerBackgroundSync()
        }
    }

    private fun hasReadSmsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.READ_SMS
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun triggerBackgroundSync() {
        lifecycleScope.launch(Dispatchers.IO) {
            runCatching {
                repository.syncMessages()
            }
            runCatching {
                repository.cleanupExpiredOtps()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingIntentEvent = intent
    }

    private fun checkIsDefaultSmsApp(): Boolean {
        // Telephony.Sms.getDefaultSmsPackage is universally reliable across all Android versions (API 19+)
        val isDefaultByTelephony = Telephony.Sms.getDefaultSmsPackage(this) == packageName
        if (isDefaultByTelephony) return true

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                val roleManager = getSystemService(RoleManager::class.java)
                roleManager?.isRoleHeld(RoleManager.ROLE_SMS) == true
            }.getOrDefault(false)
        } else {
            false
        }
    }

    private fun promptDefaultSmsApp(isUserInitiated: Boolean) {
        awaitingUserDefaultSmsPrompt = isUserInitiated
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_SMS)) {
                try {
                    val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_SMS)
                    roleRequestLauncher.launch(intent)
                    return
                } catch (e: Exception) {
                    android.util.Log.w("LinearSMS", "RoleManager request failed, falling back to ACTION_CHANGE_DEFAULT", e)
                }
            }
        }

        // Reliable fallback for Android 10, 11, and OEM devices where RoleManager is unavailable or fails
        try {
            @Suppress("DEPRECATION")
            val intent = Intent(Telephony.Sms.Intents.ACTION_CHANGE_DEFAULT).apply {
                putExtra(Telephony.Sms.Intents.EXTRA_PACKAGE_NAME, packageName)
            }
            roleRequestLauncher.launch(intent)
        } catch (e: Exception) {
            android.util.Log.e("LinearSMS", "Failed to launch default SMS dialog", e)
            awaitingUserDefaultSmsPrompt = false
            if (isUserInitiated && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                showRestrictedSettingsDialog = true
            }
        }
    }

    private fun openAppInfoSettings() {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        }
    }

    /**
     * Requests only non-SMS runtime permissions after Default SMS role is granted.
     * Becoming the Default SMS App via RoleManager automatically grants READ_SMS,
     * RECEIVE_SMS, and SEND_SMS without triggering standalone SMS permission prompts.
     */
    private fun requestOptionalNonSmsPermissions() {
        val permissions = mutableListOf(
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.READ_PHONE_STATE
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }

        val missing = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (missing.isNotEmpty()) {
            permissionLauncher.launch(missing.toTypedArray())
        }
    }

    private fun determineStartDestinationFromIntent(intent: Intent?): String {
        if (intent == null) return Screen.Home.route

        val threadId = intent.getLongExtra("threadId", -1L)
        if (threadId != -1L) {
            val rawAddr = intent.getStringExtra("address").orEmpty()
            val address = if (rawAddr.isBlank() || rawAddr.equals("unknown", ignoreCase = true)) {
                runCatching { repository.getAddressForThreadSync(threadId) }.getOrNull().orEmpty()
            } else {
                rawAddr
            }
            return Screen.Conversation.createRoute(threadId, address)
        }

        if (intent.action == Intent.ACTION_SEND || intent.action == Intent.ACTION_SENDTO) {
            val schemeSpecific = intent.data?.schemeSpecificPart
            if (!schemeSpecific.isNullOrBlank()) {
                val threadIdForRecipient = (schemeSpecific.hashCode().toLong() and 0x7FFFFFFF_FFFFFFFFL)
                    .let { if (it <= 0L) 1L else it }
                return Screen.Conversation.createRoute(threadIdForRecipient, schemeSpecific)
            }
            return Screen.NewMessage.route
        }

        return Screen.Home.route
    }
}
