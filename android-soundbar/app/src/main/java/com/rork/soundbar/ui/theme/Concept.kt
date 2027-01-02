package com.rork.soundbar.ui.theme

import com.rork.soundbar.data.MembershipNotice
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * The two moods the app can be served in: a dark after-hours bar or a bright
 * daylight kitchen. Every piece of house vocabulary hangs off this enum so the
 * whole app — colours, words, and artwork — re-skins with a single switch.
 */
enum class Concept(val id: String) {
    BAR("bar"),
    KITCHEN("kitchen");

    val other: Concept get() = if (this == BAR) KITCHEN else BAR

    val trayLabel: String get() = if (this == BAR) "Back shelf" else "Spice rack"
    val topShelfTitle: String get() = if (this == BAR) "Top Shelf" else "Chef's Display"
    // Keys keep the legacy "cookbook" name; the product calls this tab the Recipe Book in both themes.
    val cookbookTab: String get() = "Recipe Book"
    val cookbookTitle: String get() = "The Recipe Book"
    val artistsLabel: String get() = "You'll hear"
    val popularTag: String get() = if (this == BAR) "Popular" else "Crowd favorite"
    val undergroundTag: String get() = if (this == BAR) "Deep cut" else "Secret ingredient"
    val notesLabel: String get() = if (this == BAR) "Margin notes" else "Recipe notes"
    val noteHint: String get() = if (this == BAR) "Jot a tasting note…" else "Write down your tweaks…"
    val cookbookEmptyTitle: String get() = "No recipes yet"
    val cookbookEmptyBody: String
        get() = if (this == BAR) {
            "Save a blend to the shelf and its recipe card is written up here."
        } else {
            "Save a dish to the pantry and its recipe card is written up here."
        }
    val traySearchHint: String get() = if (this == BAR) "Search the shelf" else "Search the rack"
    val surpriseLabel: String get() = if (this == BAR) "Bartender's pick" else "Chef's pick"
    val surpriseHint: String get() = if (this == BAR) "an odd pour, on the house" else "a wild pinch of something"
    val noResultsLine: String get() = if (this == BAR) "Nothing like that behind the bar." else "Nothing like that in the rack."
    val openLine: String get() = if (this == BAR) "the bar is open" else "the kitchen is open"
    val tonightLabel: String get() = if (this == BAR) "Tonight's menu" else "Today's menu"
    val classicsTitle: String get() = if (this == BAR) "House Classics" else "House Specials"
    val mixingTitle: String get() = if (this == BAR) "Mixing Station" else "The Kitchen"
    val baseLabel: String get() = if (this == BAR) "Your base spirit" else "Your base ingredient"
    val neatLine: String
        get() = if (this == BAR) {
            "Served neat. Add a pairing below to build it out."
        } else {
            "Served plain. Add a pairing below to build it out."
        }
    val shakeLabel: String get() = if (this == BAR) "Shake It Up" else "Stir the Pot"
    val shakingLabel: String get() = if (this == BAR) "Shaking…" else "Stirring…"
    val shelfTitle: String get() = if (this == BAR) "Your Shelf" else "Your Pantry"
    val regularsTitle: String get() = if (this == BAR) "Regulars" else "Favorites"
    val restTitle: String get() = if (this == BAR) "Rest of the shelf" else "More from the pantry"
    val streakLabel: String get() = if (this == BAR) "-day mixing streak" else "-day cooking streak"
    val genreDetailTitle: String get() = if (this == BAR) "The flavour board" else "The spice rack"
    val genreDetailEmptyBody: String
        get() = if (this == BAR) {
            "Pour something from the menu and the board fills in."
        } else {
            "Plate something from the menu and the rack fills in."
        }

    fun genreTallyLabel(name: String, count: Int): String = "$name × $count"
    val hoursDetailTitle: String get() = if (this == BAR) "Time at the bar" else "Time at the stove"

    fun hoursDetailBody(totalPours: Int, favourite: String?): String {
        val lead = if (this == BAR) "$totalPours pours so far" else "$totalPours plates served so far"
        return if (favourite == null) {
            "$lead — and this is just the warm-up."
        } else {
            "$lead — most often it's $favourite."
        }
    }

    val streakDetailTitle: String get() = if (this == BAR) "The nightly run" else "The daily run"

