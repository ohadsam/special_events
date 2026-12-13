package com.ohadsam.specialevents.ui.stickers

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.ohadsam.specialevents.backup.BackupFiles
import com.ohadsam.specialevents.domain.stickers.Sticker
import java.io.FileOutputStream

/** Writes a sticker to the share cache as a transparent PNG so it can be sent as a picture (the FileProvider already covers that folder). */
object StickerShare {
    private const val SIZE = 512

    fun uri(context: Context, sticker: Sticker): Uri? {
        val art = sticker.art() ?: return null
        val bitmap = BitmapFactory.decodeResource(context.resources, art.drawable) ?: return null
        val scaled = Bitmap.createScaledBitmap(bitmap, SIZE, SIZE, true)
        val file = BackupFiles.apkFile(context, "sticker-${sticker.id}.png")
        return try {
            FileOutputStream(file).use { scaled.compress(Bitmap.CompressFormat.PNG, 100, it) }
            BackupFiles.uriFor(context, file)
        } catch (e: java.io.IOException) {
            null
        }
    }
}
