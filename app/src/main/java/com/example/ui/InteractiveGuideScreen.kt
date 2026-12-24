package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.ui.theme.AccentCobalt
import com.example.ui.theme.AccentCobaltSoft
import com.example.ui.theme.FrostedMintElevated
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.GlassDarkPanel
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HairlineBorderStrong
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LuminousBlue
import com.example.ui.theme.LuminousBlueDeep
import com.example.ui.theme.LuminousBlueLight
import com.example.ui.theme.MintGlow
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SurfaceSubtle
import com.example.ui.theme.TextMutedOnDark
import com.example.ui.theme.TextOnDark
import kotlinx.coroutines.launch

enum class GuideActionTarget {
    NONE,
    JOURNAL_IAZ,
    NEW_MAKALAH,
    RESEARCH,
    EXPORT
}

private data class GuideSlideItem(
    val id: String,
    val badge: String,
    val title: String,
    val subtitle: String,
    val steps: List<String>,
    val ctaLabel: String?,
    val target: GuideActionTarget
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun InteractiveGuideScreen(
    onBack: () -> Unit,
    onNavigateTarget: (GuideActionTarget) -> Unit
) {
    BackHandler { onBack() }

    val slides = remember {
        listOf(
            GuideSlideItem(
                id = "overview",
                badge = "MULAI CEPAT",
                title = "Alur Lengkap ${BuildConfig.APP_DISPLAY_NAME}",
                subtitle = "Geser kartu ke kanan atau kiri untuk melihat contoh tiap fitur utama dalam menyusun karya ilmiah yang rapi.",
                steps = listOf(
                    "Pilih jenis naskah: Jurnal Baitul Hikmah atau Makalah (tanpa abstrak).",
                    "Kumpulkan referensi ilmiah asli dan tinjau tabel Matriks Bukti.",
                    "Susun draf terstruktur lalu ekspor ke PDF, DOCX, atau HTML."
                ),
                ctaLabel = null,
                target = GuideActionTarget.NONE
            ),
            GuideSlideItem(
                id = "journal",
                badge = "JURNAL RESMI",
                title = "Buat Jurnal Baitul Hikmah",
                subtitle = "Template resmi Institut KH Abu Zairi otomatis diterapkan dengan standar EYD V, sitasi APA 7, dan target 5.000-7.000 kata.",
                steps = listOf(
                    "Buka menu Jurnal Baitul Hikmah dari Beranda lalu masukkan judul.",
                    "Abstrak otomatis ditulis dwibahasa (Georgia 10 pt italic 1 spasi) tanpa sitasi dan Kata Kunci 3-5 frase.",
                    "Daftar Pustaka hanya memuat sumber yang disitasi dan diurutkan alfabetis A-Z."
                ),
                ctaLabel = "Coba Buat Jurnal",
                target = GuideActionTarget.JOURNAL_IAZ
            ),
            GuideSlideItem(
                id = "makalah",
                badge = "TUGAS KULIAH",
                title = "Buat Makalah (Tanpa Abstrak)",
                subtitle = "Susunan bab otomatis mengikuti standar makalah kampus lengkap dengan Kata Pengantar dan Daftar Isi.",
                steps = listOf(
                    "Ketuk kartu Makalah baru di Beranda dan isi identitas mata kuliah serta dosen.",
                    "Isi 3 poin pada 1.2 Rumusan Masalah; subbab 2.1-2.3 otomatis menyesuaikan.",
                    "Cek halaman Daftar Isi, Kesimpulan, dan Saran sebelum mengekspor."
                ),
                ctaLabel = "Coba Buat Makalah",
                target = GuideActionTarget.NEW_MAKALAH
            ),
            GuideSlideItem(
                id = "research",
                badge = "SUMBER ASLI",
                title = "Riset & Matriks Bukti",
                subtitle = "Cari jurnal primer gratis dari OpenAlex, Semantic Scholar, Crossref, dan SINTA lalu bandingkan temuan dalam satu tabel.",
                steps = listOf(
                    "Masukkan topik riset untuk mencari artikel ilmiah terverifikasi 10 tahun terakhir.",
                    "Buka tab Matriks Bukti untuk membandingkan metode, sampel, dan hasil studi.",
                    "Ketuk tautan DOI atau PDF Gratis untuk membaca sumber asli sebelum menyitasi."
                ),
                ctaLabel = "Coba Riset Referensi",
                target = GuideActionTarget.RESEARCH
            ),
            GuideSlideItem(
                id = "export",
                badge = "SIAP KUMPUL",
                title = "Ekspor PDF, DOCX, & HTML",
                subtitle = "Seluruh tabel Markdown otomatis diubah menjadi tabel asli bergaris rapi dengan judul Table 1. dan Sumber rata kiri.",
                steps = listOf(
                    "Buka tab Ekspor untuk meninjau pratinjau halaman sebelum menyimpan file.",
                    "Pilih PDF untuk siap cetak, DOCX untuk diedit ulang di Word, atau HTML untuk dibagikan.",
                    "Gunakan menu Bagikan untuk mengirim hasil langsung ke WhatsApp, Drive, atau email."
                ),
                ctaLabel = "Buka Menu Ekspor",
                target = GuideActionTarget.EXPORT
            )
        )
    }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { slides.size })
    val scope = rememberCoroutineScope()
    val isFirst = pagerState.currentPage == 0
    val isLast = pagerState.currentPage == slides.lastIndex

    Box(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(top = 8.dp, bottom = 14.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("guide_back_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowBack,
                        contentDescription = "Kembali ke Beranda",
                        tint = TextOnDark
                    )
                }
                Text(
                    text = "Panduan ${BuildConfig.APP_DISPLAY_NAME}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextOnDark,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
                Surface(
                    color = GlassDarkPanel.copy(alpha = 0.78f),
                    shape = CircleShape,
                    modifier = Modifier.border(1.dp, GlassBorderLight.copy(alpha = 0.35f), CircleShape)
                ) {
                    Text(
                        text = "${pagerState.currentPage + 1} / ${slides.size}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MintGlow,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            // Swipeable visual guide cards
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = 16.dp),
                pageSpacing = 12.dp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                val slide = slides[page]
                GuideSlideCard(
                    slide = slide,
                    onActionClick = {
                        if (slide.target != GuideActionTarget.NONE) {
                            onNavigateTarget(slide.target)
                        }
                    }
                )
            }

            Spacer(Modifier.height(12.dp))

            // Animated dot indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(slides.size) { idx ->
                    val selected = pagerState.currentPage == idx
                    val width by animateDpAsState(
                        targetValue = if (selected) 26.dp else 8.dp,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "guide_dot_width"
                    )
                    val color by animateColorAsState(
                        targetValue = if (selected) ObsidianBlack else HairlineBorderStrong,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "guide_dot_color"
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .height(8.dp)
                            .width(width)
                            .clip(CircleShape)
                            .background(color)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Bottom navigation controls (min 48.dp touch target)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        if (!isFirst) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                        } else {
                            onBack()
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("guide_prev_button")
                ) {
                    Text(
                        text = if (isFirst) "Tutup" else "Sebelumnya",
                        color = TextOnDark,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }

                Button(
                    onClick = {
                        if (!isLast) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        } else {
                            onBack()
                        }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ObsidianBlack,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1.2f)
                        .height(48.dp)
                        .testTag("guide_next_button")
                ) {
                    Text(
                        text = if (isLast) "Selesai" else "Lanjut",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    if (!isLast) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GuideSlideCard(
    slide: GuideSlideItem,
    onActionClick: () -> Unit
) {
    LiquidGlassCard(
        shape = RoundedCornerShape(26.dp),
        padding = 16.dp,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Badge pill
            Surface(
                color = AccentCobaltSoft,
                shape = CircleShape,
                modifier = Modifier.border(1.dp, AccentCobalt.copy(alpha = 0.3f), CircleShape)
            ) {
                Text(
                    text = slide.badge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = AccentCobalt,
                    letterSpacing = 0.8.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            // Visual mock preview card (light surface with pure black ink for crisp readability)
            Surface(
                color = FrostedMintElevated,
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFFDCE6F2), RoundedCornerShape(18.dp))
            ) {
                Box(modifier = Modifier.padding(14.dp)) {
                    when (slide.id) {
                        "overview" -> OverviewMockPreview()
                        "journal" -> JournalMockPreview()
                        "makalah" -> MakalahMockPreview()
                        "research" -> ResearchMatrixMockPreview()
                        "export" -> ExportMockPreview()
                    }
                }
            }

            // Title & subtitle
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = slide.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextOnDark
                )
                Text(
                    text = slide.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMutedOnDark,
                    lineHeight = 19.sp
                )
            }

            // Step-by-step checklist
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                slide.steps.forEachIndexed { idx, stepText ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SurfaceSubtle, RoundedCornerShape(12.dp))
                            .border(1.dp, HairlineBorder, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(ObsidianBlack),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${idx + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Text(
                            text = stepText,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextOnDark,
                            lineHeight = 18.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (slide.ctaLabel != null && slide.target != GuideActionTarget.NONE) {
                Spacer(Modifier.height(2.dp))
                Button(
                    onClick = onActionClick,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ObsidianBlack,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("guide_cta_${slide.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = slide.ctaLabel,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun OverviewMockPreview() {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Ringkasan Alur Penulisan",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = Color.Black
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MiniFlowNode(Icons.Rounded.Description, "1. Pilih\nNaskah", Color(0xFFDBEAFE))
            Text(">", fontWeight = FontWeight.Bold, color = Color.Black)
            MiniFlowNode(Icons.Rounded.MenuBook, "2. Riset\nSumber", Color(0xFFE9F2E9))
            Text(">", fontWeight = FontWeight.Bold, color = Color.Black)
            MiniFlowNode(Icons.Rounded.PictureAsPdf, "3. Ekspor\nDokumen", Color(0xFFFEF3C7))
        }
        HorizontalDivider(color = Color(0xFFE2E8F0))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MiniTagChip("EYD V")
            MiniTagChip("APA 7")
            MiniTagChip("Sumber Asli")
            MiniTagChip("Tabel Rapi")
        }
    }
}

@Composable
private fun JournalMockPreview() {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Mini Baitul Hikmah green masthead
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF006B00), RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "JURNAL BAITUL HIKMAH",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
                Text(
                    text = "Institut KH Abu Zairi · APA 7",
                    color = Color(0xFFE9F2E9),
                    fontSize = 8.5.sp
                )
            }
            Surface(color = Color.White, shape = RoundedCornerShape(4.dp)) {
                Text(
                    text = "5.000-7.000 kata",
                    color = Color.Black,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.sp,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                )
            }
        }
        Text(
            text = "Abstract:",
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = Color.Black,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = "This study aims to examine the research problem using normative legal method and presents clear findings without in-text citations...",
            fontFamily = FontFamily.Serif,
            fontStyle = FontStyle.Italic,
            fontSize = 9.5.sp,
            lineHeight = 12.sp,
            color = Color.Black,
            textAlign = TextAlign.Justify
        )
        Text(
            text = "Keywords: hukum ekonomi syariah, literasi keuangan, regulasi digital",
            fontFamily = FontFamily.Serif,
            fontSize = 9.sp,
            color = Color.Black
        )
        HorizontalDivider(color = Color(0xFFE2E8F0))
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            MiniTagChip("Pendahuluan")
            MiniTagChip("Metode")
            MiniTagChip("Pembahasan")
            MiniTagChip("Kesimpulan")
        }
    }
}

@Composable
private fun MakalahMockPreview() {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Struktur Makalah Kampus",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )
            Surface(color = Color(0xFFDBEAFE), shape = RoundedCornerShape(6.dp)) {
                Text(
                    text = "Tanpa Abstrak",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
        PreviewOutlineRow("AWAL", "Kata Pengantar & Daftar Isi otomatis")
        PreviewOutlineRow("BAB I", "1.1 Latar Belakang > 1.4 Metode")
        PreviewOutlineRow("BAB II", "2.1, 2.2, 2.3 selaras Rumusan Masalah")
        PreviewOutlineRow("BAB III", "3.1 Kesimpulan & 3.2 Saran")
        PreviewOutlineRow("AKHIR", "Daftar Pustaka terverifikasi")
    }
}

@Composable
private fun ResearchMatrixMockPreview() {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MiniTagChip("OpenAlex")
            MiniTagChip("Semantic Scholar")
            MiniTagChip("Crossref")
            MiniTagChip("SINTA")
        }
        // Mini Evidence Matrix table
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFF1F2937), RoundedCornerShape(6.dp))
                .clip(RoundedCornerShape(6.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFE9F2E9))
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Text("Studi", fontWeight = FontWeight.Bold, fontSize = 9.sp, color = Color.Black, modifier = Modifier.weight(1f))
                Text("Metode", fontWeight = FontWeight.Bold, fontSize = 9.sp, color = Color.Black, modifier = Modifier.weight(1f))
                Text("Temuan", fontWeight = FontWeight.Bold, fontSize = 9.sp, color = Color.Black, modifier = Modifier.weight(1.3f))
            }
            HorizontalDivider(color = Color(0xFF1F2937))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Text("Ulum (2023)", fontSize = 8.5.sp, color = Color.Black, modifier = Modifier.weight(1f))
                Text("Normatif", fontSize = 8.5.sp, color = Color.Black, modifier = Modifier.weight(1f))
                Text("Klausul denda perlu akad jelas", fontSize = 8.5.sp, color = Color.Black, modifier = Modifier.weight(1.3f))
            }
            HorizontalDivider(color = Color(0xFFD1D5DB))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFF8FAFC))
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Text("Firdaus (2024)", fontSize = 8.5.sp, color = Color.Black, modifier = Modifier.weight(1f))
                Text("Survei", fontSize = 8.5.sp, color = Color.Black, modifier = Modifier.weight(1f))
                Text("Literasi menekan risiko utang", fontSize = 8.5.sp, color = Color.Black, modifier = Modifier.weight(1.3f))
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Rounded.Verified, contentDescription = null, tint = Color(0xFF1D4ED8), modifier = Modifier.size(14.dp))
            Text(
                text = "Prioritas sumber primer 10 tahun terakhir & PDF Gratis",
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium,
                color = Color.Black
            )
        }
    }
}

