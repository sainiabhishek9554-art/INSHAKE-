package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.CyberBlack
import com.example.ui.theme.CyberCardBorder
import com.example.ui.theme.CyberCardSurface
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.CyberTextMuted
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonPurple
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun CreateRoutineReminderDialog(
    onDismiss: () -> Unit,
    onSchedule: (
        title: String,
        message: String,
        triggerTimestamp: Long,
        timeDisplay: String,
        speakWithVoice: Boolean
    ) -> Unit
) {
    // Current time reference
    val initialCalendar = remember {
        Calendar.getInstance().apply {
            // Default to 15 minutes ahead or next hour
            add(Calendar.MINUTE, 15)
        }
    }

    var selectedCalendar by remember { mutableStateOf(initialCalendar) }
    var hour12 by remember {
        val h = initialCalendar.get(Calendar.HOUR)
        mutableIntStateOf(if (h == 0) 12 else h)
    }
    var minute by remember { mutableIntStateOf(initialCalendar.get(Calendar.MINUTE)) }
    var isPm by remember { mutableStateOf(initialCalendar.get(Calendar.AM_PM) == Calendar.PM) }

    var reminderMessage by remember { mutableStateOf("") }
    var reminderTitle by remember { mutableStateOf("Routine Reminder") }
    var speakWithVoice by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val dateFormat = remember { SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault()) }

    val presetMessages = remember {
        listOf(
            "💊 Take daily medicines and water",
            "💧 Drink 500ml warm water & hydrate",
            "🏋️ Morning workout & cardio session",
            "💻 Focus coding & sprint review",
            "📞 Important call with family/team",
            "🌾 Ram Ram morning routine wakeup"
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth(0.94f)
                .clip(RoundedCornerShape(24.dp))
                .border(
                    BorderStroke(
                        1.5.dp,
                        Brush.linearGradient(listOf(NeonAmber, NeonCyan, NeonPurple))
                    ),
                    RoundedCornerShape(24.dp)
                )
                .testTag("create_routine_reminder_dialog"),
            color = CyberDarkSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(NeonAmber.copy(alpha = 0.2f))
                                .border(1.dp, NeonAmber, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.EventNote,
                                contentDescription = null,
                                tint = NeonAmber,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "CREATE ROUTINE REMINDER",
                                color = NeonAmber,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "Auto screen wakeup • Popup alert • Speaker voice",
                                color = CyberTextMuted,
                                fontSize = 10.5.sp
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("close_routine_dialog_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = CyberTextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = CyberCardBorder.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(14.dp))

                // Date Selection Section
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "1. SELECT DATE",
                            color = NeonCyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Date quick pills
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickDateChip(
                            label = "📅 Today",
                            onClick = {
                                val cal = Calendar.getInstance()
                                selectedCalendar = cal
                            }
                        )
                        QuickDateChip(
                            label = "🌅 Tomorrow",
                            onClick = {
                                val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }
                                selectedCalendar = cal
                            }
                        )
                        QuickDateChip(
                            label = "+2 Days",
                            onClick = {
                                val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 2) }
                                selectedCalendar = cal
                            }
                        )
                        QuickDateChip(
                            label = "+1 Week",
                            onClick = {
                                val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 7) }
                                selectedCalendar = cal
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Date Navigator Card
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = CyberCardSurface,
                        border = BorderStroke(1.dp, CyberCardBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    val cal = (selectedCalendar.clone() as Calendar).apply {
                                        add(Calendar.DAY_OF_YEAR, -1)
                                    }
                                    selectedCalendar = cal
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Prev Day", tint = NeonCyan)
                            }

                            Text(
                                text = dateFormat.format(selectedCalendar.time),
                                color = CyberTextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = FontFamily.Monospace
                            )

                            IconButton(
                                onClick = {
                                    val cal = (selectedCalendar.clone() as Calendar).apply {
                                        add(Calendar.DAY_OF_YEAR, 1)
                                    }
                                    selectedCalendar = cal
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Next Day", tint = NeonCyan)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Time Selection Section
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = NeonAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "2. SELECT TIME",
                            color = NeonAmber,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Digital Stepper UI
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Hour Stepper
                        TimeStepperBox(
                            value = String.format("%02d", hour12),
                            label = "HOUR",
                            onIncrement = {
                                hour12 = if (hour12 >= 12) 1 else hour12 + 1
                            },
                            onDecrement = {
                                hour12 = if (hour12 <= 1) 12 else hour12 - 1
                            }
                        )

                        Text(
                            text = ":",
                            color = NeonAmber,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )

                        // Minute Stepper
                        TimeStepperBox(
                            value = String.format("%02d", minute),
                            label = "MIN",
                            onIncrement = {
                                minute = (minute + 5) % 60
                            },
                            onDecrement = {
                                minute = if (minute - 5 < 0) 55 else minute - 5
                            }
                        )

                        Spacer(modifier = Modifier.width(16.dp))

                        // AM / PM Toggle Pill
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                onClick = { isPm = false },
                                shape = RoundedCornerShape(8.dp),
                                color = if (!isPm) NeonCyan else CyberCardSurface,
                                border = BorderStroke(1.dp, if (!isPm) NeonCyan else CyberCardBorder),
                                modifier = Modifier.size(width = 54.dp, height = 34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "AM",
                                        color = if (!isPm) CyberBlack else CyberTextSecondary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }

                            Surface(
                                onClick = { isPm = true },
                                shape = RoundedCornerShape(8.dp),
                                color = if (isPm) NeonAmber else CyberCardSurface,
                                border = BorderStroke(1.dp, if (isPm) NeonAmber else CyberCardBorder),
                                modifier = Modifier.size(width = 54.dp, height = 34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "PM",
                                        color = if (isPm) CyberBlack else CyberTextSecondary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Quick Time Offsets
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickDateChip(
                            label = "+5 Mins",
                            onClick = {
                                val cal = Calendar.getInstance().apply { add(Calendar.MINUTE, 5) }
                                selectedCalendar = cal
                                val h = cal.get(Calendar.HOUR)
                                hour12 = if (h == 0) 12 else h
                                minute = cal.get(Calendar.MINUTE)
                                isPm = cal.get(Calendar.AM_PM) == Calendar.PM
                            }
                        )
                        QuickDateChip(
                            label = "+15 Mins",
                            onClick = {
                                val cal = Calendar.getInstance().apply { add(Calendar.MINUTE, 15) }
                                selectedCalendar = cal
                                val h = cal.get(Calendar.HOUR)
                                hour12 = if (h == 0) 12 else h
                                minute = cal.get(Calendar.MINUTE)
                                isPm = cal.get(Calendar.AM_PM) == Calendar.PM
                            }
                        )
                        QuickDateChip(
                            label = "+30 Mins",
                            onClick = {
                                val cal = Calendar.getInstance().apply { add(Calendar.MINUTE, 30) }
                                selectedCalendar = cal
                                val h = cal.get(Calendar.HOUR)
                                hour12 = if (h == 0) 12 else h
                                minute = cal.get(Calendar.MINUTE)
                                isPm = cal.get(Calendar.AM_PM) == Calendar.PM
                            }
                        )
                        QuickDateChip(
                            label = "Morning 07:00 AM",
                            onClick = {
                                hour12 = 7
                                minute = 0
                                isPm = false
                            }
                        )
                        QuickDateChip(
                            label = "Night 10:00 PM",
                            onClick = {
                                hour12 = 10
                                minute = 0
                                isPm = true
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Reminder Message Input
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.EventNote,
                            contentDescription = null,
                            tint = NeonEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "3. REMINDER MESSAGE",
                            color = NeonEmerald,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = reminderMessage,
                        onValueChange = {
                            reminderMessage = it
                            errorMessage = null
                        },
                        placeholder = {
                            Text(
                                text = "What should AI remind you? (e.g. Dawai leni hai, Gym time, Project standup...)",
                                color = CyberTextMuted,
                                fontSize = 12.5.sp
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("routine_message_input"),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = CyberCardBorder,
                            focusedTextColor = CyberTextPrimary,
                            unfocusedTextColor = CyberTextPrimary,
                            focusedContainerColor = CyberCardSurface,
                            unfocusedContainerColor = CyberCardSurface
                        ),
                        maxLines = 3
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Preset Quick Chips
                    Text(
                        text = "Quick Presets:",
                        color = CyberTextMuted,
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presetMessages.forEach { preset ->
                            Surface(
                                onClick = {
                                    reminderMessage = preset
                                    reminderTitle = preset.take(24)
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = CyberCardSurface,
                                border = BorderStroke(1.dp, CyberCardBorder)
                            ) {
                                Text(
                                    text = preset,
                                    color = CyberTextSecondary,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Voice Speaker & Screen Wake Status Box
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = CyberCardSurface,
                    border = BorderStroke(1.dp, CyberCardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VolumeUp,
                                contentDescription = null,
                                tint = NeonEmerald,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "Speak Message over Speaker",
                                    color = CyberTextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "AI announces alert out loud on time",
                                    color = CyberTextMuted,
                                    fontSize = 10.sp
                                )
                            }
                        }

                        Checkbox(
                            checked = speakWithVoice,
                            onCheckedChange = { speakWithVoice = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = NeonEmerald,
                                checkmarkColor = CyberBlack
                            )
                        )
                    }
                }

                // Error Message if any
                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = errorMessage!!,
                        color = NeonAmber,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("cancel_routine_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CyberCardBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberTextSecondary)
                    ) {
                        Text(text = "CANCEL", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            // Calculate final target millis
                            val targetCal = (selectedCalendar.clone() as Calendar).apply {
                                val h24 = when {
                                    isPm && hour12 < 12 -> hour12 + 12
                                    !isPm && hour12 == 12 -> 0
                                    else -> hour12
                                }
                                set(Calendar.HOUR_OF_DAY, h24)
                                set(Calendar.MINUTE, minute)
                                set(Calendar.SECOND, 0)
                                set(Calendar.MILLISECOND, 0)
                            }

                            val triggerMillis = targetCal.timeInMillis
                            val now = System.currentTimeMillis()

                            if (triggerMillis <= now) {
                                errorMessage = "⚠️ Please select a future time (ahead of current time)."
                                return@Button
                            }

                            val timeDisplay = String.format(
                                Locale.getDefault(),
                                "%s • %02d:%02d %s",
                                dateFormat.format(targetCal.time),
                                hour12,
                                minute,
                                if (isPm) "PM" else "AM"
                            )

                            val finalTitle = reminderTitle.ifBlank { "Routine Reminder" }
                            val finalMessage = reminderMessage.ifBlank { "Master Abhishek, time for your scheduled routine!" }

                            onSchedule(
                                finalTitle,
                                finalMessage,
                                triggerMillis,
                                timeDisplay,
                                speakWithVoice
                            )
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1.5f)
                            .height(48.dp)
                            .testTag("arm_routine_reminder_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonAmber,
                            contentColor = CyberBlack
                        )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "ARM REMINDER",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickDateChip(
    label: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = CyberCardSurface,
        border = BorderStroke(1.dp, CyberCardBorder)
    ) {
        Text(
            text = label,
            color = CyberTextSecondary,
            fontSize = 11.5.sp,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun TimeStepperBox(
    value: String,
    label: String,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconButton(
            onClick = onIncrement,
            modifier = Modifier.size(28.dp)
        ) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowUp,
                contentDescription = "Increase",
                tint = NeonAmber
            )
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = CyberCardSurface,
            border = BorderStroke(1.dp, NeonAmber.copy(alpha = 0.6f)),
            modifier = Modifier.size(width = 62.dp, height = 48.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = value,
                    color = CyberTextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        IconButton(
            onClick = onDecrement,
            modifier = Modifier.size(28.dp)
        ) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = "Decrease",
                tint = NeonAmber
            )
        }

        Text(
            text = label,
            color = CyberTextMuted,
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace
        )
    }
}
