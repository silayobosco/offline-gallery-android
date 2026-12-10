package com.boscoovic.offlinegallery.data.model

enum class MediaSortOrder(val label: String) {
    DATE_DESC("Newest first"),
    DATE_ASC("Oldest first"),
    SIZE_DESC("Largest first"),
    NAME_ASC("Name (A–Z)"),
    RANDOM("Random")
}

private fun deterministicHash(id: Long, seed: Long): Long {
    var z = id xor seed
    z = (z xor (z ushr 30)) * -4658895280553007687L
    z = (z xor (z ushr 27)) * -7723592293110705685L
    return z xor (z ushr 31)
}

fun List<MediaItem>.sortedWithOrder(order: MediaSortOrder, randomSeed: Long = 0L): List<MediaItem> {
    return when (order) {
        MediaSortOrder.DATE_DESC -> sortedByDescending { if (it.dateTaken > 0) it.dateTaken else it.dateAdded * 1000L }
        MediaSortOrder.DATE_ASC -> sortedBy { if (it.dateTaken > 0) it.dateTaken else it.dateAdded * 1000L }
        MediaSortOrder.SIZE_DESC -> sortedByDescending { it.size }
        MediaSortOrder.NAME_ASC -> sortedBy { it.displayName.lowercase() }
        MediaSortOrder.RANDOM -> sortedBy { deterministicHash(it.id, randomSeed) }
    }
}

