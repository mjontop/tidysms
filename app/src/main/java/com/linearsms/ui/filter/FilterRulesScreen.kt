package com.linearsms.ui.filter

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.linearsms.data.filter.FilterConfigManager
import com.linearsms.data.local.entity.FilterRuleEntity
import com.linearsms.data.model.RuleType
import com.linearsms.ui.theme.DangerRed
import com.linearsms.ui.theme.LinearAccent
import com.linearsms.ui.theme.ObsidianBorder
import com.linearsms.ui.theme.ObsidianCard
import com.linearsms.ui.theme.ObsidianSurface
import com.linearsms.ui.theme.PureBlack
import com.linearsms.ui.theme.TextPrimary
import com.linearsms.ui.theme.TextSecondary
import com.linearsms.ui.theme.TextTertiary
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterRulesScreen(
    onBackClick: () -> Unit,
    viewModel: FilterRulesViewModel = viewModel()
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val rules by viewModel.rules.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var ruleToRename by remember { mutableStateOf<FilterRuleEntity?>(null) }
    var defaultRuleName by remember { mutableStateOf("Silent Rule 1") }
    var showMenu by remember { mutableStateOf(false) }

    // Export/Import dialogs and launchers
    var showExportOptionsDialog by remember { mutableStateOf(false) }
    var showPasteImportDialog by remember { mutableStateOf(false) }
    var pendingExportJson by remember { mutableStateOf("") }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null && pendingExportJson.isNotEmpty()) {
            val success = FilterConfigManager.writeJsonToUri(context, uri, pendingExportJson)
            if (success) {
                Toast.makeText(context, "Exported Tidy SMS backup successfully", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Failed to write file", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            coroutineScope.launch {
                val json = FilterConfigManager.readJsonFromUri(context, uri)
                if (!json.isNullOrBlank()) {
                    val result = viewModel.importRulesJson(json)
                    Toast.makeText(context, result.summaryMessage(), Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Could not read JSON file", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Scaffold(
        containerColor = PureBlack,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            text = "Silent Filter Rules",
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
                    actions = {
                        // Export button
                        IconButton(
                            onClick = {
                                coroutineScope.launch {
                                    pendingExportJson = viewModel.exportRulesJson()
                                    showExportOptionsDialog = true
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.FileDownload,
                                contentDescription = "Export Rules",
                                tint = LinearAccent
                            )
                        }

                        // More options (Import & Management)
                        Box {
                            IconButton(onClick = { showMenu = true }) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "Options",
                                    tint = TextPrimary
                                )
                            }

                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false },
                                modifier = Modifier
                                    .background(ObsidianCard)
                                    .border(1.dp, ObsidianBorder, RoundedCornerShape(8.dp))
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Export Backup (JSON)", color = TextPrimary, fontSize = 14.sp) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.FileDownload,
                                            contentDescription = null,
                                            tint = LinearAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        coroutineScope.launch {
                                            pendingExportJson = viewModel.exportRulesJson()
                                            showExportOptionsDialog = true
                                        }
                                    }
                                )

                                DropdownMenuItem(
                                    text = { Text("Import from JSON File", color = TextPrimary, fontSize = 14.sp) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.FileUpload,
                                            contentDescription = null,
                                            tint = TextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        openDocumentLauncher.launch(arrayOf("application/json", "text/*"))
                                    }
                                )

                                DropdownMenuItem(
                                    text = { Text("Import by Pasting JSON", color = TextPrimary, fontSize = 14.sp) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = null,
                                            tint = TextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        showPasteImportDialog = true
                                    }
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = PureBlack)
                )
                HorizontalDivider(color = ObsidianBorder, thickness = 1.dp)
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    coroutineScope.launch {
                        defaultRuleName = viewModel.getNextRuleName()
                        showAddDialog = true
                    }
                },
                containerColor = LinearAccent,
                contentColor = PureBlack,
                shape = CircleShape
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Rule")
            }
        }
    ) { paddingValues ->
        if (rules.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(32.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "No silent filter rules.\nMessages matching your rules will skip notifications and go directly to Archive.",
                        color = TextTertiary,
                        fontSize = 13.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        lineHeight = 20.sp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            openDocumentLauncher.launch(arrayOf("application/json", "text/*"))
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ObsidianCard,
                            contentColor = TextPrimary
                        ),
                        border = androidx.compose.foundation.BorderStroke(1.dp, ObsidianBorder),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FileUpload,
                            contentDescription = null,
                            tint = LinearAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Import Existing Rules (JSON)", fontSize = 12.sp)
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp)
            ) {
                items(rules, key = { it.id }) { rule ->
                    FilterRuleItem(
                        rule = rule,
                        onToggle = { isEnabled -> viewModel.toggleRule(rule.id, isEnabled) },
                        onRename = { ruleToRename = rule },
                        onDelete = { viewModel.deleteRule(rule.id) }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }

        // Add Rule Dialog
        if (showAddDialog) {
            AddFilterRuleDialog(
                defaultName = defaultRuleName,
                onDismiss = { showAddDialog = false },
                onAddRule = { name, sender, keyword, type ->
                    viewModel.addRule(name, sender, keyword, type)
                    showAddDialog = false
                }
            )
        }

        // Rename Rule Dialog
        ruleToRename?.let { rule ->
            RenameFilterRuleDialog(
                currentName = rule.name,
                onDismiss = { ruleToRename = null },
                onRename = { newName ->
                    viewModel.renameRule(rule.id, newName)
                    ruleToRename = null
                }
            )
        }

        // Export Options Dialog
        if (showExportOptionsDialog) {
            AlertDialog(
                onDismissRequest = { showExportOptionsDialog = false },
                containerColor = ObsidianSurface,
                title = {
                    Text("Export Tidy SMS Backup", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                },
                text = {
                    Column {
                        Text(
                            text = "Export ${rules.size} filter rules, custom categories, and sender category mappings as JSON.",
                            color = TextSecondary,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        // Save as File
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    showExportOptionsDialog = false
                                    createDocumentLauncher.launch("tidysms_backup.json")
                                }
                                .padding(vertical = 10.dp, horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.FileDownload, contentDescription = null, tint = LinearAccent, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Save as JSON File", color = TextPrimary, fontSize = 14.sp)
                        }

                        // Share via Apps
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    showExportOptionsDialog = false
                                    val intent = FilterConfigManager.createShareIntent(pendingExportJson)
                                    context.startActivity(android.content.Intent.createChooser(intent, "Share Tidy SMS Backup"))
                                }
                                .padding(vertical = 10.dp, horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, tint = LinearAccent, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Share JSON (WhatsApp, Telegram, etc.)", color = TextPrimary, fontSize = 14.sp)
                        }

                        // Copy to Clipboard
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    showExportOptionsDialog = false
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("Tidy SMS Backup", pendingExportJson))
                                    Toast.makeText(context, "Copied JSON to clipboard", Toast.LENGTH_SHORT).show()
                                }
                                .padding(vertical = 10.dp, horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Copy JSON to Clipboard", color = TextPrimary, fontSize = 14.sp)
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showExportOptionsDialog = false }) {
                        Text("Cancel", color = TextTertiary)
                    }
                }
            )
        }

        // Paste JSON Import Dialog
        if (showPasteImportDialog) {
            var pastedText by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { showPasteImportDialog = false },
                containerColor = ObsidianSurface,
                title = {
                    Text("Paste JSON Rules", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                },
                text = {
                    Column {
                        Text(
                            text = "Paste exported Tidy SMS backup JSON content below:",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        TextField(
                            value = pastedText,
                            onValueChange = { pastedText = it },
                            placeholder = { Text("{\n  \"rules\": [...]\n}", color = TextTertiary, fontSize = 12.sp) },
                            minLines = 4,
                            maxLines = 8,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = PureBlack,
                                unfocusedContainerColor = PureBlack,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                cursorColor = LinearAccent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ObsidianBorder, RoundedCornerShape(6.dp))
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (pastedText.isNotBlank()) {
                                coroutineScope.launch {
                                    val result = viewModel.importRulesJson(pastedText)
                                    Toast.makeText(context, result.summaryMessage(), Toast.LENGTH_SHORT).show()
                                    showPasteImportDialog = false
                                }
                            }
                        },
                        enabled = pastedText.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LinearAccent,
                            contentColor = PureBlack
                        )
                    ) {
                        Text("Import", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showPasteImportDialog = false }) {
                        Text("Cancel", color = TextTertiary)
                    }
                }
            )
        }
    }
}

