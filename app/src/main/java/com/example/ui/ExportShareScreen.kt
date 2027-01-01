package com.example.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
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

fun shareExportedFile(context: Context, file: File, mimeType: String) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Bagikan ${file.name}"))
}

@Composable
fun ExportShareScreen(
    activeDoc: AcademicDocument?,
    pdfPages: List<Bitmap>,
    isExporting: Boolean,
    onGeneratePreview: (AcademicDocument) -> Unit,
    onExportDocx: (AcademicDocument, (File) -> Unit) -> Unit,
    onExportPdf: (AcademicDocument, (File) -> Unit) -> Unit,
    onExportHtml: (AcademicDocument, (File) -> Unit) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Ekspor & Pratinjau A4", style = MaterialTheme.typography.headlineMedium, color = TextOnDark)
            Text("Word (.docx), PDF A4, dan HTML siap cetak dengan standar EYD V", style = MaterialTheme.typography.bodySmall, color = TextMutedOnDark)
        }

        if (activeDoc == null) {
            item {
                GlassDarkCard {
                    Text("Pilih naskah terlebih dahulu di Beranda untuk mengekspor.", color = TextMutedOnDark)
                }
            }
            return@LazyColumn
        }

        item {
            FrostedLightCard {
                val activeTemplateLabel = when {
                    com.example.data.model.AcademicTemplateCatalogHelper.isInstitutionalCatalogId(activeDoc.campusTemplate) ->
                        com.example.data.model.AcademicTemplateCatalogHelper.displayNameFor(activeDoc.campusTemplate)
                    com.example.data.model.LaporanPenelitianHelper.isLaporanTemplateId(activeDoc.campusTemplate) ->
                        com.example.data.model.LaporanPenelitianHelper.DISPLAY_NAME
                    com.example.data.model.IazMakalahHelper.isIazMakalahTemplateId(activeDoc.campusTemplate) ->
                        com.example.data.model.IazMakalahHelper.DISPLAY_NAME
                    com.example.data.model.AbdiUnisapJournalHelper.isAbdiUnisap(activeDoc) ->
                        com.example.data.model.AbdiUnisapJournalHelper.DISPLAY_NAME
                    com.example.data.model.IchesJournalHelper.isIches(activeDoc) ->
                        com.example.data.model.IchesJournalHelper.DISPLAY_NAME
                    com.example.data.model.BaitulHikmahJournalHelper.isBaitulHikmahTemplate(activeDoc) ->
                        "Jurnal Baitul Hikmah — Institut KH Abu Zairi"
                    activeDoc.customTemplateAttached && activeDoc.customTemplateName.isNotBlank() ->
                        "Template Kustom: ${activeDoc.customTemplateName}"
                    else -> "${activeDoc.parsedDocType.label} · ${activeDoc.campusTemplate.ifBlank { "Standar A4" }}"
                }
                Text(activeDoc.title, style = MaterialTheme.typography.titleMedium, color = InkDarkTeal)
                Text(
                    activeTemplateLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = DockActivePill
                )
                Text(
                    "Kertas A4 · Margin ${activeDoc.marginTopCm}-${activeDoc.marginLeftCm}-${activeDoc.marginRightCm}-${activeDoc.marginBottomCm} cm · ${activeDoc.fontName} ${activeDoc.fontSizePt}pt · Spasi ${activeDoc.lineSpacing}",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMutedTeal
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        onExportDocx(activeDoc) { file ->
                            shareExportedFile(context, file, "application/vnd.openxmlformats-officedocument.wordprocessingml.document")
                        }
                    },
                    enabled = !isExporting,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = DockActivePill, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("export_docx_button")
                ) {
                    Text("Ekspor Word (.docx)")
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { onExportPdf(activeDoc) { file -> shareExportedFile(context, file, "application/pdf") } },
                        enabled = !isExporting,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Ekspor PDF", color = InkDarkTeal)
                    }
                    OutlinedButton(
                        onClick = { onExportHtml(activeDoc) { file -> shareExportedFile(context, file, "text/html") } },
                        enabled = !isExporting,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Ekspor HTML", color = InkDarkTeal)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { onGeneratePreview(activeDoc) },
                    enabled = !isExporting,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = com.example.ui.theme.ObsidianBlack, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    if (isExporting) CircularProgressIndicator(color = Color.White, modifier = Modifier.height(20.dp))
                    else Text("Tampilkan Pratinjau PDF A4")
                }
            }
        }

        items(pdfPages) { bmp ->
            GlassDarkCard(padding = 8.dp) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Pratinjau halaman PDF A4",
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                )
            }
        }
    }
}
