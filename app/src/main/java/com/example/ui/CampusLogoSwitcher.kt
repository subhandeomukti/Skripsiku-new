package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CampusLogoVariant
import com.example.data.model.IazMakalahLogoProvider
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.SurfacePureWhite

private val LogoActiveGreen = Color(0xFF166534)
private val LogoActiveGreenBg = Color(0xFFECFDF5)

@Composable
fun CampusLogoSwitcher(
    modifier: Modifier = Modifier,
    showLabel: Boolean = true,
    showSubtitle: Boolean = false
) {
    val context = LocalContext.current
    val selected = IazMakalahLogoProvider.rememberCampusLogoVariant()
    val institutBitmap = IazMakalahLogoProvider.rememberIazMakalahLogoBitmap(CampusLogoVariant.INSTITUT)
    val stisBitmap = IazMakalahLogoProvider.rememberIazMakalahLogoBitmap(CampusLogoVariant.STIS)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (showLabel) {
            Text(
                text = stringResource(R.string.campus_logo_picker_label),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = InkPrimary
            )
        }
        if (showSubtitle) {
            Text(
                text = stringResource(R.string.campus_logo_picker_hint),
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CampusLogoOptionCard(
                variant = CampusLogoVariant.INSTITUT,
                label = stringResource(R.string.campus_logo_institut_short),
                subLabel = stringResource(R.string.campus_logo_institut_sub),
                bitmap = institutBitmap,
                selected = selected == CampusLogoVariant.INSTITUT,
                onClick = { IazMakalahLogoProvider.setSelectedVariant(context, CampusLogoVariant.INSTITUT) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("campus_logo_option_institut")
            )
            CampusLogoOptionCard(
                variant = CampusLogoVariant.STIS,
                label = stringResource(R.string.campus_logo_stis_short),
                subLabel = stringResource(R.string.campus_logo_stis_sub),
                bitmap = stisBitmap,
                selected = selected == CampusLogoVariant.STIS,
                onClick = { IazMakalahLogoProvider.setSelectedVariant(context, CampusLogoVariant.STIS) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("campus_logo_option_stis")
            )
        }
    }
}

@Composable
private fun CampusLogoOptionCard(
    variant: CampusLogoVariant,
    label: String,
    subLabel: String,
    bitmap: androidx.compose.ui.graphics.ImageBitmap?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) LogoActiveGreenBg else SurfacePureWhite,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) LogoActiveGreen else HairlineBorder
        ),
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .padding(3.dp),
                contentAlignment = Alignment.Center
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = variant.fullName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (selected) LogoActiveGreen else InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Aktif",
                    tint = LogoActiveGreen,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
