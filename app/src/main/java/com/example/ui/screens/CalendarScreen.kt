package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.ui.viewmodel.DiaryViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    viewModel: DiaryViewModel,
    onNavigateToDailyNote: (String) -> Unit,
    onNavigateBack: () -> Unit
) {
    var calendar by remember { mutableStateOf(Calendar.getInstance()) }
    val allNotes by viewModel.repository.getAllNotes(viewModel.currentUserId.value).collectAsState(initial = emptyList())

    val monthYearFormat = remember { SimpleDateFormat("MMMM yyyy", Locale("fa", "IR")) }
    val monthYearGregorianFormat = remember { SimpleDateFormat("MMMM yyyy", Locale("fa")) }

    // Map month names to Persian
    val monthName = remember(calendar) {
        val months = listOf(
            "ژانویه", "فوریه", "مارس", "آوریل", "مه", "ژوئن",
            "ژوئیه", "اوت", "سپتامبر", "اکتبر", "نوامبر", "دسامبر"
        )
        val m = calendar.get(Calendar.MONTH)
        val y = calendar.get(Calendar.YEAR)
        "${months[m]} $y"
    }

    // Days in current month
    val daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    
    // Day of the week for the 1st day of the month (1 = Sunday, 2 = Monday, ...)
    val firstDayOfWeek = remember(calendar) {
        val tempCal = calendar.clone() as Calendar
        tempCal.set(Calendar.DAY_OF_MONTH, 1)
        tempCal.get(Calendar.DAY_OF_WEEK)
    }

    // Grid cells (padding cells + actual days)
    val totalCells = remember(calendar) {
        val padding = firstDayOfWeek - 1 // Sunday start
        padding + daysInMonth
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        "تقویم روزانه خاطرات",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, color = CharcoalDark)
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(OffWhite)
                            .testTag("calendar_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Default.ArrowBack,
                            contentDescription = "بازگشت",
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            calendar = Calendar.getInstance()
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(OffWhite)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Today,
                            contentDescription = "امروز",
                            tint = DeepPurple,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color.White
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Month Switcher Header
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.dp, DividerPurple),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            val tempCal = calendar.clone() as Calendar
                            tempCal.add(Calendar.MONTH, -1)
                            calendar = tempCal
                        },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(OffWhite)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Default.ArrowForward,
                            contentDescription = "ماه قبل",
                            tint = DeepPurple,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Text(
                        text = monthName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = DeepPurple
                        )
                    )

                    IconButton(
                        onClick = {
                            val tempCal = calendar.clone() as Calendar
                            tempCal.add(Calendar.MONTH, 1)
                            calendar = tempCal
                        },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(OffWhite)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Default.ArrowBack,
                            contentDescription = "ماه بعد",
                            tint = DeepPurple,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Days of the week headers (RTL Sunday start mapped beautifully)
            // standard days headers
            val daysOfWeekHeaders = listOf("یک", "دو", "سه", "چهار", "پنج", "جمعه", "شنبه")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                for (header in daysOfWeekHeaders) {
                    Text(
                        text = header,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (header == "جمعه") MaterialTheme.colorScheme.error else Color.Gray
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Calendar Days Grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(7),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("calendar_grid"),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(totalCells) { index ->
                    val padding = firstDayOfWeek - 1
                    if (index < padding) {
                        // Empty slot
                        Box(modifier = Modifier.aspectRatio(1f))
                    } else {
                        val day = index - padding + 1
                        val dayString = String.format("%02d", day)
                        val monthString = String.format("%02d", calendar.get(Calendar.MONTH) + 1)
                        val yearString = calendar.get(Calendar.YEAR).toString()
                        val cellDateString = "$yearString-$monthString-$dayString"

                        val hasNote = allNotes.any { it.date == cellDateString }
                        val isToday = isDateToday(calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), day)

                        CalendarDayCell(
                            day = day,
                            isToday = isToday,
                            hasNote = hasNote,
                            onClick = { onNavigateToDailyNote(cellDateString) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CalendarDayCell(
    day: Int,
    isToday: Boolean,
    hasNote: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(14.dp))
            .background(
                when {
                    isToday -> DeepPurple.copy(alpha = 0.15f)
                    else -> Color.White
                }
            )
            .clickable(onClick = onClick)
            .testTag("calendar_cell_$day"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = day.toString(),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                    color = when {
                        isToday -> DeepPurple
                        else -> CharcoalDark
                    }
                )
            )

            if (hasNote) {
                Spacer(modifier = Modifier.height(4.dp))
                // Cute purple indicator dot
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(DeepPurple)
                )
            }
        }
    }
}

private fun isDateToday(year: Int, month: Int, day: Int): Boolean {
    val today = Calendar.getInstance()
    return today.get(Calendar.YEAR) == year &&
            today.get(Calendar.MONTH) == month &&
            today.get(Calendar.DAY_OF_MONTH) == day
}
