package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import com.example.ui.theme.GlowingActionPill
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LuminousBlueGlow
import com.example.ui.theme.LuminousBlueLight
import com.example.ui.theme.MintGlow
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
        LiquidGlassCard(
            modifier = modifier,
            shape = RoundedCornerShape(26.dp),
            padding = 14.dp
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier.size(38.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AllInclusive,
                        contentDescription = "Kuota Kata AI Tidak Terbatas",
                        tint = LuminousBlueGlow,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Kuota Kata AI: Tidak Terbatas",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextOnDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Akses Admin & Pencipta Aplikasi",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMutedOnDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                GlowingActionPill(
                    text = "Tanpa Batas",
                    active = true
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

    LiquidGlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(26.dp),
        padding = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(38.dp),
                contentAlignment = Alignment.Center
            ) {
            Icon(
                imageVector = if (snapshot.justReset || used == 0L) Icons.Rounded.Refresh else Icons.Rounded.Schedule,
                contentDescription = "Kuota Kata 24 Jam",
                tint = if (isFull) Color(0xFFD97706) else com.example.ui.theme.InkPrimary,
                modifier = Modifier.size(26.dp)
            )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Kuota Kata AI: $usedLabel / $limitLabel kata",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextOnDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = snapshot.formatCountdown(nowMillis),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isFull) Color(0xFFB45309) else TextMutedOnDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            GlowingActionPill(
                text = if (isFull) "Tunggu" else "24 Jam",
                active = !isFull
            )
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { progress },
            color = if (isFull) Color(0xFFD97706) else com.example.ui.theme.ObsidianBlack,
            trackColor = com.example.ui.theme.PillSurfaceNeutral,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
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
            color = com.example.ui.theme.PillSurfaceNeutral,
            shape = RoundedCornerShape(50),
            modifier = modifier
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .height(28.dp)
                    .padding(horizontal = 10.dp)
            ) {
                Icon(
                    Icons.Rounded.AllInclusive,
                    contentDescription = null,
                    tint = com.example.ui.theme.InkPrimary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Kuota AI: Tanpa Batas",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = com.example.ui.theme.InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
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
        color = com.example.ui.theme.PillSurfaceNeutral,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier
                .height(28.dp)
                .padding(horizontal = 10.dp)
        ) {
            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = com.example.ui.theme.InkPrimary, modifier = Modifier.size(13.dp))
            Text(
                text = "${formatter.format(used)}/${formatter.format(snapshot.limitWords)} kata · ${snapshot.formatCountdown(nowMillis)}",
                style = MaterialTheme.typography.labelSmall,
                color = com.example.ui.theme.InkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
