package com.prankscreenfx.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.prankscreenfx.app.R
import com.prankscreenfx.app.core.ads.HomeBannerAd
import com.prankscreenfx.app.data.model.PrankEffect
import com.prankscreenfx.app.ui.MainUiState
import com.prankscreenfx.app.ui.theme.BrandColors

@Composable
fun HomeScreen(
    state: MainUiState,
    canRequestAds: Boolean,
    onSearchChange: (String) -> Unit,
    onSelectCategory: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onSelectEffect: (PrankEffect) -> Unit,
    onOpenSettings: () -> Unit,
    onAdLoadFailed: (String) -> Unit
) {
    val filteredEffects = state.effects.filter { effect ->
        val matchesCategory = when (state.selectedCategoryId) {
            "all" -> true
            "favorites" -> state.preferences.favoriteEffectIds.contains(effect.id)
            else -> effect.categoryId == state.selectedCategoryId
        }
        val matchesSearch = state.searchQuery.isBlank() ||
            effect.name.contains(state.searchQuery, ignoreCase = true) ||
            effect.subtitle.contains(state.searchQuery, ignoreCase = true)
        matchesCategory && matchesSearch
    }

    Scaffold(
        containerColor = BrandColors.DeepBlack,
        bottomBar = {
            HomeBannerAd(
                isOnline = true,
                enabledByConfig = state.appConfig.bannerEnabled,
                canRequestAds = canRequestAds,
                onLoadFailed = onAdLoadFailed
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_prank_logo),
                        contentDescription = "Prank Screen FX",
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Prank Screen FX",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Online · ${state.latencyMs ?: "--"} ms",
                            style = MaterialTheme.typography.labelMedium,
                            color = BrandColors.SuccessGreen
                        )
                    }
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Settings",
                        tint = BrandColors.TextPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search effects") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = state.selectedCategoryId == "all",
                        onClick = { onSelectCategory("all") },
                        label = { Text("All Effects") }
                    )
                }
                item {
                    FilterChip(
                        selected = state.selectedCategoryId == "favorites",
                        onClick = { onSelectCategory("favorites") },
                        label = { Text("Favorites") }
                    )
                }
                items(state.categories) { cat ->
                    FilterChip(
                        selected = state.selectedCategoryId == cat.id,
                        onClick = { onSelectCategory(cat.id) },
                        label = { Text(cat.name) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filteredEffects, key = { it.id }) { effect ->
                    val isFav = state.preferences.favoriteEffectIds.contains(effect.id)
                    EffectCard(
                        effect = effect,
                        isFavorite = isFav,
                        onClick = { onSelectEffect(effect) },
                        onToggleFavorite = { onToggleFavorite(effect.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun EffectCard(
    effect: PrankEffect,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(BrandColors.SurfaceCard)
            .border(1.dp, BrandColors.SurfaceBorder, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(BrandColors.DarkPurple)
        ) {
            if (effect.thumbnailPath.startsWith("https://")) {
                AsyncImage(
                    model = effect.thumbnailPath,
                    contentDescription = effect.name,
                    modifier = Modifier.fillMaxSize()
                )
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.align(Alignment.TopEnd)
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = if (isFavorite) "Remove favorite" else "Add favorite",
                    tint = if (isFavorite) BrandColors.FireOrange else BrandColors.TextPrimary
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = effect.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
        Text(
            text = effect.subtitle,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1
        )
    }
}