    fun streakDetailBody(streak: Int, totalDays: Int): String {
        if (streak == 0) {
            return if (this == BAR) {
                "No run going yet — shake something tonight to start one."
            } else {
                "No run going yet — cook up something new today to start one."
            }
        }
        val run = if (this == BAR) {
            "$streak night${if (streak == 1) "" else "s"} in a row. Keep it alive tonight."
        } else {
            "$streak day${if (streak == 1) "" else "s"} in a row. Keep it alive today."
        }
        val total = if (this == BAR) {
            " You've fired up the still on $totalDays day${if (totalDays == 1) "" else "s"} in total."
        } else {
            " You've cooked something new on $totalDays day${if (totalDays == 1) "" else "s"} in total."
        }
        return "$run$total"
    }

    val tasteHubTitle: String get() = if (this == BAR) "The house ledger" else "The recipe ledger"
    val tasteHubHint: String get() = "Tap a number for its story — or flip it into a chart."

    fun chartToggleLabel(showChart: Boolean): String =
        if (showChart) {
            if (this == BAR) "Read it as a story" else "Read it as a recipe"
        } else {
            if (this == BAR) "Show it as a chart" else "Plate it as a chart"
        }

    fun poursChartCaption(count: Int): String =
        if (this == BAR) "$count pours" else "$count plates served"

    val emptyTitle: String get() = if (this == BAR) "The shelf is bare" else "The pantry is bare"
    val emptyBody: String
        get() = if (this == BAR) {
            "Mix a blend at the station and save it here to start your collection."
        } else {
            "Cook up a dish in the kitchen and save it here to start your collection."
        }
    val emptyCta: String get() = if (this == BAR) "Open the Mixing Station →" else "Open the Kitchen →"
    val menuFooter: String
        get() = if (this == BAR) {
            "Pick a base spirit in the Mixing Station to pour something of your own."
        } else {
            "Pick a base ingredient in the Kitchen to cook something of your own."
        }
    val servedLine: String get() = if (this == BAR) "Served tonight" else "Fresh from the kitchen"
    val streamingLabel: String get() = if (this == BAR) "Pouring through" else "Playing through"
    val authHeadline: String get() = if (this == BAR) "Pull up a chair" else "Tie on the apron"
    val syncUpdatedMessage: String
        get() = if (this == BAR) "Poured in from the cloud — shelf refreshed." else "Fresh from the cloud — pantry restocked."
    val syncCurrentMessage: String
        get() = if (this == BAR) "Your shelf already matches the cloud." else "Your pantry already matches the cloud."
    val syncFailedMessage: String
        get() = "Couldn't reach the cloud — try again shortly."
    val authBody: String
        get() = if (this == BAR) {
            "Create an account or sign in — your shelf, your recipes, and your notes are kept waiting for you."
        } else {
            "Create an account or sign in — your pantry, your recipes, and your notes are kept waiting for you."
        }
    val authDividerLabel: String get() = "or with email"
    val authEmailLabel: String get() = "Email"
    val authPasswordLabel: String get() = "Password"
    val showPasswordLabel: String get() = "Show password"
    val vesselHint: String
        get() = if (this == KITCHEN) "Drag to spin the bowl · tilt to slosh" else "Drag to spin the glass · tilt to slosh"
    val vesselDescription: String
        get() = if (this == KITCHEN) "3D mixing bowl showing your recipe" else "3D glass showing your mix"
    val hidePasswordLabel: String get() = "Hide password"
    val authSignInButton: String get() = "Sign in"
    val authSignUpButton: String get() = "Create account"
    val authToggleSignUpLabel: String
        get() = if (this == BAR) {
            "New at the bar? Create an account"
        } else {
            "New to the kitchen? Create an account"
        }
    val authToggleSignInLabel: String
        get() = if (this == BAR) {
            "Already a regular? Sign in"
        } else {
            "Already cook here? Sign in"
        }
    val continueAsGuestLabel: String
        get() = if (this == BAR) "Browse without signing in" else "Browse without signing in"
    val guestPromptTitle: String
        get() = if (this == BAR) "Make this shelf yours" else "Make this pantry yours"
    val guestPromptBody: String
        get() = if (this == BAR) {
            "Sign in to keep your shelf, recipes and notes safe in the cloud."
        } else {
            "Sign in to keep your pantry, recipes and notes safe in the cloud."
        }
    val guestPromptSignInLabel: String get() = "Sign in"
    val guestPromptDismissLabel: String get() = "Not now"

