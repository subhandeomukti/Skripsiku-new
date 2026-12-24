package com.example.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R

@Composable
fun MaintenanceNoticeScreen(
    maintenanceMessage: String,
    currentUserEmail: String = "",
    onCheckStatus: () -> Unit,
    onSignOut: (() -> Unit)? = null
) {
    val backdropBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF6B7482),
            Color(0xFF818B9A),
            Color(0xFF636C7B)
        )
    )
    val inkPrimary = Color(0xFF0F172A)
    val inkSecondary = Color(0xFF334155)
    val inkMuted = Color(0xFF475569)
    val lavenderPill = Color(0xFFEEF1F8)
    val dividerColor = Color(0xFFE2E8F0)
    val accentBlue = Color(0xFF4F5D8A)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backdropBrush),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(28.dp),
                shadowElevation = 18.dp,
                tonalElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .testTag("maintenance_notice_card")
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Subtle decorative bottom waves matching the pop-up card design
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .align(Alignment.BottomCenter)
                    ) {
                        val w = size.width
                        val h = size.height
                        val backWave = Path().apply {
                            moveTo(0f, h * 0.42f)
                            cubicTo(w * 0.25f, h * 0.10f, w * 0.55f, h * 0.72f, w, h * 0.28f)
                            lineTo(w, h)
                            lineTo(0f, h)
                            close()
                        }
                        drawPath(backWave, color = Color(0xFFEFF3FB))

                        val frontWave = Path().apply {
                            moveTo(0f, h * 0.68f)
                            cubicTo(w * 0.30f, h * 0.92f, w * 0.68f, h * 0.34f, w, h * 0.64f)
                            lineTo(w, h)
                            lineTo(0f, h)
                            close()
                        }
                        drawPath(frontWave, color = Color(0xFFE3EAF7))
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                            .padding(top = 18.dp, bottom = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_maintenance_robot),
                            contentDescription = "Ilustrasi ${BuildConfig.APP_DISPLAY_NAME} sedang dalam maintenance",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )

                        Spacer(Modifier.height(6.dp))

                        // Lavender-blue pill title header
                        Surface(
                            color = lavenderPill,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Build,
                                    contentDescription = "Ikon pemeliharaan",
                                    tint = accentBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "${BuildConfig.APP_DISPLAY_NAME} Sedang Maintenance",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = inkPrimary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        Text(
                            text = maintenanceMessage.ifBlank {
                                "Mohon maaf, saat ini seluruh fitur ${BuildConfig.APP_DISPLAY_NAME} sementara tidak dapat digunakan karena adanya kendala teknis pada sistem pembayaran dan Debug Token untuk layanan AI."
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.sp,
                                lineHeight = 21.sp
                            ),
                            color = inkSecondary,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(16.dp))

                        // Estimation box
                        Surface(
                            color = lavenderPill,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = "Ikon estimasi waktu",
                                    tint = accentBlue,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(34.dp)
                                        .background(Color(0xFFCBD5E1))
                                )
                                Spacer(Modifier.width(14.dp))
                                Column {
                                    Text(
                                        text = "Estimasi maintenance:",
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                                        color = inkMuted
                                    )
                                    Text(
                                        text = "Maksimal 2 × 24 jam.",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = inkPrimary
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        Text(
                            text = "Saya selaku Founder & Developer ${BuildConfig.APP_DISPLAY_NAME} akan berusaha semaksimal mungkin agar perbaikan segera selesai dan aplikasi dapat kembali digunakan.",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 13.5.sp,
                                lineHeight = 20.sp
                            ),
                            color = inkSecondary,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(12.dp))

                        Text(
                            text = buildAnnotatedString {
                                append("🙏 ")
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = inkPrimary)) {
                                    append("Mohon doa dan dukungannya")
                                }
                                append(" agar proses maintenance berjalan lancar.")
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 13.5.sp,
                                lineHeight = 20.sp
                            ),
                            color = inkSecondary,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(10.dp))

                        Text(
                            text = "Terima kasih atas pengertian dan kesabarannya.",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.sp,
                                lineHeight = 19.sp
                            ),
                            color = inkMuted,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(18.dp))

                        HorizontalDivider(
                            color = dividerColor,
                            thickness = 1.dp,
                            modifier = Modifier.fillMaxWidth(0.92f)
                        )

                        Spacer(Modifier.height(14.dp))

                        Text(
                            text = "Hormat saya,",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                            color = inkMuted,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(6.dp))

                        FounderSignatureCanvas(
                            modifier = Modifier
                                .width(176.dp)
                                .height(44.dp),
                            strokeColor = inkPrimary
                        )

                        Spacer(Modifier.height(4.dp))

                        Text(
                            text = "Subhan Deo Mukti",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = inkPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Founder & Developer ${BuildConfig.APP_DISPLAY_NAME}",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                            color = inkMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // Discreet real-time actions placed outside the card so the pop-up stays faithful to the mockup
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onCheckStatus,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = inkPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("maintenance_check_status_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Cek Status & Muat Ulang", fontWeight = FontWeight.SemiBold)
                }

                if (currentUserEmail.isNotBlank()) {
                    Text(
                        text = "Masuk sebagai: $currentUserEmail",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (onSignOut != null) {
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = CircleShape,
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("maintenance_sign_out_button")
                    ) {
                        Text("Keluar / Ganti Akun Google", fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
private fun FounderSignatureCanvas(
    modifier: Modifier = Modifier,
    strokeColor: Color = Color(0xFF0F172A)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(
            width = 2.6.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        // Initial calligraphic 'S' flourish
        val sPath = Path().apply {
            moveTo(w * 0.14f, h * 0.24f)
            cubicTo(w * 0.04f, h * 0.08f, w * 0.02f, h * 0.52f, w * 0.19f, h * 0.44f)
            cubicTo(w * 0.30f, h * 0.39f, w * 0.24f, h * 0.78f, w * 0.08f, h * 0.74f)
        }
        drawPath(sPath, color = strokeColor, style = stroke)

        // Connected cursive middle signature loops ("ubhan / Deo")
        val bodyPath = Path().apply {
            moveTo(w * 0.21f, h * 0.62f)
            cubicTo(w * 0.26f, h * 0.42f, w * 0.29f, h * 0.66f, w * 0.34f, h * 0.52f)
            cubicTo(w * 0.38f, h * 0.22f, w * 0.42f, h * 0.18f, w * 0.40f, h * 0.60f)
            cubicTo(w * 0.44f, h * 0.42f, w * 0.49f, h * 0.46f, w * 0.52f, h * 0.58f)
            cubicTo(w * 0.58f, h * 0.30f, w * 0.63f, h * 0.14f, w * 0.65f, h * 0.60f)
            cubicTo(w * 0.69f, h * 0.46f, w * 0.74f, h * 0.42f, w * 0.78f, h * 0.54f)
            cubicTo(w * 0.82f, h * 0.38f, w * 0.89f, h * 0.32f, w * 0.94f, h * 0.36f)
        }
        drawPath(bodyPath, color = strokeColor, style = stroke)

        // Sweeping founder underline flourish
        val underlinePath = Path().apply {
            moveTo(w * 0.16f, h * 0.82f)
            cubicTo(w * 0.42f, h * 0.72f, w * 0.68f, h * 0.68f, w * 0.90f, h * 0.70f)
        }
        drawPath(
            underlinePath,
            color = strokeColor.copy(alpha = 0.85f),
            style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
