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
import androidx.compose.foundation.gestures.scrollBy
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
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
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
import androidx.compose.ui.graphics.asImageBitmap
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
import com.linearsms.ui.theme.OutgoingBubbleBg
import com.linearsms.ui.theme.OutgoingBubbleBorder
import com.linearsms.ui.theme.PureBlack
import com.linearsms.ui.theme.TextPrimary
import com.linearsms.ui.theme.TextSecondary
import com.linearsms.ui.theme.TextTertiary
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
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
    val density = LocalDensity.current
    val imeBottom = WindowInsets.ime.getBottom(density)
    val listState = rememberLazyListState()
    var showMenu by remember { mutableStateOf(false) }
    var showContactHeaderMenu by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    var activeMessageForToolbar by remember { mutableStateOf<SmsMessageEntity?>(null) }
    var selectionResetKey by remember { mutableIntStateOf(0) }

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

    val dismissActionMenu = {
        selectionResetKey++
        customToolbar.hide()
        activeMessageForToolbar = null
        selectionRect = null
        onCopyAction = null
        onSelectAllAction = null
    }

    var activeUrlPrompt by remember { mutableStateOf<String?>(null) }

    val isToolbarVisible = selectionRect != null || activeMessageForToolbar != null
    BackHandler(enabled = isToolbarVisible || activeUrlPrompt != null) {
        if (activeUrlPrompt != null) {
            activeUrlPrompt = null
        } else {
            dismissActionMenu()
        }
    }

    // Silence Phrase Dialog states
    var showSilenceDialog by remember { mutableStateOf(false) }
    var silencePhraseText by remember { mutableStateOf("") }
    var defaultRuleNameForDialog by remember { mutableStateOf("") }

    val listItems = remember(messages) { buildConversationListItems(messages) }
    val currentListItems by rememberUpdatedState(listItems)
    val currentImeBottom by rememberUpdatedState(imeBottom)
    var hasPerformedInitialScroll by remember { mutableStateOf(false) }
    var previousMessageCount by remember { mutableIntStateOf(0) }
    var isPinnedToBottom by remember { mutableStateOf(true) }

    // Track whether the user manually scrolled away from the bottom
    LaunchedEffect(listState) {
        snapshotFlow {
            Triple(
                listState.isScrollInProgress,
                listState.canScrollForward,
                listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            )
        }.collect { (scrolling, canScrollForward, lastVisible) ->
            if (scrolling && currentListItems.isNotEmpty()) {
                isPinnedToBottom = !canScrollForward || lastVisible >= (currentListItems.lastIndex - 1)
            }
        }
    }

    // Initial jump to latest message once data loads, then open keyboard; animate on new messages
    LaunchedEffect(listItems.size) {
        if (listItems.isNotEmpty() && !hasPerformedInitialScroll) {
            isPinnedToBottom = true
            listState.scrollToItem(listItems.lastIndex)
            hasPerformedInitialScroll = true
            previousMessageCount = messages.size
            kotlinx.coroutines.delay(140)
            focusRequester.requestFocus()
            keyboardController?.show()
        } else if (messages.size > previousMessageCount && listItems.isNotEmpty()) {
            previousMessageCount = messages.size
            isPinnedToBottom = true
            listState.animateScrollToItem(listItems.lastIndex)
        } else {
            previousMessageCount = messages.size
        }
    }

    // Compensate scroll 1:1 AFTER LazyColumn viewport actually shrinks as keyboard opens
    LaunchedEffect(listState) {
        var prevHeight = 0
        snapshotFlow { listState.layoutInfo.viewportSize.height }
            .collect { currentHeight ->
                val items = currentListItems
                if (prevHeight > 0 && currentHeight in 1 until prevHeight && items.isNotEmpty() && isPinnedToBottom) {
                    val shrinkDelta = (prevHeight - currentHeight).toFloat()
                    val consumed = listState.scrollBy(shrinkDelta)
                    if (consumed < shrinkDelta * 0.5f && listState.canScrollForward) {
                        listState.scrollToItem(items.lastIndex)
                    }
                }
                prevHeight = currentHeight
            }
    }

    // Final smooth settle once IME animation finishes opening
    LaunchedEffect(imeBottom) {
        if (imeBottom > 0 && isPinnedToBottom && currentListItems.isNotEmpty()) {
            kotlinx.coroutines.delay(60)
            if (currentImeBottom > 0 && isPinnedToBottom && listState.canScrollForward && currentListItems.isNotEmpty()) {
                listState.animateScrollToItem(currentListItems.lastIndex)
            }
        }
    }

    Scaffold(
        containerColor = PureBlack,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                val effectiveAddress = remember(address, messages) {
                    if (address.isNotBlank() && !address.equals("unknown", ignoreCase = true)) {
                        address
                    } else {
                        messages.firstOrNull { it.address.isNotBlank() && !it.address.equals("unknown", ignoreCase = true) }?.address ?: address
                    }
                }
                val contactDetails = remember(effectiveAddress) {
                    com.linearsms.data.telephony.ContactHelper.getContactDetails(context, effectiveAddress)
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
                val contactName = (messages.firstOrNull()?.contactName
                    ?: contactDetails.name
                    ?: com.linearsms.data.telephony.ContactHelper.getContactName(context, effectiveAddress))
                    ?.takeIf { it.isNotBlank() && !it.equals(effectiveAddress, ignoreCase = true) }
                val isSavedContact = !contactName.isNullOrBlank() && !contactDetails.lookupUri.isNullOrBlank()
                val openSavedContact: () -> Unit = {
                    runCatching {
                        val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(contactDetails.lookupUri))
                        context.startActivity(viewIntent)
                    }.onFailure {
                        Toast.makeText(context, "Unable to open Contacts app", Toast.LENGTH_SHORT).show()
                    }
                }

                Column {
                    TopAppBar(
                        title = {
                            Box {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .combinedClickable(
                                            onClick = {},
                                            onLongClick = { showContactHeaderMenu = true }
                                        )
                                        .padding(vertical = 4.dp, horizontal = 2.dp)
                                ) {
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
                                                contentDescription = contactName ?: effectiveAddress,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize().clip(CircleShape)
                                            )
                                        } else {
                                            val initial = getSenderInitial(contactName, effectiveAddress)
                                            Text(
                                                text = initial,
                                                color = TextPrimary,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = contactName ?: effectiveAddress,
                                            color = TextPrimary,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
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
                                }

                                DropdownMenu(
                                    expanded = showContactHeaderMenu,
                                    onDismissRequest = { showContactHeaderMenu = false },
                                    modifier = Modifier
                                        .background(ObsidianCard)
                                        .border(1.dp, ObsidianBorder, RoundedCornerShape(8.dp))
                                ) {
                                    if (!contactName.isNullOrBlank()) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = "Copy Name",
                                                    color = TextPrimary,
                                                    fontSize = 14.sp
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.ContentCopy,
                                                    contentDescription = null,
                                                    tint = LinearAccent,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            },
                                            onClick = {
                                                showContactHeaderMenu = false
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                clipboard.setPrimaryClip(ClipData.newPlainText("Contact Name", contactName))
                                                Toast.makeText(context, "Name copied", Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                    }

                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = if (!contactName.isNullOrBlank()) "Copy Phone Number" else "Copy Number",
                                                color = TextPrimary,
                                                fontSize = 14.sp
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Phone,
                                                contentDescription = null,
                                                tint = LinearAccent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        onClick = {
                                            showContactHeaderMenu = false
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            clipboard.setPrimaryClip(ClipData.newPlainText("Phone Number", effectiveAddress))
                                            Toast.makeText(context, "Number copied", Toast.LENGTH_SHORT).show()
                                        }
                                    )

                                    if (isSavedContact) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = "View Contact",
                                                    color = TextPrimary,
                                                    fontSize = 14.sp
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.Person,
                                                    contentDescription = null,
                                                    tint = LinearAccent,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            },
                                            onClick = {
                                                showContactHeaderMenu = false
                                                openSavedContact()
                                            }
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

                                    if (isSavedContact) {
                                        DropdownMenuItem(
                                            text = { Text("View contact", color = TextPrimary, fontSize = 14.sp) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.Person,
                                                    contentDescription = null,
                                                    tint = LinearAccent,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            },
                                            onClick = {
                                                showMenu = false
                                                openSavedContact()
                                            }
                                        )
                                    }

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
                                    .onFocusChanged { focusState ->
                                        if (focusState.isFocused && currentListItems.isNotEmpty()) {
                                            isPinnedToBottom = true
                                        }
                                    }
                                    .padding(vertical = 10.dp),
                                decorationBox = { innerTextField ->
                                    if (inputText.isEmpty()) {
                                        Text(
                                            text = "Type SMS",
                                            color = TextTertiary,
                                            fontSize = 15.sp
                                        )
                                    }
                                    innerTextField()
                                }
                            )

                            // SIM Selector Chip - Click to instantly toggle SIM 1 <-> SIM 2 without closing keyboard
                            val simNum = selectedSim?.displayNumber ?: 1
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(LinearAccent.copy(alpha = 0.15f))
                                    .border(1.dp, LinearAccent.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                    .clickable {
                                        if (availableSims.size > 1) {
                                            val currentIndex = availableSims.indexOfFirst { it.subscriptionId == selectedSim?.subscriptionId }
                                            val nextIndex = if (currentIndex >= 0) (currentIndex + 1) % availableSims.size else 0
                                            val nextSim = availableSims[nextIndex]
                                            viewModel.onSimSelected(nextSim)
                                        }
                                        coroutineScope.launch {
                                            focusRequester.requestFocus()
                                            keyboardController?.show()
                                        }
                                    }
                            ) {
                                SimCardIcon(
                                    simNumber = simNum,
                                    accentColor = LinearAccent,
                                    textColor = TextPrimary
                                )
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
                }
            }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                CompositionLocalProvider(LocalTextToolbar provides customToolbar) {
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
                            if (isToolbarVisible) {
                                dismissActionMenu()
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    itemsIndexed(
                        items = listItems,
                        key = { index, item ->
                            when (item) {
                                is ConversationListItem.DateHeader -> item.key
                                is ConversationListItem.Message -> "${item.entity.id}_$index"
                            }
                        }
                    ) { _, item ->
                        when (item) {
                            is ConversationListItem.DateHeader -> {
                                ConversationDateSeparator(label = item.label)
                            }
                            is ConversationListItem.Message -> {
                                MessageBubble(
                                    message = item.entity,
                                    resetKey = selectionResetKey,
                                    onMessageClick = {
                                        if (isToolbarVisible) {
                                            dismissActionMenu()
                                        }
                                    },
                                    onMessageLongClick = { msg ->
                                        activeMessageForToolbar = msg
                                    },
                                    onRetryMessage = { msg ->
                                        viewModel.retryMessage(msg)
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
                    }
                }
            }

            // Floating vertical action menu when user selects text or long presses a message
                if (isToolbarVisible) {
                    // Full-screen transparent dismiss scrim on outside click
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                indication = null
                            ) {
                                dismissActionMenu()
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
                                .widthIn(min = 190.dp, max = 230.dp)
                                .clickable(
                                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                    indication = null
                                ) { /* prevent click-through to background */ }
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 4.dp)
                            ) {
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
                                        dismissActionMenu()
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
                                        dismissActionMenu()
                                    }
                                )

                                HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.35f), thickness = 0.5.dp)

                                // 3. Select message
                                VerticalMenuItem(
                                    icon = Icons.Default.SelectAll,
                                    title = "Select message",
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
                                        dismissActionMenu()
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageBubble(
    message: SmsMessageEntity,
    resetKey: Int,
    onMessageClick: () -> Unit,
    onMessageLongClick: (SmsMessageEntity) -> Unit,
    onRetryMessage: (SmsMessageEntity) -> Unit,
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
                .background(if (isSent) OutgoingBubbleBg else ObsidianSurface)
                .border(1.dp, if (isSent) OutgoingBubbleBorder else ObsidianBorder, bubbleShape)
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
                    resetKey = resetKey,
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(DangerRed.copy(alpha = 0.15f))
                                .clickable { onRetryMessage(message) }
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Retry",
                                tint = DangerRed,
                                modifier = Modifier.size(10.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Retry",
                                color = DangerRed,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }

                    Text(
                        text = formatTimestamp(message.date),
                        color = TextTertiary,
                        fontSize = 9.5.sp
                    )

                    if (isSent) {
                        Spacer(modifier = Modifier.width(4.dp))
                        DeliveryStatusTicks(
                            status = message.status,
                            modifier = Modifier.padding(bottom = 0.5.dp)
                        )
                    }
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

private sealed interface ConversationListItem {
    data class DateHeader(val key: String, val label: String) : ConversationListItem
    data class Message(val entity: SmsMessageEntity) : ConversationListItem
}

private fun buildConversationListItems(messages: List<SmsMessageEntity>): List<ConversationListItem> {
    if (messages.isEmpty()) return emptyList()
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val result = ArrayList<ConversationListItem>(messages.size + 8)
    var lastDate: LocalDate? = null

    for (msg in messages) {
        val msgDate = Instant.ofEpochMilli(msg.date).atZone(zone).toLocalDate()
        if (msgDate != lastDate) {
            lastDate = msgDate
            result.add(
                ConversationListItem.DateHeader(
                    key = "date_header_$msgDate",
                    label = formatConversationDateHeader(msgDate, today)
                )
            )
        }
        result.add(ConversationListItem.Message(msg))
    }
    return result
}

private fun formatConversationDateHeader(date: LocalDate, today: LocalDate): String {
    val daysBetween = ChronoUnit.DAYS.between(date, today)
    return when {
        daysBetween == 0L -> "Today"
        daysBetween == 1L -> "Yesterday"
        daysBetween in 2L..6L -> date.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, Locale.getDefault())
        else -> {
            val dayOrdinal = dayWithOrdinal(date.dayOfMonth)
            val monthName = date.month.getDisplayName(java.time.format.TextStyle.FULL, Locale.getDefault())
            "$dayOrdinal $monthName ${date.year}"
        }
    }
}

private fun dayWithOrdinal(day: Int): String {
    if (day in 11..13) return "${day}th"
    return when (day % 10) {
        1 -> "${day}st"
        2 -> "${day}nd"
        3 -> "${day}rd"
        else -> "${day}th"
    }
}

@Composable
private fun ConversationDateSeparator(label: String) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(ObsidianCard)
                .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Text(
                text = label,
                color = TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