    fun authCheckInboxMessage(email: String): String =
        "We sent a confirmation link to $email — tap it, then sign in here."
    val playLabel: String get() = if (this == BAR) "Play the blend" else "Play the dish"
    val pauseLabel: String get() = if (this == BAR) "Pause the blend" else "Pause the dish"
    val spotifyQueueLabel: String
        get() = if (this == BAR) "Line up on Spotify" else "Send the menu to Spotify"
    val spotifyConnectFirstMessage: String
        get() = if (this == BAR) {
            "Connect your Spotify first — one tap, and the round lines up in your player."
        } else {
            "Connect your Spotify first — one tap, and the menu lines up in your player."
        }
    fun spotifyQueuedMessage(queued: Int): String =
        if (this == BAR) {
            "The round is lined up on Spotify — $queued tracks pouring in your player."
        } else {
            "The menu is lined up on Spotify — $queued tracks playing in your player."
        }
    val spotifyNoDeviceMessage: String
        get() = "Spotify isn't awake anywhere — open it on any device, then line it up again."
    val spotifyPremiumMessage: String
        get() = "Spotify Premium is needed to line the player — the free seat can't queue."
    val spotifyFailedMessage: String
        get() = "Spotify didn't take the order — try again in a moment."
    val spotifyAccountTitle: String get() = "Spotify"
    val spotifyAccountHint: String
        get() = if (this == BAR) {
            "Connect the house to your Spotify so a dish can line up in your own player."
        } else {
            "Connect the kitchen to your Spotify so a menu can line up in your own player."
        }
    fun spotifyConnectedAs(name: String): String = "Connected as $name"
    val spotifyNotConnectedLabel: String get() = "Not connected"
    val spotifyConnectingLabel: String get() = "Connecting… finish in the browser"
    val spotifyOpeningMessage: String get() = "Opening Spotify to connect…"
    fun spotifyJustConnectedMessage(name: String): String =
        if (this == BAR) "Spotify connected as $name — the house is pouring." else "Spotify connected as $name — the kitchen is serving."
    val spotifyConnectCancelledMessage: String get() = "Spotify wasn't connected — tap Connect to try again."
    val spotifyConnectLabel: String get() = "Connect"
    val spotifyDisconnectLabel: String get() = "Disconnect"
    val spotifyPremiumTitle: String
        get() = if (this == BAR) "Before the round starts" else "Before the menu starts"
    val spotifyPremiumNotice: String
        get() = if (this == BAR) {
            "Line-up hands the dish straight to Spotify's own player, and Spotify needs " +
                "a Premium account to queue and play there. Continue to Spotify to connect?"
        } else {
            "Line-up hands the menu straight to Spotify's own player, and Spotify needs " +
                "a Premium account to queue and play there. Continue to Spotify to connect?"
        }
    val spotifyPremiumContinueLabel: String get() = "Continue to Spotify"
    val spotifyPremiumCancelLabel: String get() = "Not now"

    /** Spotify poured the music and sent the reader back — the way home is one gesture. */
    fun nowPouringExternalMessage(platform: String): String =
        if (this == BAR) "Now pouring in $platform — see you back at the bar."
        else "Now playing in $platform — see you back at the counter."
    val spotifyMissingMessage: String
        get() = if (this == BAR) {
            "Spotify isn't on this phone — its store page can fix that."
        } else {
            "Spotify isn't on this phone — its store page can fix that."
        }

    /** The clean filter: offered in settings, on the menu, and on the shelf. */
    val cleanFilterTitle: String get() = "Clean listening"
    val cleanFilterHint: String
        get() = if (this == BAR) {
            "Keep explicit tracks off the menu and the shelf."
        } else {
            "Keep explicit tracks off the menu and the pantry."
        }
    val cleanFilterChip: String
        get() = if (this == BAR) "Clean pours only" else "Clean plates only"
    fun cleanHiddenNote(count: Int): String =
        if (this == BAR) {
            "$count pours tucked away behind the filter"
        } else {
            "$count dishes tucked away behind the filter"
        }

    val lightsQuestion: String get() = "Lights?"
    val lightsLabel: String get() = "Lights?"
    val lightsHint: String
        get() = if (this == KITCHEN) {
            "On for a bright morning kitchen, off for a soft evening service."
        } else {
            "On for the bar by daylight, off for after dark."
        }

    /** Before the house crosses to the bar, a quick check at the door. */
    val barSwitchTitle: String
        get() = if (this == BAR) "Back to the bar?" else "Head to the bar?"
    val barSwitchNotice: String
        get() = if (this == BAR) {
            "The bar is the after-dark room — espresso dark, lit by gold."
        } else {
            "The bar is the after-dark room — espresso dark, lit by gold. The whole house switches over."
        }
    val barSwitchConfirm: String get() = "Yes, to the bar"
    val barSwitchCancel: String get() = "Stay in the kitchen"

