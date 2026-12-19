package com.pixelkarma.pktask

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

enum class PrimaryColor(val light: Color, val dark: Color) {
    Mint(Color(0xFF17654B), Color(0xFF9CEBB7)),
    Sky(Color(0xFF155D8F), Color(0xFF9BD1FF)),
    Lavender(Color(0xFF634799), Color(0xFFC9BBFF)),
    Rose(Color(0xFF963A60), Color(0xFFFFB3CA)),
    Amber(Color(0xFF855100), Color(0xFFFFCE86)),
    Slate(Color(0xFF455B70), Color(0xFFC2CEDA));

    fun scheme(night: Boolean): ColorScheme {
        val accent = if (night) dark else light
        val base = if (night) Color(0xFF101416) else Color.White
        val ink = if (night) Color(0xFFF4F6F8) else Color(0xFF191B1C)
        fun tint(amount: Float) = lerp(base, accent, amount)
        val defaults = if (night) darkColorScheme() else lightColorScheme()
        return defaults.copy(
            primary = accent, onPrimary = base, surfaceTint = accent,
            primaryContainer = tint(.22f), onPrimaryContainer = ink,
            secondary = accent, onSecondary = base,
            secondaryContainer = tint(.18f), onSecondaryContainer = ink,
            background = tint(.035f), onBackground = ink,
            surface = if (night) tint(.055f) else base, onSurface = ink,
            surfaceVariant = tint(.12f), onSurfaceVariant = lerp(ink, accent, .35f),
            surfaceContainerLowest = base, surfaceContainerLow = tint(.055f),
            surfaceContainer = tint(.12f), surfaceContainerHigh = tint(.15f),
            surfaceContainerHighest = tint(.19f),
            outline = tint(.72f), outlineVariant = tint(.25f),
            inversePrimary = if (night) light else dark,
            inverseSurface = ink, inverseOnSurface = base
        )
    }
}

@Composable
fun PrimaryColorPage(selected: PrimaryColor, choose: (PrimaryColor) -> Unit, back: () -> Unit) {
    BackHandler(onBack = back)
    val haptics = LocalHapticFeedback.current
    Row(Modifier.fillMaxWidth().heightIn(min = 60.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back to settings") }
        Text("Primary color", style = MaterialTheme.typography.titleLarge)
    }
    Column(Modifier.verticalScroll(rememberScrollState()).selectableGroup()) {
        PrimaryColor.entries.forEach { option ->
            val active = selected == option
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp)
                .selectable(active, role = Role.RadioButton) {
                    if (!active) {
                        choose(option)
                        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    }
                }.padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(20.dp).background(option.dark, CircleShape))
                Text(option.name, Modifier.weight(1f))
                RadioButton(active, onClick = null)
            }
            HorizontalDivider()
        }
    }
}
