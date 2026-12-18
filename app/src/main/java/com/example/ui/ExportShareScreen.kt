package com.example.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.data.model.AcademicDocument
import com.example.ui.theme.DockActivePill
import com.example.ui.theme.FrostedLightCard
import com.example.ui.theme.GlassDarkCard
import com.example.ui.theme.InkDarkTeal
import com.example.ui.theme.InkMutedTeal
import com.example.ui.theme.MintGlow
import com.example.ui.theme.TextMutedOnDark
import com.example.ui.theme.TextOnDark
import java.io.File

@Composable
fun ExportShareScreen(
    activeDoc: AcademicDocument?,
    pdfPages: List<Bitmap>,
    isExporting: Boolean,
    onGeneratePreview: (AcademicDocument) -> Unit,
    onExportDocx: (AcademicDocument, (File) -> Unit) -> Unit,
    onExportPdf: (AcademicDocument, (File) -> Unit) -> Unit,
    onExportHtml: (AcademicDocument, (File) -> Unit) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var pendingSaveFile by remember { mutableStateOf<File?>(null) }

    val saveToDeviceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("*/*")
    ) { destUri: Uri? ->
        val src = pendingSaveFile
        if (destUri != null && src != null && src.exists()) {
            try {
                context.contentResolver.openOutputStream(destUri)?.use { out ->
                    src.inputStream().use { input -> input.copyTo(out) }
                }
                onNotify("Berhasil disimpan ke perangkat: ${src.name}")
            } catch (e: Exception) {
                onNotify("Gagal menyimpan file: ${e.localizedMessage}")
            }
        }
        pendingSaveFile = null
    }

    LaunchedEffect(activeDoc?.id) {
        if (activeDoc != null && pdfPages.isEmpty()) {
            onGeneratePreview(activeDoc)
        }
    }

    if (activeDoc == null) {
        Box(modifier = modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            FrostedLightCard(modifier = Modifier.widthIn(max = 460.dp)) {
                Text("Belum Ada Naskah Dipilih", style = MaterialTheme.typography.titleLarge, color = InkDarkTeal)
                Spacer(Modifier.height(6.dp))
                Text("Pilih dokumen di Beranda untuk melihat Pratinjau PDF atau mengekspor ke Word (.docx).", color = InkMutedTeal)
            }
        }
        return
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Ekspor, Pratinjau PDF & Bagikan", style = MaterialTheme.typography.headlineMedium, color = TextOnDark)

            // Export Actions Card
            FrostedLightCard {
                Text(activeDoc.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = InkDarkTeal)
                Text(
                    text = "A4 • Margin ${activeDoc.marginTopCm}-${activeDoc.marginLeftCm}-${activeDoc.marginRightCm}-${activeDoc.marginBottomCm} cm • ${activeDoc.fontName} ${activeDoc.fontSizePt}pt" +
                        if (activeDoc.customTemplateAttached) " • Template: ${activeDoc.customTemplateName}" else "",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkMutedTeal
                )
                Spacer(Modifier.height(12.dp))

                // Word .docx Export & Save
                Button(
                    onClick = {
                        onExportDocx(activeDoc) { file ->
                            shareExportedFile(context, file, "application/vnd.openxmlformats-officedocument.wordprocessingml.document")
                        }
                    },
                    enabled = !isExporting,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = DockActivePill, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("export_docx_button")
                ) {
                    Icon(Icons.Rounded.Description, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Ekspor & Bagikan Word (.docx)", fontWeight = FontWeight.Bold)
                }

                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            onExportDocx(activeDoc) { file ->
                                pendingSaveFile = file
                                saveToDeviceLauncher.launch(file.name)
                            }
                        },
                        enabled = !isExporting,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Simpan .docx")
                    }
                    OutlinedButton(
                        onClick = {
                            onExportPdf(activeDoc) { file ->
                                shareExportedFile(context, file, "application/pdf")
                            }
                        },
                        enabled = !isExporting,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Bagikan .pdf")
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            onExportPdf(activeDoc) { file ->
                                pendingSaveFile = file
                                saveToDeviceLauncher.launch(file.name)
                            }
                        },
                        enabled = !isExporting,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Simpan .pdf")
                    }
                    OutlinedButton(
                        onClick = {
                            onExportHtml(activeDoc) { file ->
                                shareExportedFile(context, file, "text/html")
                            }
                        },
                        enabled = !isExporting,
                        modifier = Modifier.weight(1f).testTag("export_html_button")
                    ) {
                        Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("HTML Mandiri")
                    }
                }
            }

            // Bagikan Aplikasi Card
            GlassDarkCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Bagikan SkripsiKu ke Rekan", style = MaterialTheme.typography.titleMedium, color = TextOnDark)
                        Text(
                            "Kirim paket naskah HTML mandiri siap cetak (berisi logo, diagram SVG, dan daftar pustaka) atau ajak teman menggunakan SkripsiKu.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMutedOnDark
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            onExportHtml(activeDoc) { file ->
                                pendingSaveFile = file
                                saveToDeviceLauncher.launch(file.name)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MintGlow, contentColor = InkDarkTeal),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Unduh HTML", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "SkripsiKu — Asisten Penulisan Akademik EYD V")
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Yuk pakai SkripsiKu untuk menyusun Makalah, Artikel Jurnal, dan Skripsi Bahasa Indonesia baku (EYD V) dengan referensi DOI aktif, ekspor Word (.docx), dan studio diagram!"
                                )
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Bagikan SkripsiKu"))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, tint = MintGlow, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Bagikan Info", color = TextOnDark)
                    }
                }
            }

            // Live A4 PDF Preview Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Pratinjau Cetak PDF (A4)", style = MaterialTheme.typography.titleMedium, color = TextOnDark)
                OutlinedButton(
                    onClick = { onGeneratePreview(activeDoc) },
                    enabled = !isExporting
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = MintGlow, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Perbarui Pratinjau", color = TextOnDark)
                }
            }

            if (isExporting && pdfPages.isEmpty()) {
                GlassDarkCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MintGlow, strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("Merender halaman A4 akademik...", color = TextOnDark)
                    }
                }
            } else {
                pdfPages.forEachIndexed { idx, bmp ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        shadowElevation = 6.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Halaman PDF ${idx + 1}",
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f))
                            )
                            Text(
                                text = "Halaman ${idx + 1} dari ${pdfPages.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMutedTeal,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

fun shareExportedFile(context: Context, file: File, mimeType: String) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Bagikan ${file.name}"))
}