@Composable
private fun FilterRuleItem(
    rule: FilterRuleEntity,
    onToggle: (Boolean) -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(ObsidianCard)
            .border(1.dp, ObsidianBorder, RoundedCornerShape(8.dp))
            .padding(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = rule.name,
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(4.dp))

                if (!rule.senderPattern.isNullOrBlank()) {
                    Text(
                        text = "Sender (exact match): \"${rule.senderPattern}\"",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }

                if (!rule.keywordPattern.isNullOrBlank()) {
                    Text(
                        text = "Word/sentence: \"${rule.keywordPattern}\"",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))
                val typeDesc = when (rule.ruleType) {
                    RuleType.KEYWORD_ONLY -> "Word or sentence only"
                    RuleType.SENDER_ONLY -> "Sender only"
                    RuleType.SENDER_AND_KEYWORD -> "Sender & Word/sentence"
                }
                Text(
                    text = "Rule type: $typeDesc",
                    color = TextTertiary,
                    fontSize = 10.sp
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(
                    checked = rule.isEnabled,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = PureBlack,
                        checkedTrackColor = LinearAccent,
                        uncheckedThumbColor = TextTertiary,
                        uncheckedTrackColor = ObsidianSurface
                    )
                )

                Spacer(modifier = Modifier.width(6.dp))

                IconButton(onClick = onRename) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Rename",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete",
                        tint = DangerRed,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AddFilterRuleDialog(
    defaultName: String,
    onDismiss: () -> Unit,
    onAddRule: (String, String?, String?, RuleType) -> Unit
) {
    var name by remember { mutableStateOf(defaultName) }
    var senderPattern by remember { mutableStateOf("") }
    var keywordPattern by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(RuleType.KEYWORD_ONLY) }

    val isInputValid = when (selectedType) {
        RuleType.KEYWORD_ONLY -> keywordPattern.isNotBlank()
        RuleType.SENDER_ONLY -> senderPattern.isNotBlank()
        RuleType.SENDER_AND_KEYWORD -> senderPattern.isNotBlank() && keywordPattern.isNotBlank()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = {
            Text(
                "Create Silent Filter Rule",
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text(
                    text = "RULE NAME",
                    color = TextTertiary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.5.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                TextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text(defaultName, color = TextTertiary) },
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = PureBlack,
                        unfocusedContainerColor = PureBlack,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = LinearAccent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(6.dp))
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "MATCH TYPE",
                    color = TextTertiary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.5.sp
                )
                Spacer(modifier = Modifier.height(2.dp))

                // Type radio selection
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = selectedType == RuleType.KEYWORD_ONLY,
                        onClick = { selectedType = RuleType.KEYWORD_ONLY },
                        colors = RadioButtonDefaults.colors(selectedColor = LinearAccent)
                    )
                    Text("Word or sentence", color = TextPrimary, fontSize = 12.sp)

                    Spacer(modifier = Modifier.width(8.dp))

                    RadioButton(
                        selected = selectedType == RuleType.SENDER_ONLY,
                        onClick = { selectedType = RuleType.SENDER_ONLY },
                        colors = RadioButtonDefaults.colors(selectedColor = LinearAccent)
                    )
                    Text("Sender only", color = TextPrimary, fontSize = 12.sp)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = selectedType == RuleType.SENDER_AND_KEYWORD,
                        onClick = { selectedType = RuleType.SENDER_AND_KEYWORD },
                        colors = RadioButtonDefaults.colors(selectedColor = LinearAccent)
                    )
                    Text("Both Sender & Word/Sentence", color = TextPrimary, fontSize = 12.sp)
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (selectedType != RuleType.KEYWORD_ONLY) {
                    Text(
                        text = "SENDER ID OR PHONE NUMBER",
                        color = TextTertiary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    TextField(
                        value = senderPattern,
                        onValueChange = { senderPattern = it },
                        placeholder = { Text("e.g. VM-PROMO, +1234567890", color = TextTertiary) },
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = PureBlack,
                            unfocusedContainerColor = PureBlack,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            cursorColor = LinearAccent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, ObsidianBorder, RoundedCornerShape(6.dp))
                    )
                    Text(
                        text = "Silences notifications and archives if sender ID or phone number matches exactly.",
                        color = TextTertiary,
                        fontSize = 10.5.sp,
                        modifier = Modifier.padding(top = 2.dp, bottom = 8.dp)
                    )
                }

                if (selectedType != RuleType.SENDER_ONLY) {
                    Text(
                        text = "WORD OR SENTENCE",
                        color = TextTertiary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    TextField(
                        value = keywordPattern,
                        onValueChange = { keywordPattern = it },
                        placeholder = { Text("e.g. 50% discount, loan, congratulations", color = TextTertiary) },
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = PureBlack,
                            unfocusedContainerColor = PureBlack,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            cursorColor = LinearAccent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, ObsidianBorder, RoundedCornerShape(6.dp))
                    )
                    Text(
                        text = "If a message contains this word or sentence (case-insensitive), its notification will not be sent and it will be archived.",
                        color = TextTertiary,
                        fontSize = 10.5.sp,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isInputValid) {
                        val finalName = if (name.isBlank()) defaultName else name
                        onAddRule(finalName, senderPattern, keywordPattern, selectedType)
                    }
                },
                enabled = isInputValid,
                colors = ButtonDefaults.buttonColors(
                    containerColor = LinearAccent,
                    contentColor = PureBlack
                )
            ) {
                Text("Save Rule", fontWeight = FontWeight.Bold)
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
fun RenameFilterRuleDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onRename: (String) -> Unit
) {
    var newName by remember { mutableStateOf(currentName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianCard,
        title = {
            Text(
                text = "Rename Filter Rule",
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text(
                    text = "FILTER NAME",
                    color = TextTertiary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.5.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                TextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = ObsidianSurface,
                        unfocusedContainerColor = ObsidianSurface,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = LinearAccent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(8.dp))
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (newName.isNotBlank()) {
                        onRename(newName.trim())
                    }
                },
                enabled = newName.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LinearAccent,
                    contentColor = PureBlack
                ),
                shape = RoundedCornerShape(6.dp)
            ) {
                Text("Save", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextTertiary)
            }
        }
    )
}

