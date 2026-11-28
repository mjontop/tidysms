package com.linearsms.ui.conversation

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.linearsms.data.local.entity.SmsMessageEntity
import com.linearsms.data.model.MessageStatus
import com.linearsms.data.telephony.SimCardInfo
import com.linearsms.ui.components.CategorySelectionDialog
import com.linearsms.ui.components.CreateCategoryDialog
import com.linearsms.ui.components.DeliveryStatusTicks
import com.linearsms.ui.components.LinkifiedMessageBody
import com.linearsms.ui.components.SimCardIcon
import com.linearsms.ui.components.SimSelectorChip
import com.linearsms.ui.components.UrlActionDialog
import com.linearsms.ui.components.formatTimestamp
import com.linearsms.ui.components.getSenderInitial
import com.linearsms.ui.theme.DangerRed
import com.linearsms.ui.theme.LinearAccent
import com.linearsms.ui.theme.ObsidianBorder
import com.linearsms.ui.theme.ObsidianCard
import com.linearsms.ui.theme.ObsidianSurface
import com.linearsms.ui.theme.OtpBadgeBg
import com.linearsms.ui.theme.OtpBadgeBorder
import com.linearsms.ui.theme.OtpBadgeText
import com.linearsms.ui.theme.PureBlack
import com.linearsms.ui.theme.TextPrimary
import com.linearsms.ui.theme.TextSecondary
import com.linearsms.ui.theme.TextTertiary
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationScreen(
    threadId: Long,
    address: String,
    onBackClick: () -> Unit,
    viewModel: ConversationViewModel
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val messages by viewModel.messages.collectAsState()
    val inputText by viewModel.inputText.collectAsState()
    val isSending by viewModel.isSending.collectAsState()
    val availableSims by viewModel.availableSims.collectAsState()
    val selectedSim by viewModel.selectedSim.collectAsState()
    val isSenderSilenced by viewModel.isSenderSilenced.collectAsState()
    val allCategories by viewModel.allCategories.collectAsState()
    val senderCategoryOverride by viewModel.senderCategoryOverride.collectAsState()
    val currentCategory = senderCategoryOverride ?: messages.firstOrNull()?.category
    val currentCategoryEntity = allCategories.find { it.id == currentCategory }

    var showChangeCategoryDialog by remember { mutableStateOf(false) }
    var showCreateCategoryDialog by remember { mutableStateOf(false) }
    var isSimPanelOpen by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    val navBottom = WindowInsets.navigationBars.getBottom(density)
    val imeBottom = WindowInsets.ime.getBottom(density)

    val prefs = remember { context.getSharedPreferences("tidy_sms_ui", Context.MODE_PRIVATE) }
    val savedKbHeightDp = remember {
        val saved = prefs.getFloat("saved_kb_height_dp", 0f)
        if (saved > 0f) saved.dp else 250.dp
    }
    var keyboardHeightDp by remember { mutableStateOf(savedKbHeightDp) }

    // Dynamically and accurately capture keyboard height (excluding navigation bar padding already on the container)
    if (imeBottom > navBottom) {
        val actualKeyboardHeightPx = imeBottom - navBottom
        val calculatedDp = with(density) { actualKeyboardHeightPx.toDp() }
        if (calculatedDp in 160.dp..420.dp && calculatedDp != keyboardHeightDp) {
            keyboardHeightDp = calculatedDp
            prefs.edit().putFloat("saved_kb_height_dp", calculatedDp.value).apply()
        }
    }

    // Automatically close SIM selector if keyboard appears so layout never pushes away
    LaunchedEffect(imeBottom) {
        if (imeBottom > navBottom && isSimPanelOpen) {
            isSimPanelOpen = false
        }
    }

    val listState = rememberLazyListState()
    var showMenu by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    var activeMessageForToolbar by remember { mutableStateOf<SmsMessageEntity?>(null) }

    // Text selection toolbar states
    var selectionRect by remember { mutableStateOf<Rect?>(null) }
    var onCopyAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var onSelectAllAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val customToolbar = remember {
        LinearTextToolbar(
            onMenuShown = { rect, onCopy, onSelectAll ->
                selectionRect = rect
                onCopyAction = onCopy
                onSelectAllAction = onSelectAll
            },
            onMenuHidden = {
                selectionRect = null
                onCopyAction = null
                onSelectAllAction = null
            }
        )
    }

    var activeUrlPrompt by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = isSimPanelOpen || selectionRect != null || activeMessageForToolbar != null || activeUrlPrompt != null) {
        if (activeUrlPrompt != null) {
            activeUrlPrompt = null
        } else if (isSimPanelOpen) {
            isSimPanelOpen = false
        } else {
            customToolbar.hide()
            activeMessageForToolbar = null
        }
    }

    // Silence Phrase Dialog states
    var showSilenceDialog by remember { mutableStateOf(false) }
    var silencePhraseText by remember { mutableStateOf("") }
    var defaultRuleNameForDialog by remember { mutableStateOf("") }


    // Initial scroll to bottom and auto-focus message input + open keyboard
    LaunchedEffect(Unit) {
        if (messages.isNotEmpty()) {
            listState.scrollToItem(messages.size - 1)
        }
        kotlinx.coroutines.delay(200)
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    // Auto-scroll to bottom on new message or when keyboard opens/closes
    LaunchedEffect(messages.size, imeBottom) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    CompositionLocalProvider(LocalTextToolbar provides customToolbar) {
        Scaffold(
            containerColor = PureBlack,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                Column {
                    TopAppBar(
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val contactDetails = remember(address) {
                                    com.linearsms.data.telephony.ContactHelper.getContactDetails(context, address)
                                }
                                val contactPhotoBitmap = remember(contactDetails.photoUri) {
                                    if (!contactDetails.photoUri.isNullOrBlank()) {
                                        try {
                                            val uri = Uri.parse(contactDetails.photoUri)
                                            context.contentResolver.openInputStream(uri)?.use { stream ->
                                                BitmapFactory.decodeStream(stream)?.asImageBitmap()
                                            }
                                        } catch (_: Exception) {
                                            null
                                        }
                                    } else null
                                }
                                val contactName = messages.firstOrNull()?.contactName
                                    ?: contactDetails.name ?: com.linearsms.data.telephony.ContactHelper.getContactName(context, address)

                                // Contact DP (Avatar)
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(ObsidianCard)
                                        .border(1.dp, ObsidianBorder, CircleShape)
                                ) {
                                    if (contactPhotoBitmap != null) {
                                        Image(
                                            bitmap = contactPhotoBitmap,
                                            contentDescription = contactName ?: address,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                                        )
                                    } else {
                                        val initial = getSenderInitial(contactName, address)
                                        Text(
                                            text = initial,
                                            color = TextPrimary,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = contactName ?: address,
                                            color = TextPrimary,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (isSenderSilenced) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Icon(
                                                imageVector = Icons.Default.NotificationsOff,
                                                contentDescription = "Sender Silenced",
                                                tint = LinearAccent,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                    if (contactName != null && !contactName.equals(address, ignoreCase = true)) {
                                        Text(
                                            text = address,
                                            color = TextTertiary,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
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
                            // Three dots menu button
                            Box {
                                IconButton(onClick = { showMenu = true }) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = "More options",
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
                                    // Silence this sender
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = if (isSenderSilenced) "Unsilence this sender" else "Silence this sender",
                                                color = TextPrimary,
                                                fontSize = 14.sp
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = if (isSenderSilenced) Icons.Default.Notifications else Icons.Default.NotificationsOff,
                                                contentDescription = null,
                                                tint = LinearAccent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        onClick = {
                                            showMenu = false
                                            viewModel.toggleSilenceSender { silenced ->
                                                Toast.makeText(
                                                    context,
                                                    if (silenced) "Sender $address added to silent rules" else "Sender $address unsilenced",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    )

                                    DropdownMenuItem(
                                        text = { Text("Change category", color = TextPrimary, fontSize = 14.sp) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Label,
                                                contentDescription = null,
                                                tint = LinearAccent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        onClick = {
                                            showMenu = false
                                            showChangeCategoryDialog = true
                                        }
                                    )

                                    DropdownMenuItem(
                                        text = { Text("Archive", color = TextPrimary, fontSize = 14.sp) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Archive,
                                                contentDescription = null,
                                                tint = TextSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        onClick = {
                                            showMenu = false
                                            viewModel.archiveThread()
                                            onBackClick()
                                        }
                                    )

                                    DropdownMenuItem(
                                        text = { Text("Delete conversation", color = DangerRed, fontSize = 14.sp) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = null,
                                                tint = DangerRed,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        onClick = {
                                            showMenu = false
                                            viewModel.deleteThread()
                                            onBackClick()
                                        }
                                    )
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = PureBlack,
                            titleContentColor = TextPrimary
                        )
                    )
                    HorizontalDivider(color = ObsidianBorder, thickness = 1.dp)
                }
            },
            bottomBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(PureBlack)
                            .padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 8.dp)
                    ) {
                        // 1. WhatsApp-Style Rounded Input Capsule
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(26.dp))
                                .background(ObsidianCard)
                                .border(1.dp, ObsidianBorder, RoundedCornerShape(26.dp))
                                .clickable(
                                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                    indication = null
                                ) {
                                    if (isSimPanelOpen) {
                                        isSimPanelOpen = false
                                        coroutineScope.launch {
                                            focusRequester.requestFocus()
                                            keyboardController?.show()
                                        }
                                    }
                                }
                                .padding(start = 16.dp, end = 6.dp, top = 2.dp, bottom = 2.dp)
                        ) {
                            // Message input field
                            BasicTextField(
                                value = inputText,
                                onValueChange = viewModel::onInputTextChanged,
                                textStyle = TextStyle(
                                    color = TextPrimary,
                                    fontSize = 15.sp,
                                    lineHeight = 20.sp
                                ),
                                cursorBrush = SolidColor(LinearAccent),
                                maxLines = 5,
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(focusRequester)
                                    .onFocusChanged { state ->
                                        if (state.isFocused && isSimPanelOpen) {
                                            isSimPanelOpen = false
                                        }
                                    }
                                    .clickable(
                                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        if (isSimPanelOpen) {
                                            isSimPanelOpen = false
                                            keyboardController?.show()
                                        }
                                    }
                                    .padding(vertical = 10.dp),
                                decorationBox = { innerTextField ->
                                    if (inputText.isEmpty()) {
                                        Text(
                                            text = "Message",
                                            color = TextTertiary,
                                            fontSize = 15.sp
                                        )
                                    }
                                    innerTextField()
                                }
                            )

                            // SIM Selector Button (replaces attachment icon)
                            val simNum = selectedSim?.displayNumber ?: 1
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (isSimPanelOpen) LinearAccent.copy(alpha = 0.15f) else Color.Transparent)
                                    .clickable {
                                        if (isSimPanelOpen) {
                                            isSimPanelOpen = false
                                            coroutineScope.launch {
                                                focusRequester.requestFocus()
                                                keyboardController?.show()
                                            }
                                        } else {
                                            keyboardController?.hide()
                                            isSimPanelOpen = true
                                        }
                                    }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            ) {
                                SimCardIcon(
                                    simNumber = simNum,
                                    accentColor = if (availableSims.size > 1) LinearAccent else TextTertiary,
                                    textColor = TextPrimary
                                )
                                if (availableSims.size > 1) {
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "SIM $simNum",
                                        color = if (isSimPanelOpen) LinearAccent else TextSecondary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        // 2. WhatsApp-Style Circular Send Button
                        val canSend = inputText.isNotBlank() && !isSending
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (canSend) LinearAccent else ObsidianCard)
                                .border(1.dp, if (canSend) LinearAccent else ObsidianBorder, CircleShape)
                                .clickable(enabled = canSend) {
                                    if (isSimPanelOpen) isSimPanelOpen = false
                                    viewModel.sendMessage()
                                }
                        ) {
                            if (isSending) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = PureBlack,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Send",
                                    tint = if (canSend) PureBlack else TextTertiary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // 3. SIM selector in keyboard space
                    AnimatedVisibility(
                        visible = isSimPanelOpen,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        SimKeyboardSpacePanel(
                            availableSims = availableSims,
                            selectedSim = selectedSim,
                            panelHeight = keyboardHeightDp,
                            onSimSelected = { sim ->
                                viewModel.onSimSelected(sim)
                                isSimPanelOpen = false
                                coroutineScope.launch {
                                    kotlinx.coroutines.delay(100)
                                    focusRequester.requestFocus()
                                    keyboardController?.show()
                                }
                            },
                            onClose = {
                                isSimPanelOpen = false
                                coroutineScope.launch {
                                    focusRequester.requestFocus()
                                    keyboardController?.show()
                                }
                            }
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
                // Clicking outside the SIM selector or action menu closes them
                if (isSimPanelOpen) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                indication = null
                            ) {
                                isSimPanelOpen = false
                            }
                    )
                }

                if (messages.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "No message history",
                            color = TextSecondary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Send a text below to start the conversation",
                            color = TextTertiary,
                            fontSize = 12.sp
                        )
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = null
                        ) {
                            if (isSimPanelOpen) isSimPanelOpen = false
                            if (activeMessageForToolbar != null) {
                                customToolbar.hide()
                                activeMessageForToolbar = null
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    itemsIndexed(
                        items = messages,
                        key = { index, message -> "${message.id}_$index" }
                    ) { _, message ->
                        MessageBubble(
                            message = message,
                            onMessageClick = {
                                if (isSimPanelOpen) isSimPanelOpen = false
                                if (activeMessageForToolbar != null) {
                                    customToolbar.hide()
                                    activeMessageForToolbar = null
                                }
                            },
                            onMessageLongClick = { msg ->
                                if (isSimPanelOpen) isSimPanelOpen = false
                                activeMessageForToolbar = msg
                            },
                            onUrlClick = { url ->
                                activeUrlPrompt = url
                            },
                            onNumberClick = { number ->
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Number", number))
                                Toast.makeText(context, "$number copied to clipboard", Toast.LENGTH_SHORT).show()
                            },
                            onEmailClick = { email ->
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Email", email))
                                Toast.makeText(context, "$email copied to clipboard", Toast.LENGTH_SHORT).show()
                            }
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }

                // Floating vertical action menu when user selects text or long presses a message
                val isToolbarVisible = selectionRect != null || activeMessageForToolbar != null
                if (isToolbarVisible) {
                    // Full-screen transparent dismiss scrim on outside click
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                indication = null
                            ) {
                                customToolbar.hide()
                                activeMessageForToolbar = null
                            }
                    )

                    // Vertical, shortened menu card centered with generous side margins (never touching screen edges)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 16.dp, start = 28.dp, end = 28.dp),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ObsidianCard,
                            border = BorderStroke(1.dp, LinearAccent.copy(alpha = 0.85f)),
                            shadowElevation = 12.dp,
                            modifier = Modifier
                                .widthIn(min = 200.dp, max = 240.dp)
                                .clickable(
                                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                    indication = null
                                ) { /* prevent click-through to background */ }
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 4.dp)
                            ) {
                                // Header with Close button
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 4.dp)
                                ) {
                                    Text(
                                        text = "MESSAGE ACTIONS",
                                        color = TextTertiary,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp
                                    )
                                    IconButton(
                                        onClick = {
                                            customToolbar.hide()
                                            activeMessageForToolbar = null
                                        },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Close",
                                            tint = TextTertiary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }

                                HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.6f), thickness = 0.5.dp)

                                // 1. Copy message
                                VerticalMenuItem(
                                    icon = Icons.Default.ContentCopy,
                                    title = "Copy message",
                                    tint = TextPrimary,
                                    onClick = {
                                        val body = activeMessageForToolbar?.body
                                        if (!body.isNullOrBlank()) {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            clipboard.setPrimaryClip(ClipData.newPlainText("SMS Message", body))
                                            Toast.makeText(context, "Message copied to clipboard", Toast.LENGTH_SHORT).show()
                                        } else {
                                            onCopyAction?.invoke()
                                            Toast.makeText(context, "Message copied to clipboard", Toast.LENGTH_SHORT).show()
                                        }
                                        customToolbar.hide()
                                        activeMessageForToolbar = null
                                    }
                                )

                                HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.35f), thickness = 0.5.dp)

                                // 2. Copy selected text
                                VerticalMenuItem(
                                    icon = Icons.Default.ContentCopy,
                                    title = "Copy selected text",
                                    tint = TextPrimary,
                                    onClick = {
                                        if (onCopyAction != null) {
                                            onCopyAction?.invoke()
                                            Toast.makeText(context, "Selected text copied", Toast.LENGTH_SHORT).show()
                                        } else {
                                            val body = activeMessageForToolbar?.body ?: ""
                                            if (body.isNotBlank()) {
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                clipboard.setPrimaryClip(ClipData.newPlainText("SMS Message", body))
                                                Toast.makeText(context, "Message copied to clipboard", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                        customToolbar.hide()
                                        activeMessageForToolbar = null
                                    }
                                )

                                HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.35f), thickness = 0.5.dp)

                                // 3. Select all
                                VerticalMenuItem(
                                    icon = Icons.Default.SelectAll,
                                    title = "Select all",
                                    tint = TextPrimary,
                                    onClick = {
                                        onSelectAllAction?.invoke()
                                    }
                                )

                                HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.35f), thickness = 0.5.dp)

                                // 4. Silence phrase
                                VerticalMenuItem(
                                    icon = Icons.Default.NotificationsOff,
                                    title = "Silence phrase",
                                    tint = LinearAccent,
                                    isAccent = true,
                                    onClick = {
                                        val selectedText = if (onCopyAction != null) {
                                            onCopyAction?.invoke()
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            val clip = clipboard.primaryClip
                                            if (clip != null && clip.itemCount > 0) clip.getItemAt(0).text?.toString() ?: "" else ""
                                        } else ""
                                        val phraseToSilence = if (selectedText.isNotBlank()) selectedText else (activeMessageForToolbar?.body ?: "")
                                        customToolbar.hide()
                                        activeMessageForToolbar = null
                                        if (phraseToSilence.isNotBlank()) {
                                            silencePhraseText = phraseToSilence
                                            coroutineScope.launch {
                                                defaultRuleNameForDialog = viewModel.getNextRuleName()
                                                showSilenceDialog = true
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Quick Silence Phrase Dialog
            if (showSilenceDialog) {
                QuickSilencePhraseDialog(
                    initialPhrase = silencePhraseText,
                    initialRuleName = defaultRuleNameForDialog,
                    onDismiss = { showSilenceDialog = false },
                    onSave = { ruleName, phrase ->
                        viewModel.addSilentPhrase(phrase, ruleName) {
                            Toast.makeText(
                                context,
                                "Silent rule added for: \"$phrase\"",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        showSilenceDialog = false
                    }
                )
            }

            if (showChangeCategoryDialog) {
                CategorySelectionDialog(
                    categories = allCategories,
                    currentCategoryId = currentCategory,
                    senderLabel = address,
                    onDismiss = { showChangeCategoryDialog = false },
                    onSelectCategory = { catId ->
                        viewModel.setCategory(catId)
                        showChangeCategoryDialog = false
                    },
                    onCreateNewCategory = {
                        showChangeCategoryDialog = false
                        showCreateCategoryDialog = true
                    },
                    onDeleteCategory = { catId ->
                        viewModel.deleteCategory(catId)
                    }
                )
            }

            if (showCreateCategoryDialog) {
                CreateCategoryDialog(
                    onDismiss = { showCreateCategoryDialog = false },
                    onCreate = { name, emoji ->
                        viewModel.createCategory(name, emoji)
                        showCreateCategoryDialog = false
                    }
                )
            }

            // Clicked URL Action Dialog (Copy URL / Visit URL)
            activeUrlPrompt?.let { url ->
                UrlActionDialog(
                    url = url,
                    onDismiss = { activeUrlPrompt = null },
                    onCopy = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("URL", url))
                        Toast.makeText(context, "URL copied", Toast.LENGTH_SHORT).show()
                        activeUrlPrompt = null
                    },
                    onVisit = {
                        val webUrl = if (!url.startsWith("http://", ignoreCase = true) && !url.startsWith("https://", ignoreCase = true)) {
                            "https://$url"
                        } else url
                        try {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(webUrl)).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            Toast.makeText(context, "Unable to open link", Toast.LENGTH_SHORT).show()
                        }
                        activeUrlPrompt = null
                    }
                )
            }
        }
    }
}

fun Modifier.bubbleBorder(
    width: Dp,
    color: Color,
    shape: Shape,
    isDotted: Boolean = false
): Modifier = this.drawWithCache {
    val outline = shape.createOutline(size, layoutDirection, this)
    val strokeWidthPx = width.toPx()
    val stroke = Stroke(
        width = strokeWidthPx,
        pathEffect = if (isDotted) PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f) else null
    )
    val path = Path().apply {
        when (outline) {
            is Outline.Rectangle -> addRect(outline.rect)
            is Outline.Rounded -> addRoundRect(outline.roundRect)
            is Outline.Generic -> addPath(outline.path)
        }
    }
    onDrawWithContent {
        drawContent()
        drawPath(path, color, style = stroke)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageBubble(
    message: SmsMessageEntity,
    onMessageClick: () -> Unit,
    onMessageLongClick: (SmsMessageEntity) -> Unit,
    onUrlClick: (String) -> Unit,
    onNumberClick: (String) -> Unit,
    onEmailClick: (String) -> Unit
) {
    val context = LocalContext.current
    val isSent = message.isSent

    val bubbleShape = RoundedCornerShape(
        topStart = 12.dp,
        topEnd = 12.dp,
        bottomStart = if (isSent) 12.dp else 2.dp,
        bottomEnd = if (isSent) 2.dp else 12.dp
    )

    val isDotted = isSent && message.status == MessageStatus.PENDING
    val borderColor = when {
        !isSent -> ObsidianBorder
        message.status == MessageStatus.DELIVERED -> Color(0xFF34D399)
        message.status == MessageStatus.PENDING -> Color(0xFF71717A)
        message.status == MessageStatus.FAILED -> DangerRed
        else -> ObsidianBorder
    }

    val borderWidth = if (isSent && message.status == MessageStatus.DELIVERED) 1.2.dp else 1.dp

    Column(
        horizontalAlignment = if (isSent) Alignment.End else Alignment.Start,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 290.dp)
                .clip(bubbleShape)
                .background(if (isSent) ObsidianCard else ObsidianSurface)
                .bubbleBorder(
                    width = borderWidth,
                    color = borderColor,
                    shape = bubbleShape,
                    isDotted = isDotted
                )
                .combinedClickable(
                    onClick = onMessageClick,
                    onLongClick = {
                        onMessageLongClick(message)
                    }
                )
                .padding(start = 12.dp, top = 9.dp, end = 12.dp, bottom = 6.dp)
        ) {
            Column {
                LinkifiedMessageBody(
                    text = message.body,
                    color = TextPrimary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    linkColor = Color(0xFFA5B4FC),
                    onUrlClick = onUrlClick,
                    onNumberClick = onNumberClick,
                    onEmailClick = onEmailClick
                )

                // Inline OTP pill if extracted
                if (!message.extractedOtp.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(OtpBadgeBg)
                            .border(1.dp, OtpBadgeBorder, RoundedCornerShape(6.dp))
                            .clickable {
                                val clipboard =
                                    context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(
                                    ClipData.newPlainText("OTP", message.extractedOtp)
                                )
                                Toast.makeText(
                                    context,
                                    "OTP ${message.extractedOtp} copied",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copy OTP",
                            tint = OtpBadgeText,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "OTP: ${message.extractedOtp}",
                            color = OtpBadgeText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Metadata inside the bubble at bottom-right
                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isSent && message.status == MessageStatus.FAILED) {
                        Text(
                            text = "Failed • ",
                            color = DangerRed,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Text(
                        text = formatTimestamp(message.date),
                        color = TextTertiary,
                        fontSize = 9.5.sp
                    )
                }
            }
        }
    }
}

@Composable
fun QuickSilencePhraseDialog(
    initialPhrase: String,
    initialRuleName: String,
    onDismiss: () -> Unit,
    onSave: (ruleName: String, phrase: String) -> Unit
) {
    var ruleName by remember { mutableStateOf(initialRuleName) }
    var phrase by remember { mutableStateOf(initialPhrase) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.NotificationsOff,
                    contentDescription = null,
                    tint = LinearAccent,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Add to Silent Rules",
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column {
                Text(
                    text = "If a message contains this word or sentence (case-insensitive), future notifications will be silenced and the message will be archived.",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "RULE NAME",
                    color = TextTertiary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.5.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                TextField(
                    value = ruleName,
                    onValueChange = { ruleName = it },
                    placeholder = { Text("Rule name (optional)", color = TextTertiary) },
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

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "WORD OR SENTENCE TO SILENCE",
                    color = TextTertiary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.5.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                TextField(
                    value = phrase,
                    onValueChange = { phrase = it },
                    placeholder = { Text("Word or sentence", color = TextTertiary) },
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
                    if (phrase.isNotBlank()) {
                        onSave(ruleName, phrase)
                    }
                },
                enabled = phrase.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LinearAccent,
                    contentColor = PureBlack
                )
            ) {
                Text("Save Silent Rule", fontWeight = FontWeight.Bold)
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
fun SimKeyboardSpacePanel(
    availableSims: List<SimCardInfo>,
    selectedSim: SimCardInfo?,
    panelHeight: Dp,
    onSimSelected: (SimCardInfo) -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(panelHeight)
            .background(ObsidianSurface)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        HorizontalDivider(color = ObsidianBorder, thickness = 1.dp)
        Spacer(modifier = Modifier.height(10.dp))

        // Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "SELECT SIM FOR SMS",
                color = TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                modifier = Modifier.weight(1f)
            )

            IconButton(
                onClick = onClose,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close",
                    tint = TextTertiary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Sim Options
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            availableSims.forEach { sim ->
                val isSelected = selectedSim?.subscriptionId == sim.subscriptionId
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) LinearAccent.copy(alpha = 0.12f) else ObsidianCard)
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) LinearAccent else ObsidianBorder,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { onSimSelected(sim) }
                        .padding(vertical = 16.dp, horizontal = 10.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) LinearAccent.copy(alpha = 0.2f) else ObsidianSurface)
                            .border(
                                1.dp,
                                if (isSelected) LinearAccent else ObsidianBorder,
                                CircleShape
                            )
                    ) {
                        SimCardIcon(
                            simNumber = sim.displayNumber,
                            accentColor = if (isSelected) LinearAccent else TextSecondary,
                            textColor = TextPrimary
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "SIM ${sim.displayNumber}",
                        color = if (isSelected) LinearAccent else TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )

                    if (sim.displayName.isNotBlank()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = sim.displayName,
                            color = TextSecondary,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (isSelected) {
                        Text(
                            text = "ACTIVE",
                            color = LinearAccent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(LinearAccent.copy(alpha = 0.18f))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    } else {
                        Text(
                            text = "TAP TO USE",
                            color = TextTertiary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.5.sp,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VerticalMenuItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    tint: Color,
    isAccent: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = title,
            color = tint,
            fontSize = 12.5.sp,
            fontWeight = if (isAccent) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

