package com.nexus.desktop.ui

import com.nexus.desktop.ui.theme.LocalNexusSettings
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexus.desktop.data.AppEntry

@Composable
fun DesktopIconContent(app: AppEntry, modifier: Modifier = Modifier) {
    Column(
        modifier.padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top,
    ) {
        val s = LocalNexusSettings.current
        IconPlate(s.iconSize.iconDp.dp) { Image(app.icon, contentDescription = app.label, modifier = Modifier.size(s.iconSize.iconDp.dp)) }
        Spacer(Modifier.height(4.dp))
        if (s.showIconLabels) Text(
            app.label,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            style = TextStyle(
                color = Color.White,
                fontSize = 12.sp,
                lineHeight = 14.sp,
                shadow = Shadow(Color.Black, blurRadius = 6f),
            ),
        )
    }
}
