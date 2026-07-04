package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Person
import com.example.ui.theme.*
import com.example.ui.viewmodel.DiaryViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyNoteScreen(
    date: String,
    viewModel: DiaryViewModel,
    onNavigateBack: () -> Unit
) {
    val note by viewModel.currentDailyNote.collectAsState()
    val people by viewModel.people.collectAsState()

    var textState by remember { mutableStateOf("") }
    var selectedPersonId by remember { mutableStateOf<String?>(null) }
    var isLoaded by remember { mutableStateOf(false) }
    var saveStatus by remember { mutableStateOf("ذخیره شد") }

    // On start, select the target date and reset states
    LaunchedEffect(date) {
        viewModel.selectDate(date)
        isLoaded = false
    }

    // Sync note content to input field when loaded
    LaunchedEffect(note) {
        if (!isLoaded) {
            textState = note?.text ?: ""
            selectedPersonId = note?.personId
            isLoaded = true
        }
    }

    // Advanced Debounce Auto-save
    LaunchedEffect(textState, selectedPersonId) {
        if (isLoaded) {
            saveStatus = "در حال ذخیره‌سازی..."
            delay(800) // Debounce for 800ms
            
            val currentNote = note
            val noteChanged = textState != (currentNote?.text ?: "")
            val personChanged = selectedPersonId != currentNote?.personId

            if (noteChanged || personChanged) {
                viewModel.saveDailyNoteText(date, textState, selectedPersonId)
                saveStatus = "ذخیره شد"
            } else {
                saveStatus = "ذخیره شد"
            }
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = formatPersianDate(date),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, color = CharcoalDark)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        
                        // Small dynamic saving status badge
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(OffWhite)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = if (saveStatus == "در حال ذخیره‌سازی...") Icons.Default.Sync else Icons.Default.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(10.dp),
                                tint = if (saveStatus == "در حال ذخیره‌سازی...") DeepPurple else DeepPurpleLight
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = saveStatus,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextSecondary
                                )
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(OffWhite)
                            .testTag("note_back_button")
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
                    if (viewModel.isUserLoggedIn.collectAsState().value) {
                        IconButton(
                            onClick = { viewModel.syncData() },
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(OffWhite)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudSync,
                                contentDescription = "همگام‌سازی با ابر",
                                tint = DeepPurple,
                                modifier = Modifier.size(20.dp)
                            )
                        }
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
                .padding(16.dp)
        ) {
            // Person association list selection
            if (people.isNotEmpty()) {
                Text(
                    text = "مرتبط با کدام شخص؟ (اختیاری)",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = CharcoalDark
                    ),
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                        .testTag("person_chip_row")
                ) {
                    // "None / Unlinked" option
                    item {
                        FilterChip(
                            selected = selectedPersonId == null,
                            onClick = { selectedPersonId = null },
                            label = { Text("هیچ‌کدام") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = LavenderAccent,
                                selectedLabelColor = FabTextPurple,
                                selectedLeadingIconColor = FabTextPurple,
                                containerColor = Color.White,
                                labelColor = CharcoalDark,
                                iconColor = TextSecondary
                            )
                        )
                    }

                    items(people, key = { it.id }) { person ->
                        FilterChip(
                            selected = selectedPersonId == person.id,
                            onClick = { selectedPersonId = person.id },
                            label = { Text(person.name) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = LavenderAccent,
                                selectedLabelColor = FabTextPurple,
                                selectedLeadingIconColor = FabTextPurple,
                                containerColor = Color.White,
                                labelColor = CharcoalDark,
                                iconColor = TextSecondary
                            )
                        )
                    }
                }
            }

            // Massive Editor (NO character limit, fully scrollable)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("daily_note_editor_card"),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.dp, DividerPurple),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    OutlinedTextField(
                        value = textState,
                        onValueChange = { textState = it },
                        placeholder = {
                            Text(
                                text = "شروع به نوشتن کنید...\nامروز چه کارهایی کردید؟ چه احساسی دارید؟ خاطرات و افکار خود را بدون هیچ محدودیتی ثبت کنید...",
                                style = MaterialTheme.typography.bodyLarge.copy(color = TextSecondary, lineHeight = 26.sp)
                            )
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("unlimited_note_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedTextColor = CharcoalDark,
                            unfocusedTextColor = CharcoalDark
                        ),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 16.sp,
                            lineHeight = 26.sp
                        ),
                        maxLines = Int.MAX_VALUE // Absolutely NO limits on characters or line lengths!
                    )
                }
            }
        }
    }
}
