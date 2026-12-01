package com.linearsms.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import com.linearsms.ui.components.TidySplashScreen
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AllInbox
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.linearsms.data.local.entity.CustomCategoryEntity
import com.linearsms.data.local.entity.FilterRuleEntity
import com.linearsms.data.model.ConversationSummary
import com.linearsms.data.preferences.AppPreferences
import com.linearsms.data.preferences.ThemeMode
import com.linearsms.ui.components.CategorySelectionDialog
import com.linearsms.ui.components.ConversationItem
import com.linearsms.ui.components.CreateCategoryDialog
import com.linearsms.ui.components.DefaultSmsBanner
import com.linearsms.ui.components.LinearSearchBar
import com.linearsms.ui.filter.RenameFilterRuleDialog
import com.linearsms.ui.theme.LinearAccent
import com.linearsms.ui.theme.ObsidianBorder
import com.linearsms.ui.theme.ObsidianBorderSubtle
import com.linearsms.ui.theme.ObsidianCard
import com.linearsms.ui.theme.ObsidianSurface
import com.linearsms.ui.theme.PureBlack
import com.linearsms.ui.theme.TextPrimary
import com.linearsms.ui.theme.TextSecondary
import com.linearsms.ui.theme.TextTertiary
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    isDefaultSmsApp: Boolean,
    onRequestDefaultSms: () -> Unit,
    onNavigateToConversation: (Long, String) -> Unit,
    onNavigateToArchive: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToNewMessage: () -> Unit,
    onNavigateToFilterRules: () -> Unit,
    viewModel: HomeViewModel = viewModel()
) {
    val context = LocalContext.current
    val appPreferences = remember { AppPreferences.getInstance(context) }
    val currentThemeMode by appPreferences.themeMode.collectAsState()

    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedCategoryIds by viewModel.selectedCategoryIds.collectAsState()
    val selectedRule by viewModel.selectedRule.collectAsState()
    val showUnreadOnly by viewModel.showUnreadOnly.collectAsState()
    val filterRules by viewModel.filterRules.collectAsState()
    val currentConversations by viewModel.currentConversations.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isSplashVisible by viewModel.isSplashVisible.collectAsState()

    val rawPersonalList by viewModel.rawPersonalConversations.collectAsState()
    val rawBankingList by viewModel.rawBankingConversations.collectAsState()
    val rawBusinessList by viewModel.rawBusinessConversations.collectAsState()
    val rawAllInboxList by viewModel.rawAllInboxConversations.collectAsState()
    val categories by viewModel.categories.collectAsState()

    val appVersionName = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "1.0.0"
    }
    val customCategories = remember(categories) { categories.filter { !it.isBuiltIn } }
    val allSelectableIds = remember(customCategories) {
        setOf("PERSONAL", "BANKING", "BUSINESS") + customCategories.map { it.id }
    }
    val isAllInboxSelected = selectedRule == null && selectedCategoryIds.containsAll(allSelectableIds)

    var showChangeCategoryDialog by remember { mutableStateOf(false) }
    var showCreateCategoryDialog by remember { mutableStateOf(false) }

    var isInboxesExpanded by remember { mutableStateOf(true) }
    var isSilentFiltersExpanded by remember { mutableStateOf(false) }
    var ruleToRenameInDrawer by remember { mutableStateOf<FilterRuleEntity?>(null) }

    var isSearchActive by remember { mutableStateOf(false) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

    val selectedThreadIds = remember { mutableStateListOf<Long>() }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }

    BackHandler(enabled = selectedThreadIds.isNotEmpty()) {
        selectedThreadIds.clear()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = ObsidianSurface,
                drawerContentColor = TextPrimary,
                modifier = Modifier.width(300.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 24.dp)
                ) {
                    // Drawer Header
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 20.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Tidy SMS",
                                color = TextPrimary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.5).sp
                            )
                            Text(
                                text = "v$appVersionName",
                                color = TextTertiary,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Pure Signal. Zero Noise.",
                            color = TextTertiary,
                            fontSize = 12.sp
                        )
                    }

                    HorizontalDivider(color = ObsidianBorderSubtle, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(8.dp))

                    // Section 1: Inboxes Accordion (Default Open)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isInboxesExpanded = !isInboxesExpanded }
                            .padding(horizontal = 20.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "INBOXES",
                            color = TextTertiary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.5.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = if (isInboxesExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = if (isInboxesExpanded) "Collapse inboxes" else "Expand inboxes",
                            tint = TextTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    AnimatedVisibility(visible = isInboxesExpanded) {
                        Column {
                            DrawerCheckboxFolderItem(
                                icon = Icons.Default.Person,
                                emoji = null,
                                label = "Personal",
                                count = rawPersonalList.size,
                                isChecked = selectedRule == null && "PERSONAL" in selectedCategoryIds,
                                onToggle = { viewModel.toggleCategorySelection("PERSONAL") }
                            )

                            DrawerCheckboxFolderItem(
                                icon = Icons.Default.AccountBalance,
                                emoji = null,
                                label = "Banking",
                                count = rawBankingList.size,
                                isChecked = selectedRule == null && "BANKING" in selectedCategoryIds,
                                onToggle = { viewModel.toggleCategorySelection("BANKING") }
                            )

                            DrawerCheckboxFolderItem(
                                icon = Icons.Default.BusinessCenter,
                                emoji = null,
                                label = "Business",
                                count = rawBusinessList.size,
                                isChecked = selectedRule == null && "BUSINESS" in selectedCategoryIds,
                                onToggle = { viewModel.toggleCategorySelection("BUSINESS") }
                            )

                            // Custom Categories created by user
                            customCategories.forEach { cat ->
                                val count = rawAllInboxList.count { !it.isArchived && it.category == cat.id }
                                DrawerCheckboxFolderItem(
                                    icon = null,
                                    emoji = cat.emoji,
                                    label = cat.name,
                                    count = count,
                                    isChecked = selectedRule == null && cat.id in selectedCategoryIds,
                                    onToggle = { viewModel.toggleCategorySelection(cat.id) }
                                )
                            }

                            val activeAllCount = rawAllInboxList.count { !it.isArchived }
                            DrawerCheckboxFolderItem(
                                icon = Icons.Default.AllInbox,
                                emoji = null,
                                label = "All Inbox",
                                count = activeAllCount,
                                isChecked = isAllInboxSelected,
                                onToggle = { viewModel.toggleAllInbox() }
                            )

                            // + New Category Button
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 4.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(ObsidianCard)
                                    .clickable {
                                        coroutineScope.launch { drawerState.close() }
                                        showCreateCategoryDialog = true
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                        tint = LinearAccent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "New category",
                                        color = LinearAccent,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(color = ObsidianBorderSubtle, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(8.dp))

                    // Section 2: Custom Silent Filters Accordion (Default Closed)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isSilentFiltersExpanded = !isSilentFiltersExpanded }
                            .padding(horizontal = 20.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "SILENT FILTERS",
                            color = TextTertiary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.5.sp,
                            modifier = Modifier.weight(1f)
                        )
                        if (filterRules.isNotEmpty()) {
                            Text(
                                text = "${filterRules.size}",
                                color = TextTertiary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(end = 4.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                coroutineScope.launch { drawerState.close() }
                                onNavigateToFilterRules()
                            },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "Manage Filters",
                                tint = TextSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = if (isSilentFiltersExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = if (isSilentFiltersExpanded) "Collapse silent filters" else "Expand silent filters",
                            tint = TextTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    AnimatedVisibility(visible = isSilentFiltersExpanded) {
                        Column {
                            if (filterRules.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(ObsidianCard)
                                        .clickable {
                                            coroutineScope.launch { drawerState.close() }
                                            onNavigateToFilterRules()
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = "+ Create first silent rule",
                                        color = LinearAccent,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            } else {
                                filterRules.forEach { rule ->
                                    val isRuleSelected = selectedRule?.ruleId == rule.id
                                    DrawerRuleItem(
                                        rule = rule,
                                        isSelected = isRuleSelected,
                                        onClick = {
                                            viewModel.selectRule(rule.id, rule.name)
                                            coroutineScope.launch { drawerState.close() }
                                        },
                                        onRename = {
                                            ruleToRenameInDrawer = rule
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(color = ObsidianBorderSubtle, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(8.dp))

                    // Section 3: Navigation Tools (Archive & Settings moved here)
                    DrawerSectionHeader(title = "MORE")

                    DrawerFolderItem(
                        icon = Icons.Default.Archive,
                        label = "Archived Messages",
                        count = null,
                        isSelected = false,
                        onClick = {
                            coroutineScope.launch { drawerState.close() }
                            onNavigateToArchive()
                        }
                    )

                    DrawerFolderItem(
                        icon = Icons.Default.Settings,
                        label = "Settings",
                        count = null,
                        isSelected = false,
                        onClick = {
                            coroutineScope.launch { drawerState.close() }
                            onNavigateToSettings()
                        }
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Theme Selector in Drawer
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Text(
                            text = "THEME",
                            color = TextTertiary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.5.sp,
                            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(ObsidianCard)
                                .border(1.dp, ObsidianBorder, RoundedCornerShape(8.dp))
                                .padding(4.dp)
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                val isChosen = currentThemeMode == mode
                                val icon = when (mode) {
                                    ThemeMode.LIGHT -> Icons.Default.LightMode
                                    ThemeMode.DARK -> Icons.Default.DarkMode
                                    ThemeMode.SYSTEM -> Icons.Default.BrightnessAuto
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isChosen) LinearAccent else ObsidianCard)
                                        .clickable { appPreferences.setThemeMode(mode) }
                                        .padding(vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = mode.title,
                                        tint = if (isChosen) PureBlack else TextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    ) {
        Scaffold(
            containerColor = PureBlack,
            contentWindowInsets = WindowInsets.safeDrawing,
            floatingActionButton = {
                if (selectedThreadIds.isEmpty()) {
                    FloatingActionButton(
                        onClick = onNavigateToNewMessage,
                        containerColor = LinearAccent,
                        contentColor = PureBlack,
                        shape = CircleShape,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "New Message",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                // Top App Bar: Either Contextual Multi-Selection Toolbar or Normal Toolbar
                if (selectedThreadIds.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .background(ObsidianSurface)
                            .padding(horizontal = 6.dp)
                    ) {
                        // Close (X) button to cancel selection
                        IconButton(
                            onClick = { selectedThreadIds.clear() },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear selection",
                                tint = TextPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        // Selected count
                        Text(
                            text = "${selectedThreadIds.size} selected",
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )

                        // Pin / Unpin button
                        val anyPinned = currentConversations
                            .filter { it.threadId in selectedThreadIds }
                            .any { it.isPinned }
                        IconButton(
                            onClick = {
                                viewModel.setPinned(selectedThreadIds.toList(), !anyPinned)
                                selectedThreadIds.clear()
                            },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PushPin,
                                contentDescription = if (anyPinned) "Unpin" else "Pin",
                                tint = if (anyPinned) LinearAccent else TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Select All button
                        val allSelected = currentConversations.isNotEmpty() &&
                                currentConversations.all { it.threadId in selectedThreadIds }
                        IconButton(
                            onClick = {
                                if (allSelected) {
                                    selectedThreadIds.clear()
                                } else {
                                    selectedThreadIds.clear()
                                    selectedThreadIds.addAll(currentConversations.map { it.threadId })
                                }
                            },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SelectAll,
                                contentDescription = "Select All",
                                tint = if (allSelected) LinearAccent else TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Change Category button
                        IconButton(
                            onClick = { showChangeCategoryDialog = true },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Label,
                                contentDescription = "Move to category",
                                tint = TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Delete button
                        IconButton(
                            onClick = { showDeleteConfirmDialog = true },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete",
                                tint = TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Three-dot overflow menu
                        Box {
                            IconButton(
                                onClick = { showMoreMenu = true },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "More actions",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            DropdownMenu(
                                expanded = showMoreMenu,
                                onDismissRequest = { showMoreMenu = false },
                                modifier = Modifier
                                    .background(ObsidianCard)
                                    .border(1.dp, ObsidianBorder, RoundedCornerShape(8.dp))
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "Mark as read",
                                            color = TextPrimary,
                                            fontSize = 13.5.sp
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.DoneAll,
                                            contentDescription = null,
                                            tint = LinearAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        viewModel.markThreadsAsRead(selectedThreadIds.toList())
                                        selectedThreadIds.clear()
                                        showMoreMenu = false
                                    }
                                )

                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "Archive",
                                            color = TextPrimary,
                                            fontSize = 13.5.sp
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Archive,
                                            contentDescription = null,
                                            tint = LinearAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        viewModel.archiveThreads(selectedThreadIds.toList(), true)
                                        selectedThreadIds.clear()
                                        showMoreMenu = false
                                    }
                                )

                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "Silence sender(s)",
                                            color = TextPrimary,
                                            fontSize = 13.5.sp
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.NotificationsOff,
                                            contentDescription = null,
                                            tint = LinearAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        val senders = currentConversations
                                            .filter { it.threadId in selectedThreadIds }
                                            .map { it.senderAddress }
                                            .distinct()
                                        viewModel.silenceSenders(senders)
                                        selectedThreadIds.clear()
                                        showMoreMenu = false
                                    }
                                )

                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "Move to category",
                                            color = TextPrimary,
                                            fontSize = 13.5.sp
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Label,
                                            contentDescription = null,
                                            tint = LinearAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        showChangeCategoryDialog = true
                                    }
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = ObsidianBorder, thickness = 1.dp)
                } else if (!isSearchActive) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        // 1. Hamburger Menu Button (opens side drawer)
                        IconButton(
                            onClick = { coroutineScope.launch { drawerState.open() } },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = "Open Navigation Menu",
                                tint = TextPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        // 2. Dynamic Title based on selected categories/rule
                        Column(modifier = Modifier.weight(1f)) {
                            val title = remember(selectedRule, selectedCategoryIds, isAllInboxSelected, customCategories) {
                                val rule = selectedRule
                                if (rule != null) {
                                    rule.ruleName
                                } else if (isAllInboxSelected) {
                                    "All Inbox"
                                } else {
                                    val labels = mutableListOf<String>()
                                    if ("PERSONAL" in selectedCategoryIds) labels.add("Personal")
                                    if ("BANKING" in selectedCategoryIds) labels.add("Banking")
                                    if ("BUSINESS" in selectedCategoryIds) labels.add("Business")
                                    customCategories.forEach { cat ->
                                        if (cat.id in selectedCategoryIds) {
                                            labels.add("${cat.emoji} ${cat.name}")
                                        }
                                    }
                                    when (labels.size) {
                                        0 -> "Personal"
                                        1 -> labels.first()
                                        2 -> "${labels[0]} & ${labels[1]}"
                                        else -> "${labels.size} Categories"
                                    }
                                }
                            }
                            Text(
                                text = title,
                                color = TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.5).sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // 2b. Unread Only / Showing All Toggle
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (showUnreadOnly) LinearAccent.copy(alpha = 0.16f) else ObsidianCard)
                                .border(
                                    1.dp,
                                    if (showUnreadOnly) LinearAccent else ObsidianBorder,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { viewModel.toggleShowUnreadOnly() }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = if (showUnreadOnly) "Unread Only" else "Showing All",
                                color = if (showUnreadOnly) LinearAccent else TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        // 3. Search Icon Button
                        IconButton(
                            onClick = { isSearchActive = true },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search",
                                tint = TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                } else {
                    // Expanded Search Bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        LinearSearchBar(
                            query = searchQuery,
                            onQueryChange = viewModel::onSearchQueryChanged,
                            onClose = {
                                isSearchActive = false
                                viewModel.onSearchQueryChanged("")
                            },
                            autoFocus = true
                        )
                    }
                }

                // Default SMS App Banner (if not default)
                if (!isDefaultSmsApp) {
                    DefaultSmsBanner(
                        onSetDefaultClick = onRequestDefaultSms,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }

                // Filter Active Chip Bar (if viewing a custom silent rule)
                selectedRule?.let { activeRule ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(ObsidianCard)
                            .border(1.dp, ObsidianBorder, RoundedCornerShape(8.dp))
                            .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FilterList,
                            contentDescription = null,
                            tint = LinearAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Silenced messages for: ${activeRule.ruleName}",
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        IconButton(
                            onClick = { viewModel.clearSelectedRule() },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Exit filter",
                                tint = TextSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }

                // Main Conversations Content List
                val emptyMessage = when {
                    showUnreadOnly -> "No unread messages\nTap \"Unread Only\" to show all conversations"
                    selectedRule != null -> "No silenced messages for \"${selectedRule!!.ruleName}\"\nMessages matching this filter rule will appear here"
                    isAllInboxSelected -> "No messages found in your inbox"
                    selectedCategoryIds == setOf("PERSONAL") -> "No personal messages\nContacts and mobile numbers will appear here"
                    selectedCategoryIds == setOf("BANKING") -> "No banking messages\nVerified bank alerts & financial notifications will appear here"
                    selectedCategoryIds == setOf("BUSINESS") -> "No business messages\nTRAI headers & service alerts will appear here"
                    else -> "No messages found in the selected categories"
                }

                ConversationListPage(
                    conversations = currentConversations,
                    isLoading = isLoading,
                    emptyMessage = emptyMessage,
                    selectedThreadIds = selectedThreadIds,
                    onItemClick = onNavigateToConversation,
                    onItemToggleSelect = { threadId ->
                        if (threadId in selectedThreadIds) {
                            selectedThreadIds.remove(threadId)
                        } else {
                            selectedThreadIds.add(threadId)
                        }
                    }
                )
            }
        }

        // Delete Confirmation Dialog
        if (showDeleteConfirmDialog) {
            AlertDialog(
                onDismissRequest = { showDeleteConfirmDialog = false },
                containerColor = ObsidianCard,
                title = {
                    Text(
                        text = "Delete ${selectedThreadIds.size} conversation${if (selectedThreadIds.size > 1) "s" else ""}?",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                },
                text = {
                    Text(
                        text = "These messages will be permanently deleted from your device.",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.deleteThreads(selectedThreadIds.toList())
                            selectedThreadIds.clear()
                            showDeleteConfirmDialog = false
                        }
                    ) {
                        Text(
                            text = "Delete",
                            color = androidx.compose.ui.graphics.Color(0xFFEF4444),
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showDeleteConfirmDialog = false }
                    ) {
                        Text("Cancel", color = TextSecondary)
                    }
                }
            )
        }

        // Rename Filter Rule Dialog (from Drawer)
        ruleToRenameInDrawer?.let { rule ->
            RenameFilterRuleDialog(
                currentName = rule.name,
                onDismiss = { ruleToRenameInDrawer = null },
                onRename = { newName ->
                    viewModel.renameFilterRule(rule.id, newName)
                    ruleToRenameInDrawer = null
                }
            )
        }

        // Category Selection Dialog
        if (showChangeCategoryDialog) {
            CategorySelectionDialog(
                categories = categories,
                currentCategoryId = null,
                senderLabel = if (selectedThreadIds.size == 1) "1 conversation" else "${selectedThreadIds.size} conversations",
                onDismiss = { showChangeCategoryDialog = false },
                onSelectCategory = { catId ->
                    viewModel.setSendersCategoryByThreadIds(selectedThreadIds.toList(), catId)
                    selectedThreadIds.clear()
                    showChangeCategoryDialog = false
                },
                onCreateNewCategory = {
                    showChangeCategoryDialog = false
                    showCreateCategoryDialog = true
                },
                onDeleteCategory = { catId ->
                    viewModel.deleteCustomCategory(catId)
                }
            )
        }

        // Create Category Dialog
        if (showCreateCategoryDialog) {
            CreateCategoryDialog(
                onDismiss = { showCreateCategoryDialog = false },
                onCreate = { name, emoji ->
                    viewModel.createCustomCategory(name, emoji) { newCat ->
                        if (selectedThreadIds.isNotEmpty()) {
                            viewModel.setSendersCategoryByThreadIds(selectedThreadIds.toList(), newCat.id)
                            selectedThreadIds.clear()
                        }
                    }
                    showCreateCategoryDialog = false
                }
            )
        }
    }

    // Full-Screen Shimmer Splash Screen on initial launch
    AnimatedVisibility(
        visible = isSplashVisible,
        enter = fadeIn(),
        exit = fadeOut(animationSpec = tween(400))
    ) {
        TidySplashScreen()
    }
}
}

@Composable
private fun DrawerSectionHeader(title: String) {
    Text(
        text = title,
        color = TextTertiary,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.5.sp,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
    )
}

@Composable
private fun DrawerCheckboxFolderItem(
    icon: ImageVector?,
    emoji: String?,
    label: String,
    count: Int?,
    isChecked: Boolean,
    onToggle: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isChecked) ObsidianCard else ObsidianSurface)
            .clickable(onClick = onToggle)
            .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isChecked) LinearAccent else TextSecondary,
                modifier = Modifier.size(18.dp)
            )
        } else if (!emoji.isNullOrBlank()) {
            Text(
                text = emoji,
                fontSize = 16.sp
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Text(
            text = label,
            fontSize = 13.5.sp,
            fontWeight = if (isChecked) FontWeight.SemiBold else FontWeight.Normal,
            color = if (isChecked) TextPrimary else TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        if (count != null && count > 0) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isChecked) LinearAccent.copy(alpha = 0.15f) else ObsidianCard)
                    .border(
                        1.dp,
                        if (isChecked) LinearAccent.copy(alpha = 0.6f) else ObsidianBorder,
                        RoundedCornerShape(10.dp)
                    )
                    .padding(horizontal = 7.dp, vertical = 1.dp)
            ) {
                Text(
                    text = "$count",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isChecked) LinearAccent else TextTertiary
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
        }

        Checkbox(
            checked = isChecked,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(
                checkedColor = LinearAccent,
                uncheckedColor = TextTertiary,
                checkmarkColor = PureBlack
            ),
            modifier = Modifier.size(34.dp)
        )
    }
}

@Composable
private fun DrawerFolderItem(
    icon: ImageVector,
    label: String,
    count: Int?,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    NavigationDrawerItem(
        icon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) LinearAccent else TextSecondary,
                modifier = Modifier.size(18.dp)
            )
        },
        label = {
            Text(
                text = label,
                fontSize = 13.5.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isSelected) TextPrimary else TextSecondary
            )
        },
        badge = if (count != null && count > 0) {
            {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) LinearAccent.copy(alpha = 0.15f) else ObsidianCard)
                        .border(
                            1.dp,
                            if (isSelected) LinearAccent.copy(alpha = 0.6f) else ObsidianBorder,
                            RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 7.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = "$count",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isSelected) LinearAccent else TextTertiary
                    )
                }
            }
        } else null,
        selected = isSelected,
        onClick = onClick,
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = ObsidianCard,
            unselectedContainerColor = ObsidianSurface
        ),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
    )
}

@Composable
private fun DrawerRuleItem(
    rule: FilterRuleEntity,
    isSelected: Boolean,
    onClick: () -> Unit,
    onRename: () -> Unit
) {
    NavigationDrawerItem(
        icon = {
            Icon(
                imageVector = Icons.Default.FilterList,
                contentDescription = null,
                tint = if (isSelected) LinearAccent else TextSecondary,
                modifier = Modifier.size(18.dp)
            )
        },
        label = {
            Column {
                Text(
                    text = rule.name,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isSelected) TextPrimary else TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val pattern = rule.keywordPattern ?: rule.senderPattern
                if (!pattern.isNullOrBlank()) {
                    Text(
                        text = "\"$pattern\"",
                        fontSize = 10.5.sp,
                        color = TextTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        badge = {
            IconButton(
                onClick = onRename,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Rename ${rule.name}",
                    tint = TextTertiary,
                    modifier = Modifier.size(14.dp)
                )
            }
        },
        selected = isSelected,
        onClick = onClick,
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = ObsidianCard,
            unselectedContainerColor = ObsidianSurface
        ),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
    )
}

@Composable
private fun ConversationListPage(
    conversations: List<ConversationSummary>,
    isLoading: Boolean,
    emptyMessage: String,
    selectedThreadIds: List<Long>,
    onItemClick: (Long, String) -> Unit,
    onItemToggleSelect: (Long) -> Unit
) {
    if (isLoading && conversations.isEmpty()) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp)
        ) {
            CircularProgressIndicator(
                color = LinearAccent,
                modifier = Modifier.size(24.dp),
                strokeWidth = 2.dp
            )
        }
    } else if (conversations.isEmpty()) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp)
        ) {
            Text(
                text = emptyMessage,
                color = TextTertiary,
                fontSize = 13.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                lineHeight = 20.sp
            )
        }
    } else {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            itemsIndexed(
                items = conversations,
                key = { index, item -> "${item.threadId}_${item.senderAddress}_$index" }
            ) { index, conversation ->
                val isSelected = conversation.threadId in selectedThreadIds
                ConversationItem(
                    conversation = conversation,
                    isSelected = isSelected,
                    onClick = {
                        if (selectedThreadIds.isNotEmpty()) {
                            onItemToggleSelect(conversation.threadId)
                        } else {
                            onItemClick(conversation.threadId, conversation.senderAddress)
                        }
                    },
                    onLongClick = {
                        onItemToggleSelect(conversation.threadId)
                    }
                )
                if (index < conversations.size - 1) {
                    HorizontalDivider(
                        color = ObsidianBorder,
                        thickness = 0.8.dp,
                        modifier = Modifier.padding(start = 68.dp)
                    )
                }
            }
        }
    }
}
