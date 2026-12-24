package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R

object Hicon {
    @DrawableRes val Play = R.drawable.ic_hicon_play
    @DrawableRes val Pause = R.drawable.ic_hicon_pause
    @DrawableRes val Next = R.drawable.ic_hicon_next
    @DrawableRes val Previous = R.drawable.ic_hicon_previous
    @DrawableRes val Shuffle = R.drawable.ic_hicon_shuffle
    @DrawableRes val Repeat = R.drawable.ic_hicon_repeat
    @DrawableRes val RepeatOne = R.drawable.ic_hicon_repeat_one
    @DrawableRes val Queue = R.drawable.ic_hicon_queue
    @DrawableRes val Lyrics = R.drawable.ic_hicon_lyrics
    @DrawableRes val Like = R.drawable.ic_hicon_like
    @DrawableRes val LikeFilled = R.drawable.ic_hicon_like_filled
    @DrawableRes val Download = R.drawable.ic_hicon_download
}

@Composable
fun HiconButton(
    @DrawableRes icon: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    tint: Color = Color.Unspecified
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.size(48.dp)
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = contentDescription,
            modifier = Modifier.size(24.dp),
            tint = tint
        )
    }
}
