package com.linearsms.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.linearsms.data.telephony.SimCardInfo
import com.linearsms.ui.theme.LinearAccent
import com.linearsms.ui.theme.ObsidianBorder
import com.linearsms.ui.theme.ObsidianCard
import com.linearsms.ui.theme.ObsidianSurface
import com.linearsms.ui.theme.PureBlack
import com.linearsms.ui.theme.TextPrimary
import com.linearsms.ui.theme.TextSecondary
import com.linearsms.ui.theme.TextTertiary

@Composable
fun SimCardIcon(
    simNumber: Int,
    modifier: Modifier = Modifier,
    accentColor: Color = LinearAccent,
    textColor: Color = TextPrimary
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(width = 16.dp, height = 18.dp)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokePx = 1.3.dp.toPx()
            val w = size.width
            val h = size.height
            val notch = 4.dp.toPx()
            val corner = 1.5.dp.toPx()

            // Chamfered SIM card shape with top-right cut
            val simPath = Path().apply {
                moveTo(corner, 0f)
                lineTo(w - notch, 0f)
                lineTo(w, notch)
                lineTo(w, h - corner)
                lineTo(w - corner, h)
                lineTo(corner, h)
                lineTo(0f, h - corner)
                lineTo(0f, corner)
                close()
            }

            drawPath(
                path = simPath,
                color = accentColor,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }

        Text(
            text = "$simNumber",
            color = textColor,
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold,
            style = TextStyle(
                platformStyle = PlatformTextStyle(
                    includeFontPadding = false
                )
            )
        )
    }
}

@Composable
fun SimSelectorChip(
    selectedSim: SimCardInfo?,
    availableSims: List<SimCardInfo>,
    onSimSelected: (SimCardInfo, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var showDialog by remember { mutableStateOf(false) }
    val isMultiSim = availableSims.size > 1
    val simNumber = selectedSim?.displayNumber ?: 1

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(ObsidianCard)
            .border(1.dp, ObsidianBorder, RoundedCornerShape(6.dp))
            .clickable(enabled = isMultiSim) { showDialog = true }
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        SimCardIcon(simNumber = simNumber)

        if (isMultiSim) {
            Spacer(modifier = Modifier.width(2.dp))
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = "Select SIM",
                tint = TextTertiary,
                modifier = Modifier.size(15.dp)
            )
        }
    }

    if (showDialog && isMultiSim) {
        SimSelectionDialog(
            currentSelected = selectedSim ?: availableSims.first(),
            availableSims = availableSims,
            onDismiss = { showDialog = false },
            onConfirm = { sim, remember ->
                onSimSelected(sim, remember)
                showDialog = false
            }
        )
    }
}

@Composable
fun SimSelectionDialog(
    currentSelected: SimCardInfo,
    availableSims: List<SimCardInfo>,
    onDismiss: () -> Unit,
    onConfirm: (SimCardInfo, Boolean) -> Unit
) {
    var selected by remember { mutableStateOf(currentSelected) }
    var rememberChoice by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = {
            Text(
                text = "Choose SIM Card",
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text(
                    text = "Select which SIM card to send messages from:",
                    color = TextSecondary,
                    fontSize = 13.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                availableSims.forEach { sim ->
                    val isChecked = (sim.subscriptionId == selected.subscriptionId)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isChecked) LinearAccent.copy(alpha = 0.12f) else ObsidianCard)
                            .border(1.dp, if (isChecked) LinearAccent else ObsidianBorder, RoundedCornerShape(8.dp))
                            .clickable { selected = sim }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        RadioButton(
                            selected = isChecked,
                            onClick = { selected = sim },
                            colors = RadioButtonDefaults.colors(selectedColor = LinearAccent)
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        SimCardIcon(simNumber = sim.displayNumber)

                        Spacer(modifier = Modifier.width(8.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "SIM ${sim.displayNumber} • ${sim.displayName}",
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (sim.carrierName.isNotBlank() && sim.carrierName != sim.displayName) {
                                Text(
                                    text = sim.carrierName,
                                    color = TextTertiary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { rememberChoice = !rememberChoice }
                        .padding(vertical = 4.dp)
                ) {
                    Checkbox(
                        checked = rememberChoice,
                        onCheckedChange = { rememberChoice = it },
                        colors = CheckboxDefaults.colors(
                            checkedColor = LinearAccent,
                            checkmarkColor = PureBlack
                        )
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Remember for this conversation",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selected, rememberChoice) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = LinearAccent,
                    contentColor = PureBlack
                ),
                shape = RoundedCornerShape(6.dp)
            ) {
                Text("Select", fontWeight = FontWeight.Bold)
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
fun GlobalSimSelectionDialog(
    currentSelectedSubId: Int?,
    availableSims: List<SimCardInfo>,
    onDismiss: () -> Unit,
    onSimSelected: (Int?) -> Unit
) {
    var selectedSubId by remember { mutableStateOf(currentSelectedSubId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = {
            Text(
                text = "Default SIM for SMS",
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text(
                    text = "Choose default SIM card for sending SMS:",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(14.dp))

                // System Default option
                val isSystemDefault = (selectedSubId == null || selectedSubId == -1)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSystemDefault) ObsidianCard else PureBlack)
                        .border(1.dp, if (isSystemDefault) LinearAccent else ObsidianBorder, RoundedCornerShape(8.dp))
                        .clickable { selectedSubId = null }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    RadioButton(
                        selected = isSystemDefault,
                        onClick = { selectedSubId = null },
                        colors = RadioButtonDefaults.colors(selectedColor = LinearAccent)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "System Default (Device settings)",
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                availableSims.forEach { sim ->
                    val isChecked = (sim.subscriptionId == selectedSubId)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isChecked) ObsidianCard else PureBlack)
                            .border(1.dp, if (isChecked) LinearAccent else ObsidianBorder, RoundedCornerShape(8.dp))
                            .clickable { selectedSubId = sim.subscriptionId }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        RadioButton(
                            selected = isChecked,
                            onClick = { selectedSubId = sim.subscriptionId },
                            colors = RadioButtonDefaults.colors(selectedColor = LinearAccent)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        SimCardIcon(simNumber = sim.displayNumber)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "SIM ${sim.displayNumber} • ${sim.displayName}",
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (sim.carrierName.isNotBlank() && sim.carrierName != sim.displayName) {
                                Text(
                                    text = sim.carrierName,
                                    color = TextTertiary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSimSelected(selectedSubId) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = LinearAccent,
                    contentColor = PureBlack
                ),
                shape = RoundedCornerShape(6.dp)
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextTertiary)
            }
        }
    )
}
