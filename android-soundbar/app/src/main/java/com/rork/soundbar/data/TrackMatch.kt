package com.rork.soundbar.data

/**
 * Finds which song of a blend Spotify is playing. The exact recording wins:
 * first the one chosen for this pour, then one saved on the song itself. Only
 * then do title and artist together decide — never the title alone.
 */
object TrackMatch {

    fun indexOf(blend: Blend, live: LiveTrack, poured: Map<String, Int>, current: Int): Int? {
        val uri = live.uri
        if (uri != null) {
            poured[uri]?.takeIf { it in blend.tracks.indices }?.let { return it }
            val saved = blend.tracks.indexOfFirst { it.spotifyUri == uri }
            if (saved >= 0) return saved
        }
        blend.tracks.getOrNull(current)?.let { if (sameSong(it, live)) return current }
        return blend.tracks.indexOfFirst { sameSong(it, live) }.takeIf { it >= 0 }
    }

    private fun sameSong(track: Track, live: LiveTrack): Boolean {
        val artist = plain(live.artist)
        return artist.isNotEmpty() && plain(track.title) == plain(live.title) &&
            plain(track.artist).contains(artist)
    }

    /** Drops remaster and featuring tags; remixes and live cuts stay distinct. */
    private fun plain(text: String): String = text.lowercase()
        .replace(Regex("\\s+-\\s+[^-]*remaster.*$"), "")
        .replace(Regex("\\s*[(\\[][^)\\]]*(remaster|feat\\.|with )[^)\\]]*[)\\]]"), "")
        .trim()
}
