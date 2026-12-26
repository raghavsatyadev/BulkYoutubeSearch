package io.github.raghavsatyadev.bys.ui.components

// Shared-element keys for AppKit's `sharedContainer` container transform
// (io.github.raghavsatyadev.appkit.nav3).

const val BULK_QUERY_CONTAINER = "bulk-query-card"
const val IMPORT_CONTAINER = "import-tile"
const val REMAINING_CONTAINER = "remaining-tile"
const val FOUND_HERO_CONTAINER = "found-hero-tile"
const val FOUND_ACTION_CONTAINER = "found-action-tile"
const val MANAGE_KEYS_CONTAINER = "manage-keys-tile"
const val REVIEW_CONTAINER = "review-strip"

/** The container of review item [key]: its row in the review list and its player screen. */
fun reviewItemContainer(key: String): String = "review-item-$key"
