package com.linearsms.ui.settings

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import com.linearsms.data.preferences.AppFontSize
import com.linearsms.data.preferences.AppPreferences
import com.linearsms.data.preferences.ThemeMode
import com.linearsms.data.repository.SmsRepository
import com.linearsms.ui.components.GlobalSimSelectionDialog
import com.linearsms.ui.theme.LinearAccent
import com.linearsms.ui.theme.ObsidianBorder
import com.linearsms.ui.theme.ObsidianCard
import com.linearsms.ui.theme.ObsidianSurface
import com.linearsms.ui.theme.PureBlack
import com.linearsms.ui.theme.SuccessGreen
import com.linearsms.ui.theme.TextPrimary
import com.linearsms.ui.theme.TextSecondary
import com.linearsms.ui.theme.TextTertiary
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    isDefaultSmsApp: Boolean,
    onRequestDefaultSms: () -> Unit,
    onNavigateToFilterRules: () -> Unit,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val repository = remember { SmsRepository(context) }
    val appPreferences = remember { AppPreferences.getInstance(context) }
    val currentFontSize by appPreferences.fontSize.collectAsState()
    val currentThemeMode by appPreferences.themeMode.collectAsState()
    val coroutineScope = rememberCoroutineScope()
    var isSyncing by remember { mutableStateOf(false) }

    val availableSims = remember { repository.getAvailableSims() }
    var globalDefaultSubId by remember { mutableStateOf(repository.getGlobalDefaultSimSubId()) }
    var showGlobalSimDialog by remember { mutableStateOf(false) }
    val currentDefaultSim = availableSims.find { it.subscriptionId == globalDefaultSubId }

    var isOtpDeleteEnabled by remember { mutableStateOf(repository.isOtpAutoDeleteEnabled()) }
    var otpDeleteHours by remember { mutableStateOf(repository.getOtpAutoDeleteHours()) }
    var showOtpDialog by remember { mutableStateOf(false) }
    var showFontSizeDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = PureBlack,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            text = "Settings",
                            color = TextPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBackClick) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = TextPrimary
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = PureBlack)
                )
                HorizontalDivider(color = ObsidianBorder, thickness = 1.dp)
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            Text(
                text = "PREFERENCES & RULES",
                color = TextTertiary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.5.sp,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )

            // 1. App Theme (Light / Dark / System)
            SettingsItemCard(
                icon = when (currentThemeMode) {
                    ThemeMode.LIGHT -> Icons.Default.LightMode
                    ThemeMode.DARK -> Icons.Default.DarkMode
                    ThemeMode.SYSTEM -> Icons.Default.BrightnessAuto
                },
                title = "App Theme",
                subtitle = currentThemeMode.title,
                onClick = { showThemeDialog = true }
            )

            if (showThemeDialog) {
                ThemeSelectionDialog(
                    currentMode = currentThemeMode,
                    onDismiss = { showThemeDialog = false },
                    onSelectMode = { chosenMode ->
                        appPreferences.setThemeMode(chosenMode)
                        showThemeDialog = false
                    }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 2. Font Size
            SettingsItemCard(
                icon = Icons.Default.FormatSize,
                title = "Font Size",
                subtitle = "${currentFontSize.displayName} (${currentFontSize.description})",
                onClick = { showFontSizeDialog = true }
            )

            if (showFontSizeDialog) {
                FontSizeSelectionDialog(
                    currentSize = currentFontSize,
                    onDismiss = { showFontSizeDialog = false },
                    onSelectSize = { chosenSize ->
                        appPreferences.setFontSize(chosenSize)
                        showFontSizeDialog = false
                        Toast.makeText(context, "Font size set to ${chosenSize.displayName}", Toast.LENGTH_SHORT).show()
                    }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 2. Silent Filter Rules
            SettingsItemCard(
                icon = Icons.Default.FilterList,
                title = "Silent Filter Rules & Backup",
                subtitle = "Custom rules, category backup, and Tidy SMS JSON export/import",
                onClick = onNavigateToFilterRules
            )

            Spacer(modifier = Modifier.height(10.dp))

            // 3. Default SIM Card for SMS
            SettingsItemCard(
                icon = Icons.Default.PhoneAndroid,
                title = "Default SIM for SMS",
                subtitle = if (availableSims.size > 1) {
                    if (currentDefaultSim != null) {
                        "SIM ${currentDefaultSim.displayNumber} (${currentDefaultSim.displayName})"
                    } else {
                        "System Default (Device settings)"
                    }
                } else {
                    "SIM 1 (${availableSims.firstOrNull()?.displayName ?: "Default"})"
                },
                onClick = {
                    if (availableSims.size > 1) {
                        showGlobalSimDialog = true
                    } else {
                        Toast.makeText(
                            context,
                            "Only 1 active SIM detected (${availableSims.firstOrNull()?.displayName ?: "SIM 1"})",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            )

            if (showGlobalSimDialog && availableSims.size > 1) {
                GlobalSimSelectionDialog(
                    currentSelectedSubId = globalDefaultSubId,
                    availableSims = availableSims,
                    onDismiss = { showGlobalSimDialog = false },
                    onSimSelected = { chosenSubId ->
                        repository.setGlobalDefaultSimSubId(chosenSubId)
                        globalDefaultSubId = repository.getGlobalDefaultSimSubId()
                        showGlobalSimDialog = false
                        Toast.makeText(context, "Default SIM updated", Toast.LENGTH_SHORT).show()
                    }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 4. Auto-delete OTP Messages
            SettingsItemCard(
                icon = Icons.Default.Delete,
                title = "Auto-delete OTP Messages",
                subtitle = if (isOtpDeleteEnabled) {
                    "Automatically delete OTPs after $otpDeleteHours hours (max 1,000 hrs)"
                } else {
                    "Disabled (OTPs are kept indefinitely)"
                },
                onClick = { showOtpDialog = true }
            )

            if (showOtpDialog) {
                OtpAutoDeleteDialog(
                    initialEnabled = isOtpDeleteEnabled,
                    initialHours = otpDeleteHours,
                    onDismiss = { showOtpDialog = false },
                    onSave = { enabled: Boolean, hours: Int ->
                        repository.setOtpAutoDeleteEnabled(enabled)
                        repository.setOtpAutoDeleteHours(hours)
                        isOtpDeleteEnabled = enabled
                        otpDeleteHours = hours
                        showOtpDialog = false
                        coroutineScope.launch {
                            val deleted = repository.cleanupExpiredOtps()
                            if (deleted > 0) {
                                Toast.makeText(context, "Cleaned up $deleted expired OTPs", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "OTP auto-delete settings saved", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    onCleanNow = {
                        coroutineScope.launch {
                            val deleted = repository.cleanupExpiredOtps()
                            Toast.makeText(context, "Cleaned up $deleted expired OTPs", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "DATA & SYSTEM",
                color = TextTertiary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.5.sp,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )

            // 5. Default SMS App Status
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianCard, RoundedCornerShape(8.dp))
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(8.dp))
                    .padding(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = if (isDefaultSmsApp) Icons.Default.CheckCircle else Icons.Default.PhoneAndroid,
                        contentDescription = null,
                        tint = if (isDefaultSmsApp) SuccessGreen else LinearAccent,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Default SMS App",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (isDefaultSmsApp) "Active as default SMS handler" else "Not default. Tap to set as default",
                            color = if (isDefaultSmsApp) TextSecondary else TextTertiary,
                            fontSize = 12.sp
                        )
                    }

                    if (!isDefaultSmsApp) {
                        Button(
                            onClick = onRequestDefaultSms,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LinearAccent,
                                contentColor = PureBlack
                            ),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                horizontal = 10.dp,
                                vertical = 4.dp
                            ),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Text(text = "Set Default", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 6. Manual Sync SMS History
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianCard, RoundedCornerShape(8.dp))
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(8.dp))
                    .clickable(enabled = !isSyncing) {
                        coroutineScope.launch {
                            isSyncing = true
                            val count = runCatching { repository.syncMessages() }.getOrDefault(0)
                            isSyncing = false
                            Toast.makeText(context, "Sync complete ($count new messages)", Toast.LENGTH_SHORT).show()
                        }
                    }
                    .padding(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        tint = LinearAccent,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Sync SMS History",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (isSyncing) "Syncing with phone SMS database..." else "Import latest messages from device telephony",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }

                    if (isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = LinearAccent,
                            strokeWidth = 2.dp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "ABOUT",
                color = TextTertiary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.5.sp,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )

            // 7. About Info
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianCard, RoundedCornerShape(8.dp))
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(8.dp))
                    .padding(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = TextTertiary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "Tidy SMS v1.0.0",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "100% Offline • Local-First • Zero-Backend",
                            color = TextTertiary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FontSizeSelectionDialog(
    currentSize: AppFontSize,
    onDismiss: () -> Unit,
    onSelectSize: (AppFontSize) -> Unit
) {
    var selected by remember { mutableStateOf(currentSize) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.FormatSize,
                    contentDescription = null,
                    tint = LinearAccent,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Select Font Size",
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column {
                Text(
                    text = "Adjust text size across messages, thread titles, and UI elements.",
                    color = TextSecondary,
                    fontSize = 12.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                AppFontSize.entries.forEach { size ->
                    val isChecked = selected == size
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { selected = size }
                            .background(if (isChecked) ObsidianCard else Color.Transparent)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        RadioButton(
                            selected = isChecked,
                            onClick = { selected = size },
                            colors = RadioButtonDefaults.colors(selectedColor = LinearAccent)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = size.displayName,
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = if (isChecked) FontWeight.Bold else FontWeight.Normal
                            )
                            Text(
                                text = size.description,
                                color = TextTertiary,
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Live Preview
                Text(
                    text = "PREVIEW",
                    color = TextTertiary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.5.sp
                )
                Spacer(modifier = Modifier.height(6.dp))

                val currentDensity = LocalDensity.current
                val previewDensity = remember(currentDensity, selected) {
                    Density(
                        density = currentDensity.density,
                        fontScale = currentDensity.fontScale * selected.scaleFactor
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PureBlack, RoundedCornerShape(8.dp))
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(8.dp))
                        .padding(12.dp)
                ) {
                    CompositionLocalProvider(LocalDensity provides previewDensity) {
                        Column {
                            Text(
                                text = "Hello! Your verification code is 482910.",
                                color = TextPrimary,
                                fontSize = 13.sp,
                                lineHeight = 18.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Sample message preview in Tidy SMS",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSelectSize(selected) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = LinearAccent,
                    contentColor = PureBlack
                ),
                shape = RoundedCornerShape(6.dp)
            ) {
                Text("Apply", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextTertiary)
            }
        }
    )
}

@Composable
private fun ThemeSelectionDialog(
    currentMode: ThemeMode,
    onDismiss: () -> Unit,
    onSelectMode: (ThemeMode) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianCard,
        title = {
            Text(
                text = "Select Theme",
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                ThemeMode.entries.forEach { mode ->
                    val isSelected = mode == currentMode
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelectMode(mode) }
                            .padding(vertical = 10.dp, horizontal = 4.dp)
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = { onSelectMode(mode) },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = LinearAccent,
                                unselectedColor = TextTertiary
                            )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = mode.title,
                            color = if (isSelected) TextPrimary else TextSecondary,
                            fontSize = 14.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary, fontSize = 13.sp)
            }
        }
    )
}

@Composable
fun OtpAutoDeleteDialog(
    initialEnabled: Boolean,
    initialHours: Int,
    onDismiss: () -> Unit,
    onSave: (Boolean, Int) -> Unit,
    onCleanNow: () -> Unit
) {
    var enabled by remember { mutableStateOf(initialEnabled) }
    var hoursInput by remember { mutableStateOf(initialHours.toString()) }
    val presets = listOf(5, 10, 24, 72)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = {
            Text(
                text = "Auto-delete OTP Messages",
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text(
                    text = "Automatically delete one-time passwords and verification codes to keep your inbox clean.",
                    color = TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Toggle Enable/Disable
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (enabled) ObsidianCard else PureBlack)
                        .border(1.dp, if (enabled) LinearAccent else ObsidianBorder, RoundedCornerShape(8.dp))
                        .clickable { enabled = !enabled }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Switch(
                        checked = enabled,
                        onCheckedChange = { enabled = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = PureBlack,
                            checkedTrackColor = LinearAccent,
                            uncheckedThumbColor = TextTertiary,
                            uncheckedTrackColor = ObsidianCard
                        )
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (enabled) "Auto-Delete Active" else "Auto-Delete Disabled",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (enabled) "Expired OTPs will be removed" else "OTPs are kept indefinitely",
                            color = TextTertiary,
                            fontSize = 11.sp
                        )
                    }
                }

                if (enabled) {
                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "DELETE AFTER (HOURS)",
                        color = TextTertiary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.5.sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Preset chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.forEach { preset ->
                            val isSelected = hoursInput == preset.toString()
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isSelected) LinearAccent else ObsidianCard)
                                    .border(1.dp, if (isSelected) LinearAccent else ObsidianBorder, RoundedCornerShape(6.dp))
                                    .clickable { hoursInput = preset.toString() }
                                    .padding(vertical = 8.dp)
                            ) {
                                Text(
                                    text = "${preset}h",
                                    color = if (isSelected) PureBlack else TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Custom hours input
                    TextField(
                        value = hoursInput,
                        onValueChange = { input ->
                            val filtered = input.filter { it.isDigit() }
                            if (filtered.length <= 4) {
                                val num = filtered.toIntOrNull() ?: 0
                                if (num <= 1000) {
                                    hoursInput = filtered
                                }
                            }
                        },
                        label = { Text("Duration in hours (1 - 1000)", color = TextTertiary, fontSize = 11.sp) },
                        suffix = { Text("hours", color = TextTertiary, fontSize = 12.sp) },
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = PureBlack,
                            unfocusedContainerColor = PureBlack,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            cursorColor = LinearAccent,
                            focusedIndicatorColor = LinearAccent,
                            unfocusedIndicatorColor = ObsidianBorder
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, ObsidianBorder, RoundedCornerShape(8.dp))
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Supports 1 to 1,000 hours (≈ 42 days). Recommended: 5 hours.",
                        color = TextTertiary,
                        fontSize = 10.5.sp
                    )
                }
            }
        },
        confirmButton = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (enabled) {
                    TextButton(onClick = onCleanNow) {
                        Text("Clean Up Now", color = LinearAccent, fontSize = 12.sp)
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Button(
                    onClick = {
                        val hours = (hoursInput.toIntOrNull() ?: 5).coerceIn(1, 1000)
                        onSave(enabled, hours)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LinearAccent,
                        contentColor = PureBlack
                    ),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextTertiary)
            }
        }
    )
}

@Composable
private fun SettingsItemCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(ObsidianCard)
            .border(1.dp, ObsidianBorder, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = LinearAccent,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                contentDescription = null,
                tint = TextTertiary,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}
