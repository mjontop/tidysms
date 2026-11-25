package com.linearsms.ui.settings

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.linearsms.data.repository.SmsRepository
import com.linearsms.ui.components.GlobalSimSelectionDialog
import com.linearsms.ui.theme.LinearAccent
import com.linearsms.ui.theme.ObsidianBorder
import com.linearsms.ui.theme.ObsidianCard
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
    val coroutineScope = rememberCoroutineScope()
    var isSyncing by remember { mutableStateOf(false) }

    val availableSims = remember { repository.getAvailableSims() }
    var globalDefaultSubId by remember { mutableStateOf(repository.getGlobalDefaultSimSubId()) }
    var showGlobalSimDialog by remember { mutableStateOf(false) }
    val currentDefaultSim = availableSims.find { it.subscriptionId == globalDefaultSubId }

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

            // 1. Silent Filter Rules
            SettingsItemCard(
                icon = Icons.Default.FilterList,
                title = "Silent Filter Rules",
                subtitle = "Custom rules to silently archive & suppress notifications for promotional messages",
                onClick = onNavigateToFilterRules
            )

            Spacer(modifier = Modifier.height(10.dp))

            // 2. Default SIM Card for SMS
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

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "DATA & SYSTEM",
                color = TextTertiary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.5.sp,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )

            // 3. Default SMS App Status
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

            // 4. Manual Sync SMS History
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

            // 5. About Info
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
                            text = "LinearSMS v1.0.0",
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
