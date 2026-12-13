package com.ohadsam.specialevents.domain.stickers

/**
 * Stickers are stored in the event's existing icon field as `s:<id>`, so no database change is needed and an older emoji icon keeps
 * working. Anything that cannot draw a picture asks [iconText] for text instead.
 */
object Stickers {
    const val PREFIX = "s:"

    val all: List<Sticker> get() = STICKERS
    private val byId: Map<String, Sticker> by lazy { STICKERS.associateBy { it.id } }

    fun key(id: String): String = PREFIX + id

    fun isKey(iconKey: String?): Boolean = iconKey != null && iconKey.startsWith(PREFIX)

    /** The sticker an icon key names, or null for an emoji, nothing, or an id this version does not know (e.g. from a newer backup). */
    fun find(iconKey: String?): Sticker? = if (isKey(iconKey)) byId[iconKey!!.removePrefix(PREFIX)] else null

    fun inCategory(category: StickerCategory): List<Sticker> = STICKERS.filter { it.category == category }

    /** Text for places that cannot show a picture: the emoji itself, the sticker's emoji stand-in, or [default] for an unknown sticker. */
    fun iconText(iconKey: String?, default: String): String = when {
        iconKey.isNullOrEmpty() -> default
        isKey(iconKey) -> find(iconKey)?.emoji ?: default
        else -> iconKey
    }
}
