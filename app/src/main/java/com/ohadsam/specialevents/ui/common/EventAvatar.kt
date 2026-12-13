package com.ohadsam.specialevents.ui.common

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.ohadsam.specialevents.contacts.PhotoStore
import com.ohadsam.specialevents.domain.stickers.Stickers
import com.ohadsam.specialevents.ui.stickers.StickerImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The round picture of an event: the person's photo when there is one, otherwise the chosen icon (emoji) on the event colour, and when no
 * icon was chosen the brand badge of the event type ([badge]).
 */
@Composable
fun EventAvatar(photoUri: String?, emoji: String, color: Color, size: Dp, emojiSize: TextUnit = (size.value * 0.5f).sp, @DrawableRes badge: Int? = null) {
    val px = with(LocalDensity.current) { size.roundToPx() }
    val bitmap by produceState<ImageBitmap?>(initialValue = null, photoUri, px) {
        value = photoUri?.let { withContext(Dispatchers.IO) { PhotoStore.thumb(it, px)?.asImageBitmap() } }
    }
    val sticker = Stickers.find(emoji)
    Box(Modifier.size(size).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
        val image = bitmap
        if (image != null) {
            Image(image, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(size))
        } else if (badge != null) {
            Image(painterResource(badge), contentDescription = null, modifier = Modifier.size(size))
        } else if (sticker != null) {
            // A sticker is a picture, not a glyph: it sits inside the colour disc with a little air around it.
            StickerImage(sticker, Modifier.size(size * 0.82f), described = false)
        } else {
            Text(Stickers.iconText(emoji, "✨"), fontSize = emojiSize)
        }
    }
}
