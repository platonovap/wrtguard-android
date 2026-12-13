package com.wrtguard.android.ui.components

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wrtguard.android.R
import com.wrtguard.android.ui.common.formatDuration
import com.wrtguard.android.ui.theme.StatusPalette

@Composable
fun StatusBadge(
    status: String,
    bonusRemainingSec: Long = 0L,
    isDark: Boolean = isSystemInDarkTheme(),
) {
    val (bg, fg, label) = when (status) {
        "allowed" -> Triple(
            if (isDark) StatusPalette.AllowedContainerDark else StatusPalette.AllowedContainerLight,
            if (isDark) StatusPalette.AllowedTextDark else StatusPalette.AllowedTextLight,
            stringResource(R.string.status_allowed),
        )
        "active_blocked" -> Triple(
            if (isDark) StatusPalette.BlockedContainerDark else StatusPalette.BlockedContainerLight,
            if (isDark) StatusPalette.BlockedTextDark else StatusPalette.BlockedTextLight,
            stringResource(R.string.status_active_blocked),
        )
        "schedule_blocked" -> Triple(
            if (isDark) StatusPalette.BlockedContainerDark else StatusPalette.BlockedContainerLight,
            if (isDark) StatusPalette.BlockedTextDark else StatusPalette.BlockedTextLight,
            stringResource(R.string.status_schedule_blocked),
        )
        "emergency" -> Triple(
            MaterialTheme.colorScheme.error,
            MaterialTheme.colorScheme.onError,
            stringResource(R.string.status_emergency),
        )
        "quota_exceeded" -> Triple(
            if (isDark) StatusPalette.QuotaContainerDark else StatusPalette.QuotaContainerLight,
            if (isDark) StatusPalette.QuotaTextDark else StatusPalette.QuotaTextLight,
            stringResource(R.string.status_quota_exceeded),
        )
        "bonus" -> {
            val mins = ((bonusRemainingSec + 59L) / 60L).coerceAtLeast(1L).toInt()
            Triple(
                if (isDark) StatusPalette.BonusContainerDark else StatusPalette.BonusContainerLight,
                if (isDark) StatusPalette.BonusTextDark else StatusPalette.BonusTextLight,
                stringResource(R.string.status_bonus, mins),
            )
        }
        "paused" -> Triple(
            if (isDark) StatusPalette.PausedContainerDark else StatusPalette.PausedContainerLight,
            if (isDark) StatusPalette.PausedTextDark else StatusPalette.PausedTextLight,
            stringResource(R.string.status_paused),
        )
        "disabled" -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            stringResource(R.string.status_disabled),
        )
        else -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            stringResource(R.string.status_uncontrolled),
        )
    }

    Surface(
        color = bg,
        shape = RoundedCornerShape(8.dp),
    ) {
        Text(
            text = label,
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun OfflineBanner(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Default.CloudOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = message,
                color = MaterialTheme.colorScheme.onErrorContainer,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(12.dp))
            OutlinedButton(onClick = onRetry) {
                Text(
                    text = stringResource(R.string.retry),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
fun QuotaProgressBlock(
    usedSec: Long,
    limitSec: Long,
    remainingSec: Long?,
    bonusRemainingSec: Long,
    blocking: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Column(modifier = modifier.fillMaxWidth()) {
        if (limitSec > 0L) {
            val usedText = formatDuration(usedSec, context)
            val leftText = formatDuration(remainingSec ?: (limitSec - usedSec).coerceAtLeast(0L), context)
            val progress = (usedSec.toFloat() / limitSec.toFloat()).coerceIn(0f, 1f)
            val barColor: Color = when {
                bonusRemainingSec > 0 -> MaterialTheme.colorScheme.primary
                progress >= 1f || blocking -> MaterialTheme.colorScheme.error
                progress >= 0.8f -> Color(0xFFE65100)
                else -> MaterialTheme.colorScheme.primary
            }

            Text(
                text = stringResource(R.string.quota_progress, usedText, leftText),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { progress },
                color = barColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
            )
        } else if (usedSec > 0L) {
            Text(
                text = stringResource(R.string.quota_used_only, formatDuration(usedSec, context)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (bonusRemainingSec > 0L) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.bonus_remaining, formatDuration(bonusRemainingSec, context)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
fun CustomBonusDialog(
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var minutesInput by rememberSaveable { mutableStateOf("45") }
    val parsed = minutesInput.toIntOrNull()
    val isValid = parsed != null && parsed in 1..1440

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.bonus_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = minutesInput,
                    onValueChange = { minutesInput = it.filter(Char::isDigit).take(4) },
                    label = { Text(stringResource(R.string.bonus_minutes_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = !isValid && minutesInput.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { parsed?.let(onConfirm) },
                enabled = isValid,
            ) {
                Text(stringResource(R.string.apply))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}
