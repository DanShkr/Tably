package space.sawn.tably.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import space.sawn.tably.R

enum class AppIcon(@DrawableRes val drawable: Int) {
    CALENDAR(R.drawable.lucide_calendar),
    MEDICATION(R.drawable.lucide_pill),
    CAMERA(R.drawable.lucide_camera),
    SETTINGS(R.drawable.lucide_settings),
    CHECK(R.drawable.lucide_check),
    PLUS(R.drawable.lucide_plus),
    BELL(R.drawable.lucide_bell),
    CLOSE(R.drawable.lucide_x),
    DELETE(R.drawable.lucide_trash_2),
    CLOCK(R.drawable.lucide_clock),
    REPEAT(R.drawable.lucide_refresh_cw),
    CHEVRON_DOWN(R.drawable.lucide_chevron_down),
    LOCK(R.drawable.lucide_lock),
    APPEARANCE(R.drawable.lucide_eye),
    MINUS(R.drawable.lucide_minus),
}

@Composable
fun LucideIcon(
    icon: AppIcon,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
) {
    Icon(
        painter = painterResource(icon.drawable),
        contentDescription = contentDescription,
        modifier = modifier.size(18.dp),
        tint = tint,
    )
}