    /** The email-confirmation round trip: the ask, the wait, and the welcome back. */
    val emailPendingTitle: String
        get() = if (this == BAR) "The request is in" else "The order is in"
    fun emailPendingBody(email: String): String =
        if (this == BAR) {
            "We sent a confirmation link to $email. Tap it and the bar finishes opening your tab."
        } else {
            "We sent a confirmation link to $email. Tap it and the kitchen finishes plating your account."
        }
    val emailPendingHint: String
        get() = if (this == BAR) {
            "Not seeing it? Check the spam drawer."
        } else {
            "Not seeing it? Check the spam drawer."
        }
    val emailConfirmedBanner: String
        get() = if (this == BAR) {
            "Email confirmed — sign in and the bar is yours."
        } else {
            "Email confirmed — sign in and the kitchen is yours."
        }
    val emailVerifiedBadge: String get() = "Email verified"

    /** The forgotten-key round trip: the small way back in when the password is lost. */
    val addTrackLabel: String
        get() = if (this == BAR) "Add to this pour" else "Add to this recipe"

    val outsideBlendLabel: String
        get() = if (this == BAR) "Playing, not on this pour" else "Playing, not in this recipe"

    fun trackAddedMessage(name: String): String =
        if (this == BAR) "Added to $name — one more in the glass." else "Added to $name — one more in the pot."

    val forgotPasswordLabel: String get() = "Forgot your password?"
    val resetEmailFirstHint: String get() = "Enter your email above first, then tap again."
    val resetSentTitle: String get() = "Check your inbox"
    fun resetSentBody(email: String): String =
        if (this == BAR) {
            "We sent a password-reset link to $email. Tap it and the bar hands you a fresh key."
        } else {
            "We sent a password-reset link to $email. Tap it and the kitchen hands you a fresh key."
        }
    val resetSentHint: String get() = "Open the link on this phone. Not seeing it? Check the spam drawer."
    val backToSignInLabel: String get() = "Back to sign in"
    val newPasswordTitle: String get() = "Set a new password"
    val newPasswordBody: String get() = "Choose a new password for your account — at least 6 characters."
    val newPasswordLabel: String get() = "New password"
    val confirmPasswordLabel: String get() = "Confirm new password"
    val saveNewPasswordLabel: String get() = "Save new password"
    val resetPasswordsMismatch: String get() = "Those two passwords don't match."

    /** The last door: deleting the account, with 48 hours to change course. */
    val deleteAccountLabel: String
        get() = if (this == BAR) "Close your tab" else "Delete account"
    val deleteAccountHint: String
        get() = if (this == BAR) {
            "Permanent — the house keeps your tab open for 48 hours in case you change your mind."
        } else {
            "Permanent — the kitchen holds your membership for 48 hours in case you change your mind."
        }
    val deleteDialogTitle: String
        get() = if (this == BAR) "Close your tab for good?" else "Delete your account for good?"
    val deleteDialogBody: String
        get() = deleteDialogWarning +
            " Deleting doesn't cancel a Google Play subscription — cancel that in Google Play."
    private val deleteDialogWarning: String
        get() = if (this == BAR) {
            "This permanently deletes your account — points, badges, and everything on your shelf — " +
                "and it cannot be undone or recovered. Your tab actually closes 48 hours from now; " +
                "sign back in any time before then to keep it."
        } else {
            "This permanently deletes your account — merits, badges, and everything in your pantry — " +
                "and it cannot be undone or recovered. Your membership actually ends 48 hours from now; " +
                "sign back in any time before then to keep it."
        }
    val deleteDialogConfirm: String get() = "Delete my account"
    val deleteDialogCancel: String get() = "Keep my account"
    fun deletionPendingTitle(timeLeft: String): String =
        if (this == BAR) "Your tab closes in $timeLeft" else "Your account is deleted in $timeLeft"
    val deletionPendingBody: String
        get() = if (this == BAR) {
            "Deletion is scheduled — when the timer ends, everything goes for good. Undo it to keep the tab open."
        } else {
            "Deletion is scheduled — when the timer ends, everything goes for good. Undo it to keep the account."
        }
    val deletionBannerBody: String
        get() = if (this == BAR) {
            "This account is set to close for good — visit the Members' Desk to undo it."
        } else {
            "This account is set to be deleted for good — visit the Household Ledger to undo it."
        }
    val deletionUndoLabel: String get() = "Undo deletion"

