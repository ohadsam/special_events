package com.ohadsam.specialevents.ui.stickers

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.ohadsam.specialevents.domain.stickers.Sticker

/** The picture of a sticker and its spoken name. */
class StickerArt(@DrawableRes val drawable: Int, @StringRes val name: Int)

fun Sticker.art(): StickerArt? = STICKER_ART[id]

/** A sticker as a picture; [described] false when a neighbouring label already says what it is. */
@Composable
fun StickerImage(sticker: Sticker, modifier: Modifier = Modifier, described: Boolean = true) {
    val art = sticker.art() ?: return
    val label = stringResource(art.name)
    Image(
        painterResource(art.drawable),
        contentDescription = null,
        modifier = modifier.then(if (described) Modifier.semantics { contentDescription = label } else Modifier.clearAndSetSemantics { }),
    )
}
