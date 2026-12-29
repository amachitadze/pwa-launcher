package com.example.data

import com.squareup.moshi.JsonClass
import java.security.SecureRandom
import java.util.UUID

/** One saved login. A deleted one stays as an empty marker, so another device learns of it. */
@JsonClass(generateAdapter = true)
data class VaultEntry(
    val id: String = UUID.randomUUID().toString(),
    val site: String,
    val login: String,
    val password: String,
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val deleted: Boolean = false
) {
    fun tombstone(now: Long = System.currentTimeMillis()) =
        copy(site = "", login = "", password = "", note = "", updatedAt = now, deleted = true)
}

@JsonClass(generateAdapter = true)
data class VaultEntries(val entries: List<VaultEntry> = emptyList())

/**
 * What is written to the phone, to a backup file and to the cloud. Binary fields are base64.
 * The entries are sealed with a random data key; that key is sealed with a key derived from the
 * master password. Nothing here helps anyone who does not know the password.
 */
@JsonClass(generateAdapter = true)
data class VaultFile(
    val vaultId: String,
    val salt: String,
    val iterations: Int,
    val wrappedKey: String,
    val data: String,
    val version: Int = 1
)

/** Newest change wins, entry by entry. */
fun mergeEntries(mine: List<VaultEntry>, theirs: List<VaultEntry>): List<VaultEntry> =
    (mine + theirs)
        .groupBy { it.id }
        .map { (_, versions) -> versions.maxByOrNull { it.updatedAt }!! }
        .sortedBy { it.site.lowercase() }

/** The host a saved site or a page address stands for, without "www.". */
fun hostOf(address: String): String = address.trim()
    .substringAfter("://")
    .substringBefore('/')
    .substringBefore('?')
    .substringBefore('#')
    .substringAfterLast('@')
    .substringBefore(':')
    .lowercase()
    .removePrefix("www.")

/**
 * Whether a saved login may be typed into a page. Only over HTTPS, and only on the saved host or
 * below it, so that a look-alike address never receives a password.
 */
fun mayFill(savedSite: String, pageUrl: String): Boolean {
    if (!pageUrl.startsWith("https://")) return false
    val saved = hostOf(savedSite)
    val page = hostOf(pageUrl)
    return saved.contains('.') && (page == saved || page.endsWith(".$saved"))
}

object PasswordGenerator {
    private const val LOWER = "abcdefghijklmnopqrstuvwxyz"
    private const val UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
    private const val DIGITS = "0123456789"
    private const val SYMBOLS = "!#$%&*+-=?@^_"
    private const val LOOK_ALIKE = "0O1lI"
    private val random = SecureRandom()

    /** Contains at least one character of every chosen kind. */
    fun generate(length: Int, upper: Boolean, digits: Boolean, symbols: Boolean, avoidLookAlike: Boolean): String {
        val groups = listOfNotNull(
            LOWER,
            UPPER.takeIf { upper },
            DIGITS.takeIf { digits },
            SYMBOLS.takeIf { symbols }
        ).map { group -> if (avoidLookAlike) group.filterNot { it in LOOK_ALIKE } else group }
        val all = groups.joinToString("")
        val chars = MutableList(maxOf(length, groups.size)) { index ->
            val source = if (index < groups.size) groups[index] else all
            source[random.nextInt(source.length)]
        }
        for (i in chars.lastIndex downTo 1) {
            val j = random.nextInt(i + 1)
            chars[i] = chars[j].also { chars[j] = chars[i] }
        }
        return chars.joinToString("")
    }
}