    /** The paperwork: the privacy promise and the rules of the room. */
    val privacyPolicyLabel: String get() = "Privacy policy"
    val termsLabel: String get() = "House rules"
    val legalHint: String
        get() = if (this == BAR) {
            "How the bar handles your details — and the rules of the room."
        } else {
            "How the kitchen handles your details — and the rules of the room."
        }
    val savedLabel: String get() = if (this == BAR) "On your shelf" else "In your pantry"
    val saveLabel: String get() = if (this == BAR) "Save to shelf" else "Save to pantry"
    val removeLabel: String get() = if (this == BAR) "Remove from shelf" else "Remove from pantry"
    val switchLabel: String
        get() = if (this == BAR) "Switch to the kitchen theme" else "Switch to the bar theme"
    val menuTab: String get() = "Menu"
    val mixTab: String get() = if (this == BAR) "Mix" else "Cook"
    val shelfTab: String get() = if (this == BAR) "Shelf" else "Pantry"

    /** The account desk: tab, title, and the rewards ledger's vocabulary. */
    val accountTab: String get() = if (this == BAR) "Members" else "Household"
    val accountTitle: String get() = if (this == BAR) "The Members' Desk" else "The Household Ledger"
    val rewardsTitle: String get() = if (this == BAR) "House Rewards" else "Kitchen Merits"
    val rewardsTagline: String
        get() = if (this == BAR) {
            "Listen around the house — every badge sweetens the pour."
        } else {
            "Taste around the kitchen — every badge sweetens the pot."
        }
    val badgesTitle: String get() = if (this == BAR) "Genre badges" else "Flavor badges"
    val badgeLocked: String get() = "Locked"
    val guestSessionTitle: String get() = "Just visiting"
    val guestSessionBody: String
        get() = if (this == BAR) {
            "While you browse without signing in, your settings, your profile and your House Rewards are held only for this visit — they aren't saved after you leave. Sign in and this visit is saved to your account."
        } else {
            "While you browse without signing in, your settings, your profile and your rewards are held only for this visit — they aren't saved after you leave. Sign in and this visit is saved to your account."
        }

    /** The Access membership: what it offers, where it's sold, and the limits it lifts. */
    val membershipTitle: String get() = "Join with Access"
    val membershipTagline: String
        get() = if (this == BAR) "More room on the shelf" else "More room in the pantry"
    val perkMixes: String get() = "Save up to 50 mixes"
    val perkProfile: String get() = "A public profile"
    val perkRename: String get() = "Rename your mixes"
    val shelfLimitReason: String
        get() = if (this == BAR) "Your shelf holds 20 mixes on Community." else "Your pantry holds 20 mixes on Community."
    val shelfFullMessage: String
        get() = if (this == BAR) {
            "All 50 places on your shelf are taken. Remove one to save another."
        } else {
            "All 50 places in your pantry are taken. Remove one to save another."
        }
    val communityFreeLine: String get() = "Community stays free, always"
    val accessActiveTitle: String get() = "You're an Access member"
    val lifetimeActiveTitle: String get() = "You have Lifetime+"
    val accessActiveBody: String get() = "Thanks for keeping the house open."
    val manageLabel: String get() = "Manage or cancel in Google Play"
    val restoreLabel: String get() = "Restore purchases"
    val buyNeedsAccount: String
        get() = "A free account comes first, so your membership follows you to any phone."
    val createAccountLabel: String get() = "Create a free account"
    val membershipRowLabel: String get() = "Membership"
    val seeAccessLabel: String get() = "See Access"
    val unlockLabel: String get() = "Unlock with Access"
    val communityMember: String get() = "Community member"
    val lockedProfileTitle: String get() = "Public profile"
    val lockedProfileBody: String get() = "Open to Access members"
    val boardAliasLine: String get() = "On the leaderboard you appear as"
    fun capacityLine(count: Int, limit: Int): String = "$count of $limit mixes saved"
    val houseExamplesTitle: String get() = "House examples · don't count"
    val yourMixesTitle: String get() = "Your mixes"
    val renameLabel: String get() = "Rename"
    val renameTitle: String get() = "Name your mix"

    fun membershipNotice(notice: MembershipNotice): String = when (notice) {
        MembershipNotice.UNAVAILABLE -> "The plans can't be reached right now. Try again shortly."
        MembershipNotice.FAILED -> "That didn't go through. Please try again."
        MembershipNotice.PENDING -> "Payment is pending. Access opens once Google Play confirms it."
        MembershipNotice.WELCOME -> "Welcome to Access."
        MembershipNotice.RESTORED -> "Your membership is restored."
        MembershipNotice.NOTHING_TO_RESTORE -> "No purchase found to restore."
    }

