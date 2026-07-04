package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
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
import com.example.ui.viewmodel.SyncStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: DiaryViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToAuth: () -> Unit
) {
    val isUserLoggedIn by viewModel.isUserLoggedIn.collectAsState()
    val userEmail by viewModel.currentUserEmail.collectAsState()
    val syncState by viewModel.syncState.collectAsState()

    var showLoggedOutDialog by remember { mutableStateOf(false) }

    // Clear sync notifications after leaving
    DisposableEffect(Unit) {
        onDispose {
            viewModel.clearSyncState()
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "تنظیمات و همگام‌سازی",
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
                            .testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Default.ArrowBack,
                            contentDescription = "بازگشت",
                            tint = TextSecondary,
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
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Profile / Account Banner Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("user_profile_banner"),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.dp, DividerPurple),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(OffWhite)
                            .padding(4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SoftPurple),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isUserLoggedIn) Icons.Default.AccountCircle else Icons.Default.CloudOff,
                            contentDescription = null,
                            tint = DeepPurple,
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column {
                        Text(
                            text = if (isUserLoggedIn) "کاربر متصل شده" else "حالت آفلاین محلی",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = CharcoalDark)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = userEmail ?: "کلود فایربیس متصل نیست (حافظه داخلی فعال)",
                            style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary),
                            fontSize = 13.sp
                        )
                    }
                }
            }

            // Sync Options Panel
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sync_options_card"),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.dp, DividerPurple),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "همگام‌سازی اطلاعات",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = DeepPurple
                        )
                    )

                    Text(
                        text = "نرم‌افزار «دفتر زندگی من» مجهز به سیستم ذخیره‌سازی محلی و همگام‌سازی ابری فایربیس است. شما بدون اینترنت هم می‌توانید یادداشت بنویسید و پس از آنلاین شدن همگام‌سازی کنید.",
                        style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary, lineHeight = 22.sp)
                    )

                    // Display sync progress / output message
                    AnimatedContent(targetState = syncState, label = "SyncState") { state ->
                        when (state) {
                            SyncStatus.Idle -> {
                                Box(modifier = Modifier.height(1.dp))
                            }
                            SyncStatus.Syncing -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(SoftPurple)
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = DeepPurple)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = "در حال همگام‌سازی ابری اطلاعات با سرور...",
                                        style = MaterialTheme.typography.bodyMedium.copy(color = DeepPurple)
                                    )
                                }
                            }
                            SyncStatus.Success -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFFE8F5E9))
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = Color(0xFF2E7D32)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = "همگام‌سازی با موفقیت انجام شد!",
                                        style = MaterialTheme.typography.bodyMedium.copy(color = Color(0xFF2E7D32))
                                    )
                                }
                            }
                            is SyncStatus.Error -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.errorContainer)
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Error,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = state.message,
                                        style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.error)
                                    )
                                }
                            }
                        }
                    }

                    if (isUserLoggedIn) {
                        Button(
                            onClick = { viewModel.syncData() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("trigger_sync_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = DeepPurple)
                        ) {
                            Icon(imageVector = Icons.Default.CloudSync, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "هم‌اکنون همگام‌سازی کن",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    } else {
                        Button(
                            onClick = onNavigateToAuth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("connect_account_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = DeepPurple)
                        ) {
                            Icon(imageVector = Icons.Default.Login, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "اتصال به حساب کاربری برای بکاپ ابری",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }

            // Cloud config guidance note (Farsi)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = OffWhite),
                border = androidx.compose.foundation.BorderStroke(1.dp, DividerPurple)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CloudQueue,
                            contentDescription = null,
                            tint = DeepPurple,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "راهنمای توسعه و همگام‌سازی",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = DeepPurple
                            )
                        )
                    }
                    Text(
                        text = "برای کارکرد کامل بخش همگام‌سازی کلود، لطفاً مطمئن شوید فایل پیکربندی google-services.json مربوط به کنسول فایربیس خود را در مسیر /app پروژه خود قرار داده باشید. در غیر این صورت نرم‌افزار به شکل کاملاً آفلاین و ایمن روی حافظه داخلی دیتابیس گوشی (Room) کار خواهد کرد.",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp, lineHeight = 20.sp, color = CharcoalDark)
                    )
                }
            }

            // Account Action Button (Log Out / Log In)
            if (isUserLoggedIn) {
                Button(
                    onClick = { showLoggedOutDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("logout_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(imageVector = Icons.Default.ExitToApp, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "خروج از حساب کاربری",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    )
                }
            }
        }

        if (showLoggedOutDialog) {
            AlertDialog(
                onDismissRequest = { showLoggedOutDialog = false },
                title = { Text("خروج از حساب") },
                text = { Text("آیا مطمئن هستید که می‌خواهید از حساب کاربری خود خارج شوید؟ پس از خروج، برنامه به صورت لوکال کار خواهد کرد و برای دسترسی مجدد به اطلاعات ابری باید دوباره وارد شوید.") },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.logout()
                            showLoggedOutDialog = false
                            onNavigateToAuth()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("بله، خارج شو")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showLoggedOutDialog = false }) {
                        Text("انصراف")
                    }
                }
            )
        }
    }
}
