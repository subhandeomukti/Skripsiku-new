package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.firebase.getAppSigningSha1
import com.example.data.firebase.isSha1MatchingExpected
import com.example.data.firebase.onGoogleSignInClicked
import com.example.ui.theme.DockActivePill
import com.example.ui.theme.FrostedLightCard
import com.example.ui.theme.GlassDarkCard
import com.example.ui.theme.InkDarkTeal
import com.example.ui.theme.InkMutedTeal
import com.example.ui.theme.MintGlow
import com.example.ui.theme.MistyBackground
import com.example.ui.theme.TextMutedOnDark
import com.example.ui.theme.TextOnDark

@Composable
fun AuthScreen(onAuthSuccess: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val appSha1 = remember { getAppSigningSha1(context) }
    val sha1Mismatch = remember(appSha1) { !isSha1MatchingExpected(appSha1) }

    var isGoogleBusy by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var infoMsg by remember { mutableStateOf<String?>(null) }
    var copiedSha1 by remember { mutableStateOf(false) }

    fun copySha1() {
        val value = appSha1 ?: return
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("SHA-1 SkripsiKu", value))
        copiedSha1 = true
    }

    MistyBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0B0C0D)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_skripsiku_mark),
                    contentDescription = "Logo SkripsiKu",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = "SkripsiKu",
                style = MaterialTheme.typography.displaySmall,
                color = TextOnDark
            )
            Text(
                text = "Studio Penulisan Skripsi, Makalah & Jurnal Ilmiah Baku (EYD V)",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMutedOnDark,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .padding(top = 6.dp)
            )

            Spacer(Modifier.height(20.dp))
            GlassDarkCard(modifier = Modifier.widthIn(max = 520.dp), padding = 10.dp) {
                Image(
                    painter = painterResource(R.drawable.img_skripsiku_hero),
                    contentDescription = "Ruang kerja akademik SkripsiKu",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            }

            Spacer(Modifier.height(20.dp))
            FrostedLightCard(modifier = Modifier.widthIn(max = 520.dp)) {
                Text(
                    text = "Masuk dengan Akun Google",
                    style = MaterialTheme.typography.titleLarge,
                    color = InkDarkTeal
                )
                Spacer(Modifier.height(12.dp))
                AuthFeatureRow(Icons.Rounded.Description, "Makalah (tanpa abstrak), Artikel Jurnal & Skripsi Lengkap")
                AuthFeatureRow(Icons.Rounded.Verified, "Referensi OpenAlex, Crossref & SINTA ber-DOI aktif")
                AuthFeatureRow(Icons.Rounded.AutoAwesome, "Asisten Bab AI EYD V, Parafrase & Studio Diagram SVG")
                AuthFeatureRow(Icons.Rounded.CloudDone, "Firestore & Firebase Storage terisolasi per akun")

                Spacer(Modifier.height(14.dp))

                if (sha1Mismatch && !appSha1.isNullOrBlank()) {
                    Surface(
                        color = Color(0xFFFEF3C7),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            Text(
                                text = "SHA-1 APK ini belum cocok dengan google-services.json",
                                color = Color(0xFF92400E),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Tambahkan fingerprint SHA-1 berikut di Firebase Console → Project Settings → Android App agar Login Google aktif:",
                                color = Color(0xFF92400E),
                                style = MaterialTheme.typography.bodySmall
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = appSha1,
                                color = Color(0xFF78350F),
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace
                            )
                            TextButton(
                                onClick = { copySha1() },
                                modifier = Modifier.testTag("copy_sha1_mismatch_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Salin SHA-1",
                                    tint = Color(0xFF92400E),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.size(6.dp))
                                Text(
                                    text = if (copiedSha1) "SHA-1 tersalin" else "Salin SHA-1 APK",
                                    color = Color(0xFF92400E),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }

                if (!errorMsg.isNullOrBlank()) {
                    Surface(
                        color = Color(0xFFFEE2E2),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            Text(
                                text = errorMsg.orEmpty(),
                                color = Color(0xFF991B1B),
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (!appSha1.isNullOrBlank() && !sha1Mismatch && errorMsg.orEmpty().contains("SHA-1")) {
                                TextButton(
                                    onClick = { copySha1() },
                                    modifier = Modifier.testTag("copy_sha1_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = "Salin SHA-1",
                                        tint = Color(0xFF991B1B),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.size(6.dp))
                                    Text(
                                        text = if (copiedSha1) "SHA-1 tersalin" else "Salin SHA-1 APK",
                                        color = Color(0xFF991B1B),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }
                }

                if (!infoMsg.isNullOrBlank()) {
                    Surface(
                        color = Color(0xFFE0F2FE),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            Text(
                                text = infoMsg.orEmpty(),
                                color = Color(0xFF075985),
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (!appSha1.isNullOrBlank() && !sha1Mismatch) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "SHA-1 APK: $appSha1",
                                    color = Color(0xFF0C4A6E),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        isGoogleBusy = true
                        errorMsg = null
                        infoMsg = null
                        copiedSha1 = false
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isGoogleBusy = false
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                isGoogleBusy = false
                                errorMsg = msg
                            },
                            onAuthCancelled = { detail ->
                                isGoogleBusy = false
                                infoMsg = buildString {
                                    append("Pemilihan akun Google ditutup atau ditolak sistem.")
                                    if (!detail.isNullOrBlank()) {
                                        append("\nDetail: $detail")
                                    }
                                    if (sha1Mismatch) {
                                        append("\nKemungkinan besar karena SHA-1 APK di atas belum didaftarkan di Firebase Console.")
                                    }
                                }
                            },
                            scope = scope
                        )
                    },
                    enabled = !isGoogleBusy,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DockActivePill,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("google_sign_in_button")
                ) {
                    if (isGoogleBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MintGlow,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = "Lanjutkan dengan Google",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthFeatureRow(icon: ImageVector, text: String) {
    Row(
        modifier = Modifier.padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = InkMutedTeal, modifier = Modifier.size(18.dp))
        Text(text = text, style = MaterialTheme.typography.bodySmall, color = InkDarkTeal)
    }
}
