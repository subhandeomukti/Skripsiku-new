package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.firebase.onGoogleSignInClicked
import com.example.ui.theme.CoralAlert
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
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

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
            Column(
                modifier = Modifier.widthIn(max = 520.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF193631),
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .size(84.dp)
                        .border(2.dp, MintGlow.copy(alpha = 0.7f), CircleShape)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_skripsiku_mark_1797595747502),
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
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Studio Penulisan Skripsi, Makalah & Artikel Jurnal Ilmiah Baku (EYD V)",
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextMutedOnDark,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(20.dp))

                GlassDarkCard(contentPadding = 12.dp) {
                    Image(
                        painter = painterResource(id = R.drawable.img_skripsiku_hero_1797595747493),
                        contentDescription = "Ilustrasi Ruang Kerja SkripsiKu",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(165.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                }

                Spacer(Modifier.height(16.dp))

                FrostedLightCard {
                    Text(
                        text = "Masuk untuk Menyimpan Naskah di Cloud",
                        style = MaterialTheme.typography.titleLarge,
                        color = InkDarkTeal
                    )
                    Spacer(Modifier.height(10.dp))
                    FeatureRow(Icons.Rounded.Description, "Makalah (tanpa abstrak), Artikel Jurnal & Skripsi Lengkap")
                    FeatureRow(Icons.Rounded.Verified, "Pencarian Jurnal OpenAlex, Crossref & SINTA ber-DOI aktif")
                    FeatureRow(Icons.Rounded.AutoAwesome, "Asisten Bab AI EYD V, Parafrase, & Studio Diagram SVG")
                    FeatureRow(Icons.Rounded.CloudDone, "Ekspor Word (.docx) sesuai template & Pratinjau PDF A4")

                    Spacer(Modifier.height(18.dp))

                    if (errorMessage != null) {
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFB91C1C),
                            modifier = Modifier.padding(bottom = 10.dp)
                        )
                    }

                    Button(
                        onClick = {
                            errorMessage = null
                            isLoading = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = { isLoading = false }
                            )
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DockActivePill,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("google_sign_in_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = MintGlow,
                                strokeWidth = 2.5.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Menghubungkan Akun Google...")
                        } else {
                            Text(
                                text = "Masuk dengan Google",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeatureRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(
        modifier = Modifier.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = InkMutedTeal,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = InkDarkTeal
        )
    }
}
