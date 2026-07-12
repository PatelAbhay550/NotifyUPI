@file:OptIn(ExperimentalMaterial3Api::class)

package com.notifyupi.notifyupi.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.notifyupi.notifyupi.data.AppPreferences
import com.notifyupi.notifyupi.service.NotificationPayload
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MainScreen(
    notifications: List<NotificationPayload>,
    activeState: Boolean,
    permissionGranted: Boolean = false,
    ttsLanguage: String,
    speechRate: Float,
    allowedPackages: Set<String>,
    showFilterDialog: Boolean,
    onToggle: (Boolean) -> Unit,
    onOpenPermissionSettings: () -> Unit,
    onTestSound: () -> Unit,
    onStatusRefresh: () -> Unit,
    onLanguageChange: (String) -> Unit,
    onSpeechRateChange: (Float) -> Unit,
    onTogglePackageFilter: (String) -> Unit,
    onShowFilterDialog: (Boolean) -> Unit,
    onContinueFromSetup: () -> Unit
) {
    val step = remember { mutableStateOf(0) }
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current

    if (!permissionGranted) {
        PermissionOnboardingScreen(
            step = step.value,
            onNextStep = {
                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                step.value = (step.value + 1).coerceAtMost(2)
            },
            onOpenPermissionSettings = onOpenPermissionSettings,
            onStatusRefresh = onStatusRefresh,
            onLanguageChange = onLanguageChange,
            speechRate = speechRate,
            onSpeechRateChange = onSpeechRateChange,
            onTestSound = onTestSound,
            onContinueFromSetup = onContinueFromSetup
        )
        return
    }

    DashboardScreen(
        notifications = notifications,
        activeState = activeState,
        ttsLanguage = ttsLanguage,
        speechRate = speechRate,
        allowedPackages = allowedPackages,
        showFilterDialog = showFilterDialog,
        onToggle = onToggle,
        onOpenPermissionSettings = onOpenPermissionSettings,
        onTestSound = onTestSound,
        onLanguageChange = onLanguageChange,
        onSpeechRateChange = onSpeechRateChange,
        onTogglePackageFilter = onTogglePackageFilter,
        onShowFilterDialog = onShowFilterDialog
    )
}

@Composable
private fun PermissionOnboardingScreen(
    step: Int,
    onNextStep: () -> Unit,
    onOpenPermissionSettings: () -> Unit,
    onStatusRefresh: () -> Unit,
    onLanguageChange: (String) -> Unit,
    speechRate: Float,
    onSpeechRateChange: (Float) -> Unit,
    onTestSound: () -> Unit,
    onContinueFromSetup: () -> Unit
) {
    when (step) {
        0 -> WelcomeStep(onNextStep)
        1 -> PermissionStep(onOpenPermissionSettings, onStatusRefresh, onNextStep)
        else -> AudioSetupStep(
            onLanguageChange = onLanguageChange,
            speechRate = speechRate,
            onSpeechRateChange = onSpeechRateChange,
            onTestSound = onTestSound,
            onContinueFromSetup = onContinueFromSetup
        )
    }
}

@Composable
private fun WelcomeStep(onNextStep: () -> Unit) {
    Scaffold(
        topBar = { TopAppBar(title = { Text("Welcome to NotifyUPI") }) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Turn your phone into a merchant soundbox.",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "NotifyUPI hears payment alerts and reads them aloud, even while locked.",
                style = MaterialTheme.typography.bodyLarge,
                color = Color(0xFFBFC8D8)
            )
            Spacer(modifier = Modifier.height(40.dp))
            Button(onClick = onNextStep) {
                Text("Get Started")
            }
        }
    }
}

@Composable
private fun PermissionStep(
    onOpenPermissionSettings: () -> Unit,
    onStatusRefresh: () -> Unit,
    onNextStep: () -> Unit
) {
    Scaffold(
        topBar = { TopAppBar(title = { Text("Notification Access") }) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "We need access to notifications so your alerts can be spoken instantly.",
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(onClick = onOpenPermissionSettings) {
                Text("Enable Access")
            }
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedButton(onClick = onStatusRefresh) {
                Text("Check Authorization")
            }
            Spacer(modifier = Modifier.height(40.dp))
            Text(
                text = "After enabling access, return to the app and continue.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFBFC8D8)
            )
        }
    }
}

