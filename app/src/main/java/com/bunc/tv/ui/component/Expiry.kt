package com.bunc.tv.ui.component

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import com.bunc.tv.data.AppSettings
import com.bunc.tv.data.FolderOrder
import com.bunc.tv.data.ServiceLocator
import com.bunc.tv.data.model.Subscription
import com.bunc.tv.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatExpiryDate(ms: Long): String = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date(ms))

/** "31.01.2027 (in 32 days)", "Today", "Expired on …" or "Never". */
fun expiryText(s: Subscription): String {
    val at = s.expiresAt ?: return "Never (unlimited)"
    val days = s.daysLeft() ?: return "Never (unlimited)"
    val date = formatExpiryDate(at)
    return when {
        s.expired -> "Expired on $date"
        days == 0L -> "$date (today)"
        days == 1L -> "$date (tomorrow)"
        else -> "$date (in $days days)"
    }
}

/**
 * Shown on Home once a day when the subscription expires within the days chosen in
 * Settings → Subscription → Reminder (or has already expired).
 */
@Composable
fun ExpiryWarning() {
    var sub by remember { mutableStateOf<Subscription?>(null) }
    LaunchedEffect(Unit) {
        val warn = AppSettings.expiryWarnDays
        if (warn <= 0) return@LaunchedEffect
        val s = ServiceLocator.repo.subscription() ?: return@LaunchedEffect
        val days = s.daysLeft() ?: return@LaunchedEffect
        if (days > warn) return@LaunchedEffect
        if (!AppSettings.shouldWarnToday(FolderOrder.profileKey())) return@LaunchedEffect
        sub = s
    }
    val s = sub ?: return
    val days = s.daysLeft() ?: 0
    val ok = remember { FocusRequester() }
    AlertDialog(
        onDismissRequest = { sub = null },
        containerColor = BuncNavy,
        title = {
            Text(
                if (s.expired) "Subscription expired" else "Subscription expires soon",
                color = BuncGold, fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                when {
                    s.expired -> "Your list expired on ${formatExpiryDate(s.expiresAt!!)}. Contact your provider to renew it."
                    days == 0L -> "Your list expires today (${formatExpiryDate(s.expiresAt!!)}). Contact your provider to renew it."
                    days == 1L -> "Your list expires tomorrow (${formatExpiryDate(s.expiresAt!!)}). Contact your provider to renew it."
                    else -> "Your list expires in $days days, on ${formatExpiryDate(s.expiresAt!!)}. Contact your provider to renew it."
                },
                color = BuncText
            )
        },
        confirmButton = {
            TextButton(onClick = { sub = null }, modifier = Modifier.focusRequester(ok)) { Text("OK", color = BuncGold) }
        }
    )
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(150); runCatching { ok.requestFocus() } }
}
