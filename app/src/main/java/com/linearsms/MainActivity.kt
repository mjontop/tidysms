package com.linearsms

import android.Manifest
import android.app.Activity
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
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
import com.linearsms.ui.navigation.LinearSmsNavGraph
import com.linearsms.ui.navigation.Screen
import com.linearsms.ui.theme.LinearSmsTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var isDefaultSmsApp by mutableStateOf(false)
    private val repository by lazy { SmsRepository(applicationContext) }

    // Activity result launcher for Default SMS App Role
    private val roleRequestLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        isDefaultSmsApp = checkIsDefaultSmsApp()
        triggerBackgroundSync()
    }

    // Permission launcher for SMS and Contacts permissions
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions[Manifest.permission.READ_SMS] == true) {
            triggerBackgroundSync()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        requestRequiredPermissions()
        isDefaultSmsApp = checkIsDefaultSmsApp()
        if (hasReadSmsPermission()) {
            triggerBackgroundSync()
        }

        val startDestination = determineStartDestinationFromIntent(intent)

        setContent {
            val appPreferences = remember { AppPreferences.getInstance(applicationContext) }
            val fontSize by appPreferences.fontSize.collectAsState()
            val themeMode by appPreferences.themeMode.collectAsState()

            LinearSmsTheme(
                fontSize = fontSize,
                themeMode = themeMode
            ) {
                val navController = rememberNavController()
                LinearSmsNavGraph(
                    navController = navController,
                    isDefaultSmsApp = isDefaultSmsApp,
                    onRequestDefaultSms = { promptDefaultSmsApp() },
                    startDestination = startDestination
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        isDefaultSmsApp = checkIsDefaultSmsApp()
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

    private fun promptDefaultSmsApp() {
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
        }
    }

    private fun requestRequiredPermissions() {
        val permissions = mutableListOf(
            Manifest.permission.READ_SMS,
            Manifest.permission.RECEIVE_SMS,
            Manifest.permission.SEND_SMS,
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
            val address = intent.getStringExtra("address") ?: ""
            return Screen.Conversation.createRoute(threadId, address)
        }

        if (intent.action == Intent.ACTION_SEND || intent.action == Intent.ACTION_SENDTO) {
            val uri: Uri? = intent.data
            val schemeSpecific = uri?.schemeSpecificPart
            if (!schemeSpecific.isNullOrBlank()) {
                val threadIdForRecipient = schemeSpecific.hashCode().toLong()
                return Screen.Conversation.createRoute(threadIdForRecipient, schemeSpecific)
            }
            return Screen.NewMessage.route
        }

        return Screen.Home.route
    }
}
