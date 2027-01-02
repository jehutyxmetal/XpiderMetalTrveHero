package com.jehutyx.apps.trvehero.ui.game

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Flare
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Terrain
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringArrayResource
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.career.Element
import com.jehutyx.apps.trvehero.ui.theme.Neon

@Composable
internal fun Element.said(): String = stringArrayResource(R.array.element_names)[ordinal]

internal val Element.icon: ImageVector
    get() = when (this) {
        Element.FIRE -> Icons.Outlined.LocalFireDepartment
        Element.WATER -> Icons.Outlined.WaterDrop
        Element.EARTH -> Icons.Outlined.Terrain
        Element.AIR -> Icons.Outlined.Air
        Element.SACRED -> Icons.Outlined.Flare
    }

internal val Element.color: Color
    get() = when (this) {
        Element.FIRE -> Color(0xFFFF7A2A)
        Element.WATER -> Color(0xFF5FB8FF)
        Element.EARTH -> Color(0xFF8FD14F)
        Element.AIR -> Color(0xFFA6F0E6)
        Element.SACRED -> Neon.Solar
    }
