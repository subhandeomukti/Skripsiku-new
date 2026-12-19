package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.usage.WordUsageSnapshot
import com.example.ui.theme.GlassDarkCard
import com.example.ui.theme.InkDarkTeal
import com.example.ui.theme.MintGlow
import com.example.ui.theme.StatusPill
import com.example.ui.theme.TextMutedOnDark
import com.example.ui.theme.TextOnDark
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.util.Locale

@Composable
fun WordUsageCard(
    snapshot: WordUsageSnapshot,
    modifier: Modifier = Modifier,
    isUnlimited: Boolean = false,
    onExpiredReset: () -> Unit = {}
) {
    if (isUnlimited) {
        GlassDarkCard(modifier = modifier, padding = 12.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AllInclusive,
                    contentDescription = "Kuota Kata AI Tidak Terbatas",
                    tint = MintGlow,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Kuota Kata AI: Tidak Terbatas",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = TextOnDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Akses Admin & Pencipta Aplikasi",
                        style = MaterialTheme.typography.labelSmall,
                        color = MintGlow,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusPill(
                    text = "Tanpa Batas",
                    containerColor = MintGlow,
                    contentColor = InkDarkTeal
                )
            }
        }
        return
    }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(snapshot.windowStartMillis, snapshot.usedWords) {
        while (true) {
            val current = System.currentTimeMillis()
            nowMillis = current
            if (snapshot.isExpired(current)) {
                onExpiredReset()
            }
            delay(15_000L)
        }
    }

    val used = snapshot.effectiveUsedWords(nowMillis)
    val formatter = remember { NumberFormat.getNumberInstance(Locale("id", "ID")) }
    val usedLabel = formatter.format(used)
    val limitLabel = formatter.format(snapshot.limitWords)
    val progress = snapshot.progress(nowMillis)
    val isFull = snapshot.isLimitReached(nowMillis)

    GlassDarkCard(modifier = modifier, padding = 12.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (snapshot.justReset || used == 0L) Icons.Rounded.Refresh else Icons.Rounded.Schedule,
                contentDescription = "Kuota Kata 3 Jam",
                tint = if (isFull) Color(0xFFFDE68A) else MintGlow,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Kuota Kata AI: $usedLabel / $limitLabel kata",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextOnDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = snapshot.formatCountdown(nowMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isFull) Color(0xFFFDE68A) else TextMutedOnDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusPill(
                text = if (isFull) "Tunggu" else "3 Jam",
                containerColor = if (isFull) Color(0xFFFDE68A) else MintGlow,
                contentColor = InkDarkTeal
            )
        }
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { progress },
            color = if (isFull) Color(0xFFF59E0B) else MintGlow,
            trackColor = Color.White.copy(alpha = 0.18f),
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
        )
    }
}

@Composable
fun WordUsageCompactPill(
    snapshot: WordUsageSnapshot,
    modifier: Modifier = Modifier,
    isUnlimited: Boolean = false
) {
    if (isUnlimited) {
        Surface(
            color = MintGlow.copy(alpha = 0.2f),
            shape = RoundedCornerShape(50),
            modifier = modifier
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.height(28.dp)
            ) {
                Spacer(Modifier.size(6.dp))
                Icon(Icons.Rounded.AllInclusive, contentDescription = null, tint = MintGlow, modifier = Modifier.size(14.dp))
                Text(
                    text = "Kuota AI: Tanpa Batas",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MintGlow,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.size(8.dp))
            }
        }
        return
    }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(snapshot.windowStartMillis, snapshot.usedWords) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(30_000L)
        }
    }
    val used = snapshot.effectiveUsedWords(nowMillis)
    val formatter = remember { NumberFormat.getNumberInstance(Locale("id", "ID")) }
    Surface(
        color = Color.White.copy(alpha = 0.12f),
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.height(28.dp)
        ) {
            Spacer(Modifier.size(6.dp))
            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = MintGlow, modifier = Modifier.size(13.dp))
            Text(
                text = "${formatter.format(used)}/${formatter.format(snapshot.limitWords)} kata · ${snapshot.formatCountdown(nowMillis)}",
                style = MaterialTheme.typography.labelSmall,
                color = TextOnDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.size(8.dp))
        }
    }
}
