package com.eno33.foulee.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.painterResource
import com.eno33.foulee.R
import com.eno33.foulee.ui.theme.FouleeTheme

/** The app mark on its hero tile, decoration only. */
@Composable
fun AppMark(modifier: Modifier = Modifier) {
    val tile = FouleeTheme.shapes.hero
    Box(
        modifier = modifier
            .size(FouleeTheme.space.appMarkTile)
            .shadow(FouleeTheme.space.appMarkShadow, tile, ambientColor = FouleeTheme.colors.heroCard, spotColor = FouleeTheme.colors.heroCard)
            .clip(tile)
            .background(FouleeTheme.colors.heroCard),
        contentAlignment = Alignment.Center,
    ) {
        Image(painterResource(R.drawable.ic_app_mark), contentDescription = null)
    }
}
