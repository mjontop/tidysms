package com.linearsms.ui.compose

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.linearsms.data.telephony.DeviceContact
import com.linearsms.ui.components.LinearSearchBar
import com.linearsms.ui.components.ObsidianDialer
import com.linearsms.ui.components.getSenderInitial
import com.linearsms.ui.theme.LinearAccent
import com.linearsms.ui.theme.ObsidianBorder
import com.linearsms.ui.theme.ObsidianBorderSubtle
import com.linearsms.ui.theme.ObsidianCard
import com.linearsms.ui.theme.ObsidianSurface
import com.linearsms.ui.theme.PureBlack
import com.linearsms.ui.theme.TextPrimary
import com.linearsms.ui.theme.TextSecondary
import com.linearsms.ui.theme.TextTertiary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewMessageScreen(
    onBackClick: () -> Unit,
    onNavigateToConversation: (Long, String) -> Unit,
    onNavigateToBroadcast: (List<String>) -> Unit,
    viewModel: NewMessageViewModel = viewModel()
) {
    val context = LocalContext.current
    var hasContactsPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_CONTACTS
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasContactsPermission = isGranted
        if (isGranted) {
            viewModel.loadContacts()
        }
    }

    LaunchedEffect(Unit) {
        if (hasContactsPermission) {
            viewModel.loadContacts()
        }
    }

    val selectedTab by viewModel.selectedTab.collectAsState()
    val contacts by viewModel.contacts.collectAsState()
    val filteredContacts by viewModel.filteredContacts.collectAsState()
    val isLoadingContacts by viewModel.isLoadingContacts.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val isSearchActive by viewModel.isSearchActive.collectAsState()
    val isMultiSelectMode by viewModel.isMultiSelectMode.collectAsState()
    val selectedContacts by viewModel.selectedContacts.collectAsState()
    val dialerNumber by viewModel.dialerNumber.collectAsState()

    // Handle back button / gestures smoothly
    BackHandler(enabled = isSearchActive) {
        viewModel.setSearchActive(false)
    }
    BackHandler(enabled = isMultiSelectMode) {
        viewModel.exitMultiSelectMode()
    }
    BackHandler(enabled = !isMultiSelectMode && !isSearchActive && selectedTab == SelectContactTab.DIALER) {
        viewModel.onTabSelected(SelectContactTab.CONTACTS)
    }

    Scaffold(
        containerColor = PureBlack,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Column {
                if (isSearchActive) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(PureBlack)
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        LinearSearchBar(
                            query = searchQuery,
                            onQueryChange = viewModel::onSearchQueryChanged,
                            onClose = { viewModel.setSearchActive(false) },
                            placeholder = "Search contacts or numbers...",
                            autoFocus = true
                        )
                    }
                } else {
                    TopAppBar(
                        title = {
                            if (isMultiSelectMode) {
                                Column {
                                    Text(
                                        text = "New broadcast",
                                        color = TextPrimary,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${selectedContacts.size} selected",
                                        color = TextTertiary,
                                        fontSize = 12.sp
                                    )
                                }
                            } else if (selectedTab == SelectContactTab.DIALER) {
                                Text(
                                    text = "New number",
                                    color = TextPrimary,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                Column {
                                    Text(
                                        text = "Select contacts",
                                        color = TextPrimary,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (hasContactsPermission) {
                                        Text(
                                            text = "${contacts.size} contacts",
                                            color = TextTertiary,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        },
                        navigationIcon = {
                            if (isMultiSelectMode) {
                                IconButton(onClick = viewModel::exitMultiSelectMode) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Cancel selection",
                                        tint = TextPrimary
                                    )
                                }
                            } else if (selectedTab == SelectContactTab.DIALER) {
                                IconButton(onClick = { viewModel.onTabSelected(SelectContactTab.CONTACTS) }) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back to contacts",
                                        tint = TextPrimary
                                    )
                                }
                            } else {
                                IconButton(onClick = onBackClick) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back",
                                        tint = TextPrimary
                                    )
                                }
                            }
                        },
                        actions = {
                            if (isMultiSelectMode) {
                                if (selectedContacts.isNotEmpty()) {
                                    IconButton(
                                        onClick = {
                                            onNavigateToBroadcast(selectedContacts.map { it.number })
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Proceed with broadcast",
                                            tint = LinearAccent
                                        )
                                    }
                                }
                            } else if (selectedTab == SelectContactTab.CONTACTS) {
                                IconButton(onClick = { viewModel.setSearchActive(true) }) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = "Search",
                                        tint = TextPrimary
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        viewModel.onTabSelected(SelectContactTab.DIALER)
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Dialpad,
                                        contentDescription = "Dial new number",
                                        tint = TextPrimary
                                    )
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = PureBlack)
                    )
                }

                HorizontalDivider(color = ObsidianBorder, thickness = 1.dp)
            }
        },
        floatingActionButton = {
            if (isMultiSelectMode && selectedContacts.isNotEmpty()) {
                FloatingActionButton(
                    onClick = {
                        onNavigateToBroadcast(selectedContacts.map { it.number })
                    },
                    containerColor = LinearAccent,
                    contentColor = PureBlack,
                    shape = CircleShape,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "New broadcast",
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (selectedTab) {
                SelectContactTab.CONTACTS -> {
                    ContactsListView(
                        contacts = filteredContacts,
                        isLoading = isLoadingContacts,
                        hasPermission = hasContactsPermission,
                        onRequestPermission = {
                            permissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                        },
                        isMultiSelectMode = isMultiSelectMode,
                        selectedContacts = selectedContacts,
                        searchQuery = searchQuery,
                        onContactClick = { contact ->
                            if (isMultiSelectMode) {
                                viewModel.toggleContactSelection(contact)
                            } else {
                                val threadId = viewModel.resolveOrCreateThreadId(contact.number)
                                onNavigateToConversation(threadId, contact.number)
                            }
                        },
                        onContactLongClick = { contact ->
                            if (!isMultiSelectMode) {
                                viewModel.enterMultiSelectMode(contact)
                            } else {
                                viewModel.toggleContactSelection(contact)
                            }
                        },
                        onNewBroadcastClick = {
                            viewModel.enterMultiSelectMode()
                        },
                        onOpenDialerClick = {
                            viewModel.onTabSelected(SelectContactTab.DIALER)
                        }
                    )
                }
                SelectContactTab.DIALER -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .navigationBarsPadding()
                            .imePadding(),
                        verticalArrangement = Arrangement.Center
                    ) {
                        ObsidianDialer(
                            phoneNumber = dialerNumber,
                            onPhoneNumberChange = viewModel::onDialerNumberChanged,
                            onSubmitNumber = { number ->
                                val threadId = viewModel.resolveOrCreateThreadId(number)
                                onNavigateToConversation(threadId, number)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactsListView(
    contacts: List<DeviceContact>,
    isLoading: Boolean,
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    isMultiSelectMode: Boolean,
    selectedContacts: Set<DeviceContact>,
    searchQuery: String,
    onContactClick: (DeviceContact) -> Unit,
    onContactLongClick: (DeviceContact) -> Unit,
    onNewBroadcastClick: () -> Unit,
    onOpenDialerClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!hasPermission) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = null,
                tint = LinearAccent,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Find Contacts",
                color = TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Grant contact access to browse and message your saved contacts directly.",
                color = TextSecondary,
                fontSize = 13.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onRequestPermission,
                colors = ButtonDefaults.buttonColors(
                    containerColor = LinearAccent,
                    contentColor = PureBlack
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Grant Contacts Permission", fontWeight = FontWeight.SemiBold)
            }
        }
        return
    }

    if (isLoading) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier.fillMaxSize()
        ) {
            CircularProgressIndicator(
                color = LinearAccent,
                strokeWidth = 2.dp,
                modifier = Modifier.size(32.dp)
            )
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize()
    ) {
        // Quick Actions (only when not searching and not in multi-select mode)
        if (searchQuery.isBlank() && !isMultiSelectMode) {
            item(key = "quick_new_broadcast") {
                QuickActionRow(
                    icon = Icons.Default.Campaign,
                    iconBg = LinearAccent.copy(alpha = 0.18f),
                    iconTint = LinearAccent,
                    title = "New broadcast",
                    subtitle = "Send message to multiple people",
                    onClick = onNewBroadcastClick
                )
            }

            item(key = "quick_dial_number") {
                QuickActionRow(
                    icon = Icons.Default.Dialpad,
                    iconBg = ObsidianCard,
                    iconTint = TextPrimary,
                    title = "New number",
                    subtitle = "Send to unsaved or new number",
                    onClick = onOpenDialerClick
                )
            }

            item(key = "section_header_contacts") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianSurface)
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Contacts on this phone",
                        color = TextTertiary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        if (contacts.isEmpty()) {
            item(key = "empty_contacts") {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 48.dp)
                ) {
                    Text(
                        text = if (searchQuery.isNotBlank()) "No contacts found matching \"$searchQuery\"" else "No contacts found",
                        color = TextTertiary,
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            items(
                items = contacts,
                key = { "${it.id}_${it.number}" }
            ) { contact ->
                val isSelected = selectedContacts.any { it.number == contact.number }
                ContactRowItem(
                    contact = contact,
                    isMultiSelectMode = isMultiSelectMode,
                    isSelected = isSelected,
                    onClick = { onContactClick(contact) },
                    onLongClick = { onContactLongClick(contact) }
                )
                HorizontalDivider(color = ObsidianBorderSubtle, thickness = 0.5.dp)
            }
        }
    }
}

@Composable
private fun QuickActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Surface(
            color = iconBg,
            shape = CircleShape,
            border = BorderStroke(1.dp, ObsidianBorderSubtle),
            modifier = Modifier.size(42.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column {
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = TextTertiary,
                fontSize = 11.sp
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ContactRowItem(
    contact: DeviceContact,
    isMultiSelectMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val photoBitmap = remember(contact.photoUri) {
        if (!contact.photoUri.isNullOrBlank()) {
            runCatching {
                val uri = Uri.parse(contact.photoUri)
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)?.asImageBitmap()
                }
            }.getOrNull()
        } else null
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .background(if (isSelected) LinearAccent.copy(alpha = 0.12f) else Color.Transparent)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // Contact Avatar
        if (photoBitmap != null) {
            Image(
                bitmap = photoBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .border(1.dp, ObsidianBorder, CircleShape)
            )
        } else {
            Surface(
                color = ObsidianCard,
                shape = CircleShape,
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    val initial = getSenderInitial(contact.name, contact.number)
                    Text(
                        text = initial,
                        color = LinearAccent,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        // Name & Number
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = contact.name,
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = contact.number,
                color = TextTertiary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Multi-select Checkbox
        if (isMultiSelectMode) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                contentDescription = if (isSelected) "Selected" else "Unselected",
                tint = if (isSelected) LinearAccent else TextTertiary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
