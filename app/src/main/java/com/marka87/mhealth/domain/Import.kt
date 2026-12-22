package com.marka87.mhealth.domain

enum class Stream(val label: String) {
    STEPS("Schritte"), PULSE("Herzfrequenz"), SLEEP("Schlaf"), EXERCISE("Aktivitäten")
}

data class Reading(
    val stream: Stream,
    val externalId: String,
    val sample: Int,
    val originPackage: String,
    val importedAt: Long,
    val start: Long,
    val end: Long,
    val startOffsetSeconds: Int?,
    val endOffsetSeconds: Int?,
    val value: Long? = null,
    val unit: String? = null,
    val title: String? = null,
    val exerciseType: Int? = null
)

// An empty replacement removes the complete source record, including old samples.
data class Replacement(val id: String, val readings: List<Reading>)

data class Delta(val records: List<Replacement>, val next: String, val more: Boolean)

interface RemoteStream {
    suspend fun token(): String
    suspend fun snapshot(since: Long, until: Long, save: suspend (List<Replacement>) -> Unit)
    suspend fun changes(token: String): Delta?
}

interface LocalStream {
    suspend fun token(): String?
    suspend fun replace(records: List<Replacement>)
    suspend fun finishSnapshot(token: String)
    suspend fun apply(delta: Delta, completedAt: Long?)
}

suspend fun synchronize(remote: RemoteStream, local: LocalStream, now: () -> Long) {
    var cursor = local.token()
    var rebuilt = false
    while (true) {
        if (cursor == null) {
            check(!rebuilt) { "New change token expired" }
            rebuilt = true
            // Capture before paging so concurrent changes are replayed.
            cursor = remote.token()
            val until = now()
            val since = until - 29L * 86_400_000
            remote.snapshot(since, until, local::replace)
            local.finishSnapshot(cursor)
        }
        val page = remote.changes(cursor)
        if (page == null) {
            cursor = null
            continue
        }
        local.apply(page, if (page.more) null else now())
        if (!page.more) return
        cursor = page.next
    }
}
