package com.pranshulgg.recordmaster.core.record

sealed interface PlaybackSource {
    data object All : PlaybackSource
    data class Single(val packageName: String) : PlaybackSource

    fun targetUid(resolve: (String) -> Int?): Int? = when (this) {
        All -> null
        is Single -> requireNotNull(resolve(packageName)?.takeIf { it >= 0 }) {
            "The selected application has no available UID"
        }
    }
}
