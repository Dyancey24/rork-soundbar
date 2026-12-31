package com.rork.soundbar.data

import kotlinx.serialization.Serializable

/** A song a guest heard past the credit line, with the points it paid. */
@Serializable
data class VisitSong(val genreId: String, val points: Long)

/**
 * What a guest did during a visit, waiting to move into an account. Held in
 * memory; written to the phone only while an email confirmation is pending
 * (or the cloud couldn't be reached), and then for a day at most.
 */
@Serializable
data class GuestVisit(
    val heldAt: Long = 0L,
    val songs: Map<String, VisitSong> = emptyMap(),
    val albums: Map<String, Long> = emptyMap(),
    val eventBadges: Set<String> = emptySet(),
    val savedMixIds: Set<String> = emptySet(),
    val concept: String? = null,
    val platform: String? = null,
    val isExplicitFiltered: Boolean? = null,
    val isKitchenDark: Boolean? = null,
    val isBarBright: Boolean? = null,
    val sharingEnabled: Boolean? = null,
    val username: String? = null,
    val avatar: Avatar? = null,
    val anonymousPass: Boolean? = null
) {
    val isEmpty: Boolean get() = copy(heldAt = 0L) == GuestVisit()
}

/**
 * Lays a visit over an account's shelf without taking anything away: a song is
 * never paid twice, a filled-in profile stays, and this visit's settings apply.
 * [adopted] are the phone's mixes that belong in the account too.
 */
fun mergeVisit(base: ShelfState, local: ShelfState, visit: GuestVisit, adopted: List<Blend>): ShelfState {
    val newSongs = visit.songs.filterKeys { it !in base.listenedTracks }
    val newAlbums = visit.albums.filterKeys { it !in base.completedAlbums }
    val genreSongs = base.genreSongs.toMutableMap()
    newSongs.values.forEach { genreSongs[it.genreId] = (genreSongs[it.genreId] ?: 0) + 1 }
    val added = adopted.filter { blend -> base.blends.none { it.id == blend.id } }
    val profile = base.profile
    return base.copy(
        blends = base.blends + added,
        playCounts = higher(base.playCounts, local.playCounts),
        trackPlays = higher(base.trackPlays, local.trackPlays),
        shareId = base.shareId.ifBlank { local.shareId },
        lastPlayed = latest(base.lastPlayed, local.lastPlayed),
        listenedSeconds = maxOf(base.listenedSeconds, local.listenedSeconds),
        mixDays = (base.mixDays + local.mixDays).distinct(),
        notes = local.notes + base.notes,
        guestRecipes = (base.guestRecipes + local.guestRecipes).distinctBy { it.blend.id }
            .filterNot { card -> added.any { it.id == card.blend.id } },
        addedTracks = (base.addedTracks.keys + local.addedTracks.keys).associateWith { id ->
            (base.addedTracks[id].orEmpty() + local.addedTracks[id].orEmpty())
                .distinctBy { it.title.lowercase() to it.artist.lowercase() }
        },
        points = base.points + newSongs.values.sumOf { it.points } + newAlbums.values.sum(),
        listenedTracks = base.listenedTracks + newSongs.keys,
        completedAlbums = base.completedAlbums + newAlbums.keys,
        genreBadges = base.genreBadges + newSongs.values.map { it.genreId },
        genreSongs = genreSongs,
        eventBadges = base.eventBadges + visit.eventBadges,
        concept = visit.concept ?: base.concept,
        platform = visit.platform ?: base.platform,
        isExplicitFiltered = visit.isExplicitFiltered ?: base.isExplicitFiltered,
        isKitchenDark = visit.isKitchenDark ?: base.isKitchenDark,
        isBarBright = visit.isBarBright ?: base.isBarBright,
        sharingEnabled = visit.sharingEnabled ?: base.sharingEnabled,
        profile = profile.copy(
            username = profile.username.ifBlank { visit.username.orEmpty() },
            avatar = profile.avatar ?: visit.avatar,
            anonymousPass = visit.anonymousPass ?: profile.anonymousPass,
            boardAlias = profile.boardAlias.ifBlank { local.profile.boardAlias }
        ),
        seeded = true,
        updatedAt = System.currentTimeMillis()
    )
}

private fun higher(a: Map<String, Int>, b: Map<String, Int>): Map<String, Int> =
    (a.keys + b.keys).associateWith { maxOf(a[it] ?: 0, b[it] ?: 0) }

private fun latest(a: Map<String, Long>, b: Map<String, Long>): Map<String, Long> =
    (a.keys + b.keys).associateWith { maxOf(a[it] ?: 0L, b[it] ?: 0L) }
