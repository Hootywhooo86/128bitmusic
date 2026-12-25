package com.bit128.music.backup

import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Pure rules for automatic backups, so they can be unit-tested. */

/** Automatic backups kept in the folder; older ones are removed. */
const val AUTO_BACKUPS_KEPT = 4

private val AutoBackupName = Regex("""PixMix_auto_\d{4}-\d{2}-\d{2}\.backup""")

fun autoBackupName(date: LocalDate): String =
  "PixMix_auto_${date.format(DateTimeFormatter.ISO_LOCAL_DATE)}.backup"

/** Which of [names] to delete. Only ever our own automatic backups, never other files. */
fun autoBackupsToDelete(names: List<String>, keep: Int = AUTO_BACKUPS_KEPT): List<String> =
  names.filter { AutoBackupName.matches(it) }.sortedDescending().drop(keep)

private val PrivateSetting =
  Regex(
    "cookie|token|password|session|api_?key|visitorData|dataSyncId|account|username|proxyUrl",
    RegexOption.IGNORE_CASE,
  )

/**
 * Sign-ins and keys are left out of automatic backups, because the folder may be synced or
 * shared. After restoring one, you sign in again.
 */
fun isPrivateSetting(key: String): Boolean = PrivateSetting.containsMatchIn(key)
