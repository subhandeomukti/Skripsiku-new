package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.CoPresent
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.model.AcademicDocument
import com.example.data.model.ClassRoom
import com.example.data.model.GuidanceStatus
import com.example.data.model.GuidanceSubmission
import com.example.data.model.PresentationSlide
import com.example.data.model.RoomType
import com.example.data.model.StudentSlideDeck
import com.example.data.model.TeachingDeck
import com.example.data.model.TeachingDeckVersion
import com.example.data.model.UserRole
import com.example.ui.theme.AccentCobalt
import com.example.ui.theme.AccentCobaltSoft
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.FrostedLightCard
import com.example.ui.theme.GlassDarkCard
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PillSurfaceNeutral
import com.example.ui.theme.StatusPill
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenSoft
import com.example.ui.theme.SurfacePureWhite

enum class ClassroomTab(val label: String) {
    RUANG("Ruang Live"),
    MATERI("Bank Materi & PPT"),
    BIMBINGAN("Bimbingan & ACC")
}

@Composable
fun ClassroomHubScreen(
    userRole: UserRole,
    currentUserId: String,
    docs: List<AcademicDocument>,
    initialTab: ClassroomTab = ClassroomTab.RUANG,
    liveRooms: List<ClassRoom>,
    myTeachingDecks: List<TeachingDeck>,
    publishedTeachingDecks: List<TeachingDeck>,
    studentDecks: List<StudentSlideDeck>,
    guidanceSubmissions: List<GuidanceSubmission>,
    inspectingDeckVersions: List<TeachingDeckVersion>,
    onLoadDeckVersions: (String) -> Unit,
    onOpenDosenPptGenerator: (TeachingDeck?) -> Unit,
    onOpenDosenRpsTemplate: () -> Unit = {},
    onOpenStudentPptGenerator: (StudentSlideDeck?) -> Unit,
    onCreateClassRoom: (title: String, course: String, type: RoomType, deck: TeachingDeck?, dataSaver: Boolean, externalUrl: String) -> Unit,
    onJoinRoom: (ClassRoom) -> Unit,
    onJoinRoomByCode: (String) -> Unit,
    onEndAndDeleteRoom: (ClassRoom) -> Unit = {},
    onResetAllRooms: () -> Unit = {},
    onDeleteTeachingDeck: (String) -> Unit,
    onDeleteStudentDeck: (String) -> Unit,
    onExportPptx: (title: String, subtitle: String, slides: List<PresentationSlide>) -> Unit,
    onExportSlidePdf: (title: String, subtitle: String, slides: List<PresentationSlide>) -> Unit,
    onSubmitGuidance: (doc: AcademicDocument, dosenEmail: String, chapter: String, note: String) -> Unit,
    onReviewGuidance: (submissionId: String, status: GuidanceStatus, feedback: String) -> Unit,
    onNotify: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var roomCodeDraft by remember { mutableStateOf("") }
    var showCreateRoomDialog by remember { mutableStateOf(false) }
    var versionDialogDeck by remember { mutableStateOf<TeachingDeck?>(null) }
    var guidanceDoc by remember(docs) { mutableStateOf(docs.firstOrNull()) }
    var guidanceDosenEmail by remember { mutableStateOf("") }
    var guidanceChapter by remember { mutableStateOf("") }
    var guidanceNote by remember { mutableStateOf("") }
    var reviewingItem by remember { mutableStateOf<GuidanceSubmission?>(null) }
    var reviewFeedbackDraft by remember { mutableStateOf("") }
    var roomPendingDelete by remember { mutableStateOf<ClassRoom?>(null) }
    var showResetAllRoomsDialog by remember { mutableStateOf(false) }
    val activeRooms = remember(liveRooms) { liveRooms.filter { it.isLive } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("classroom_hub_back_button")) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Kembali", tint = InkPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (userRole.isDosenOrAdmin) "Ruang Dosen & Bahan Ajar" else "Gabung Ruang Kelas",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary
                    )
                    Text(
                        text = if (userRole.isDosenOrAdmin) {
                            "Buat room kelas, PPT RPS, presenter live & ACC bimbingan"
                        } else {
                            "Akses room yang dibuat Dosen, lihat materi & PPT otomatis"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                }
                StatusPill(
                    text = userRole.label,
                    containerColor = if (userRole.isDosenOrAdmin) AccentCobaltSoft else SuccessGreenSoft,
                    contentColor = if (userRole.isDosenOrAdmin) AccentCobalt else SuccessGreen
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ClassroomTab.entries.forEach { tab ->
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        label = { Text(tab.label, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ObsidianBlack,
                            selectedLabelColor = Color.White,
                            containerColor = PillSurfaceNeutral,
                            labelColor = InkPrimary
                        ),
                        modifier = Modifier.height(48.dp).testTag("classroom_tab_${tab.name.lowercase()}")
                    )
                }
            }
        }

        when (activeTab) {
            ClassroomTab.RUANG -> {
                if (userRole.isDosenOrAdmin) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = ObsidianBlack,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = Color(0xFF9ED8C8))
                                    Text("Alur Satu Pintu Dosen", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                                Text(
                                    text = "Susun PPT dari RPS -> pratinjau/edit -> tekan \"Mulai Kelas\" untuk langsung masuk ke Synced Slide Presenter lengkap dengan kamera on/off dan chat kelas.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFD1D5DB)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = { onOpenDosenPptGenerator(null) },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = ObsidianBlack),
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("hub_dosen_create_ppt_button")
                                    ) {
                                        Icon(Icons.Rounded.Slideshow, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.size(6.dp))
                                        Text("Buat PPT RPS", fontWeight = FontWeight.Bold, maxLines = 1)
                                    }
                                    Button(
                                        onClick = { showCreateRoomDialog = true },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(containerColor = AccentCobalt, contentColor = Color.White),
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("hub_create_room_button")
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.size(6.dp))
                                        Text("Buka Ruang", fontWeight = FontWeight.Bold, maxLines = 1)
                                    }
                                }
                                OutlinedButton(
                                    onClick = onOpenDosenRpsTemplate,
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("hub_dosen_create_rps_doc_button")
                                ) {
                                    Icon(Icons.Rounded.Description, contentDescription = "Buat Dokumen RPS OBE", modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text("Buat Dokumen RPS & OBE (Khusus Dosen)", fontWeight = FontWeight.SemiBold, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                item {
                    FrostedLightCard {
                        Text(
                            text = if (userRole.isDosenOrAdmin) "Gabung Ruang via Kode" else "Masuk Ruang Kelas Dosen",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary
                        )
                        if (!userRole.isDosenOrAdmin) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Ruang kelas dibuat oleh Dosen. Masukkan kode ruang dari Dosen atau pilih sesi aktif di bawah.",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSecondary
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = roomCodeDraft,
                                onValueChange = { roomCodeDraft = it.uppercase() },
                                label = { Text("Contoh: SK-7X29P") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("join_room_code_input")
                            )
                            Button(
                                onClick = {
                                    if (roomCodeDraft.isBlank()) onNotify("Masukkan kode ruang terlebih dahulu.")
                                    else onJoinRoomByCode(roomCodeDraft)
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack, contentColor = Color.White),
                                modifier = Modifier.height(48.dp).testTag("join_room_code_button")
                            ) {
                                Icon(Icons.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("Gabung")
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Ruang Kuliah & Bimbingan Aktif (${activeRooms.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        if (userRole.isDosenOrAdmin && activeRooms.isNotEmpty()) {
                            TextButton(
                                onClick = { showResetAllRoomsDialog = true },
                                modifier = Modifier.testTag("hub_reset_all_rooms_button")
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = CoralAlert, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("Reset Semua", color = CoralAlert, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                if (activeRooms.isEmpty()) {
                    item {
                        GlassDarkCard {
                            Text("Belum ada sesi kuliah/bimbingan aktif saat ini.", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                        }
                    }
                } else {
                    items(activeRooms, key = { it.id }) { room ->
                        val canManageRoom = userRole == UserRole.ADMIN || (userRole.isDosenOrAdmin && room.hostUid == currentUserId)
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = SurfacePureWhite,
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.fillMaxWidth().clickable { onJoinRoom(room) }.testTag("live_room_card_${room.roomCode}")
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    StatusPill(
                                        text = "LIVE · ${room.roomCode}",
                                        containerColor = SuccessGreenSoft,
                                        contentColor = SuccessGreen
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        StatusPill(
                                            text = if (room.isLocked) "Terkunci" else room.parsedType.label,
                                            containerColor = if (room.isLocked) Color(0xFFFEE2E2) else AccentCobaltSoft,
                                            contentColor = if (room.isLocked) CoralAlert else AccentCobalt
                                        )
                                        if (canManageRoom) {
                                            IconButton(
                                                onClick = { roomPendingDelete = room },
                                                modifier = Modifier.testTag("hub_delete_room_${room.roomCode}")
                                            ) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hentikan & hapus ruang", tint = CoralAlert)
                                            }
                                        }
                                    }
                                }
                                Text(room.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = InkPrimary)
                                Text(
                                    text = "${room.courseName.ifBlank { "Kelas Umum" }} · Pengampu: ${room.hostName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                                if (room.activeDeckTitle.isNotBlank()) {
                                    Text("Slide Aktif: ${room.activeDeckTitle} (Slide ${room.currentSlideIndex + 1})", style = MaterialTheme.typography.labelSmall, color = AccentCobalt)
                                }
                                Button(
                                    onClick = { onJoinRoom(room) },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack, contentColor = Color.White),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.MeetingRoom, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text(if (room.hostUid == currentUserId) "Masuk Sebagai Host" else "Masuk Ruang")
                                }
                            }
                        }
                    }
                }
            }

            ClassroomTab.MATERI -> {
                if (userRole.isDosenOrAdmin) {
                    item {
                        FrostedLightCard {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Bank Materi Dosen (Pertemuan 1–16)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = InkPrimary)
                                    Text("Simpan lintas semester dengan riwayat versi & ekspor .pptx/.pdf.", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = onOpenDosenRpsTemplate,
                                        shape = CircleShape,
                                        modifier = Modifier.height(48.dp).testTag("hub_materi_rps_template_button")
                                    ) {
                                        Text("RPS OBE", maxLines = 1)
                                    }
                                    Button(
                                        onClick = { onOpenDosenPptGenerator(null) },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack, contentColor = Color.White),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text("PPT Baru")
                                    }
                                }
                            }
                        }
                    }

                    if (myTeachingDecks.isEmpty()) {
                        item {
                            GlassDarkCard {
                                Text("Belum ada bahan ajar tersimpan. Ketuk Baru untuk membuat PPT otomatis dari RPS.", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                            }
                        }
                    } else {
                        items(myTeachingDecks, key = { it.id }) { deck ->
                            TeachingDeckCard(
                                deck = deck,
                                isOwner = true,
                                onEdit = { onOpenDosenPptGenerator(deck) },
                                onStartClass = {
                                    onCreateClassRoom(
                                        deck.title,
                                        deck.courseName,
                                        RoomType.KULIAH,
                                        deck,
                                        false,
                                        ""
                                    )
                                },
                                onShowVersions = {
                                    onLoadDeckVersions(deck.id)
                                    versionDialogDeck = deck
                                },
                                onExportPptx = { onExportPptx(deck.title, deck.courseName, deck.parsedSlides) },
                                onExportPdf = { onExportSlidePdf(deck.title, deck.courseName, deck.parsedSlides) },
                                onDelete = { onDeleteTeachingDeck(deck.id) }
                            )
                        }
                    }
                } else {
                    // Mahasiswa UI: isolated Student Slide Decks + read-only Published Dosen Decks
                    item {
                        FrostedLightCard {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Slide Presentasi Saya (Terisolasi)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = InkPrimary)
                                    Text("Ubah Skripsi/Makalah/Jurnal Anda menjadi PPT Sempro, Sidang, atau Kelompok.", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                                }
                                Button(
                                    onClick = { onOpenStudentPptGenerator(null) },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack, contentColor = Color.White),
                                    modifier = Modifier.height(48.dp).testTag("hub_student_create_ppt_button")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text("Buat PPT")
                                }
                            }
                        }
                    }

                    if (studentDecks.isEmpty()) {
                        item {
                            GlassDarkCard {
                                Text("Belum ada deck presentasi mahasiswa. Ketuk Buat PPT untuk mengubah naskah Anda menjadi slide.", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                            }
                        }
                    } else {
                        items(studentDecks, key = { it.id }) { deck ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = SurfacePureWhite,
                                border = BorderStroke(1.dp, HairlineBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        StatusPill(text = deck.parsedPurpose.label, containerColor = AccentCobaltSoft, contentColor = AccentCobalt)
                                        IconButton(onClick = { onDeleteStudentDeck(deck.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus slide", tint = CoralAlert)
                                        }
                                    }
                                    Text(deck.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = InkPrimary)
                                    Text("Sumber: ${deck.sourceDocTitle} · ${deck.slideCount} slide", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = { onOpenStudentPptGenerator(deck) }, shape = CircleShape, modifier = Modifier.weight(1f).height(48.dp)) {
                                            Text("Edit", color = InkPrimary)
                                        }
                                        OutlinedButton(onClick = { onExportPptx(deck.title, deck.parsedPurpose.label, deck.parsedSlides) }, shape = CircleShape, modifier = Modifier.weight(1f).height(48.dp)) {
                                            Text(".PPTX", color = InkPrimary)
                                        }
                                        OutlinedButton(onClick = { onExportSlidePdf(deck.title, deck.parsedPurpose.label, deck.parsedSlides) }, shape = CircleShape, modifier = Modifier.weight(1f).height(48.dp)) {
                                            Text("PDF", color = InkPrimary)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Spacer(Modifier.height(4.dp))
                        Text("Materi Kuliah dari Dosen (${publishedTeachingDecks.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = InkPrimary)
                    }

                    items(publishedTeachingDecks, key = { it.id }) { deck ->
                        TeachingDeckCard(
                            deck = deck,
                            isOwner = false,
                            onEdit = {},
                            onStartClass = {},
                            onShowVersions = {},
                            onExportPptx = { onExportPptx(deck.title, deck.courseName, deck.parsedSlides) },
                            onExportPdf = { onExportSlidePdf(deck.title, deck.courseName, deck.parsedSlides) },
                            onDelete = {}
                        )
                    }
                }
            }

            ClassroomTab.BIMBINGAN -> {
                if (!userRole.isDosenOrAdmin) {
                    item {
                        FrostedLightCard {
                            Text("Ajukan Naskah untuk Bimbingan & ACC", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = InkPrimary)
                            Spacer(Modifier.height(6.dp))
                            if (docs.isEmpty()) {
                                Text("Buat draf naskah terlebih dahulu di Beranda agar dapat diajukan ke dosen pembimbing.", style = MaterialTheme.typography.bodySmall, color = CoralAlert)
                            } else {
                                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    docs.forEach { doc ->
                                        FilterChip(
                                            selected = guidanceDoc?.id == doc.id,
                                            onClick = { guidanceDoc = doc },
                                            label = { Text(doc.title.take(26), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                            modifier = Modifier.height(48.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = guidanceDosenEmail,
                                    onValueChange = { guidanceDosenEmail = it },
                                    label = { Text("Email Dosen Pembimbing (opsional)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = guidanceChapter,
                                    onValueChange = { guidanceChapter = it },
                                    label = { Text("Bagian / Bab Diajukan (mis. BAB I–III)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = guidanceNote,
                                    onValueChange = { guidanceNote = it },
                                    label = { Text("Catatan untuk Dosen") },
                                    minLines = 2,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        val doc = guidanceDoc
                                        if (doc == null) onNotify("Pilih naskah terlebih dahulu.")
                                        else {
                                            onSubmitGuidance(doc, guidanceDosenEmail, guidanceChapter.ifBlank { "Seluruh Naskah" }, guidanceNote)
                                            guidanceChapter = ""
                                            guidanceNote = ""
                                        }
                                    },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack, contentColor = Color.White),
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("submit_guidance_button")
                                ) {
                                    Icon(Icons.Rounded.AssignmentTurnedIn, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text("Kirim ke Antrean Bimbingan", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = if (userRole.isDosenOrAdmin) "Antrean Bimbingan Mahasiswa (${guidanceSubmissions.size})" else "Riwayat Pengajuan Bimbingan Saya (${guidanceSubmissions.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary
                    )
                }

                items(guidanceSubmissions, key = { it.id }) { sub ->
                    val statusColor = when (sub.parsedStatus) {
                        GuidanceStatus.ACC -> SuccessGreenSoft to SuccessGreen
                        GuidanceStatus.REVISI -> AmberSoft to AmberGold
                        GuidanceStatus.MENUNGGU -> AccentCobaltSoft to AccentCobalt
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = SurfacePureWhite,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                StatusPill(text = sub.parsedStatus.label, containerColor = statusColor.first, contentColor = statusColor.second)
                                Text(sub.targetChapter.ifBlank { sub.docType }, style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                            }
                            Text(sub.docTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = InkPrimary)
                            Text("Mahasiswa: ${sub.studentName} (${sub.studentEmail})", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                            if (sub.studentNote.isNotBlank()) {
                                Text("Catatan Mahasiswa: ${sub.studentNote}", style = MaterialTheme.typography.bodySmall, color = InkPrimary)
                            }
                            if (sub.dosenFeedback.isNotBlank()) {
                                Text("Feedback Dosen (${sub.reviewedByName}): ${sub.dosenFeedback}", style = MaterialTheme.typography.bodySmall, color = AccentCobalt)
                            }
                            if (userRole.isDosenOrAdmin) {
                                Button(
                                    onClick = {
                                        reviewingItem = sub
                                        reviewFeedbackDraft = sub.dosenFeedback
                                    },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack, contentColor = Color.White),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Text("Review & Beri Status (Revisi / ACC)")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateRoomDialog && userRole.isDosenOrAdmin) {
        CreateClassRoomDialog(
            decks = myTeachingDecks,
            onDismiss = { showCreateRoomDialog = false },
            onConfirm = { title, course, type, deck, saver, extUrl ->
                showCreateRoomDialog = false
                onCreateClassRoom(title, course, type, deck, saver, extUrl)
            }
        )
    }

    roomPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { roomPendingDelete = null },
            title = { Text("Hentikan & Hapus Ruang?") },
            text = {
                Text(
                    "Ruang \"${target.title}\" (${target.roomCode}) akan langsung dihentikan dan otomatis hilang dari semua mahasiswa.",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        roomPendingDelete = null
                        onEndAndDeleteRoom(target)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralAlert, contentColor = Color.White),
                    modifier = Modifier.height(48.dp)
                ) { Text("Hentikan & Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { roomPendingDelete = null }, modifier = Modifier.height(48.dp)) {
                    Text("Batal")
                }
            }
        )
    }

    if (showResetAllRoomsDialog && userRole.isDosenOrAdmin) {
        AlertDialog(
            onDismissRequest = { showResetAllRoomsDialog = false },
            title = { Text("Reset Semua Ruang Kuliah?") },
            text = {
                Text(
                    "Semua ruang kuliah aktif yang dapat Anda kelola (${activeRooms.size} ruang) akan langsung dihentikan dan dihapus sehingga otomatis hilang dari tampilan mahasiswa.",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetAllRoomsDialog = false
                        onResetAllRooms()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralAlert, contentColor = Color.White),
                    modifier = Modifier.height(48.dp)
                ) { Text("Reset Semua") }
            },
            dismissButton = {
                TextButton(onClick = { showResetAllRoomsDialog = false }, modifier = Modifier.height(48.dp)) {
                    Text("Batal")
                }
            }
        )
    }

    versionDialogDeck?.let { deck ->
        AlertDialog(
            onDismissRequest = { versionDialogDeck = null },
            title = { Text("Riwayat Versi: ${deck.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (inspectingDeckVersions.isEmpty()) {
                        Text("Belum ada snapshot versi tambahan.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        inspectingDeckVersions.take(6).forEach { v ->
                            Surface(color = PillSurfaceNeutral, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("Versi v${v.version}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                    Text(v.note.ifBlank { "Pembaruan materi" }, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { versionDialogDeck = null }) { Text("Tutup") } }
        )
    }

    reviewingItem?.let { item ->
        AlertDialog(
            onDismissRequest = { reviewingItem = null },
            title = { Text("Review Bimbingan: ${item.studentName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(item.docTitle, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = reviewFeedbackDraft,
                        onValueChange = { reviewFeedbackDraft = it },
                        label = { Text("Catatan Revisi / Pengesahan ACC") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onReviewGuidance(item.id, GuidanceStatus.ACC, reviewFeedbackDraft.ifBlank { "Disetujui (ACC)." })
                        reviewingItem = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen, contentColor = Color.White),
                    modifier = Modifier.height(48.dp)
                ) { Text("ACC") }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        onReviewGuidance(item.id, GuidanceStatus.REVISI, reviewFeedbackDraft.ifBlank { "Mohon perbaiki sesuai catatan." })
                        reviewingItem = null
                    },
                    modifier = Modifier.height(48.dp)
                ) { Text("Perlu Revisi") }
            }
        )
    }
}

@Composable
private fun TeachingDeckCard(
    deck: TeachingDeck,
    isOwner: Boolean,
    onEdit: () -> Unit,
    onStartClass: () -> Unit,
    onShowVersions: () -> Unit,
    onExportPptx: () -> Unit,
    onExportPdf: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SurfacePureWhite,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                StatusPill(
                    text = "Pertemuan ${deck.meetingNumber} · v${deck.version}",
                    containerColor = AccentCobaltSoft,
                    contentColor = AccentCobalt
                )
                if (isOwner) {
                    Row {
                        IconButton(onClick = onShowVersions) {
                            Icon(Icons.Rounded.History, contentDescription = "Riwayat versi", tint = InkPrimary)
                        }
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Sunting materi", tint = InkPrimary)
                        }
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus materi", tint = CoralAlert)
                        }
                    }
                }
            }
            Text(deck.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = InkPrimary)
            Text(
                text = "${deck.courseName} · ${deck.parsedStyle.label} · ${deck.slideCount} slide",
                style = MaterialTheme.typography.labelSmall,
                color = InkSecondary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onExportPdf, shape = CircleShape, modifier = Modifier.weight(1f).height(48.dp)) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("PDF", color = InkPrimary)
                }
                OutlinedButton(onClick = onExportPptx, shape = CircleShape, modifier = Modifier.weight(1f).height(48.dp)) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(".PPTX", color = InkPrimary)
                }
                if (isOwner) {
                    Button(
                        onClick = onStartClass,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen, contentColor = Color.White),
                        modifier = Modifier.weight(1.2f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Mulai")
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateClassRoomDialog(
    decks: List<TeachingDeck>,
    onDismiss: () -> Unit,
    onConfirm: (title: String, course: String, type: RoomType, deck: TeachingDeck?, dataSaver: Boolean, externalUrl: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var course by remember { mutableStateOf("") }
    var roomType by remember { mutableStateOf(RoomType.KULIAH) }
    var selectedDeck by remember { mutableStateOf(decks.firstOrNull()) }
    var dataSaverDefault by remember { mutableStateOf(false) }
    var externalCallUrl by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Buka Ruang Kuliah / Bimbingan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Judul Sesi / Topik") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = course, onValueChange = { course = it }, label = { Text("Mata Kuliah / Prodi") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RoomType.entries.forEach { rt ->
                        FilterChip(
                            selected = roomType == rt,
                            onClick = { roomType = rt },
                            label = { Text(rt.label) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
                if (decks.isNotEmpty()) {
                    Text("Pilih Slide Bank Materi (opsional)", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        decks.forEach { d ->
                            FilterChip(
                                selected = selectedDeck?.id == d.id,
                                onClick = { selectedDeck = if (selectedDeck?.id == d.id) null else d },
                                label = { Text("P${d.meetingNumber}: ${d.title.take(18)}") },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Default Hemat Data (Audio-Only)", style = MaterialTheme.typography.labelMedium)
                    Switch(checked = dataSaverDefault, onCheckedChange = { dataSaverDefault = it })
                }
                OutlinedTextField(
                    value = externalCallUrl,
                    onValueChange = { externalCallUrl = it },
                    label = { Text("Link WebRTC SFU / Call (opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val chosen = selectedDeck
                    onConfirm(
                        title.ifBlank { chosen?.title ?: "${roomType.label} ${BuildConfig.APP_DISPLAY_NAME}" },
                        course.ifBlank { chosen?.courseName.orEmpty() },
                        roomType,
                        chosen,
                        dataSaverDefault,
                        externalCallUrl
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack, contentColor = Color.White),
                modifier = Modifier.height(48.dp)
            ) { Text("Mulai Sesi") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
