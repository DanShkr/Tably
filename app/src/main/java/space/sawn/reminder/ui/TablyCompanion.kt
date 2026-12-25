package space.sawn.reminder.ui

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import space.sawn.reminder.R

@Composable
fun TablyCompanion(resting: Boolean, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(if (resting) R.drawable.tably_rest else R.drawable.tably),
        contentDescription = null,
        modifier = modifier,
    )
}
