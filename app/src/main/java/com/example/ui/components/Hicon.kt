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

/**
 * Geet's unified icon catalog backed by Solar Icons (480 Design, CC BY 4.0) sourced via
 * https://icons.d2studio.dev/icons — harmonized to 1.75dp Linear strokes and matched Bold
 * silhouettes for optical balance over Liquid Glass surfaces.
 */
object SolarIcons {
    // Primary Navigation (filled Bold silhouettes per iOS 26 HIG, Linear kept for inline contexts)
    @DrawableRes val HomeLinear = R.drawable.solar_home_linear
    @DrawableRes val HomeBold = R.drawable.solar_home_bold
    @DrawableRes val LibraryLinear = R.drawable.solar_library_linear
    @DrawableRes val LibraryBold = R.drawable.solar_library_bold
    @DrawableRes val PlaylistLinear = R.drawable.solar_playlist_linear
    @DrawableRes val PlaylistBold = R.drawable.solar_playlist_bold
    @DrawableRes val HeartLinear = R.drawable.solar_heart_linear
    @DrawableRes val HeartBold = R.drawable.solar_heart_bold
    @DrawableRes val HistoryLinear = R.drawable.solar_history_linear
    @DrawableRes val HistoryBold = R.drawable.solar_history_bold

    // Chrome & Actions
    @DrawableRes val SettingsLinear = R.drawable.solar_settings_linear
    @DrawableRes val SettingsBold = R.drawable.solar_settings_bold
    @DrawableRes val Search = R.drawable.solar_search_linear
    @DrawableRes val Sort = R.drawable.solar_sort_linear
    @DrawableRes val AddCircle = R.drawable.solar_add_circle_linear
    @DrawableRes val CloseCircle = R.drawable.solar_close_circle_linear
    @DrawableRes val ChevronLeft = R.drawable.solar_chevron_left_linear
    @DrawableRes val ChevronRight = R.drawable.solar_chevron_right_linear
    @DrawableRes val ChevronDown = R.drawable.solar_chevron_down_linear
    @DrawableRes val ArrowDown = R.drawable.solar_chevron_down_linear
    @DrawableRes val MoreDots = R.drawable.solar_more_dots_bold
    @DrawableRes val DownloadLinear = R.drawable.solar_download_linear
    @DrawableRes val DownloadBold = R.drawable.solar_download_bold
    @DrawableRes val PinLinear = R.drawable.solar_pin_linear
    @DrawableRes val PinBold = R.drawable.solar_pin_bold
    @DrawableRes val Airplay = R.drawable.solar_airplay_linear

    // Music & Media
    @DrawableRes val MusicNoteLinear = R.drawable.solar_music_note_linear
    @DrawableRes val MusicNoteBold = R.drawable.solar_music_note_bold
    @DrawableRes val VinylLinear = R.drawable.solar_vinyl_linear
    @DrawableRes val VinylBold = R.drawable.solar_vinyl_bold
    @DrawableRes val Album = R.drawable.solar_album_linear
    @DrawableRes val User = R.drawable.solar_user_linear
    @DrawableRes val Tag = R.drawable.solar_tag_linear
    @DrawableRes val Headphones = R.drawable.solar_headphones_linear
    @DrawableRes val VolumeMute = R.drawable.solar_volume_mute_linear
    @DrawableRes val VolumeLow = R.drawable.solar_volume_low_linear
    @DrawableRes val Volume = R.drawable.solar_volume_linear
    @DrawableRes val Sparkles = R.drawable.solar_sparkles_linear
    @DrawableRes val Clock = R.drawable.solar_clock_linear

    // Settings & System
    @DrawableRes val Tuning = R.drawable.solar_tuning_linear
    @DrawableRes val Palette = R.drawable.solar_palette_linear
    @DrawableRes val Shield = R.drawable.solar_shield_linear
    @DrawableRes val Info = R.drawable.solar_info_linear
    @DrawableRes val Storage = R.drawable.solar_storage_linear
    @DrawableRes val Folder = R.drawable.solar_folder_linear
    @DrawableRes val Database = R.drawable.solar_database_linear
    @DrawableRes val Trash = R.drawable.solar_trash_linear

    // Playback Transport & Matched State Pairs
    @DrawableRes val Play = R.drawable.solar_play_bold
    @DrawableRes val Pause = R.drawable.solar_pause_bold
    @DrawableRes val Next = R.drawable.solar_next_bold
    @DrawableRes val Previous = R.drawable.solar_prev_bold
    @DrawableRes val Shuffle = R.drawable.solar_shuffle_linear
    @DrawableRes val ShuffleBold = R.drawable.solar_shuffle_bold
    @DrawableRes val Repeat = R.drawable.solar_repeat_linear
    @DrawableRes val RepeatBold = R.drawable.solar_repeat_bold
    @DrawableRes val RepeatOne = R.drawable.solar_repeat_one_linear
    @DrawableRes val RepeatOneBold = R.drawable.solar_repeat_one_bold
    @DrawableRes val Queue = R.drawable.solar_queue_linear
    @DrawableRes val QueueBold = R.drawable.solar_queue_bold
    @DrawableRes val Lyrics = R.drawable.solar_lyrics_linear
    @DrawableRes val LyricsBold = R.drawable.solar_lyrics_bold
}

/**
 * Compatibility playback icon registry backed exclusively by Solar Icons.
 */
object Hicon {
    @DrawableRes val Play = SolarIcons.Play
    @DrawableRes val Pause = SolarIcons.Pause
    @DrawableRes val Next = SolarIcons.Next
    @DrawableRes val Previous = SolarIcons.Previous
    @DrawableRes val Shuffle = SolarIcons.Shuffle
    @DrawableRes val Repeat = SolarIcons.Repeat
    @DrawableRes val RepeatOne = SolarIcons.RepeatOne
    @DrawableRes val Queue = SolarIcons.Queue
    @DrawableRes val Lyrics = SolarIcons.Lyrics
    @DrawableRes val Like = SolarIcons.HeartLinear
    @DrawableRes val LikeFilled = SolarIcons.HeartBold
    @DrawableRes val Download = SolarIcons.DownloadLinear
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