@Composable
private fun AudioSetupStep(
    onLanguageChange: (String) -> Unit,
    speechRate: Float,
    onSpeechRateChange: (Float) -> Unit,
    onTestSound: () -> Unit,
    onContinueFromSetup: () -> Unit
) {
    val languages = listOf("en-US" to "English", "hi-IN" to "Hindi")
    val ttsLanguage = remember { mutableStateOf("en-US") }
    
    Scaffold(
        topBar = { TopAppBar(title = { Text("Audio Setup") }) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(24.dp),
            verticalArrangement = Arrangement.Top,
            horizontalAlignment = Alignment.Start
        ) {
            Text("Choose your TTS voice", style = MaterialTheme.typography.headlineSmall, color = Color.White)
            Spacer(modifier = Modifier.height(16.dp))
            languages.forEach { (tag, label) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { 
                            onLanguageChange(tag)
                            ttsLanguage.value = tag
                        }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = tag == ttsLanguage.value,
                        onClick = { 
                            onLanguageChange(tag)
                            ttsLanguage.value = tag
                        },
                        colors = androidx.compose.material3.RadioButtonDefaults.colors(
                            selectedColor = MaterialTheme.colorScheme.primary
                        )
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(label, color = Color.White)
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text("Speech speed", style = MaterialTheme.typography.bodyLarge, color = Color.White)
            Spacer(modifier = Modifier.height(8.dp))
            Text("${speechRate}x", color = Color(0xFFBFC8D8))
            Slider(
                value = speechRate,
                onValueChange = onSpeechRateChange,
                valueRange = 0.8f..1.8f,
                steps = 4,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(onClick = onTestSound) {
                Icon(imageVector = Icons.Default.VolumeUp, contentDescription = null)
                Spacer(modifier = Modifier.width(12.dp))
                Text("Test Sound")
            }
            Spacer(modifier = Modifier.height(32.dp))
            Button(onClick = onContinueFromSetup) {
                Text("Continue to Dashboard")
            }
        }
    }
}

@Composable
private fun DashboardScreen(
    notifications: List<NotificationPayload>,
    activeState: Boolean,
    ttsLanguage: String,
    speechRate: Float,
    allowedPackages: Set<String>,
    showFilterDialog: Boolean,
    onToggle: (Boolean) -> Unit,
    onOpenPermissionSettings: () -> Unit,
    onTestSound: () -> Unit,
    onLanguageChange: (String) -> Unit,
    onSpeechRateChange: (Float) -> Unit,
    onTogglePackageFilter: (String) -> Unit,
    onShowFilterDialog: (Boolean) -> Unit
) {
    val cardColor = animateColorAsState(
        targetValue = if (activeState) Color(0xFF03543F) else Color(0xFF2D2D2D),
        animationSpec = spring(stiffness = Spring.StiffnessMedium)
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("NotifyUPI Dashboard") },
                actions = {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Filters",
                        modifier = Modifier
                            .padding(end = 16.dp)
                            .clickable { onShowFilterDialog(true) }
                    )
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
                .padding(20.dp)
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                colors = CardDefaults.cardColors(containerColor = cardColor.value)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("Master Toggle", color = Color.White, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (activeState) "Active" else "Paused",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Switch(checked = activeState, onCheckedChange = onToggle)
                    }
                }
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF111827))
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("Latest Alert", color = Color.White, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(12.dp))
                    if (notifications.isEmpty()) {
                        Text("No alerts have been captured yet.", color = Color(0xFFBFC8D8))
                    } else {
                        NotificationItem(notification = notifications.first())
                    }
                }
            }

            Text("Recent History", color = Color.White, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))
            LazyColumn {
                items(notifications) { payload ->
                    NotificationItem(payload)
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }

    if (showFilterDialog) {
        FilterDialog(
            allowedPackages = allowedPackages,
            onTogglePackageFilter = onTogglePackageFilter,
            onDismiss = { onShowFilterDialog(false) }
        )
    }
}

@Composable
private fun NotificationItem(notification: NotificationPayload) {
    val timestamp = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(notification.timestamp))
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(notification.title, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(notification.text, color = Color(0xFFBFC8D8), maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(10.dp))
            Text("$timestamp • ${notification.packageName}", color = Color(0xFF6B7280), fontSize = 12.sp)
        }
    }
}

@Composable
private fun FilterDialog(
    allowedPackages: Set<String>,
    onTogglePackageFilter: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .background(
                    color = MaterialTheme.colorScheme.background,
                    shape = RoundedCornerShape(12.dp)
                ),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "App Filters",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // App list
                LazyColumn {
                    items(AppPreferences.availablePaymentApps.size) { index ->
                        val (packageName, label) = AppPreferences.availablePaymentApps[index]
                        AppFilterItem(
                            packageName = packageName,
                            label = label,
                            isChecked = allowedPackages.contains(packageName),
                            onToggle = { onTogglePackageFilter(packageName) }
                        )
                        if (index < AppPreferences.availablePaymentApps.size - 1) {
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Done button
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Done", fontSize = 16.sp)
                }
            }
        }
    }
}

@Composable
private fun AppFilterItem(
    packageName: String,
    label: String,
    isChecked: Boolean,
    onToggle: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() }
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isChecked) 
                Color(0xFF1E4D38).copy(alpha = 0.5f)
            else 
                Color(0xFF1F2937)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                label,
                color = Color.White,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = isChecked,
                onCheckedChange = { onToggle() }
            )
        }
    }
}