    val settingsTitle: String get() = "Settings"
    val themeSettingLabel: String get() = if (this == BAR) "Bar or kitchen" else "Kitchen or bar"
    val rewardsExplainer: String
        get() = "10 points a song · 25 points an album · ×1.5 base · each badge up to ×10"
    val eventBadgesTitle: String get() = "Event badges"
    val founderTitle: String get() = "Founder badge"
    val founderDescription: String
        get() = if (this == BAR) {
            "For the first guests behind the bar — earned in the opening three months after launch."
        } else {
            "For the first guests in the kitchen — earned in the opening three months after launch."
        }
    val founderEarnedLabel: String get() = "Yours forever"
    val founderBonusLabel: String get() = "×50 boost"
    val founderEarnedMessage: String
        get() = if (this == BAR) {
            "Founder badge earned — the bar will remember you."
        } else {
            "Founder badge earned — the kitchen will remember you."
        }

    /** The friends leaderboard: entry card, the board, and the friend-code exchange. */
    val leaderboardTitle: String get() = "Leaderboard"
    val leaderboardTagline: String
        get() = if (this == BAR) {
            "Pour more points than your friends."
        } else {
            "Plate more points than your friends."
        }
    val friendsTitle: String get() = "Friends"
    val yourCodeLabel: String get() = "Your friend code"
    val addFriendLabel: String get() = "Add a friend"
    val friendCodeHint: String get() = "Enter a friend's code"
    val friendAddButton: String get() = "Add"
    val youLabel: String get() = "You"
    val leaderboardEmpty: String
        get() = if (this == BAR) {
            "Share your code or add a friend's — then compare pours."
        } else {
            "Share your code or add a friend's — then compare dishes."
        }
    fun friendInvitedMessage(name: String): String =
        if (this == BAR) {
            "Raised a glass to $name — you'll share a board when they raise one back."
        } else {
            "Offered $name a taste — you'll share a board when they taste back."
        }
    fun friendClinkedMessage(name: String): String =
        if (this == BAR) {
            "Clink — you and $name now share a leaderboard."
        } else {
            "Taste traded — you and $name now share a leaderboard."
        }
    val friendNotFoundMessage: String get() = "No player with that code — check it and try again."
    val friendOwnCodeMessage: String get() = "That's your own code — add a friend's instead."
    val friendRemovedMessage: String get() = "Removed from the leaderboard."
    val friendPassedMessage: String
        get() = if (this == BAR) {
            "Passed — the glass stays unraised."
        } else {
            "Passed — the taste stays untasted."
        }
    val leaderboardFailedMessage: String get() = "Couldn't reach the leaderboard — try again shortly."
    val codeCopiedMessage: String get() = "Friend code copied."

    /** The mutual-confirmation flow: it takes two to share a board. */
    val inviteHint: String
        get() = if (this == BAR) {
            "It takes two to clink — you'll share a board once they add your code too."
        } else {
            "It takes two to trade tastes — you'll share a board once they add your code too."
        }
    val invitesTitle: String
        get() = if (this == BAR) "Glasses raised to you" else "Tastes offered to you"
    val inviteAcceptButton: String
        get() = if (this == BAR) "Clink back" else "Taste back"
    val invitePassButton: String get() = "Pass"
    val inviteWaitingLabel: String
        get() = if (this == BAR) "Waiting on their clink" else "Waiting on their taste"

