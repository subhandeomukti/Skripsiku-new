package com.example.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.prayer.AdzanAudioManager
import com.example.data.prayer.AdzanPlaybackService
import com.example.data.prayer.DailyPrayerSchedule
import com.example.data.prayer.PrayerDefaults
import com.example.data.prayer.PrayerName
import com.example.data.prayer.PrayerRepository
import com.example.data.prayer.PrayerScheduler
import com.example.data.prayer.PrayerSettings
import com.example.ui.theme.AccentCobalt
import com.example.ui.theme.AccentCobaltSoft
import com.example.ui.theme.DockActivePill
import com.example.ui.theme.FrostedLightCard
import com.example.ui.theme.GlassDarkCard
import com.example.ui.theme.HairlineBorderStrong
import com.example.ui.theme.InkDarkTeal
import com.example.ui.theme.InkMutedTeal
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MintGlow
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PillSurfaceNeutral
import com.example.ui.theme.StatusPill
import com.example.ui.theme.SuccessGreenSoft
import com.example.ui.theme.SurfaceSubtle
import com.example.ui.theme.TextMutedOnDark
import com.example.ui.theme.TextOnDark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun PrayerScreen(
    settings: PrayerSettings,
    schedule: DailyPrayerSchedule?,
    isLoading: Boolean,
    errorMessage: String?,
    onRefresh: (PrayerSettings) -> Unit,
    onUpdateSettings: (PrayerSettings) -> Unit,
    onNotify: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var cityDraft by remember(settings.city) { mutableStateOf(settings.city) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var hasNotifPerm by remember { mutableStateOf(PrayerScheduler.hasNotificationPermission(context)) }
    var isLocating by remember { mutableStateOf(false) }
    var adzanCache by remember(settings.adzanCustomPath) {
        mutableStateOf(AdzanAudioManager.getCacheStatus(context, settings.adzanCustomPath))
    }
    val playingAdzanTitle by AdzanPlaybackService.playingState.collectAsStateWithLifecycle()

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                AdzanAudioManager.importCustomAudio(context, uri)
                    .onSuccess { (path, name) ->
                        val updated = settings.copy(
                            adzanEnabled = true,
                            adzanCustomPath = path,
                            adzanCustomName = name
                        )
                        onUpdateSettings(updated)
                        adzanCache = AdzanAudioManager.getCacheStatus(context, path)
                        onNotify("Audio adzan kustom disimpan: $name")
                    }
                    .onFailure { err ->
                        onNotify(err.localizedMessage ?: "Gagal memilih file audio adzan.")
                    }
            }
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val nextPrayer = remember(schedule, nowMillis) {
        schedule?.let { PrayerRepository.computeNextPrayer(it, nowMillis) }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted
        if (granted) {
            val updated = settings.copy(remindersEnabled = true)
            onUpdateSettings(updated)
            onNotify("Pengingat sholat diaktifkan.")
        } else {
            onNotify("Izin notifikasi ditolak. Aktifkan di Pengaturan HP agar alarm sholat muncul.")
        }
    }

    fun requestEnableReminders(enable: Boolean) {
        if (enable && !PrayerScheduler.hasNotificationPermission(context) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            val updated = settings.copy(remindersEnabled = enable)
            onUpdateSettings(updated)
            onNotify(if (enable) "Pengingat sholat diaktifkan." else "Pengingat sholat dinonaktifkan.")
        }
    }

    fun fetchCoarseLocationAndApply() {
        isLocating = true
        scope.launch {
            val result = readLastCoarseLocation(context)
            isLocating = false
            if (result != null) {
                val (lat, lon, detectedCity) = result
                val label = detectedCity.ifBlank { settings.city.ifBlank { "Lokasi GPS" } }
                cityDraft = label
                val updated = settings.copy(
                    city = label,
                    useCoordinates = true,
                    latitude = lat,
                    longitude = lon
                )
                onUpdateSettings(updated)
                onRefresh(updated)
                onNotify("Lokasi terdeteksi: $label")
            } else {
                onNotify("Lokasi perangkat belum tersedia. Pastikan GPS aktif atau pilih kota secara manual.")
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            fetchCoarseLocationAndApply()
        } else {
            onNotify("Izin lokasi ditolak. Anda tetap bisa memilih kota secara manual.")
        }
    }

    val darkFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ObsidianBlack,
        unfocusedBorderColor = HairlineBorderStrong,
        focusedLabelColor = ObsidianBlack,
        unfocusedLabelColor = InkSecondary,
        focusedTextColor = InkPrimary,
        unfocusedTextColor = InkPrimary,
        cursorColor = ObsidianBlack
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("prayer_back_button")) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Kembali", tint = TextOnDark)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Pengingat Sholat", style = MaterialTheme.typography.headlineMedium, color = TextOnDark)
                    val sourceSubtitle = when (schedule?.sourceTag) {
                        PrayerRepository.SOURCE_MYQURAN_KEMENAG -> "Sumber resmi Bimas Islam KEMENAG RI"
                        PrayerRepository.SOURCE_ALADHAN_TUNED -> "Metode KEMENAG RI (+ ihtiyat resmi)"
                        else -> "Jadwal resmi Bimas Islam KEMENAG RI"
                    }
                    Text(
                        text = sourceSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMutedOnDark
                    )
                }
                IconButton(
                    onClick = { onRefresh(settings) },
                    enabled = !isLoading,
                    modifier = Modifier.testTag("prayer_refresh_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MintGlow, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Muat ulang jadwal", tint = MintGlow)
                    }
                }
            }
        }

        item {
            FrostedLightCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = InkDarkTeal, modifier = Modifier.size(18.dp))
                        Text(
                            text = schedule?.locationLabel?.ifBlank { settings.city } ?: settings.city,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = InkDarkTeal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    StatusPill(
                        text = if (settings.remindersEnabled && hasNotifPerm) "Aktif" else "Nonaktif",
                        containerColor = if (settings.remindersEnabled && hasNotifPerm) SuccessGreenSoft else PillSurfaceNeutral,
                        contentColor = if (settings.remindersEnabled && hasNotifPerm) Color(0xFF166534) else InkPrimary
                    )
                }

                Spacer(Modifier.height(10.dp))

                if (nextPrayer != null) {
                    Text(
                        text = if (nextPrayer.isTomorrow) "Sholat berikutnya (besok)" else "Sholat berikutnya",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkMutedTeal
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = "${nextPrayer.prayer.label} · ${nextPrayer.timeText}",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = InkDarkTeal
                        )
                        Text(
                            text = PrayerRepository.formatCountdown(nextPrayer.remainingMillis),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = DockActivePill
                        )
                    }
                } else if (isLoading) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = InkDarkTeal, strokeWidth = 2.dp)
                        Text("Memuat jadwal sholat…", style = MaterialTheme.typography.bodyMedium, color = InkDarkTeal)
                    }
                } else {
                    Text(
                        text = errorMessage ?: "Belum ada jadwal tersimpan. Ketuk Muat Ulang untuk mengambil jadwal hari ini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF991B1B)
                    )
                }

                if (schedule != null && (schedule.gregorianLabel.isNotBlank() || schedule.hijriLabel.isNotBlank())) {
                    Spacer(Modifier.height(6.dp))
                    val dateText = listOf(schedule.gregorianLabel, schedule.hijriLabel)
                        .filter { it.isNotBlank() }
                        .joinToString(" · ")
                    Text(dateText, style = MaterialTheme.typography.bodySmall, color = InkMutedTeal)
                }

                Spacer(Modifier.height(12.dp))
                Surface(
                    color = InkDarkTeal.copy(alpha = 0.06f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (settings.remindersEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                                contentDescription = null,
                                tint = InkDarkTeal,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Aktifkan Pengingat Sholat",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = InkDarkTeal
                            )
                        }
                        Switch(
                            checked = settings.remindersEnabled,
                            onCheckedChange = { requestEnableReminders(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = DockActivePill
                            ),
                            modifier = Modifier.testTag("prayer_master_switch")
                        )
                    }
                }

                if (!hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Izinkan Notifikasi Android", color = InkDarkTeal)
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            if (!playingAdzanTitle.isNullOrBlank()) {
                                AdzanPlaybackService.stopAdzan(context)
                                onNotify("Suara adzan dihentikan.")
                            } else if (!PrayerScheduler.hasNotificationPermission(context) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                val testPrayer = nextPrayer?.prayer ?: PrayerName.DZUHUR
                                AdzanPlaybackService.startAdzan(
                                    context = context,
                                    prayer = testPrayer,
                                    timeStr = nextPrayer?.timeText.orEmpty(),
                                    locationLabel = settings.city,
                                    customPath = settings.adzanCustomPath,
                                    isTest = true
                                )
                                onNotify("Notifikasi & suara Adzan Makkah diputar.")
                            }
                        },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("prayer_test_notif_button")
                    ) {
                        Text(
                            text = if (!playingAdzanTitle.isNullOrBlank()) "Stop Adzan" else "Tes Adzan",
                            color = if (!playingAdzanTitle.isNullOrBlank()) Color(0xFFDC2626) else InkDarkTeal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = { onRefresh(settings) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = DockActivePill, contentColor = Color.White),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("prayer_reload_button")
                    ) {
                        Text("Perbarui", maxLines = 1)
                    }
                }
            }
        }

        if (schedule != null) {
            item {
                FrostedLightCard {
                    Text(
                        text = "Jadwal Sholat Hari Ini",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InkDarkTeal
                    )
                    if (schedule.imsak.isNotBlank() || schedule.sunrise.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (schedule.imsak.isNotBlank()) {
                                StatusPill(
                                    text = "Imsak ${schedule.imsak}",
                                    containerColor = InkDarkTeal.copy(alpha = 0.08f),
                                    contentColor = InkDarkTeal
                                )
                            }
                            if (schedule.sunrise.isNotBlank()) {
                                StatusPill(
                                    text = "Terbit ${schedule.sunrise}",
                                    containerColor = InkDarkTeal.copy(alpha = 0.08f),
                                    contentColor = InkDarkTeal
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    PrayerName.entries.forEach { prayer ->
                        val isNext = nextPrayer?.prayer == prayer && !nextPrayer.isTomorrow
                        val isEnabled = settings.isPrayerEnabled(prayer)
                        Surface(
                            color = if (isNext) AccentCobaltSoft else SurfaceSubtle,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = prayerIcon(prayer),
                                        contentDescription = prayer.label,
                                        tint = InkDarkTeal,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column {
                                        Text(
                                            text = prayer.label,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = if (isNext) FontWeight.Bold else FontWeight.SemiBold,
                                            color = InkDarkTeal
                                        )
                                        if (isNext) {
                                            Text(
                                                text = "Berikutnya",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = DockActivePill
                                            )
                                        }
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = schedule.timeFor(prayer),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = InkDarkTeal
                                    )
                                    Switch(
                                        checked = isEnabled,
                                        onCheckedChange = { checked ->
                                            val updatedSet = settings.enabledPrayers.toMutableSet().apply {
                                                if (checked) add(prayer.id) else remove(prayer.id)
                                            }
                                            onUpdateSettings(settings.copy(enabledPrayers = updatedSet))
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = DockActivePill
                                        ),
                                        modifier = Modifier.testTag("prayer_switch_${prayer.id}")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            GlassDarkCard {
                val usingCustom = settings.adzanCustomPath.isNotBlank() && adzanCache.customReady
                val isPlayingNow = !playingAdzanTitle.isNullOrBlank()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = MintGlow, modifier = Modifier.size(20.dp))
                        Text("Audio Adzan Otomatis", style = MaterialTheme.typography.titleMedium, color = TextOnDark)
                    }
                StatusPill(
                    text = if (usingCustom) "Kustom" else "Offline Siap",
                    containerColor = AccentCobaltSoft,
                    contentColor = AccentCobalt
                )
            }

            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Notifikasi langsung memutar Adzan Makkah otomatis tepat saat waktu sholat tiba dan bisa dihentikan kapan saja dari notifikasi atau aplikasi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMutedOnDark,
                    modifier = Modifier.weight(1f).padding(end = 10.dp)
                )
                Switch(
                    checked = settings.adzanEnabled,
                    onCheckedChange = { checked ->
                        val updated = settings.copy(adzanEnabled = checked)
                        onUpdateSettings(updated)
                        onNotify(if (checked) "Adzan otomatis diaktifkan." else "Adzan otomatis dimatikan.")
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = ObsidianBlack
                    ),
                    modifier = Modifier.testTag("prayer_adzan_auto_switch")
                )
            }

            Spacer(Modifier.height(8.dp))
            val sourceSummary = if (usingCustom) {
                "Audio aktif: ${settings.adzanCustomName.ifBlank { "File audio HP" }}"
            } else {
                "Audio aktif: Adzan Makkah bawaan (offline langsung di aplikasi, tanpa kuota internet)."
            }
            Text(sourceSummary, style = MaterialTheme.typography.labelSmall, color = TextMutedOnDark)

            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        if (isPlayingNow) {
                            AdzanPlaybackService.stopAdzan(context)
                            onNotify("Suara adzan dihentikan.")
                        } else {
                            if (!PrayerScheduler.hasNotificationPermission(context) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                val testPrayer = nextPrayer?.prayer ?: PrayerName.DZUHUR
                                AdzanPlaybackService.startAdzan(
                                    context = context,
                                    prayer = testPrayer,
                                    timeStr = nextPrayer?.timeText.orEmpty(),
                                    locationLabel = settings.city,
                                    customPath = settings.adzanCustomPath,
                                    isTest = true
                                )
                            }
                        }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isPlayingNow) Color(0xFFDC2626) else ObsidianBlack,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("prayer_test_adzan_button")
                ) {
                    Icon(
                        imageVector = if (isPlayingNow) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.size(4.dp))
                    Text(
                        text = if (isPlayingNow) "Hentikan Adzan" else "Tes Adzan Makkah",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("prayer_pick_custom_adzan_button")
                ) {
                    Icon(Icons.Rounded.AudioFile, contentDescription = null, tint = MintGlow, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Pilih Audio HP", color = TextOnDark, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            if (usingCustom) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        AdzanAudioManager.clearCustomAudio(context)
                        val updated = settings.copy(adzanCustomPath = "", adzanCustomName = "")
                        onUpdateSettings(updated)
                        adzanCache = AdzanAudioManager.getCacheStatus(context, "")
                        onNotify("Kembali ke Adzan Makkah bawaan.")
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("prayer_reset_adzan_button")
                ) {
                    Text("Kembali ke Adzan Makkah Bawaan", color = TextOnDark, maxLines = 1)
                }
            }
        }
    }

        item {
            GlassDarkCard {
                Text("Pengingat Sebelum Adzan", style = MaterialTheme.typography.titleMedium, color = TextOnDark)
                Text(
                    text = "Pilih kapan notifikasi muncul sebelum waktu sholat tiba.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMutedOnDark,
                    modifier = Modifier.padding(top = 2.dp, bottom = 8.dp)
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PrayerDefaults.LEAD_MINUTE_OPTIONS.forEach { mins ->
                        val selected = settings.leadMinutes == mins
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdateSettings(settings.copy(leadMinutes = mins)) },
                            label = {
                                Text(if (mins == 0) "Tepat waktu" else "$mins mnt sebelum", maxLines = 1)
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ObsidianBlack,
                                selectedLabelColor = Color.White,
                                containerColor = PillSurfaceNeutral,
                                labelColor = InkPrimary
                            )
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Koreksi Waktu (Ihtiyat)",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextOnDark,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Sesuaikan ± menit agar sama persis dengan aplikasi Al-Quran/masjid setempat.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMutedOnDark
                        )
                    }
                    Spacer(Modifier.size(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val next = (settings.minuteOffset - 1).coerceIn(-10, 10)
                                onUpdateSettings(settings.copy(minuteOffset = next))
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier.height(48.dp).testTag("prayer_offset_minus_button")
                        ) {
                            Text("−1", color = TextOnDark, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = when {
                                settings.minuteOffset > 0 -> "+${settings.minuteOffset}m"
                                settings.minuteOffset < 0 -> "${settings.minuteOffset}m"
                                else -> "0m"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MintGlow,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        OutlinedButton(
                            onClick = {
                                val next = (settings.minuteOffset + 1).coerceIn(-10, 10)
                                onUpdateSettings(settings.copy(minuteOffset = next))
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier.height(48.dp).testTag("prayer_offset_plus_button")
                        ) {
                            Text("+1", color = TextOnDark, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            GlassDarkCard {
                Text("Lokasi Jadwal Sholat", style = MaterialTheme.typography.titleMedium, color = TextOnDark)
                Text(
                    text = "Masukkan nama kota di Indonesia atau gunakan deteksi lokasi perangkat.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMutedOnDark,
                    modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
                )

                OutlinedTextField(
                    value = cityDraft,
                    onValueChange = { cityDraft = it },
                    label = { Text("Nama Kota / Kabupaten") },
                    singleLine = true,
                    colors = darkFieldColors,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("prayer_city_input")
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) {
                                fetchCoarseLocationAndApply()
                            } else {
                                locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                            }
                        },
                        enabled = !isLocating,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("prayer_locate_button")
                    ) {
                        if (isLocating) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = MintGlow, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = MintGlow, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Deteksi GPS", color = TextOnDark, maxLines = 1)
                        }
                    }
                    Button(
                        onClick = {
                            val clean = cityDraft.trim().ifBlank { "Jakarta" }
                            val updated = settings.copy(city = clean, useCoordinates = false)
                            onUpdateSettings(updated)
                            onRefresh(updated)
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack, contentColor = Color.White),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("prayer_apply_city_button")
                    ) {
                        Text("Pakai Kota", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PrayerDefaults.POPULAR_INDONESIAN_CITIES.forEach { city ->
                        val selected = !settings.useCoordinates && settings.city.equals(city, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = {
                                cityDraft = city
                                val updated = settings.copy(city = city, useCoordinates = false)
                                onUpdateSettings(updated)
                                onRefresh(updated)
                            },
                            label = { Text(city, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ObsidianBlack,
                                selectedLabelColor = Color.White,
                                containerColor = PillSurfaceNeutral,
                                labelColor = InkPrimary
                            )
                        )
                    }
                }
            }
        }
    }
}

private fun prayerIcon(prayer: PrayerName): ImageVector = when (prayer) {
    PrayerName.SUBUH -> Icons.Rounded.WbTwilight
    PrayerName.DZUHUR -> Icons.Rounded.WbSunny
    PrayerName.ASHAR -> Icons.Rounded.WbSunny
    PrayerName.MAGHRIB -> Icons.Rounded.WbTwilight
    PrayerName.ISYA -> Icons.Rounded.Bedtime
}

@SuppressLint("MissingPermission")
private suspend fun readLastCoarseLocation(context: Context): Triple<Double, Double, String>? =
    withContext(Dispatchers.IO) {
        try {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return@withContext null
            val providers = listOf(
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER,
                LocationManager.GPS_PROVIDER
            )
            var best: Location? = null
            for (provider in providers) {
                val candidate = runCatching { lm.getLastKnownLocation(provider) }.getOrNull() ?: continue
                if (best == null || candidate.time > best.time) {
                    best = candidate
                }
            }
            val loc = best ?: return@withContext null
            val cityName = runCatching {
                @Suppress("DEPRECATION")
                val geocoder = Geocoder(context, Locale("id", "ID"))
                @Suppress("DEPRECATION")
                val addresses = geocoder.getFromLocation(loc.latitude, loc.longitude, 1)
                val addr = addresses?.firstOrNull()
                addr?.subAdminArea ?: addr?.locality ?: addr?.adminArea ?: ""
            }.getOrDefault("")
            Triple(loc.latitude, loc.longitude, cityName)
        } catch (_: Exception) {
            null
        }
    }
