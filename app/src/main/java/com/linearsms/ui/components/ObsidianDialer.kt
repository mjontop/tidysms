package com.linearsms.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.linearsms.ui.theme.LinearAccent
import com.linearsms.ui.theme.ObsidianBorder
import com.linearsms.ui.theme.ObsidianBorderSubtle
import com.linearsms.ui.theme.ObsidianCard
import com.linearsms.ui.theme.ObsidianSurface
import com.linearsms.ui.theme.PureBlack
import com.linearsms.ui.theme.TextPrimary
import com.linearsms.ui.theme.TextSecondary
import com.linearsms.ui.theme.TextTertiary

data class DialpadKeyData(
    val digit: String,
    val letters: String,
    val longPressDigit: String? = null
)

private val DIALPAD_ROWS = listOf(
    listOf(
        DialpadKeyData("1", ""),
        DialpadKeyData("2", "ABC"),
        DialpadKeyData("3", "DEF")
    ),
    listOf(
        DialpadKeyData("4", "GHI"),
        DialpadKeyData("5", "JKL"),
        DialpadKeyData("6", "MNO")
    ),
    listOf(
        DialpadKeyData("7", "PQRS"),
        DialpadKeyData("8", "TUV"),
        DialpadKeyData("9", "WXYZ")
    ),
    listOf(
        DialpadKeyData("*", ""),
        DialpadKeyData("0", "+", longPressDigit = "+"),
        DialpadKeyData("#", "")
    )
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ObsidianDialer(
    phoneNumber: String,
    onPhoneNumberChange: (String) -> Unit,
    onSubmitNumber: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp)
    ) {
        // Display Area: formatted number display with editable field & backspace
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .background(ObsidianSurface, RoundedCornerShape(12.dp))
                .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 16.dp)
        ) {
            BasicTextField(
                value = phoneNumber,
                onValueChange = onPhoneNumberChange,
                textStyle = TextStyle(
                    color = TextPrimary,
                    fontSize = if (phoneNumber.length > 14) 22.sp else 28.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace,
                    textAlign = TextAlign.Center
                ),
                singleLine = true,
                cursorBrush = SolidColor(LinearAccent),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Send
                ),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (phoneNumber.isNotBlank()) {
                            onSubmitNumber(phoneNumber)
                        }
                    }
                ),
                decorationBox = { innerTextField ->
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (phoneNumber.isEmpty()) {
                            Text(
                                text = "Enter phone number",
                                color = TextTertiary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Normal
                            )
                        }
                        innerTextField()
                    }
                },
                modifier = Modifier.weight(1f)
            )

            if (phoneNumber.isNotEmpty()) {
                Surface(
                    color = ObsidianCard,
                    shape = CircleShape,
                    border = androidx.compose.foundation.BorderStroke(1.dp, ObsidianBorderSubtle),
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .combinedClickable(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (phoneNumber.isNotEmpty()) {
                                    onPhoneNumberChange(phoneNumber.dropLast(1))
                                }
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onPhoneNumberChange("")
                            }
                        )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                            contentDescription = "Backspace",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.width(38.dp))
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Dialpad Grid (3 x 4)
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            for (row in DIALPAD_ROWS) {
                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    for (key in row) {
                        DialpadKey(
                            data = key,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onPhoneNumberChange(phoneNumber + key.digit)
                            },
                            onLongClick = {
                                if (key.longPressDigit != null) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onPhoneNumberChange(phoneNumber + key.longPressDigit)
                                }
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Primary Action: Start Conversation
        Button(
            onClick = {
                if (phoneNumber.isNotBlank()) {
                    onSubmitNumber(phoneNumber)
                }
            },
            enabled = phoneNumber.isNotBlank(),
            colors = ButtonDefaults.buttonColors(
                containerColor = LinearAccent,
                contentColor = PureBlack,
                disabledContainerColor = ObsidianCard,
                disabledContentColor = TextTertiary
            ),
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .height(52.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Send,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = if (phoneNumber.isNotBlank()) "Message $phoneNumber" else "Message number",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DialpadKey(
    data: DialpadKeyData,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ObsidianCard,
        shape = CircleShape,
        border = androidx.compose.foundation.BorderStroke(1.dp, ObsidianBorderSubtle),
        modifier = modifier
            .size(68.dp)
            .clip(CircleShape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(2.dp)
        ) {
            Text(
                text = data.digit,
                color = TextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 26.sp
            )
            if (data.letters.isNotEmpty()) {
                Text(
                    text = data.letters,
                    color = TextTertiary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.sp
                )
            } else {
                Spacer(modifier = Modifier.height(11.dp))
            }
        }
    }
}