@Composable
private fun ExportMockPreview() {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ExportFormatBadge(Icons.Rounded.PictureAsPdf, "PDF", "Siap Cetak", Color(0xFFFEE2E2), Modifier.weight(1f))
            ExportFormatBadge(Icons.Rounded.Description, "DOCX", "Edit di Word", Color(0xFFDBEAFE), Modifier.weight(1f))
            ExportFormatBadge(Icons.Rounded.Code, "HTML", "Siap Kirim", Color(0xFFE9F2E9), Modifier.weight(1f))
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White, RoundedCornerShape(8.dp))
                .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(8.dp))
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(Icons.Rounded.TableChart, contentDescription = null, tint = Color.Black, modifier = Modifier.size(13.dp))
                Text(
                    text = "Table 1. Perbandingan Aspek Kajian",
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    color = Color.Black
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .background(Color(0xFFE9F2E9), RoundedCornerShape(3.dp))
                    .border(0.8.dp, Color(0xFF1F2937), RoundedCornerShape(3.dp))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .background(Color.White, RoundedCornerShape(3.dp))
                    .border(0.8.dp, Color(0xFF1F2937), RoundedCornerShape(3.dp))
            )
            Text(
                text = "Sumber: Diolah dari literatur terverifikasi.",
                fontStyle = FontStyle.Italic,
                fontSize = 8.sp,
                color = Color.Black
            )
        }
    }
}

@Composable
private fun MiniFlowNode(icon: ImageVector, label: String, bg: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(bg)
                .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Color.Black, modifier = Modifier.size(20.dp))
        }
        Text(
            text = label,
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.Black,
            textAlign = TextAlign.Center,
            lineHeight = 11.sp
        )
    }
}

@Composable
private fun MiniTagChip(text: String) {
    Surface(
        color = Color(0xFFE2E8F0),
        shape = CircleShape
    ) {
        Text(
            text = text,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun PreviewOutlineRow(prefix: String, desc: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFF1F5F9), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = prefix,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            color = Color(0xFF1D4ED8),
            modifier = Modifier.width(42.dp)
        )
        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF006B00), modifier = Modifier.size(12.dp))
        Text(
            text = desc,
            fontSize = 9.5.sp,
            color = Color.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ExportFormatBadge(
    icon: ImageVector,
    title: String,
    subtitle: String,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(bg, RoundedCornerShape(12.dp))
            .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(12.dp))
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(icon, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
        Text(title, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color.Black)
        Text(subtitle, fontSize = 8.5.sp, color = Color.Black, maxLines = 1)
    }
}
