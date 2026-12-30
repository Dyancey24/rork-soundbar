package com.rork.soundbar.data

import com.rork.soundbar.ui.theme.Concept
import kotlin.math.absoluteValue

/** The signature pour, plus the most played mixes it was built from. */
data class Signature(val blend: Blend, val builtFrom: List<String>)

/**
 * Crafts the listener's signature blend from their most played mixes and
 * genres. It opens with a short pour, gains a song for every new one heard,
 * tops out at [MAX_SONGS], and from then on the favourites push out the songs
 * played least.
 */
object SignatureCraft {

    /** Stable id so notes, play counts, and history follow the recipe as it evolves. */
    const val ID = "signature"
    const val MAX_SONGS = 50
    private const val STARTING_SONGS = 10
    private const val MAX_GENRES = 8

    private val barNames = listOf(
        "The Regular", "The House Pour", "Last Call", "Your Usual", "The Nightly"
    )

    private val kitchenNames = listOf(
        "The Daily Special", "House Special", "The Standing Order", "Chef's Tasting", "Today's Plate"
    )

    /** The song's key, spelled the same wherever it pours. */
    fun songKey(track: Track): String =
        "${track.title.trim().lowercase()}|${track.artist.trim().lowercase()}"

    /**
     * [mixes] is every blend the listener has saved or played. Returns null when
     * there is nothing to taste yet.
     */
    fun craft(
        mixes: List<Blend>,
        playCounts: Map<String, Int>,
        trackPlays: Map<String, Int>,
        heard: Set<String>,
        genreSongs: Map<String, Int>,
        starredId: String?,
        cleanOnly: Boolean,
        seed: String,
        concept: Concept
    ): Signature? {
        val sources = mixes.filter { it.id != ID }.distinctBy { it.id }
        val favourites = sources
            .filter { (playCounts[it.id] ?: 0) > 0 }
            .sortedByDescending { playCounts[it.id] ?: 0 }
        fun weightOf(blend: Blend): Int =
            1 + (playCounts[blend.id] ?: 0).coerceAtMost(25) + if (blend.id == starredId) 12 else 0

        val mixBoost = mutableMapOf<String, Int>()
        val genreWeight = mutableMapOf<String, Int>()
        val known = LinkedHashMap<String, Track>()
        sources.forEach { blend ->
            val weight = weightOf(blend)
            blend.genreIds.forEachIndexed { index, genre ->
                genreWeight[genre] = (genreWeight[genre] ?: 0) + weight * if (index == 0) 2 else 1
            }
            blend.tracks.forEach { track ->
                val key = songKey(track)
                known.getOrPut(key) { track }
                mixBoost[key] = (mixBoost[key] ?: 0) + weight
            }
        }
        genreSongs.forEach { (genre, songs) ->
            genreWeight[genre] = (genreWeight[genre] ?: 0) + songs * 3
        }
        val genres = genreWeight.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .take(MAX_GENRES)
            .map { it.key }
        if (genres.isEmpty()) return null
        genres.flatMap { TrackLibrary.forGenre(it) }.forEach { known.getOrPut(songKey(it)) { it } }

        val played = heard + trackPlays.keys
        fun score(key: String, track: Track): Int =
            (trackPlays[key] ?: 0) * 40 +
                (if (key in played) 30 else 0) +
                (mixBoost[key] ?: 0).coerceAtMost(60) +
                (MAX_GENRES - genres.indexOf(track.genreId)) * 2

        val ranked = known.entries
            .filter { it.value.genreId in genres && !(cleanOnly && it.value.isExplicit) }
            .sortedWith(
                compareByDescending<Map.Entry<String, Track>> { score(it.key, it.value) }
                    .thenBy { it.key }
            )
        val size = (STARTING_SONGS + played.count { it in known }).coerceAtMost(MAX_SONGS)
        // One song from each leading genre first, so the blend stays a blend.
        val openers = genres.mapNotNull { genre -> ranked.firstOrNull { it.value.genreId == genre } }
        val chosen = (openers + ranked).distinctBy { it.key }.take(size).map { it.value }
        if (chosen.isEmpty()) return null

        // Interleave by genre so it never plays in blocks.
        val queues = genres.map { genre -> ArrayDeque(chosen.filter { it.genreId == genre }) }
        val tracks = mutableListOf<Track>()
        while (queues.any { it.isNotEmpty() }) {
            queues.forEach { queue -> queue.removeFirstOrNull()?.let { tracks += it } }
        }

        val counts = tracks.groupingBy { it.genreId }.eachCount()
        val present = genres.filter { it in counts }
        val pick = seed.hashCode().absoluteValue
        val names = if (concept == Concept.KITCHEN) kitchenNames else barNames
        val art = BlendBar.Art.pool(concept)
        return Signature(
            blend = Blend(
                id = ID,
                name = names[pick % names.size],
                tagline = "A signature pour of ${tracks.size} songs across ${present.size} genres.",
                baseGenreId = present.first(),
                ingredients = present.drop(1).map { Ingredient(it, counts.getValue(it)) },
                imageUrl = art[pick % art.size],
                tracks = tracks
            ),
            builtFrom = favourites.take(3).map { it.name }
        )
    }
}
