package com.example.ui

import android.util.Patterns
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.firebase.onGoogleSignInClicked
import com.example.data.firebase.sendPasswordReset
import com.example.data.firebase.signInWithEmail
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
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isEmailBusy by remember { mutableStateOf(false) }
    var isGoogleBusy by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var infoMsg by remember { mutableStateOf<String?>(null) }

    val isBusy = isEmailBusy || isGoogleBusy

    fun submitEmailAuth() {
        focusManager.clearFocus()
        errorMsg = null
        infoMsg = null
        val cleanEmail = email.trim()
        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            errorMsg = "Format alamat email tidak valid."
            return
        }
        if (password.isBlank()) {
            errorMsg = "Kata sandi wajib diisi."
            return
        }
        isEmailBusy = true
        signInWithEmail(
            email = cleanEmail,
            password = password,
            scope = scope,
            onAuthSuccess = {
                isEmailBusy = false
                onAuthSuccess()
            },
            onAuthError = { msg ->
                isEmailBusy = false
                errorMsg = msg
            }
        )
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = DockActivePill,
        unfocusedBorderColor = InkMutedTeal.copy(alpha = 0.4f),
        focusedLabelColor = DockActivePill,
        unfocusedLabelColor = InkMutedTeal,
        focusedTextColor = InkDarkTeal,
        unfocusedTextColor = InkDarkTeal,
        cursorColor = DockActivePill,
        focusedLeadingIconColor = DockActivePill,
        unfocusedLeadingIconColor = InkMutedTeal,
        focusedTrailingIconColor = DockActivePill,
        unfocusedTrailingIconColor = InkMutedTeal
    )

    MistyBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .size(76.dp)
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

            Spacer(Modifier.height(10.dp))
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
                modifier = Modifier.widthIn(max = 420.dp).padding(top = 4.dp)
            )

            Spacer(Modifier.height(14.dp))
            GlassDarkCard(modifier = Modifier.widthIn(max = 520.dp), padding = 8.dp) {
                Image(
                    painter = painterResource(R.drawable.img_skripsiku_hero),
                    contentDescription = "Ruang kerja akademik SkripsiKu",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(126.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            }

            Spacer(Modifier.height(14.dp))
            FrostedLightCard(modifier = Modifier.widthIn(max = 520.dp)) {
                Text(
                    text = "Masuk ke Akun",
                    style = MaterialTheme.typography.titleLarge,
                    color = InkDarkTeal
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Gunakan Email & Kata Sandi atau akun Google untuk menyinkronkan naskah dan berkas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMutedTeal
                )

                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        errorMsg = null
                        infoMsg = null
                    },
                    label = { Text("Alamat Email") },
                    leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                    singleLine = true,
                    enabled = !isBusy,
                    colors = fieldColors,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_email_input")
                )

                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        errorMsg = null
                    },
                    label = { Text("Kata Sandi") },
                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (passwordVisible) "Sembunyikan kata sandi" else "Tampilkan kata sandi"
                            )
                        }
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    enabled = !isBusy,
                    colors = fieldColors,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { submitEmailAuth() }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_password_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = {
                            focusManager.clearFocus()
                            errorMsg = null
                            infoMsg = null
                            val cleanEmail = email.trim()
                            if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
                                errorMsg = "Masukkan alamat email yang valid untuk reset kata sandi."
                                return@TextButton
                            }
                            isEmailBusy = true
                            sendPasswordReset(
                                email = cleanEmail,
                                scope = scope,
                                onSent = { msg ->
                                    isEmailBusy = false
                                    infoMsg = msg
                                },
                                onError = { msg ->
                                    isEmailBusy = false
                                    errorMsg = msg
                                }
                            )
                        },
                        enabled = !isBusy,
                        modifier = Modifier.testTag("auth_forgot_password_button")
                    ) {
                        Text("Lupa kata sandi?", color = DockActivePill)
                    }
                }

                if (!errorMsg.isNullOrBlank()) {
                    Surface(
                        color = Color(0xFFFEE2E2),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                    ) {
                        Text(
                            text = errorMsg.orEmpty(),
                            color = Color(0xFF991B1B),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }

                if (!infoMsg.isNullOrBlank()) {
                    Surface(
                        color = Color(0xFFDCFCE7),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                    ) {
                        Text(
                            text = infoMsg.orEmpty(),
                            color = Color(0xFF166534),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }

                Button(
                    onClick = { submitEmailAuth() },
                    enabled = !isBusy,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = DockActivePill, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("email_sign_in_button")
                ) {
                    if (isEmailBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MintGlow, strokeWidth = 2.dp)
                    } else {
                        Text(
                            text = "Masuk dengan Email",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f), color = InkMutedTeal.copy(alpha = 0.25f))
                    Text("atau", style = MaterialTheme.typography.bodySmall, color = InkMutedTeal)
                    HorizontalDivider(modifier = Modifier.weight(1f), color = InkMutedTeal.copy(alpha = 0.25f))
                }
                Spacer(Modifier.height(12.dp))

                OutlinedButton(
                    onClick = {
                        isGoogleBusy = true
                        errorMsg = null
                        infoMsg = null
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
                            onAuthCancelled = { isGoogleBusy = false },
                            scope = scope
                        )
                    },
                    enabled = !isBusy,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("google_sign_in_button")
                ) {
                    if (isGoogleBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = DockActivePill, strokeWidth = 2.dp)
                    } else {
                        Text("Lanjutkan dengan Google", color = InkDarkTeal, fontWeight = FontWeight.SemiBold)
                    }
                }

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = InkMutedTeal.copy(alpha = 0.16f))
                Spacer(Modifier.height(10.dp))
                AuthFeatureRow(Icons.Rounded.Description, "Makalah, Artikel Jurnal & Skripsi Lengkap")
                AuthFeatureRow(Icons.Rounded.Verified, "Referensi OpenAlex, Crossref & SINTA ber-DOI")
                AuthFeatureRow(Icons.Rounded.AutoAwesome, "Asisten Bab AI EYD V & Studio Diagram SVG")
                AuthFeatureRow(Icons.Rounded.CloudDone, "Firestore & Firebase Storage terisolasi per akun")
            }
        }
    }
}

@Composable
private fun AuthFeatureRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(
        modifier = Modifier.padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = InkMutedTeal, modifier = Modifier.size(16.dp))
        Text(text = text, style = MaterialTheme.typography.bodySmall, color = InkDarkTeal)
    }
}
