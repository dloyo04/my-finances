package com.myfinances.feature.ledger

/**
 * The single place that decides what a typed tag is.
 *
 * Tags are stored lowercase and without the leading `#`, so "#Mercado" and "mercado" are the
 * same tag and the tag filter, which matches exactly, finds both. The `#` is only ever drawn
 * by the chip, never persisted.
 */
internal object EntryTags {

    /** The stored form of [raw], or `null` when nothing is left to store once it is cleaned. */
    fun normalize(raw: String): String? =
        raw.trim().trimStart('#').trim().lowercase().ifEmpty { null }

    /** [tags] with [raw] appended in its stored form, unchanged when it is refused or already there. */
    fun add(tags: List<String>, raw: String): List<String> {
        val tag = normalize(raw) ?: return tags
        return if (tag in tags) tags else tags + tag
    }

    /** [tags] without [tag]. */
    fun remove(tags: List<String>, tag: String): List<String> = tags.filterNot { it == tag }
}