    /** The profile: the reader's chosen name, mark, and the public opt-in. */
    val passportTitle: String get() = if (this == BAR) "Bar Passport" else "Kitchen Passport"
    val passportPages: List<String>
        get() = listOf(
            "Bearer",
            "Your mark",
            if (this == BAR) "Signature pour" else "Signature dish",
            "Stamps",
            "Privacy"
        )
    val passportNoPour: String
        get() = if (this == BAR) "Listen a little and your signature pour appears here." else "Listen a little and your signature dish appears here."
    val passportNoStamps: String get() = "Sign in to start collecting stamps."
    val profileTitle: String get() = "Your profile"
    val profileTagline: String
        get() = if (this == BAR) "How the house knows you." else "How the kitchen knows you."
    val profileNameLabel: String get() = "Username"
    val profileNameHint: String
        get() = if (this == BAR) "Name on your house card" else "Name on your kitchen card"
    val profileMarkLabel: String get() = "Pick your mark"
    val profileColorLabel: String get() = "Pick your colours"
    val profilePublicTitle: String get() = "Public profile"
    val profilePublicOnHint: String
        get() = if (this == BAR) {
            "Your name and mark ride along when your house pour passes a guest, and they show on the friends leaderboard."
        } else {
            "Your name and mark ride along when your house special passes a guest, and they show on the friends leaderboard."
        }
    val profilePublicOffHint: String
        get() = "Private — only the playlist travels. No name, no mark, nothing about you."
    val profilePublicOnMessage: String
        get() = if (this == BAR) {
            "Public — your name and mark now ride the pass."
        } else {
            "Public — your name and mark now ride the counter."
        }
    val profilePublicOffMessage: String get() = "Private again — the playlist travels alone."
    val profileFootnote: String
        get() = "Your profile lives on this device. Turning it off pulls your name and mark back in everywhere."
    val profilePublicOnTag: String
        get() = if (this == BAR) "Public — your name rides the pass" else "Public — your name rides the counter"
    val profilePublicOffTag: String get() = "Private — only the playlist travels"

    /** The anonymous-pass option: shown once the profile is public. */
    val profilePassTitle: String get() = "Anonymous passes"
    val profilePassOnHint: String
        get() = if (this == BAR) {
            "Your pours still travel, but without your name or mark attached."
        } else {
            "Your specials still travel, but without your name or mark attached."
        }
    val profilePassOffHint: String
        get() = if (this == BAR) {
            "Guests who catch your pour see your name and mark."
        } else {
            "Guests who catch your special see your name and mark."
        }

    /** The house-dealt board name, shown until the reader sets a username. */
    val profileAliasLabel: String get() = "On the leaderboard"
    val profileAliasHint: String
        get() = "The house dealt you a name — you'll play under it until you choose your own."
    val profileAliasShuffle: String get() = "Deal a new name"

    fun guestFromLabel(name: String): String = "From $name"

    fun badgeEarnedMessage(genre: String): String =
        if (this == BAR) {
            "New badge: $genre — every pour now earns more."
        } else {
            "New badge: $genre — every dish now earns more."
        }

    fun shelfCount(count: Int): String =
        if (this == BAR) "$count blends on the shelf" else "$count dishes in the pantry"

    fun cookbookCount(count: Int): String =
        if (this == BAR) "$count recipes on file" else "$count recipe cards"

    // The recipe card's flip: the photograph faces front, the namesake build faces back.
    val recipeBackTitle: String get() = if (this == BAR) "The build" else "The recipe"
    val recipeBackHint: String
        get() = if (this == BAR) "Tap to flip back to the photograph" else "Tap to flip back to the photo"
    val recipeBaseWord: String get() = if (this == BAR) "the pour" else "the base"

    fun doseLabel(parts: Int): String = when (parts) {
        1 -> if (this == BAR) "a dash" else "a pinch"
        2 -> if (this == BAR) "a splash" else "a spoonful"
        3 -> if (this == BAR) "a generous pour" else "a generous scoop"
        else -> "$parts parts"
    }

    /** When this recipe was last played, phrased per concept; epoch math only, so minSdk 24 stays happy. */
    fun servedAgo(playedAtMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val verb = if (this == BAR) "poured" else "cooked"
        val minutes = ((nowMillis - playedAtMillis) / 60_000L).coerceAtLeast(0)
        val span = when {
            minutes < 1L -> "just now"
            minutes < 60L -> "${minutes}m ago"
            minutes < 1_440L -> "${minutes / 60L}h ago"
            else -> "${minutes / 1_440L}d ago"
        }
        return "Last $verb $span"
    }

    /** The user's starred default playlist, named per concept. */
    val signatureTag: String get() = "In your signature"
    val signatureTitle: String get() = if (this == BAR) "Your signature pour" else "Your signature dish"
    val signaturePlayLabel: String get() = if (this == BAR) "Pour it" else "Serve it"
    val signatureShareAnonymous: String get() = "Share anonymously with people nearby"
    val signatureShareAnonymousHint: String get() = "No name or mark goes with it."
    val signatureShareNamed: String get() = "Share with people nearby"
    val signatureShareNamedHint: String
        get() = "Your name and mark go with it. Turn on Anonymous passes on your profile to hide them."
    val setSignatureLabel: String
        get() = "Favor this in your signature"
    val clearSignatureLabel: String
        get() = "Stop favoring it in your signature"

