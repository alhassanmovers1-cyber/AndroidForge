package com.prankscreenfx.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.prankscreenfx.app.R
import com.prankscreenfx.app.data.model.StartupStep
import com.prankscreenfx.app.ui.theme.BrandColors

@Composable
fun SplashScreen(currentStep: StartupStep) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(BrandColors.DeepBlack, BrandColors.DarkPurple, BrandColors.DeepBlack)
                )
            )
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_prank_logo),
            contentDescription = stringResource(id = R.string.app_name),
            modifier = Modifier.size(96.dp)
        )
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = stringResource(id = R.string.app_name),
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(id = R.string.tagline),
            style = MaterialTheme.typography.bodyMedium,
            color = BrandColors.TextMuted
        )
        Spacer(modifier = Modifier.height(40.dp))
        LinearProgressIndicator(
            progress = { currentStep.index / 9f },
            modifier = Modifier
                .fillMaxWidth(0.72f)
                .height(4.dp),
            color = BrandColors.PrimaryPurple,
            trackColor = BrandColors.SurfaceCard
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "${currentStep.label}...",
            style = MaterialTheme.typography.labelMedium,
            color = BrandColors.ElectricBlue
        )
    }
}