    /** Garnish vocabulary: the finishing touches offered after a pour. */
    val garnishTitle: String get() = "Add a garnish"
    val garnishHint: String
        get() = if (this == BAR) {
            "The pour is done. Drop something extra on top."
        } else {
            "The dish is plated. Finish it with a flourish."
        }
    val garnishAppliedLabel: String get() = if (this == BAR) "Garnished with" else "Finished with"

    fun garnishGenreLabel(genre: String): String =
        if (this == BAR) "a splash of $genre" else "a pinch of $genre"

    fun garnishArtistLabel(artist: String): String =
        if (this == BAR) "a twist of $artist" else "a sprig of $artist"

    fun garnishSongLabel(title: String): String =
        if (this == BAR) "“$title” on the rocks" else "a side of $title"

    /** Guest exchange vocabulary: nearby sharing and the collected recipes. */
    val guestTab: String get() = "Guest recipes"
    val myRecipesTab: String get() = "My recipes"
    val guestTag: String get() = "From a guest"
    val guestEmptyTitle: String get() = "No guest recipes yet"
    val guestEmptyBody: String
        get() = if (this == BAR) {
            "Turn on nearby sharing and any house pour that drifts past is written up here."
        } else {
            "Turn on nearby sharing and any house special that drifts past is written up here."
        }
    val sharingTitle: String get() = if (this == BAR) "Passing drinks" else "Passing plates"
    val sharingLabel: String
        get() = if (this == BAR) {
            "Share my signature pour with people nearby"
        } else {
            "Share my signature dish with people nearby"
        }
    val sharingActive: String
        get() = if (this == BAR) {
            "Listening nearby. Signed-in listeners pass their signature pour."
        } else {
            "Listening nearby. Signed-in listeners pass their signature dish."
        }
    val sharingHint: String
        get() = "Only the playlist and a random code travel. Your name and mark join it only if your profile is public and anonymous passes are off."
    val sharingUnavailable: String get() = "Nearby sharing isn't available on this device."
    val guestRemoveLabel: String
        get() = if (this == BAR) "Send it back" else "Clear the plate"

    fun guestCount(count: Int): String =
        if (this == BAR) "$count guest recipes collected" else "$count guest recipe cards"

    /** When a guest recipe drifted in, phrased per concept; epoch math only. */
    fun guestReceivedAgo(receivedAtMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val minutes = ((nowMillis - receivedAtMillis) / 60_000L).coerceAtLeast(0)
        val span = when {
            minutes < 1L -> "just now"
            minutes < 60L -> "${minutes}m ago"
            minutes < 1_440L -> "${minutes / 60L}h ago"
            else -> "${minutes / 1_440L}d ago"
        }
        return "Received $span"
    }

    /** Shake-for-feedback: the sheet, its ask, and its answers. */
    val feedbackTitle: String
        get() = if (this == BAR) "Shake it off — tell the bar" else "Shake it off — tell the kitchen"
    val feedbackPrompt: String
        get() = if (this == BAR) {
            "Questions, comments, or feedback for the bar? We read every note."
        } else {
            "Questions, comments, or feedback for the kitchen? We read every note."
        }
    val feedbackMessageHint: String get() = "Tell us what you think\u2026"
    val feedbackEmailHint: String get() = "Email for a reply (optional)"
    val feedbackSend: String get() = "Send feedback"
    val feedbackSending: String get() = "Sending\u2026"
    val feedbackNotNow: String get() = "Not now"
    val feedbackSent: String get() = "Thanks \u2014 feedback sent"
    val feedbackFailed: String
        get() = "Couldn't send just now \u2014 check your connection and try again. Your words are still here."
    val feedbackEmailInvalid: String get() = "That email doesn't look right \u2014 fix it or leave it blank."
    val feedbackEmpty: String get() = "Write a little something first."

    companion object {
        fun fromId(id: String?): Concept = if (id == KITCHEN.id) KITCHEN else BAR
    }

    /** Wood for the shelf planks the bottles stand on. */
    val plankColor: Color get() = if (this == BAR) Color(0xFF4A3423) else Color(0xFFD9B98C)
    val plankEdge: Color get() = if (this == BAR) Color(0xFF2E2013) else Color(0xFFB79463)

    /** The cream paper label on every bottle. */
    val bottleLabel: Color get() = if (this == BAR) Color(0xFFF3E9DC) else Color(0xFFFFFAF0)
    val bottleLabelInk: Color get() = Color(0xFF3B2A1E)
}

val LocalConcept = staticCompositionLocalOf { Concept.BAR }
